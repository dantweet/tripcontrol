// lc-screens.jsx — Lounge Control screen components

const { Icon, AppLogo, SectionHeader, ProgramChip, AccessDots, AmenityTag, CreditCardVisual, LoungeCard, StarRating } = window;

// ── Shared top bar ──────────────────────────────────────────
function TopBar({ title, goBack, right }) {
  return (
    <div style={{
      display: 'flex', alignItems: 'center', gap: 4,
      padding: '4px 8px 4px 4px', minHeight: 56,
      background: 'var(--lc-surface)',
      borderBottom: '1px solid var(--lc-outline-var)',
      flexShrink: 0,
    }}>
      {goBack ? (
        <button onClick={goBack} style={{
          width: 44, height: 44, borderRadius: 22, border: 'none', background: 'none',
          cursor: 'pointer', display: 'flex', alignItems: 'center', justifyContent: 'center',
        }}>
          <Icon name="arrow_back" size={22} style={{ color: 'var(--lc-on-surface)' }} />
        </button>
      ) : <div style={{ width: 12 }} />}
      <span style={{ flex: 1, fontSize: 18, fontWeight: 700, color: 'var(--lc-on-surface)', fontFamily: 'var(--lc-font)' }}>
        {title}
      </span>
      {right}
    </div>
  );
}

