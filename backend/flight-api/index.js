import express from "express";
import axios from "axios";
import rateLimit from "express-rate-limit";
import { fileURLToPath } from "node:url";
import { fetchFlightAwareGate } from "./gate.js";

const PORT = process.env.PORT || 8080;

export function parseLocalTime(scheduledLocal) {
  let time = null;
  let offsetMinutes = null;
  if (typeof scheduledLocal === "string") {
    const timeMatch = scheduledLocal.match(/[T ](\d{2}:\d{2})/) ?? scheduledLocal.match(/^(\d{2}:\d{2})/);
    if (timeMatch) time = timeMatch[1];
    const offsetMatch = scheduledLocal.match(/([+-])(\d{2}):(\d{2})$/);
    if (offsetMatch) {
      const sign = offsetMatch[1] === "+" ? 1 : -1;
      offsetMinutes = sign * (Number(offsetMatch[2]) * 60 + Number(offsetMatch[3]));
    } else if (/Z$/i.test(scheduledLocal)) {
      // AJUSTE (Rodada 12, auditoria B15): "Z" é UTC, deslocamento zero.
      offsetMinutes = 0;
    }
  }
  return { time, offsetMinutes };
}

// AJUSTE (Rodada 12, auditoria S04): formatos aceitos nos parâmetros da busca.
const AIRLINE_CODE_RE = /^[A-Za-z0-9]{2,3}$/;
const FLIGHT_NUMBER_RE = /^\d{1,5}[A-Za-z]?$/;
const DATE_RE = /^(\d{4})-(\d{2})-(\d{2})$/;
const IATA_RE = /^[A-Za-z]{3}$/;

/** Data YYYY-MM-DD que existe no calendário (rejeita 2026-02-30). */
export function isRealDate(text) {
  const m = typeof text === "string" ? text.match(DATE_RE) : null;
  if (!m) return false;
  const [y, mo, d] = [Number(m[1]), Number(m[2]), Number(m[3])];
  const date = new Date(Date.UTC(y, mo - 1, d));
  return date.getUTCFullYear() === y && date.getUTCMonth() === mo - 1 && date.getUTCDate() === d;
}

/** Problemas nos parâmetros de /flight (lista vazia = válidos). */
export function validateFlightQuery({ airlineCode, flightNumber, date, withGate, origin }) {
  const problems = [];
  if (typeof airlineCode !== "string" || !AIRLINE_CODE_RE.test(airlineCode)) problems.push("airlineCode");
  if (typeof flightNumber !== "string" || !FLIGHT_NUMBER_RE.test(flightNumber)) problems.push("flightNumber");
  if (!isRealDate(date)) problems.push("date");
  if (withGate !== undefined && withGate !== "1") problems.push("withGate");
  if (origin !== undefined && (typeof origin !== "string" || !IATA_RE.test(origin))) problems.push("origin");
  return problems;
}

/**
 * AJUSTE (Rodada 12, auditoria B14): escolhe o trecho certo. Descarta registros sem origem,
 * destino ou horário; fica com os que saem na data pedida e, se [origin] vier (consulta de
 * portão), só com o que sai desse aeroporto. Null = nenhum trecho válido.
 */
export function pickLeg(flights, date, origin) {
  if (!Array.isArray(flights)) return null;
  const valid = flights.filter((f) => {
    const dep = f?.departure;
    const arr = f?.arrival;
    return typeof dep?.airport?.iata === "string" && dep.airport.iata !== "" &&
      typeof arr?.airport?.iata === "string" && arr.airport.iata !== "" &&
      parseLocalTime(dep?.scheduledTime?.local).time !== null;
  });
  const onDate = valid.filter((f) => String(f.departure.scheduledTime.local).startsWith(date));
  const candidates = onDate.length > 0 ? onDate : valid;
  if (origin) {
    return candidates.find((f) => f.departure.airport.iata.toUpperCase() === origin.toUpperCase()) ?? null;
  }
  return candidates[0] ?? null;
}

/**
 * [http] e [env] são injetáveis para os testes; em produção são o axios e
 * process.env. Chaves: RAPID_API_KEY (AeroDataBox) e FLIGHTAWARE_API_KEY
 * (portão), as duas vindas do Secret Manager no deploy.
 */
