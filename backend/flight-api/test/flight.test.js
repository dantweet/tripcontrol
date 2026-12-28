import { test } from "node:test";
import assert from "node:assert/strict";
import { createApp } from "../index.js";
import { parseLocalWithOffset, pickFlight } from "../gate.js";

const ADB_FLIGHT = [{
  departure: {
    airport: { iata: "BSB", countryCode: "BR" },
    scheduledTime: { local: "2026-12-27 09:00-03:00" },
    gate: ""
  },
  arrival: {
    airport: { iata: "GRU", countryCode: "BR" },
    scheduledTime: { local: "2026-12-27 10:45-03:00" }
  }
}];

// Voos que a FlightAware devolve para G31405 (formato real da AeroAPI).
const FA_FLIGHTS = {
  flights: [
    { ident_iata: "G31405", scheduled_out: "2026-12-28T11:50:00Z", origin: { code_iata: "BSB" }, gate_origin: null },
    { ident_iata: "G31405", scheduled_out: "2026-12-27T12:00:00Z", origin: { code_iata: "BSB" }, gate_origin: "5" },
    { ident_iata: "G31405", scheduled_out: "2026-12-26T11:50:00Z", origin: { code_iata: "BSB" }, gate_origin: "22" }
  ]
};

function fakeHttp({ flightAware } = {}) {
  const calls = [];
  return {
    calls,
    async get(url, options) {
      calls.push({ url, options });
      if (url.includes("aerodatabox")) return { data: ADB_FLIGHT };
      if (url.includes("flightaware")) {
        if (flightAware instanceof Error) throw flightAware;
        return { data: flightAware ?? FA_FLIGHTS };
      }
      throw new Error(`unexpected url ${url}`);
    }
  };
}

async function request(app, path) {
  const server = app.listen(0);
  try {
    const { port } = server.address();
    const res = await fetch(`http://127.0.0.1:${port}${path}`);
    return { status: res.status, body: await res.json() };
  } finally {
    server.close();
  }
}

const ENV = { RAPID_API_KEY: "rapid-test", FLIGHTAWARE_API_KEY: "fa-test" };
const PATH = "/flight?airlineCode=G3&flightNumber=1405&date=2026-12-27";

test("sem withGate não chama a FlightAware e a resposta é a de antes", async () => {
  const http = fakeHttp();
  const { status, body } = await request(createApp({ http, env: ENV }), PATH);
  assert.equal(status, 200);
  assert.equal(body.originGate, "");
  assert.equal(body.originIata, "BSB");
  assert.equal(body.departureTimeLocal, "09:00");
  assert.equal(body.departureUtcOffsetMinutes, -180);
  assert.equal(http.calls.filter(c => c.url.includes("flightaware")).length, 0);
});

test("withGate=1 traz o portão do voo da data pedida", async () => {
  const http = fakeHttp();
  const { body } = await request(createApp({ http, env: ENV }), `${PATH}&withGate=1`);
  assert.equal(body.originGate, "5");
  const fa = http.calls.find(c => c.url.includes("flightaware"));
  assert.equal(fa.url, "https://aeroapi.flightaware.com/aeroapi/flights/G31405");
  assert.equal(fa.options.headers["x-apikey"], "fa-test");
  assert.equal(fa.options.params.ident_type, "designator");
  assert.equal(fa.options.params.start, "2026-12-27T00:00:00Z");
  assert.equal(fa.options.params.end, "2026-12-28T00:00:00Z");
});

test("FlightAware com erro deixa o portão vazio sem quebrar a busca", async () => {
  const http = fakeHttp({ flightAware: Object.assign(new Error("boom"), { response: { status: 500 } }) });
  const { status, body } = await request(createApp({ http, env: ENV }), `${PATH}&withGate=1`);
  assert.equal(status, 200);
  assert.equal(body.originGate, "");
  assert.equal(body.destinationIata, "GRU");
});

test("sem chave da FlightAware não chama a API e o portão fica vazio", async () => {
  const http = fakeHttp();
  const { body } = await request(createApp({ http, env: { RAPID_API_KEY: "rapid-test" } }), `${PATH}&withGate=1`);
  assert.equal(body.originGate, "");
  assert.equal(http.calls.filter(c => c.url.includes("flightaware")).length, 0);
});

test("voo de outra origem ou sem portão definido volta vazio", async () => {
  const http = fakeHttp({ flightAware: { flights: [
    { scheduled_out: "2026-12-27T12:00:00Z", origin: { code_iata: "CGH" }, gate_origin: "9" },
    { scheduled_out: "2026-12-27T12:00:00Z", origin: { code_iata: "BSB" }, gate_origin: null }
  ] } });
  const { body } = await request(createApp({ http, env: ENV }), `${PATH}&withGate=1`);
  assert.equal(body.originGate, "");
});

test("config-check informa as duas chaves sem mostrar o valor", async () => {
  const { body } = await request(createApp({ http: fakeHttp(), env: ENV }), "/config-check");
  assert.deepEqual(body, { apiKeyConfigured: true, flightAwareConfigured: true });
});

test("pickFlight escolhe o mais perto do horário e ignora voo de outro dia", () => {
  const dep = parseLocalWithOffset("2026-12-27 09:00-03:00");
  assert.equal(dep, Date.parse("2026-12-27T12:00:00Z"));
  assert.equal(pickFlight(FA_FLIGHTS.flights, "BSB", dep).gate_origin, "5");
  assert.equal(pickFlight([{ scheduled_out: "2026-12-26T11:50:00Z", origin: { code_iata: "BSB" }, gate_origin: "22" }], "BSB", dep), null);
});