// ── Home screen ─────────────────────────────────────────────
function HomeScreen({ navigate }) {
  const d = window.LCData;
  const trip = d.nextTrip;
  const finiteAccesses = d.cards.reduce((s, c) => s + (c.total !== null ? c.total - c.used : 0), 0);
  const favs = d.lounges.filter(l => l.favorite);

  return (
    <div style={{ background: 'var(--lc-bg)', paddingBottom: 8 }}>
      {/* ── Header ── */}
      <div style={{
        display: 'flex', alignItems: 'center', justifyContent: 'space-between',
        padding: '14px 20px 12px', background: 'var(--lc-surface)',
        borderBottom: '1px solid var(--lc-outline-var)',
      }}>
        <div style={{ display: 'flex', alignItems: 'center', gap: 10 }}>
          <AppLogo size={26} />
          <span style={{ fontSize: 18, fontWeight: 700, color: 'var(--lc-on-surface)', fontFamily: 'var(--lc-font)' }}>
            Lounge Control
          </span>
        </div>
        <div style={{
          width: 34, height: 34, borderRadius: '50%', background: 'var(--lc-primary)',
          color: '#fff', display: 'flex', alignItems: 'center', justifyContent: 'center',
          fontSize: 13, fontWeight: 700, fontFamily: 'var(--lc-font)',
        }}>{d.profile.avatar}</div>
      </div>

      <div style={{ padding: '16px 16px 0' }}>
        {/* ── Next trip card ── */}
        <div style={{ marginBottom: 16 }}>
          <div style={{
            fontSize: 10, color: 'var(--lc-on-surface-var)', fontFamily: 'var(--lc-font)',
            letterSpacing: 1.2, textTransform: 'uppercase', fontWeight: 600, marginBottom: 8,
          }}>Próxima Viagem</div>

          <div style={{
            background: 'linear-gradient(135deg,#091C36 0%,#0F2D52 55%,#091F40 100%)',
            borderRadius: 16, padding: '16px 18px', position: 'relative', overflow: 'hidden',
          }}>
            {/* glow */}
            <div style={{
              position: 'absolute', top: -40, right: -20, width: 160, height: 160, borderRadius: '50%',
              background: 'radial-gradient(circle,rgba(74,148,208,0.22) 0%,transparent 70%)',
              pointerEvents: 'none',
            }} />
            {/* day badge */}
            <div style={{ position: 'absolute', top: 14, right: 14 }}>
              <div style={{ background: 'rgba(74,148,208,0.18)', borderRadius: 20, padding: '3px 8px', display: 'flex', alignItems: 'center', gap: 4 }}>
                <Icon name="schedule" size={11} style={{ color: 'rgba(140,190,230,0.9)' }} />
                <span style={{ fontSize: 11, color: 'rgba(140,190,230,0.9)', fontFamily: 'var(--lc-font)', fontWeight: 600 }}>
                  {trip.days} dias
                </span>
              </div>
            </div>
            {/* route */}
            <div style={{ display: 'flex', alignItems: 'center', gap: 6, marginTop: 4, marginBottom: 12 }}>
              <div>
                <div style={{ fontSize: 28, fontWeight: 800, color: '#fff', letterSpacing: 2, fontFamily: 'var(--lc-font)', lineHeight: 1 }}>
                  {trip.from}
                </div>
                <div style={{ fontSize: 10, color: 'rgba(255,255,255,0.45)', fontFamily: 'var(--lc-font)', marginTop: 2 }}>
                  {trip.fromCity}
                </div>
              </div>
              <div style={{ flex: 1, display: 'flex', alignItems: 'center', gap: 4, padding: '0 4px' }}>
                <div style={{ flex: 1, height: 1, background: 'rgba(74,148,208,0.35)' }} />
                <Icon name="flight" size={16} style={{ color: 'rgba(74,148,208,0.85)' }} />
                <div style={{ flex: 1, height: 1, background: 'rgba(74,148,208,0.35)' }} />
              </div>
              <div style={{ textAlign: 'right' }}>
                <div style={{ fontSize: 28, fontWeight: 800, color: '#fff', letterSpacing: 2, fontFamily: 'var(--lc-font)', lineHeight: 1 }}>
                  {trip.to}
                </div>
                <div style={{ fontSize: 10, color: 'rgba(255,255,255,0.45)', fontFamily: 'var(--lc-font)', marginTop: 2 }}>
                  {trip.toCity}
                </div>
              </div>
            </div>
            {/* dashed divider with notches */}
            <div style={{ margin: '0 -18px 12px', display: 'flex', alignItems: 'center' }}>
              <svg width="9" height="14" viewBox="0 0 9 14"><path d="M0 0 A9 7 0 0 1 0 14 Z" fill="var(--lc-bg)" /></svg>
              <div style={{ flex: 1, borderTop: '1.5px dashed rgba(74,148,208,0.22)' }} />
              <svg width="9" height="14" viewBox="0 0 9 14"><path d="M9 0 A9 7 0 0 0 9 14 Z" fill="var(--lc-bg)" /></svg>
            </div>
            {/* flight details */}
            <div style={{ display: 'flex', gap: 12, flexWrap: 'wrap' }}>
              {[
                { icon: 'flight', val: trip.flight },
                { icon: 'calendar_today', val: trip.date },
                { icon: 'schedule', val: trip.time },
                { icon: 'meeting_room', val: `${trip.terminal} · ${trip.gate}` },
              ].map(({ icon, val }) => (
                <div key={val} style={{ display: 'flex', alignItems: 'center', gap: 4 }}>
                  <Icon name={icon} size={11} style={{ color: 'rgba(255,255,255,0.35)' }} />
                  <span style={{ fontSize: 11, color: 'rgba(255,255,255,0.6)', fontFamily: 'var(--lc-font)' }}>{val}</span>
                </div>
              ))}
            </div>
          </div>
        </div>

        {/* ── Stats row ── */}
        <div style={{ display: 'flex', gap: 10, marginBottom: 20 }}>
          {[
            { val: d.cards.length,  label: 'Cartões',  icon: 'credit_card'         },
            { val: finiteAccesses,  label: 'Acessos',  icon: 'confirmation_number' },
            { val: favs.length,     label: 'Favoritas', icon: 'star'               },
          ].map(({ val, label, icon }) => (
            <div key={label} style={{
              flex: 1, background: 'var(--lc-surface-1)', borderRadius: 12,
              padding: '12px 10px', border: '1px solid var(--lc-outline-var)',
              display: 'flex', flexDirection: 'column', gap: 3,
            }}>
              <Icon name={icon} size={16} style={{ color: 'var(--lc-primary)' }} />
              <div style={{ fontSize: 22, fontWeight: 700, color: 'var(--lc-on-surface)', fontFamily: 'var(--lc-font)', lineHeight: 1 }}>
                {val}
              </div>
              <div style={{ fontSize: 10, color: 'var(--lc-on-surface-var)', fontFamily: 'var(--lc-font)' }}>
                {label}
              </div>
            </div>
          ))}
        </div>

        {/* ── Favourite lounges ── */}
        <SectionHeader title="Salas Favoritas" action="Ver todas" onAction={() => navigate('lounges')} />
        {favs.map(l => <LoungeCard key={l.id} lounge={l} navigate={navigate} />)}
      </div>
    </div>
  );
}

