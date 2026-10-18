// lc-data.js — Lounge Control mock data & theme utilities

window.LCData = {
  profile: { name: "Carlos", avatar: "C", tier: "Premium" },
  nextTrip: {
    from: "GRU", fromCity: "São Paulo",
    to: "MIA",  toCity: "Miami",
    date: "10 Jun", time: "23:45",
    flight: "LA 8083", terminal: "T3", gate: "G22", days: 6
  },
  cards: [
    {
      id: "c1", name: "Personnalité Visa Infinite", bank: "Itaú",
      network: "Visa", last4: "4821",
      bg: "linear-gradient(135deg,#12213A 0%,#1D3460 100%)",
      accent: "#C9A96E", programs: ["p1","p2"], total: 4, used: 1
    },
    {
      id: "c2", name: "Mastercard Black", bank: "Bradesco",
      network: "Mastercard", last4: "7703",
      bg: "linear-gradient(135deg,#161616 0%,#2E2E2E 100%)",
      accent: "#B2B2B2", programs: ["p3"], total: 6, used: 2
    },
    {
      id: "c3", name: "American Express Platinum", bank: "Amex",
      network: "Amex", last4: "1006",
      bg: "linear-gradient(135deg,#202020 0%,#3A3A3A 100%)",
      accent: "#A0A8B8", programs: ["p4"], total: null, used: 5
    }
  ],
  programs: {
    p1: { name: "Priority Pass",           short: "PP",  color: "#1B4F8A" },
    p2: { name: "Visa Airport Companion",  short: "VAC", color: "#1A3E6B" },
    p3: { name: "LoungeKey",               short: "LK",  color: "#3A3A3A" },
    p4: { name: "Centurion Network",       short: "CX",  color: "#5A4A1A" }
  },
  lounges: [
    {
      id: "l1", name: "GRU Premium Lounge",
      airport: "GRU", airportFull: "Guarulhos International", terminal: "3",
      city: "São Paulo, BR", programs: ["p1","p2"],
      amenities: ["wifi","food","bar","shower","quiet"],
      rating: 4.5, hours: "24 horas", location: "Após imigração, Portão G",
      favorite: true, guests: "2 acompanhantes",
      access: "Apresente o cartão Priority Pass ou use o app. Limite de 2 acompanhantes pagantes. Acesso válido por até 3 horas.",
      cardAccess: ["c1"]
    },
    {
      id: "l2", name: "Admirals Club",
      airport: "MIA", airportFull: "Miami International", terminal: "D",
      city: "Miami, EUA", programs: ["p1"],
      amenities: ["wifi","food","bar","shower"],
      rating: 4.3, hours: "05:00 – 23:00", location: "Terminal D, Portão D30",
      favorite: true, guests: "1 acompanhante",
      access: "Cartão Priority Pass físico ou app. 1 acompanhante gratuito. Apresente o cartão de embarque.",
      cardAccess: ["c1"]
    },
    {
      id: "l3", name: "Centurion Lounge",
      airport: "MIA", airportFull: "Miami International", terminal: "D",
      city: "Miami, EUA", programs: ["p4"],
      amenities: ["wifi","food","bar","shower","spa","quiet"],
      rating: 4.9, hours: "06:00 – 22:00", location: "Terminal D, Portão D60",
      favorite: false, guests: "2 acompanhantes",
      access: "Exclusivo para titulares Amex Platinum e Centurion. Até 2 acompanhantes. Cartão de embarque do dia obrigatório.",
      cardAccess: ["c3"]
    },
    {
      id: "l4", name: "No1 Lounge Heathrow",
      airport: "LHR", airportFull: "London Heathrow", terminal: "5",
      city: "London, UK", programs: ["p1","p3"],
      amenities: ["wifi","food","bar","shower","quiet"],
      rating: 4.6, hours: "05:30 – 22:30", location: "Terminal 5, após segurança",
      favorite: false, guests: "1 acompanhante",
      access: "Priority Pass ou LoungeKey com cartão físico. 1 acompanhante. Reserva antecipada recomendada.",
      cardAccess: ["c1","c2"]
    },
    {
      id: "l5", name: "VIP Lounge Galeão",
      airport: "GIG", airportFull: "Galeão International", terminal: "2",
      city: "Rio de Janeiro, BR", programs: ["p1","p2"],
      amenities: ["wifi","food","quiet"],
      rating: 3.9, hours: "06:00 – 23:00", location: "Terminal 2, Setor E",
      favorite: false, guests: "1 acompanhante",
      access: "Cartão Priority Pass ou benefício de cartão Visa Infinite. Acesso limitado a 1 acompanhante.",
      cardAccess: ["c1"]
    }
  ],
  history: [
    { id:"h1", lounge:"GRU Premium Lounge", airport:"GRU", date:"15 Mai 2026", flight:"LA 8083", guests:0, card:"Personnalité VI ••4821", program:"Priority Pass",         duration:"1h 45min" },
    { id:"h2", lounge:"Admirals Club",       airport:"MIA", date:"28 Abr 2026", flight:"AA 1204", guests:1, card:"Mastercard Black ••7703", program:"LoungeKey",            duration:"2h 10min" },
    { id:"h3", lounge:"No1 Lounge LHR",      airport:"LHR", date:"12 Mar 2026", flight:"BA 0248", guests:0, card:"Personnalité VI ••4821", program:"Visa Airport Companion", duration:"1h 20min" },
    { id:"h4", lounge:"Centurion Lounge",    airport:"MIA", date:"28 Fev 2026", flight:"AA 1547", guests:2, card:"Amex Platinum ••1006",   program:"Centurion Network",      duration:"3h 00min" }
  ]
};

// ─── Theme utility ────────────────────────────────────────────
window.applyLCTheme = function(isDark) {
  const r = document.documentElement;
  if (isDark) {
    r.style.setProperty('--lc-bg',              '#080B0F');
    r.style.setProperty('--lc-surface',         '#0D1218');
    r.style.setProperty('--lc-surface-1',       '#131C27');
    r.style.setProperty('--lc-surface-2',       '#192330');
    r.style.setProperty('--lc-surface-3',       '#1F2B3A');
    r.style.setProperty('--lc-on-surface',      '#DFE8F2');
    r.style.setProperty('--lc-on-surface-var',  '#8B9BAD');
    r.style.setProperty('--lc-outline',         '#2B3A4B');
    r.style.setProperty('--lc-outline-var',     '#1B2B3B');
    r.style.setProperty('--lc-primary-cont',    'rgba(74,148,208,0.15)');
    r.style.setProperty('--lc-scrim',           'rgba(0,0,0,0.6)');
  } else {
    r.style.setProperty('--lc-bg',              '#EFF4FA');
    r.style.setProperty('--lc-surface',         '#FFFFFF');
    r.style.setProperty('--lc-surface-1',       '#F5F8FD');
    r.style.setProperty('--lc-surface-2',       '#ECF2FA');
    r.style.setProperty('--lc-surface-3',       '#E2EBF5');
    r.style.setProperty('--lc-on-surface',      '#1A2232');
    r.style.setProperty('--lc-on-surface-var',  '#4A5870');
    r.style.setProperty('--lc-outline',         '#C5D2E0');
    r.style.setProperty('--lc-outline-var',     '#D8E3EE');
    r.style.setProperty('--lc-primary-cont',    'rgba(74,148,208,0.12)');
    r.style.setProperty('--lc-scrim',           'rgba(0,0,0,0.4)');
  }
};
