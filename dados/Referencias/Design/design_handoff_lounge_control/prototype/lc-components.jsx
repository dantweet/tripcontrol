// lc-components.jsx — Lounge Control shared UI components

// ── Material Symbol icon helper ─────────────────────────────
function Icon({ name, size = 24, filled = false, style = {} }) {
  return (
    <span
      className="material-symbols-rounded"
      style={{
        fontSize: size,
        fontVariationSettings: `'FILL' ${filled ? 1 : 0}, 'wght' ${filled ? 500 : 400}, 'GRAD' 0, 'opsz' ${size}`,
        lineHeight: 1,
        display: 'inline-block',
        userSelect: 'none',
        verticalAlign: 'middle',
        ...style,
      }}
    >
      {name}
    </span>
  );
}

// ── App logo — arch + dot ───────────────────────────────────
function AppLogo({ size = 28 }) {
  return (
    <svg width={size} height={size} viewBox="0 0 28 28" fill="none">
      <path d="M6 25 L6 14 Q6 5 14 5 Q22 5 22 14 L22 25"
        stroke="var(--lc-primary)" strokeWidth="2.2" strokeLinecap="round" fill="none" />
      <line x1="3" y1="25" x2="25" y2="25" stroke="var(--lc-primary)" strokeWidth="2" strokeLinecap="round" />
      <circle cx="14" cy="2.5" r="2.5" fill="var(--lc-primary)" />
    </svg>
  );
}

// ── Bottom navigation bar ───────────────────────────────────
function BottomNav({ active, navigate }) {
  const items = [
    { screen: 'home',     icon: 'home',         label: 'Início'   },
    { screen: 'lounges',  icon: 'flight_class',  label: 'Salas'    },
    { screen: 'cards',    icon: 'credit_card',   label: 'Cartões'  },
    { screen: 'history',  icon: 'history',       label: 'Histórico'},
    { screen: 'settings', icon: 'settings',      label: 'Config.'  },
  ];
  return (
    <div style={{
      height: 80, background: 'var(--lc-surface)',
      borderTop: '1px solid var(--lc-outline-var)',
      display: 'flex', flexShrink: 0,
    }}>
      {items.map(item => {
        const on = active === item.screen;
        return (
          <button key={item.screen} onClick={() => navigate(item.screen)} style={{
            flex: 1, border: 'none', background: 'none', cursor: 'pointer',
            display: 'flex', flexDirection: 'column', alignItems: 'center',
            justifyContent: 'center', gap: 3, padding: '8px 4px', position: 'relative',
          }}>
            {on && (
              <div style={{
                position: 'absolute', top: 10, width: 60, height: 32,
                borderRadius: 16, background: 'var(--lc-primary-cont)',
              }} />
            )}
            <Icon name={item.icon} size={22} filled={on} style={{
              color: on ? 'var(--lc-primary)' : 'var(--lc-on-surface-var)',
              position: 'relative', zIndex: 1,
            }} />
            <span style={{
              fontSize: 10, fontFamily: 'var(--lc-font)', position: 'relative', zIndex: 1,
              color: on ? 'var(--lc-primary)' : 'var(--lc-on-surface-var)',
              fontWeight: on ? 600 : 400,
            }}>{item.label}</span>
          </button>
        );
      })}
    </div>
  );
}

// ── Section header ──────────────────────────────────────────
function SectionHeader({ title, action, onAction }) {
  return (
    <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 10 }}>
      <span style={{ fontSize: 14, fontWeight: 700, color: 'var(--lc-on-surface)', fontFamily: 'var(--lc-font)', letterSpacing: 0.1 }}>
        {title}
      </span>
      {action && (
        <button onClick={onAction} style={{
          fontSize: 12, color: 'var(--lc-primary)', fontFamily: 'var(--lc-font)',
          fontWeight: 500, border: 'none', background: 'none', cursor: 'pointer', padding: 0,
        }}>{action}</button>
      )}
    </div>
  );
}

// ── Program chip ────────────────────────────────────────────
function ProgramChip({ program, small = false }) {
  return (
    <span style={{
      display: 'inline-flex', alignItems: 'center', gap: 4,
      padding: small ? '2px 6px' : '3px 9px',
      borderRadius: 20, background: 'var(--lc-surface-3)',
      border: '1px solid var(--lc-outline)',
      fontSize: small ? 10 : 11, fontWeight: 500,
      color: 'var(--lc-on-surface-var)', fontFamily: 'var(--lc-font)',
      whiteSpace: 'nowrap',
    }}>
      <span style={{ width: 5, height: 5, borderRadius: '50%', background: 'var(--lc-primary)', flexShrink: 0 }} />
      {program.short}
    </span>
  );
}