// ── Lounges screen ──────────────────────────────────────────
function LoungesScreen({ navigate }) {
  const [query, setQuery]   = React.useState('');
  const [filter, setFilter] = React.useState('all');
  const d = window.LCData;
  const airports = [...new Set(d.lounges.map(l => l.airport))];

  const chips = [
    { key: 'all', label: 'Todos' },
    { key: 'favorites', label: 'Favoritos' },
    ...airports.map(a => ({ key: a, label: a })),
  ];

  const visible = d.lounges.filter(l => {
    const matchQ = l.name.toLowerCase().includes(query.toLowerCase()) || l.airport.toLowerCase().includes(query.toLowerCase()) || l.city.toLowerCase().includes(query.toLowerCase());
    const matchF = filter === 'all' ? true : filter === 'favorites' ? l.favorite : l.airport === filter;
    return matchQ && matchF;
  });

  return (
    <div style={{ background: 'var(--lc-bg)', display: 'flex', flexDirection: 'column', height: '100%' }}>
      <TopBar title="Salas VIP" right={
        <Icon name="tune" size={22} style={{ color: 'var(--lc-on-surface-var)', marginRight: 8 }} />
      } />

      {/* Search bar */}
      <div style={{ padding: '12px 16px 8px', background: 'var(--lc-surface)', borderBottom: '1px solid var(--lc-outline-var)' }}>
        <div style={{
          display: 'flex', alignItems: 'center', gap: 10,
          background: 'var(--lc-surface-2)', borderRadius: 28, padding: '8px 14px',
          border: '1px solid var(--lc-outline)',
        }}>
          <Icon name="search" size={18} style={{ color: 'var(--lc-on-surface-var)' }} />
          <input
            value={query}
            onChange={e => setQuery(e.target.value)}
            placeholder="Buscar salas ou aeroporto..."
            style={{
              flex: 1, border: 'none', background: 'none', outline: 'none',
              fontSize: 13, color: 'var(--lc-on-surface)', fontFamily: 'var(--lc-font)',
            }}
          />
          {query && (
            <button onClick={() => setQuery('')} style={{ border: 'none', background: 'none', cursor: 'pointer', lineHeight: 1 }}>
              <Icon name="close" size={16} style={{ color: 'var(--lc-on-surface-var)' }} />
            </button>
          )}
        </div>
        {/* Filter chips */}
        <div style={{ display: 'flex', gap: 6, marginTop: 10, overflowX: 'auto', paddingBottom: 2 }}>
          {chips.map(c => (
            <button key={c.key} onClick={() => setFilter(c.key)} style={{
              flexShrink: 0, padding: '5px 12px', borderRadius: 20, cursor: 'pointer', fontFamily: 'var(--lc-font)',
              fontSize: 12, fontWeight: filter === c.key ? 600 : 400,
              background: filter === c.key ? 'var(--lc-primary)' : 'var(--lc-surface-2)',
              color: filter === c.key ? '#fff' : 'var(--lc-on-surface-var)',
              border: `1px solid ${filter === c.key ? 'var(--lc-primary)' : 'var(--lc-outline)'}`,
              transition: 'all 0.15s',
            }}>{c.label}</button>
          ))}
        </div>
      </div>

      {/* List */}
      <div style={{ flex: 1, overflowY: 'auto', padding: '12px 16px 8px' }}>
        {visible.length === 0 ? (
          <div style={{ textAlign: 'center', padding: '40px 20px' }}>
            <Icon name="search_off" size={40} style={{ color: 'var(--lc-outline)', display: 'block', margin: '0 auto 12px' }} />
            <div style={{ fontSize: 14, color: 'var(--lc-on-surface-var)', fontFamily: 'var(--lc-font)' }}>
              Nenhuma sala encontrada
            </div>
          </div>
        ) : visible.map(l => <LoungeCard key={l.id} lounge={l} navigate={navigate} />)}
      </div>
    </div>
  );
}