export function createApp({ http = axios, env = process.env } = {}) {
  const app = express();
  // AJUSTE (Rodada 12, auditoria S01): a API só tem rotas GET — sem leitor de corpo JSON.
  // AJUSTE (Rodada 12, auditoria S03): o Cloud Run fica atrás de um balanceador do Google (um
  // salto); o limite por minuto passa a usar o IP real do aparelho, não o do balanceador.
  app.set("trust proxy", 1);

  const flightRateLimiter = rateLimit({
    windowMs: 60 * 1000,
    limit: 10,
    standardHeaders: "draft-8",
    legacyHeaders: false,
    message: {
      error: "Too many requests",
      message: "Too many flight requests. Please try again later."
    }
  });

  app.get("/", (req, res) => {
    res.json({ app: "Lounge Flight Control API", status: "online" });
  });

  app.get("/health", (req, res) => {
    res.json({ status: "ok" });
  });

  app.get("/config-check", (req, res) => {
    res.json({
      apiKeyConfigured: !!env.RAPID_API_KEY,
      flightAwareConfigured: !!env.FLIGHTAWARE_API_KEY
    });
  });

  app.get("/flight", flightRateLimiter, async (req, res) => {
    try {
      const { airlineCode, flightNumber, date, withGate, origin } = req.query;

      const invalid = validateFlightQuery({ airlineCode, flightNumber, date, withGate, origin });
      if (invalid.length > 0) {
        return res.status(400).json({
          error: "Invalid parameters",
          invalid,
          required: ["airlineCode", "flightNumber", "date"]
        });
      }

      const fullFlightNumber = `${airlineCode}${flightNumber}`.toUpperCase();
      const url = `https://aerodatabox.p.rapidapi.com/flights/number/${encodeURIComponent(fullFlightNumber)}/${encodeURIComponent(date)}`;

      const response = await http.get(url, {
        params: {
          withAircraftImage: false,
          withLocation: false,
          withFlightPlan: false,
          dateLocalRole: "Departure"
        },
        headers: {
          "x-rapidapi-key": env.RAPID_API_KEY,
          "x-rapidapi-host": "aerodatabox.p.rapidapi.com",
          "Content-Type": "application/json"
        },
        timeout: 10000,
        // AJUSTE (Rodada 12, auditoria S02): nunca segue redirecionamento (a chave iria junto).
        maxRedirects: 0
      });

      const flight = pickLeg(response.data, date, origin);
      if (!flight) {
        return res.status(404).json({ error: "Flight not found" });
      }

      const departure = flight.departure;
      const arrival = flight.arrival;
      const scheduledLocal = departure?.scheduledTime?.local;
      const dep = parseLocalTime(scheduledLocal);
      const arr = parseLocalTime(arrival?.scheduledTime?.local);
      const originIata = departure?.airport?.iata ?? "";

      // Portão: só quando o app pede (withGate=1). Ordem: FlightAware, depois
      // o portão da AeroDataBox, senão vazio. Sem o parâmetro, a resposta é a
      // mesma de antes (portão da AeroDataBox), também para apps antigos.
      let originGate = departure?.gate ?? "";
      if (withGate === "1") {
        const flightAwareGate = await fetchFlightAwareGate({
          http,
          apiKey: env.FLIGHTAWARE_API_KEY,
          ident: fullFlightNumber,
          originIata,
          scheduledLocal
        });
        originGate = flightAwareGate || originGate;
      }

      res.json({
        originIata,
        destinationIata: arrival?.airport?.iata ?? "",
        departureTimeLocal: dep.time,
        arrivalTimeLocal: arr.time,
        originGate,
        originCountryCode: departure?.airport?.countryCode ?? "",
        destinationCountryCode: arrival?.airport?.countryCode ?? "",
        departureUtcOffsetMinutes: dep.offsetMinutes,
        arrivalUtcOffsetMinutes: arr.offsetMinutes
      });
    } catch (error) {
      // AJUSTE (Rodada 12, auditoria S09): só o tipo do erro e o status — nunca URL, chave ou corpo.
      console.error("Flight lookup error:", error?.name ?? "Error", error?.response?.status ?? "-");
      if (error.response) {
        return res.status(error.response.status).json({
          error: "External API error",
          status: error.response.status
        });
      }
      res.status(500).json({ error: "Internal server error" });
    }
  });

  return app;
}

if (process.argv[1] === fileURLToPath(import.meta.url)) {
  createApp().listen(PORT, () => {
    console.log(`API running on port ${PORT}`);
  });
}