// ── Access dots ─────────────────────────────────────────────
function AccessDots({ total, used }) {
  if (total === null) {
    return (
      <div style={{ display: 'flex', alignItems: 'center', gap: 5 }}>
        <Icon name="all_inclusive" size={15} style={{ color: 'var(--lc-primary)' }} />
        <span style={{ fontSize: 12, color: 'var(--lc-primary)', fontFamily: 'var(--lc-font)', fontWeight: 600 }}>
          Ilimitado
        </span>
      </div>
    );
  }
  const remaining = total - used;
  return (
    <div style={{ display: 'flex', alignItems: 'center', gap: 4 }}>
      {Array.from({ length: total }, (_, i) => (
        <div key={i} style={{
          width: 7, height: 7, borderRadius: '50%',
          background: i < remaining ? 'var(--lc-primary)' : 'var(--lc-outline)',
        }} />
      ))}
      <span style={{ marginLeft: 3, fontSize: 11, color: 'var(--lc-on-surface-var)', fontFamily: 'var(--lc-font)' }}>
        {remaining} de {total}
      </span>
    </div>
  );
}

// ── Amenity tag ─────────────────────────────────────────────
function AmenityTag({ type }) {
  const map = {
    wifi:   { icon: 'wifi',        label: 'Wi-Fi'   },
    food:   { icon: 'restaurant',  label: 'Refeições'},
    bar:    { icon: 'local_bar',   label: 'Bar'      },
    shower: { icon: 'shower',      label: 'Ducha'    },
    quiet:  { icon: 'headphones',  label: 'Silencioso'},
    spa:    { icon: 'spa',         label: 'Spa'      },
  };
  const a = map[type] || { icon: 'check_circle', label: type };
  return (
    <div style={{
      display: 'flex', flexDirection: 'column', alignItems: 'center', gap: 3,
      padding: '8px 10px', background: 'var(--lc-surface-2)', borderRadius: 10, minWidth: 54,
    }}>
      <Icon name={a.icon} size={18} style={{ color: 'var(--lc-primary)' }} />
      <span style={{ fontSize: 10, color: 'var(--lc-on-surface-var)', fontFamily: 'var(--lc-font)', textAlign: 'center' }}>
        {a.label}
      </span>
    </div>
  );
}

// ── Credit card visual ──────────────────────────────────────
function CreditCardVisual({ card }) {
  return (
    <div style={{
      width: '100%', aspectRatio: '1.586', borderRadius: 16,
      background: card.bg, padding: '18px 22px',
      display: 'flex', flexDirection: 'column', justifyContent: 'space-between',
      position: 'relative', overflow: 'hidden',
      boxShadow: '0 10px 40px rgba(0,0,0,0.45)',
    }}>
      {/* decorative glow */}
      <div style={{
        position: 'absolute', top: -35, right: -15, width: 140, height: 140,
        borderRadius: '50%',
        background: `radial-gradient(circle, ${card.accent}35 0%, transparent 70%)`,
      }} />
      <div style={{
        position: 'absolute', bottom: -20, left: 40, width: 100, height: 100,
        borderRadius: '50%',
        background: `radial-gradient(circle, ${card.accent}18 0%, transparent 70%)`,
      }} />
      {/* top row */}
      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'flex-start', position: 'relative' }}>
        <span style={{ fontSize: 12, fontWeight: 600, color: 'rgba(255,255,255,0.65)', fontFamily: 'var(--lc-font)' }}>
          {card.bank}
        </span>
        <span style={{ fontSize: 10, fontWeight: 700, color: card.accent, letterSpacing: 1.5, fontFamily: 'var(--lc-font)' }}>
          {card.network.toUpperCase()}
        </span>
      </div>
      {/* chip + number */}
      <div style={{ position: 'relative' }}>
        <div style={{
          width: 30, height: 22, borderRadius: 4, marginBottom: 10,
          background: `linear-gradient(135deg, ${card.accent}80, ${card.accent}40)`,
          border: `1px solid ${card.accent}50`,
        }} />
        <span style={{ fontSize: 13, letterSpacing: 3, color: 'rgba(255,255,255,0.88)', fontFamily: 'monospace' }}>
          •••• •••• •••• {card.last4}
        </span>
      </div>
      {/* card name */}
      <div style={{ position: 'relative' }}>
        <div style={{ fontSize: 9, color: 'rgba(255,255,255,0.35)', fontFamily: 'var(--lc-font)', letterSpacing: 1.2, textTransform: 'uppercase', marginBottom: 2 }}>
          Cartão
        </div>
        <div style={{ fontSize: 13, fontWeight: 600, color: 'rgba(255,255,255,0.88)', fontFamily: 'var(--lc-font)' }}>
          {card.name}
        </div>
      </div>
    </div>
  );
}

