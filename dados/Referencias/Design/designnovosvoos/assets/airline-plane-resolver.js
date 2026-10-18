// Centralized mechanism: airline (name or IATA code) -> plane background asset.
// Any airline not mapped here (custom/unknown carriers) safely falls back to Trip Control's own aircraft.
const BASE = './assets/airlines/';

const FALLBACK = BASE + 'trip-control.png';

// key: normalized airline name OR IATA code -> asset file
const REGISTRY = {
  'azul': 'azul.png', 'ad': 'azul.png',
  'gol': 'gol.png', 'gollinhasaereas': 'gol.png', 'g3': 'gol.png',
  'latam': 'latam.png', 'la': 'latam.png',
  'airfrance': 'air-france.png', 'af': 'air-france.png',
  'american': 'american.png', 'americanairlines': 'american.png', 'aa': 'american.png',
  'copaairlines': 'copa-airlines.png', 'copa': 'copa-airlines.png', 'cm': 'copa-airlines.png',
  'tapairportugal': 'tap-air-portugal.png', 'tap': 'tap-air-portugal.png', 'tp': 'tap-air-portugal.png',
  'tripcontrol': 'trip-control.png',
  'aeromexico': 'aeromexico.png', 'am': 'aeromexico.png',
  'aerolineasargentinas': 'aerolineas-argentinas.png', 'ar': 'aerolineas-argentinas.png',
  'aircanada': 'air-canada.png', 'ac': 'air-canada.png',
  'aireuropa': 'air-europa.png', 'ux': 'air-europa.png',
  'arajet': 'arajet.png', 'dm': 'arajet.png',
  'avianca': 'avianca.png', 'av': 'avianca.png',
  'britishairways': 'british-airways.png', 'ba': 'british-airways.png',
  'delta': 'delta.png', 'dl': 'delta.png',
  'emirates': 'emirates.png', 'ek': 'emirates.png',
  'ethiopianairlines': 'ethiopian-airlines.png', 'et': 'ethiopian-airlines.png',
  'flybondi': 'flybondi.png', 'fo': 'flybondi.png',
  'itaairways': 'ita-airways.png', 'ax': 'ita-airways.png',
  'iberia': 'iberia.png', 'ib': 'iberia.png',
  'jetsmart': 'jetsmart.png', 'jsp': 'jetsmart.png',
  'klm': 'klm.png',
  'lufthansa': 'lufthansa.png', 'lh': 'lufthansa.png',
  'qatarairways': 'qatar.png', 'qatar': 'qatar.png', 'qr': 'qatar.png',
  'royalairmaroc': 'royal-air-maroc.png', 'at': 'royal-air-maroc.png',
  'ryanair': 'ryanair.png', 'fr': 'ryanair.png',
  'skyairline': 'sky-airline.png', 'h2': 'sky-airline.png',
  'southafricanairways': 'south-african-airways.png', 'sa': 'south-african-airways.png',
  'swissintairlines': 'swiss.png', 'swiss': 'swiss.png', 'lx': 'swiss.png',
  'turkishairlines': 'turkish-airlines.png', 'tk': 'turkish-airlines.png',
  'unitedairlines': 'united-airlines.png', 'ua': 'united-airlines.png',
};

function normalize(str) {
  return (str || '')
    .toLowerCase()
    .normalize('NFD').replace(/[\u0300-\u036f]/g, '')
    .replace(/[^a-z0-9]/g, '');
}

// airline: string (name) or {name, iata} — resolves to the plane asset URL, always returning a valid image.
export function resolveAirlinePlane(airline) {
  const name = typeof airline === 'string' ? airline : airline?.name;
  const iata = typeof airline === 'object' ? airline?.iata : null;
  const key = normalize(iata) || normalize(name);
  const file = REGISTRY[key];
  return file ? BASE + file : FALLBACK;
}
