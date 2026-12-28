// Portão de embarque pela FlightAware AeroAPI (Rodada 07 do Trip Control).
// Usado só quando o app pede o portão (`/flight?withGate=1`): a busca normal
// do cadastro não gasta consulta da FlightAware.

export const FLIGHTAWARE_BASE_URL = "https://aeroapi.flightaware.com/aeroapi";
export const FLIGHTAWARE_TIMEOUT_MS = 5000;

const HOUR_MS = 60 * 60 * 1000;
// Janela de busca em volta do horário previsto pela AeroDataBox: cobre o dia
// local inteiro em qualquer fuso, sem pegar o mesmo voo de outro dia.
const WINDOW_MS = 12 * HOUR_MS;

/** "2026-12-27T09:00-03:00" (AeroDataBox) → milissegundos UTC, ou null. */
export function parseLocalWithOffset(text) {
  if (typeof text !== "string") return null;
  const m = text.match(/^(\d{4}-\d{2}-\d{2})[T ](\d{2}:\d{2})(?::\d{2})?(?:\.\d+)?([+-]\d{2}:\d{2}|Z)$/);
  if (!m) return null;
  const millis = Date.parse(`${m[1]}T${m[2]}:00${m[3]}`);
  return Number.isNaN(millis) ? null : millis;
}

function isoUtc(millis) {
  return new Date(millis).toISOString().replace(/\.\d{3}Z$/, "Z");
}

/**
 * Entre os voos devolvidos pela FlightAware, escolhe o que sai de [originIata]
 * mais perto de [departureMillis] (no máximo 12 h de diferença).
 */
export function pickFlight(flights, originIata, departureMillis) {
  if (!Array.isArray(flights)) return null;
  let best = null;
  let bestDiff = Infinity;
  for (const f of flights) {
    if ((f?.origin?.code_iata ?? "").toUpperCase() !== originIata.toUpperCase()) continue;
    const out = Date.parse(f?.scheduled_out ?? "");
    if (Number.isNaN(out)) continue;
    const diff = Math.abs(out - departureMillis);
    if (diff <= WINDOW_MS && diff < bestDiff) {
      best = f;
      bestDiff = diff;
    }
  }
  return best;
}

/**
 * Portão de origem pela FlightAware, ou "" quando não há chave, a consulta
 * falha, o voo não é encontrado ou ainda não tem portão. Nunca lança erro:
 * a busca do voo não pode quebrar por causa do portão.
 */
export async function fetchFlightAwareGate({ http, apiKey, ident, originIata, scheduledLocal }) {
  if (!apiKey || !ident || !originIata) return "";
  const departureMillis = parseLocalWithOffset(scheduledLocal);
  if (departureMillis === null) return "";
  try {
    const response = await http.get(`${FLIGHTAWARE_BASE_URL}/flights/${encodeURIComponent(ident)}`, {
      params: {
        ident_type: "designator",
        start: isoUtc(departureMillis - WINDOW_MS),
        end: isoUtc(departureMillis + WINDOW_MS)
      },
      headers: { "x-apikey": apiKey },
      timeout: FLIGHTAWARE_TIMEOUT_MS,
      // AJUSTE (Rodada 12, auditoria S02): nunca segue redirecionamento (a chave iria junto).
      maxRedirects: 0
    });
    const flight = pickFlight(response?.data?.flights, originIata, departureMillis);
    return String(flight?.gate_origin ?? "").trim();
  } catch (error) {
    // AJUSTE (Rodada 12, auditoria S09): só o tipo do erro e o status.
    console.error("FlightAware gate lookup error:", error?.name ?? "Error", error?.response?.status ?? "-");
    return "";
  }
}