// ── Lounge detail screen ────────────────────────────────────
function LoungeDetailScreen({ loungeId, goBack }) {
  const [showSheet, setShowSheet] = React.useState(false);
  const d = window.LCData;
  const lounge = d.lounges.find(l => l.id === loungeId) || d.lounges[0];
  const progs = d.programs;
  const accessCard = lounge.cardAccess && lounge.cardAccess.length > 0
    ? d.cards.find(c => c.id === lounge.cardAccess[0]) : null;

  return (
    <div style={{ background: 'var(--lc-bg)', height: '100%', position: 'relative', display: 'flex', flexDirection: 'column' }}>
      {/* Top bar */}
      <div style={{
        display: 'flex', alignItems: 'center', justifyContent: 'space-between',
        padding: '4px 12px 4px 4px', background: 'var(--lc-surface)',
        borderBottom: '1px solid var(--lc-outline-var)', flexShrink: 0,
      }}>
        <button onClick={goBack} style={{
          width: 44, height: 44, borderRadius: 22, border: 'none', background: 'none', cursor: 'pointer',
          display: 'flex', alignItems: 'center', justifyContent: 'center',
        }}>
          <Icon name="arrow_back" size={22} style={{ color: 'var(--lc-on-surface)' }} />
        </button>
        <div style={{ display: 'flex', gap: 6 }}>
          <div style={{
            padding: '4px 10px', borderRadius: 20,
            background: 'var(--lc-primary-cont)', border: '1px solid var(--lc-outline)',
          }}>
            <span style={{ fontSize: 13, fontWeight: 800, color: 'var(--lc-primary)', fontFamily: 'var(--lc-font)', letterSpacing: 1 }}>
              {lounge.airport}
            </span>
          </div>
          <button style={{ width: 40, height: 40, borderRadius: 20, border: '1px solid var(--lc-outline)', background: 'none', cursor: 'pointer', display: 'flex', alignItems: 'center', justifyContent: 'center' }}>
            <Icon name="bookmark_border" size={18} style={{ color: 'var(--lc-on-surface-var)' }} />
          </button>
        </div>
      </div>

      {/* Scrollable content */}
      <div style={{ flex: 1, overflowY: 'auto', padding: '16px 16px 100px' }}>
        {/* Hero image placeholder */}
        <div style={{
          width: '100%', height: 130, borderRadius: 14,
          background: 'linear-gradient(135deg,var(--lc-surface-2),var(--lc-surface-3))',
          display: 'flex', alignItems: 'center', justifyContent: 'center',
          marginBottom: 16, border: '1px solid var(--lc-outline-var)',
          position: 'relative', overflow: 'hidden',
        }}>
          <div style={{
            position: 'absolute', inset: 0,
            background: 'repeating-linear-gradient(45deg, transparent, transparent 18px, rgba(74,148,208,0.04) 18px, rgba(74,148,208,0.04) 36px)',
          }} />
          <div style={{ textAlign: 'center', zIndex: 1 }}>
            <Icon name="photo_camera" size={28} style={{ color: 'var(--lc-outline)', display: 'block', margin: '0 auto 6px' }} />
            <span style={{ fontSize: 10, color: 'var(--lc-outline)', fontFamily: 'var(--lc-font)' }}>Foto do lounge</span>
          </div>
        </div>

        {/* Name + rating */}
        <div style={{ marginBottom: 12 }}>
          <h1 style={{ fontSize: 20, fontWeight: 700, color: 'var(--lc-on-surface)', fontFamily: 'var(--lc-font)', margin: '0 0 4px', lineHeight: 1.25 }}>
            {lounge.name}
          </h1>
          <div style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
            <StarRating value={lounge.rating} />
            <span style={{ fontSize: 11, color: 'var(--lc-on-surface-var)', fontFamily: 'var(--lc-font)' }}>
              {lounge.airportFull}
            </span>
          </div>
        </div>

        {/* Programs */}
        <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap', marginBottom: 16 }}>
          {lounge.programs.map(pid => <ProgramChip key={pid} program={progs[pid]} />)}
        </div>

        {/* Amenities */}
        <div style={{ marginBottom: 16 }}>
          <div style={{ fontSize: 12, fontWeight: 600, color: 'var(--lc-on-surface-var)', fontFamily: 'var(--lc-font)', letterSpacing: 0.8, textTransform: 'uppercase', marginBottom: 8 }}>
            Comodidades
          </div>
          <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap' }}>
            {lounge.amenities.map(a => <AmenityTag key={a} type={a} />)}
          </div>
        </div>

        {/* Info rows */}
        {[
          { icon: 'schedule',      label: 'Horário de funcionamento', val: lounge.hours },
          { icon: 'location_on',   label: 'Localização',              val: lounge.location },
          { icon: 'group',         label: 'Acompanhantes',            val: lounge.guests },
        ].map(row => (
          <div key={row.label} style={{
            display: 'flex', gap: 12, alignItems: 'flex-start', padding: '10px 0',
            borderBottom: '1px solid var(--lc-outline-var)',
          }}>
            <Icon name={row.icon} size={18} style={{ color: 'var(--lc-primary)', marginTop: 1, flexShrink: 0 }} />
            <div>
              <div style={{ fontSize: 11, color: 'var(--lc-on-surface-var)', fontFamily: 'var(--lc-font)' }}>{row.label}</div>
              <div style={{ fontSize: 13, color: 'var(--lc-on-surface)', fontFamily: 'var(--lc-font)', marginTop: 1 }}>{row.val}</div>
            </div>
          </div>
        ))}

        {/* Access rules */}
        <div style={{ marginTop: 14, padding: '12px 14px', background: 'var(--lc-surface-1)', borderRadius: 12, border: '1px solid var(--lc-outline-var)' }}>
          <div style={{ display: 'flex', gap: 8, alignItems: 'flex-start' }}>
            <Icon name="info" size={16} style={{ color: 'var(--lc-primary)', marginTop: 1, flexShrink: 0 }} />
            <div>
              <div style={{ fontSize: 11, fontWeight: 600, color: 'var(--lc-primary)', fontFamily: 'var(--lc-font)', marginBottom: 4 }}>
                Regras de Acesso
              </div>
              <div style={{ fontSize: 12, color: 'var(--lc-on-surface-var)', fontFamily: 'var(--lc-font)', lineHeight: 1.6 }}>
                {lounge.access}
              </div>
            </div>
          </div>
        </div>
      </div>

      {/* CTA button */}
      <div style={{
        position: 'absolute', bottom: 0, left: 0, right: 0,
        padding: '12px 16px 20px', background: 'var(--lc-surface)',
        borderTop: '1px solid var(--lc-outline-var)',
      }}>
        <button onClick={() => setShowSheet(true)} style={{
          width: '100%', padding: '14px', borderRadius: 28, border: 'none',
          background: 'var(--lc-primary)', color: '#fff', cursor: 'pointer',
          fontSize: 14, fontWeight: 600, fontFamily: 'var(--lc-font)',
          display: 'flex', alignItems: 'center', justifyContent: 'center', gap: 8,
        }}>
          <Icon name="check_circle" size={18} style={{ color: '#fff' }} />
          Verificar Acesso
        </button>
      </div>

      {/* Access bottom sheet */}
      {showSheet && (
        <div onClick={() => setShowSheet(false)} style={{
          position: 'absolute', inset: 0, background: 'var(--lc-scrim)', zIndex: 100,
          display: 'flex', flexDirection: 'column', justifyContent: 'flex-end',
        }}>
          <div onClick={e => e.stopPropagation()} style={{
            background: 'var(--lc-surface)', borderRadius: '20px 20px 0 0', padding: '8px 20px 32px',
          }}>
            {/* drag handle */}
            <div style={{ width: 36, height: 4, borderRadius: 2, background: 'var(--lc-outline)', margin: '8px auto 20px' }} />

            {accessCard ? (
              <>
                <div style={{ display: 'flex', alignItems: 'center', gap: 14, marginBottom: 20 }}>
                  <div style={{
                    width: 48, height: 48, borderRadius: 24,
                    background: 'rgba(76,174,132,0.15)', border: '2px solid var(--lc-success)',
                    display: 'flex', alignItems: 'center', justifyContent: 'center', flexShrink: 0,
                  }}>
                    <Icon name="check" size={24} filled style={{ color: 'var(--lc-success)' }} />
                  </div>
                  <div>
                    <div style={{ fontSize: 16, fontWeight: 700, color: 'var(--lc-on-surface)', fontFamily: 'var(--lc-font)' }}>
                      Acesso Confirmado
                    </div>
                    <div style={{ fontSize: 12, color: 'var(--lc-on-surface-var)', fontFamily: 'var(--lc-font)', marginTop: 2 }}>
                      Você pode acessar este lounge
                    </div>
                  </div>
                </div>
                {/* Card info */}
                <div style={{ background: 'var(--lc-surface-2)', borderRadius: 12, padding: '12px 14px', marginBottom: 16 }}>
                  <div style={{ fontSize: 10, color: 'var(--lc-on-surface-var)', fontFamily: 'var(--lc-font)', textTransform: 'uppercase', letterSpacing: 0.8, marginBottom: 6 }}>
                    Via cartão
                  </div>
                  <div style={{ fontSize: 14, fontWeight: 600, color: 'var(--lc-on-surface)', fontFamily: 'var(--lc-font)' }}>
                    {accessCard.name}
                  </div>
                  <div style={{ display: 'flex', gap: 6, marginTop: 8 }}>
                    {accessCard.programs.filter(pid => lounge.programs.includes(pid)).map(pid => (
                      <ProgramChip key={pid} program={d.programs[pid]} />
                    ))}
                  </div>
                  {accessCard.total !== null && (
                    <div style={{ marginTop: 10 }}>
                      <AccessDots total={accessCard.total} used={accessCard.used} />
                    </div>
                  )}
                </div>
                <button onClick={() => setShowSheet(false)} style={{
                  width: '100%', padding: '13px', borderRadius: 28, border: 'none',
                  background: 'var(--lc-primary)', color: '#fff', cursor: 'pointer',
                  fontSize: 14, fontWeight: 600, fontFamily: 'var(--lc-font)',
                }}>Entendido</button>
              </>
            ) : (
              <>
                <div style={{ display: 'flex', alignItems: 'center', gap: 14, marginBottom: 20 }}>
                  <div style={{
                    width: 48, height: 48, borderRadius: 24,
                    background: 'rgba(224,96,96,0.15)', border: '2px solid var(--lc-error)',
                    display: 'flex', alignItems: 'center', justifyContent: 'center', flexShrink: 0,
                  }}>
                    <Icon name="close" size={24} filled style={{ color: 'var(--lc-error)' }} />
                  </div>
                  <div>
                    <div style={{ fontSize: 16, fontWeight: 700, color: 'var(--lc-on-surface)', fontFamily: 'var(--lc-font)' }}>
                      Sem Acesso Disponível
                    </div>
                    <div style={{ fontSize: 12, color: 'var(--lc-on-surface-var)', fontFamily: 'var(--lc-font)', marginTop: 2 }}>
                      Nenhum cartão cadastrado cobre este lounge
                    </div>
                  </div>
                </div>
                <button onClick={() => setShowSheet(false)} style={{
                  width: '100%', padding: '13px', borderRadius: 28,
                  border: '1px solid var(--lc-outline)', background: 'none', cursor: 'pointer',
                  fontSize: 14, fontWeight: 600, fontFamily: 'var(--lc-font)', color: 'var(--lc-on-surface)',
                }}>Fechar</button>
              </>
            )}
          </div>
        </div>
      )}
    </div>
  );
}

