// lc-app.jsx — Lounge Control main app + routing + tweaks

const {
  AndroidDevice,
  useTweaks, TweaksPanel, TweakSection, TweakColor, TweakToggle,
  HomeScreen, LoungesScreen, LoungeDetailScreen, CardsScreen, HistoryScreen, SettingsScreen,
  BottomNav,
} = window;

const MAIN_SCREENS = ['home','lounges','cards','history','settings'];

const TWEAK_DEFAULTS = /*EDITMODE-BEGIN*/{
  "accent": "#4A94D0",
  "darkMode": true
}/*EDITMODE-END*/;

function App() {
  const [t, setTweak] = useTweaks(TWEAK_DEFAULTS);
  const [screen, setScreen]           = React.useState('home');
  const [prevScreen, setPrevScreen]   = React.useState('home');
  const [loungeId, setLoungeId]       = React.useState(null);
  const [animKey, setAnimKey]         = React.useState(0);

  // Apply accent colour
  React.useEffect(() => {
    document.documentElement.style.setProperty('--lc-primary', t.accent);
  }, [t.accent]);

  // Apply dark/light mode
  React.useEffect(() => {
    window.applyLCTheme(t.darkMode);
  }, [t.darkMode]);

  const navigate = (to, params = {}) => {
    if (to === screen) return;
    setPrevScreen(screen);
    if (params.loungeId) setLoungeId(params.loungeId);
    setScreen(to);
    setAnimKey(k => k + 1);
  };

  const goBack = () => {
    const back = MAIN_SCREENS.includes(prevScreen) ? prevScreen : 'lounges';
    setScreen(back);
    setAnimKey(k => k + 1);
  };

  const showNav = MAIN_SCREENS.includes(screen);

  const screenEl = (() => {
    switch (screen) {
      case 'home':         return <HomeScreen navigate={navigate} />;
      case 'lounges':      return <LoungesScreen navigate={navigate} />;
      case 'loungeDetail': return <LoungeDetailScreen loungeId={loungeId} goBack={goBack} />;
      case 'cards':        return <CardsScreen navigate={navigate} />;
      case 'history':      return <HistoryScreen />;
      case 'settings':     return <SettingsScreen />;
      default:             return <HomeScreen navigate={navigate} />;
    }
  })();

  return (
    <div style={{
      display: 'flex', alignItems: 'center', justifyContent: 'center',
      minHeight: '100vh', padding: '20px',
    }}>
      <AndroidDevice dark={t.darkMode} width={390} height={844}>
        {/* App shell */}
        <div style={{
          height: '100%', display: 'flex', flexDirection: 'column',
          background: 'var(--lc-bg)', overflow: 'hidden',
        }}>
          {/* Animated screen area */}
          <div key={animKey} className="screen-enter" style={{ flex: 1, overflowY: 'auto', overflowX: 'hidden', display: 'flex', flexDirection: 'column' }}>
            {screenEl}
          </div>
          {/* Bottom nav */}
          {showNav && <BottomNav active={screen} navigate={navigate} />}
        </div>
      </AndroidDevice>

      {/* Tweaks */}
      <TweaksPanel>
        <TweakSection label="Cor de destaque" />
        <TweakColor
          label="Destaque"
          value={t.accent}
          options={['#4A94D0', '#2E72AD', '#C4974A']}
          onChange={v => setTweak('accent', v)}
        />
        <TweakSection label="Tema" />
        <TweakToggle
          label="Modo escuro"
          value={t.darkMode}
          onChange={v => setTweak('darkMode', v)}
        />
      </TweaksPanel>
    </div>
  );
}

ReactDOM.createRoot(document.getElementById('root')).render(<App />);