// ── Rodada 12 (auditoria S01, S02, S04, B14, B15) ─────────────────────────
import { isRealDate, parseLocalTime, pickLeg, validateFlightQuery } from "../index.js";

function legsHttp(legs) {
  const calls = [];
  return {
    calls,
    async get(url, options) {
      calls.push({ url, options });
      if (url.includes("aerodatabox")) return { data: legs };
      if (url.includes("flightaware")) return { data: FA_FLIGHTS };
      throw new Error(`unexpected url ${url}`);
    }
  };
}

const leg = (from, to, local) => ({
  departure: { airport: { iata: from, countryCode: "BR" }, scheduledTime: { local }, gate: "" },
  arrival: { airport: { iata: to, countryCode: "BR" }, scheduledTime: { local } }
});

test("Rodada 12: parâmetros fora do formato voltam 400 sem chamar a AeroDataBox", async () => {
  const bad = [
    "/flight?airlineCode=G&flightNumber=1405&date=2026-12-27",
    "/flight?airlineCode=G3/x&flightNumber=1405&date=2026-12-27",
    "/flight?airlineCode=G3&flightNumber=123456&date=2026-12-27",
    "/flight?airlineCode=G3&flightNumber=14A5&date=2026-12-27",
    "/flight?airlineCode=G3&flightNumber=1405&date=2026-02-30",
    "/flight?airlineCode=G3&flightNumber=1405&date=27/12/2026",
    "/flight?airlineCode=G3&flightNumber=1405&date=2026-12-27&withGate=true",
    "/flight?airlineCode=G3&flightNumber=1405&date=2026-12-27&origin=BS"
  ];
  for (const path of bad) {
    const http = fakeHttp();
    const { status } = await request(createApp({ http, env: ENV }), path);
    assert.equal(status, 400, path);
    assert.equal(http.calls.length, 0, path);
  }
});

test("Rodada 12: número com letra final é aceito e a URL vai codificada", async () => {
  const http = fakeHttp();
  const { status } = await request(createApp({ http, env: ENV }), "/flight?airlineCode=la&flightNumber=3335A&date=2026-12-27");
  assert.equal(status, 200);
  assert.equal(http.calls[0].url, "https://aerodatabox.p.rapidapi.com/flights/number/LA3335A/2026-12-27");
  assert.equal(http.calls[0].options.maxRedirects, 0);
});

test("Rodada 12: isRealDate e validateFlightQuery", () => {
  assert.equal(isRealDate("2028-02-29"), true);
  assert.equal(isRealDate("2027-02-29"), false);
  assert.equal(isRealDate("2026-13-01"), false);
  assert.deepEqual(validateFlightQuery({ airlineCode: "G3", flightNumber: "1405", date: "2026-12-27" }), []);
  assert.deepEqual(validateFlightQuery({ airlineCode: "G3", flightNumber: "1405", date: "2026-12-27", withGate: "1", origin: "BSB" }), []);
});

test("Rodada 12: registros incompletos são ignorados e sem trecho válido é 404", async () => {
  const incomplete = [{ departure: { airport: { iata: "BSB" } }, arrival: { airport: { iata: "" } } }];
  const { status } = await request(createApp({ http: legsHttp(incomplete), env: ENV }), PATH);
  assert.equal(status, 404);
});

test("Rodada 12: voo com dois trechos — origin escolhe o trecho certo", async () => {
  const legs = [
    leg("GRU", "BSB", "2026-12-27 08:00-03:00"),
    leg("BSB", "MAO", "2026-12-27 11:00-03:00")
  ];
  const first = await request(createApp({ http: legsHttp(legs), env: ENV }), PATH);
  assert.equal(first.body.originIata, "GRU");
  const second = await request(createApp({ http: legsHttp(legs), env: ENV }), `${PATH}&origin=BSB`);
  assert.equal(second.body.originIata, "BSB");
  assert.equal(second.body.departureTimeLocal, "11:00");
  const none = await request(createApp({ http: legsHttp(legs), env: ENV }), `${PATH}&origin=CNF`);
  assert.equal(none.status, 404);
});

test("Rodada 12: pickLeg prefere o trecho da data pedida", () => {
  const legs = [leg("BSB", "GRU", "2026-12-26 23:50-03:00"), leg("BSB", "GRU", "2026-12-27 09:00-03:00")];
  assert.equal(pickLeg(legs, "2026-12-27").departure.scheduledTime.local, "2026-12-27 09:00-03:00");
});

test("Rodada 12: horário em UTC (Z) tem deslocamento zero", () => {
  assert.deepEqual(parseLocalTime("2026-12-27T12:00Z"), { time: "12:00", offsetMinutes: 0 });
  assert.deepEqual(parseLocalTime("2026-12-27 09:00-03:00"), { time: "09:00", offsetMinutes: -180 });
  assert.deepEqual(parseLocalTime("2026-12-27 09:00+05:30"), { time: "09:00", offsetMinutes: 330 });
});

test("Rodada 12: corpo JSON não é lido (rotas só GET)", async () => {
  const app = createApp({ http: fakeHttp(), env: ENV });
  const server = app.listen(0);
  try {
    const { port } = server.address();
    const res = await fetch(`http://127.0.0.1:${port}/flight`, { method: "POST", headers: { "Content-Type": "application/json" }, body: "{\"a\":1}" });
    assert.equal(res.status, 404);
  } finally {
    server.close();
  }
});
