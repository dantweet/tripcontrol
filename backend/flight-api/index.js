import express from "express";
import axios from "axios";
import rateLimit from "express-rate-limit";
import { fileURLToPath } from "node:url";
import { fetchFlightAwareGate } from "./gate.js";

const PORT = process.env.PORT || 8080;

function parseLocalTime(scheduledLocal) {
  let time = null;
  let offsetMinutes = null;
  if (scheduledLocal) {
    const timeMatch = scheduledLocal.match(/(\d{2}:\d{2})/);
    if (timeMatch) time = timeMatch[1];
    const offsetMatch = scheduledLocal.match(/([+-])(\d{2}):(\d{2})$/);
    if (offsetMatch) {
      const sign = offsetMatch[1] === "+" ? 1 : -1;
      offsetMinutes = sign * (Number(offsetMatch[2]) * 60 + Number(offsetMatch[3]));
    }
  }
  return { time, offsetMinutes };
}

/**
 * [http] e [env] são injetáveis para os testes; em produção são o axios e
 * process.env. Chaves: RAPID_API_KEY (AeroDataBox) e FLIGHTAWARE_API_KEY
 * (portão), as duas vindas do Secret Manager no deploy.
 */
export function createApp({ http = axios, env = process.env } = {}) {
  const app = express();
  app.use(express.json());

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
      const { airlineCode, flightNumber, date, withGate } = req.query;

      if (!airlineCode || !flightNumber || !date) {
        return res.status(400).json({
          error: "Missing required parameters",
          required: ["airlineCode", "flightNumber", "date"]
        });
      }

      const fullFlightNumber = `${airlineCode}${flightNumber}`;
      const url = `https://aerodatabox.p.rapidapi.com/flights/number/${fullFlightNumber}/${date}`;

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
        timeout: 10000
      });

      const flights = response.data;
      if (!Array.isArray(flights) || flights.length === 0) {
        return res.status(404).json({ error: "Flight not found" });
      }

      const flight = flights[0];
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
      console.error("Flight lookup error:", error.message);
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