// ── Cards screen ────────────────────────────────────────────
function CardsScreen({ navigate }) {
  const d = window.LCData;
  const [activeCard, setActiveCard] = React.useState(null);

  return (
    <div style={{ background: 'var(--lc-bg)', height: '100%', display: 'flex', flexDirection: 'column' }}>
      <TopBar title="Meus Cartões" right={
        <button style={{ width: 40, height: 40, borderRadius: 20, border: '1px solid var(--lc-outline)', background: 'none', cursor: 'pointer', display: 'flex', alignItems: 'center', justifyContent: 'center', marginRight: 8 }}>
          <Icon name="add" size={20} style={{ color: 'var(--lc-primary)' }} />
        </button>
      } />

      <div style={{ flex: 1, overflowY: 'auto', padding: '16px 16px 24px' }}>
        {d.cards.map(card => (
          <div key={card.id} style={{
            marginBottom: 20, cursor: 'pointer',
          }} onClick={() => setActiveCard(activeCard === card.id ? null : card.id)}>
            <CreditCardVisual card={card} />

            {/* Programs + access dots */}
            <div style={{ padding: '12px 4px 0', display: 'flex', flexDirection: 'column', gap: 8 }}>
              <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
                {card.programs.map(pid => <ProgramChip key={pid} program={d.programs[pid]} />)}
              </div>
              <AccessDots total={card.total} used={card.used} />
            </div>

            {/* Expanded lounges */}
            {activeCard === card.id && (
              <div style={{ marginTop: 10, background: 'var(--lc-surface-1)', borderRadius: 12, padding: '12px 14px', border: '1px solid var(--lc-outline-var)' }}>
                <div style={{ fontSize: 11, fontWeight: 600, color: 'var(--lc-on-surface-var)', fontFamily: 'var(--lc-font)', textTransform: 'uppercase', letterSpacing: 0.8, marginBottom: 8 }}>
                  Salas acessíveis
                </div>
                {d.lounges.filter(l => l.cardAccess.includes(card.id)).map(l => (
                  <div key={l.id} style={{ display: 'flex', alignItems: 'center', gap: 10, paddingBottom: 8, marginBottom: 8, borderBottom: '1px solid var(--lc-outline-var)' }}>
                    <div style={{ width: 36, height: 36, borderRadius: 8, background: 'var(--lc-primary-cont)', display: 'flex', alignItems: 'center', justifyContent: 'center', flexShrink: 0 }}>
                      <span style={{ fontSize: 10, fontWeight: 800, color: 'var(--lc-primary)', fontFamily: 'var(--lc-font)', letterSpacing: 0.5 }}>{l.airport}</span>
                    </div>
                    <div style={{ flex: 1, minWidth: 0 }}>
                      <div style={{ fontSize: 12, fontWeight: 500, color: 'var(--lc-on-surface)', fontFamily: 'var(--lc-font)', overflow: 'hidden', textOverflow: 'ellipsis', whiteSpace: 'nowrap' }}>{l.name}</div>
                      <div style={{ fontSize: 10, color: 'var(--lc-on-surface-var)', fontFamily: 'var(--lc-font)' }}>{l.city}</div>
                    </div>
                    <Icon name="chevron_right" size={16} style={{ color: 'var(--lc-outline)', flexShrink: 0 }} />
                  </div>
                ))}
              </div>
            )}
          </div>
        ))}
      </div>
    </div>
  );
}