// ── Lounge card — boarding-pass style ──────────────────────
function LoungeCard({ lounge, navigate }) {
  const progs = window.LCData.programs;
  const hasAccess = lounge.cardAccess && lounge.cardAccess.length > 0;
  return (
    <div onClick={() => navigate('loungeDetail', { loungeId: lounge.id })} style={{
      display: 'flex', borderRadius: 14, overflow: 'hidden', cursor: 'pointer',
      border: '1px solid var(--lc-outline-var)', marginBottom: 10,
      background: 'var(--lc-surface-1)',
      transition: 'opacity 0.1s',
    }}>
      {/* airport code column */}
      <div style={{
        width: 68, flexShrink: 0,
        background: 'linear-gradient(160deg,rgba(74,148,208,0.12) 0%,rgba(74,148,208,0.03) 100%)',
        borderRight: '1px dashed var(--lc-outline)',
        display: 'flex', flexDirection: 'column', alignItems: 'center', justifyContent: 'center',
        padding: '10px 4px', gap: 2,
      }}>
        <span style={{ fontSize: 15, fontWeight: 800, color: 'var(--lc-primary)', letterSpacing: 1, fontFamily: 'var(--lc-font)' }}>
          {lounge.airport}
        </span>
        <span style={{ fontSize: 9, color: 'var(--lc-on-surface-var)', fontFamily: 'var(--lc-font)' }}>
          T{lounge.terminal}
        </span>
        {lounge.favorite && <Icon name="star" size={11} filled style={{ color: 'var(--lc-warning)', marginTop: 2 }} />}
      </div>
      {/* details */}
      <div style={{ flex: 1, padding: '11px 13px', minWidth: 0 }}>
        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'flex-start', gap: 6 }}>
          <span style={{ fontSize: 13, fontWeight: 600, color: 'var(--lc-on-surface)', fontFamily: 'var(--lc-font)', lineHeight: 1.3 }}>
            {lounge.name}
          </span>
          <Icon name={hasAccess ? 'check_circle' : 'radio_button_unchecked'} size={16} filled={hasAccess}
            style={{ color: hasAccess ? 'var(--lc-success)' : 'var(--lc-outline)', flexShrink: 0 }} />
        </div>
        <div style={{ fontSize: 10, color: 'var(--lc-on-surface-var)', marginTop: 2, fontFamily: 'var(--lc-font)' }}>
          {lounge.city} · {lounge.hours}
        </div>
        <div style={{ display: 'flex', gap: 4, marginTop: 7, flexWrap: 'wrap', alignItems: 'center' }}>
          {lounge.programs.map(pid => <ProgramChip key={pid} program={progs[pid]} small />)}
        </div>
      </div>
    </div>
  );
}

// ── Rating stars ────────────────────────────────────────────
function StarRating({ value }) {
  return (
    <div style={{ display: 'flex', alignItems: 'center', gap: 3 }}>
      {[1,2,3,4,5].map(i => (
        <Icon key={i} name="star" size={13} filled={i <= Math.round(value)}
          style={{ color: i <= Math.round(value) ? 'var(--lc-warning)' : 'var(--lc-outline)' }} />
      ))}
      <span style={{ fontSize: 12, color: 'var(--lc-on-surface-var)', fontFamily: 'var(--lc-font)', marginLeft: 2 }}>
        {value}
      </span>
    </div>
  );
}

Object.assign(window, {
  Icon, AppLogo, BottomNav, SectionHeader,
  ProgramChip, AccessDots, AmenityTag,
  CreditCardVisual, LoungeCard, StarRating,
});