// ── History screen ──────────────────────────────────────────
function HistoryScreen() {
  const d = window.LCData;
  return (
    <div style={{ background: 'var(--lc-bg)', height: '100%', display: 'flex', flexDirection: 'column' }}>
      <TopBar title="Histórico" />
      <div style={{ flex: 1, overflowY: 'auto', padding: '16px 16px 24px' }}>
        {d.history.map((h, i) => (
          <div key={h.id} style={{ display: 'flex', gap: 12, marginBottom: 4 }}>
            {/* Timeline line */}
            <div style={{ display: 'flex', flexDirection: 'column', alignItems: 'center', width: 32, flexShrink: 0 }}>
              <div style={{ width: 28, height: 28, borderRadius: 14, background: 'var(--lc-primary-cont)', border: '1.5px solid var(--lc-primary)', display: 'flex', alignItems: 'center', justifyContent: 'center' }}>
                <Icon name="flight_class" size={14} style={{ color: 'var(--lc-primary)' }} />
              </div>
              {i < d.history.length - 1 && <div style={{ flex: 1, width: 1.5, background: 'var(--lc-outline-var)', margin: '4px 0' }} />}
            </div>
            {/* Card */}
            <div style={{ flex: 1, background: 'var(--lc-surface-1)', borderRadius: 12, padding: '11px 13px', marginBottom: 12, border: '1px solid var(--lc-outline-var)' }}>
              <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'flex-start' }}>
                <div style={{ fontSize: 13, fontWeight: 600, color: 'var(--lc-on-surface)', fontFamily: 'var(--lc-font)' }}>
                  {h.lounge}
                </div>
                <span style={{ fontSize: 10, fontWeight: 700, color: 'var(--lc-primary)', fontFamily: 'var(--lc-font)', background: 'var(--lc-primary-cont)', padding: '2px 6px', borderRadius: 10 }}>
                  {h.airport}
                </span>
              </div>
              <div style={{ fontSize: 11, color: 'var(--lc-on-surface-var)', fontFamily: 'var(--lc-font)', marginTop: 3 }}>
                {h.date} · {h.flight} · {h.duration}
              </div>
              {h.guests > 0 && (
                <div style={{ fontSize: 11, color: 'var(--lc-on-surface-var)', fontFamily: 'var(--lc-font)', marginTop: 2, display: 'flex', alignItems: 'center', gap: 3 }}>
                  <Icon name="group" size={12} style={{ color: 'var(--lc-on-surface-var)' }} />
                  {h.guests} acompanhante{h.guests > 1 ? 's' : ''}
                </div>
              )}
              <div style={{ marginTop: 8, display: 'flex', gap: 6, alignItems: 'center', flexWrap: 'wrap' }}>
                <span style={{ fontSize: 10, color: 'var(--lc-on-surface-var)', fontFamily: 'var(--lc-font)', background: 'var(--lc-surface-3)', padding: '2px 7px', borderRadius: 10, border: '1px solid var(--lc-outline)' }}>
                  {h.program}
                </span>
                <span style={{ fontSize: 10, color: 'var(--lc-on-surface-var)', fontFamily: 'var(--lc-font)' }}>
                  {h.card}
                </span>
              </div>
            </div>
          </div>
        ))}
      </div>
    </div>
  );
}

// ── Settings screen ─────────────────────────────────────────
function SettingsScreen() {
  const d = window.LCData;
  const [isDark, setIsDark] = React.useState(() => localStorage.getItem('lc-theme') !== 'light');

  const toggleTheme = () => {
    const next = !isDark;
    setIsDark(next);
    localStorage.setItem('lc-theme', next ? 'dark' : 'light');
    window.applyLCTheme(next);
  };

  const RowItem = ({ icon, label, sub, action }) => (
    <div style={{ display: 'flex', alignItems: 'center', gap: 14, padding: '13px 16px', borderBottom: '1px solid var(--lc-outline-var)', cursor: 'default' }}>
      <div style={{ width: 36, height: 36, borderRadius: 18, background: 'var(--lc-surface-2)', display: 'flex', alignItems: 'center', justifyContent: 'center', flexShrink: 0 }}>
        <Icon name={icon} size={18} style={{ color: 'var(--lc-primary)' }} />
      </div>
      <div style={{ flex: 1 }}>
        <div style={{ fontSize: 13, color: 'var(--lc-on-surface)', fontFamily: 'var(--lc-font)', fontWeight: 500 }}>{label}</div>
        {sub && <div style={{ fontSize: 11, color: 'var(--lc-on-surface-var)', fontFamily: 'var(--lc-font)', marginTop: 1 }}>{sub}</div>}
      </div>
      {action}
    </div>
  );

  const Toggle = ({ on, onToggle }) => (
    <div onClick={onToggle} style={{
      width: 46, height: 26, borderRadius: 13, cursor: 'pointer', position: 'relative',
      background: on ? 'var(--lc-primary)' : 'var(--lc-outline)', transition: 'background 0.2s', flexShrink: 0,
    }}>
      <div style={{
        position: 'absolute', top: 3, left: on ? 23 : 3, width: 20, height: 20,
        borderRadius: 10, background: '#fff', transition: 'left 0.2s',
        boxShadow: '0 1px 4px rgba(0,0,0,0.3)',
      }} />
    </div>
  );

  return (
    <div style={{ background: 'var(--lc-bg)', height: '100%', display: 'flex', flexDirection: 'column' }}>
      <TopBar title="Configurações" />
      <div style={{ flex: 1, overflowY: 'auto' }}>
        {/* Profile */}
        <div style={{ background: 'var(--lc-surface)', margin: '12px 16px', borderRadius: 14, overflow: 'hidden', border: '1px solid var(--lc-outline-var)' }}>
          <div style={{ display: 'flex', alignItems: 'center', gap: 14, padding: '16px', borderBottom: '1px solid var(--lc-outline-var)' }}>
            <div style={{ width: 48, height: 48, borderRadius: 24, background: 'var(--lc-primary)', color: '#fff', display: 'flex', alignItems: 'center', justifyContent: 'center', fontSize: 18, fontWeight: 700, fontFamily: 'var(--lc-font)', flexShrink: 0 }}>
              {d.profile.avatar}
            </div>
            <div>
              <div style={{ fontSize: 15, fontWeight: 700, color: 'var(--lc-on-surface)', fontFamily: 'var(--lc-font)' }}>{d.profile.name}</div>
              <div style={{ fontSize: 11, color: 'var(--lc-primary)', fontFamily: 'var(--lc-font)', fontWeight: 500, marginTop: 2 }}>{d.profile.tier}</div>
            </div>
          </div>
        </div>

        {/* Appearance */}
        <div style={{ fontSize: 11, color: 'var(--lc-on-surface-var)', fontFamily: 'var(--lc-font)', letterSpacing: 1, textTransform: 'uppercase', fontWeight: 600, padding: '8px 20px 4px' }}>
          Aparência
        </div>
        <div style={{ background: 'var(--lc-surface)', margin: '0 16px 12px', borderRadius: 14, overflow: 'hidden', border: '1px solid var(--lc-outline-var)' }}>
          <RowItem icon="dark_mode" label="Modo escuro" sub={isDark ? 'Ativado' : 'Desativado'} action={<Toggle on={isDark} onToggle={toggleTheme} />} />
          <RowItem icon="palette" label="Cor de destaque" sub="Azul Petróleo" action={<Icon name="chevron_right" size={18} style={{ color: 'var(--lc-outline)' }} />} />
          <RowItem icon="text_fields" label="Tamanho do texto" sub="Padrão" action={<Icon name="chevron_right" size={18} style={{ color: 'var(--lc-outline)' }} />} />
        </div>

        {/* Data */}
        <div style={{ fontSize: 11, color: 'var(--lc-on-surface-var)', fontFamily: 'var(--lc-font)', letterSpacing: 1, textTransform: 'uppercase', fontWeight: 600, padding: '8px 20px 4px' }}>
          Dados
        </div>
        <div style={{ background: 'var(--lc-surface)', margin: '0 16px 12px', borderRadius: 14, overflow: 'hidden', border: '1px solid var(--lc-outline-var)' }}>
          <RowItem icon="cloud_upload" label="Backup" sub="Em breve" action={<Icon name="chevron_right" size={18} style={{ color: 'var(--lc-outline)' }} />} />
          <RowItem icon="download" label="Exportar dados" sub="Em breve" action={<Icon name="chevron_right" size={18} style={{ color: 'var(--lc-outline)' }} />} />
        </div>

        {/* About */}
        <div style={{ fontSize: 11, color: 'var(--lc-on-surface-var)', fontFamily: 'var(--lc-font)', letterSpacing: 1, textTransform: 'uppercase', fontWeight: 600, padding: '8px 20px 4px' }}>
          Sobre
        </div>
        <div style={{ background: 'var(--lc-surface)', margin: '0 16px 20px', borderRadius: 14, overflow: 'hidden', border: '1px solid var(--lc-outline-var)' }}>
          <RowItem icon="info" label="Lounge Control" sub="Versão 1.0.0 (Build 1)" action={null} />
          <div style={{ padding: '12px 16px', display: 'flex', alignItems: 'center', justifyContent: 'center' }}>
            <span style={{ fontSize: 11, color: 'var(--lc-on-surface-var)', fontFamily: 'var(--lc-font)' }}>
              by <span style={{ color: 'var(--lc-primary)', fontWeight: 600 }}>Dantweet</span>
            </span>
          </div>
        </div>
      </div>
    </div>
  );
}

const d = window.LCData;
Object.assign(window, {
  HomeScreen, LoungesScreen, LoungeDetailScreen, CardsScreen, HistoryScreen, SettingsScreen,
});
