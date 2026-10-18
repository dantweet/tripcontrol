# Product Specification — Lounge Control

## Navigation Architecture

**Pattern:** Bottom Navigation Bar (5 tabs) + Stack navigation for detail screens.

```
Bottom Nav
├── Início (home)          → HomeScreen
├── Salas (lounges)        → LoungesScreen
│                              └── tap lounge → LoungeDetailScreen (push)
├── Cartões (cards)        → CardsScreen
├── Histórico (history)    → HistoryScreen
└── Config. (settings)     → SettingsScreen
```

**Bottom Nav spec:**
- Height: `80dp`
- Background: `Surface` token
- Top border: `1dp` solid `OutlineVariant`
- 5 equal-width items
- Each item: icon (22dp) + label (10sp) with `4dp` gap
- Active indicator: `64dp × 32dp` rounded pill (`borderRadius=16dp`) behind icon, fill `PrimaryContainer`
- Active icon: `FILL=1` (filled), color `Primary`
- Inactive icon: `FILL=0` (outlined), color `OnSurfaceVariant`
- Active label: weight `600`, color `Primary`
- Inactive label: weight `400`, color `OnSurfaceVariant`

**Icons (Material Symbols Rounded):**
| Tab | Icon name |
|---|---|
| Início | `home` |
| Salas | `flight_class` |
| Cartões | `credit_card` |
| Histórico | `history` |
| Config. | `settings` |

---

## Screen 1 — Home (Dashboard)

**Route:** `home`  
**Purpose:** Quick overview of next trip, available accesses, and favourite lounges.

### Layout (top → bottom, vertical scroll)
```
┌────────────────────────── Header (56dp) ──┐
│ [AppLogo 26dp]  "Lounge Control"   [Avatar]│
└────────────────────────────────────────────┘
┌────────────────────────── Content (scrollable) ──┐
│  Section label: "PRÓXIMA VIAGEM"                  │
│  [Next Trip Card]                                 │
│  [Stats Row: 3 cards]                             │
│  Section label: "Salas Favoritas"  [Ver todas]   │
│  [LoungeCard × N favourites]                      │
└───────────────────────────────────────────────────┘
```

### Header
- Background: `Surface`; border-bottom: `1dp OutlineVariant`
- Padding: `14dp top, 20dp horizontal, 12dp bottom`
- Left: `AppLogo` (26dp) + "Lounge Control" (18sp, weight 700, `OnSurface`)
- Right: Avatar circle (34dp diameter, `Primary` fill, white initial letter, 13sp weight 700)

### Section Label
- 10sp, weight 600, `OnSurfaceVariant`, `letterSpacing=1.2`, `UPPERCASE`
- Bottom margin: `8dp`

### Next Trip Card
- Border radius: `16dp`
- Background: `linear-gradient(135deg, #091C36 0%, #0F2D52 55%, #091F40 100%)` — hardcoded dark navy
- Padding: `16dp`
- Top-right glow: absolute `160dp × 160dp` radial gradient overlay (`rgba(74,148,208,0.22)→transparent`), no pointer events
- **Day badge** (absolute top-right, `14dp` inset): small pill `background=rgba(74,148,208,0.18)`, `borderRadius=20dp`, padding `3dp × 8dp`; contains `schedule` icon (11dp, `rgba(140,190,230,0.9)`) + "{N} dias" (11sp weight 600 same color)
- **Route row:**
  - Left: Origin code `28sp weight 800 white letterSpacing=2` + city name `10sp rgba(255,255,255,0.45)` below
  - Center: flex-1 horizontal line `rgba(74,148,208,0.35)` + `flight` icon (16dp, `rgba(74,148,208,0.85)`) + line
  - Right: Destination code (same style, text-align right) + city name
  - Bottom margin from route to divider: `12dp`
- **Boarding pass divider:** full-bleed (negative `18dp` horizontal margin), `1.5dp dashed rgba(74,148,208,0.22)` line; flanked by SVG half-circle notches (`9dp × 14dp`) in background colour
- **Flight details row** (below divider, `12dp` top margin): 4 items with icon+text; icons 11dp `rgba(255,255,255,0.35)`, text 11sp `rgba(255,255,255,0.6)`:
  | Icon | Value |
  |---|---|
  | `flight` | flight number |
  | `calendar_today` | departure date |
  | `schedule` | departure time |
  | `meeting_room` | terminal · gate |

### Stats Row
- 3 equal cards side-by-side, `10dp` gap
- Each card: `Surface1` bg, `12dp` radius, `12dp 10dp` padding, `OutlineVariant` border 1dp
- Contents (top → bottom): icon 16dp (`Primary`), value `22sp weight 700 OnSurface lineHeight=1`, label `10sp OnSurfaceVariant`
- Values: `cards.count`, `cards.reduce sum of (total-used) where total != null`, `lounges.filter(favorite).count`
- Icons: `credit_card`, `confirmation_number`, `star`

### Favourite Lounges
- Section header with "Ver todas" link (12sp, `Primary`, weight 500) → navigates to Lounges tab
- `LoungeCard` component for each favourite (see Components section)

---

## Screen 2 — Salas VIP (Lounges List)

**Route:** `lounges`  
**Purpose:** Search and browse all registered VIP lounges with access status.

### Layout
```
┌── TopBar ──────────────────────── [tune icon] ──┐
├── Search bar ────────────────────────────────────┤
│   [Todos] [Favoritos] [GRU] [MIA] [LHR] [GIG]  │
├── Lounge list (scrollable) ─────────────────────┤
│   LoungeCard × N                                 │
└──────────────────────────────────────────────────┘
```

### Search Bar
- Container: `Surface2` bg, `28dp` radius, padding `8dp × 14dp`, `1dp Outline` border
- `search` icon (18dp, `OnSurfaceVariant`) + `TextField` (13sp, `OnSurface`, no decorations) + clear `close` icon when query non-empty
- Background: `Surface`, padding `12dp top 8dp bottom 16dp horizontal`

### Filter Chips
- Horizontal scroll row, `10dp` gap, `2dp` bottom padding
- Each chip: `5dp × 12dp` padding, `20dp` radius, 12sp
- Active: `Primary` background + border, white text, weight 600
- Inactive: `Surface2` bg, `Outline` border, `OnSurfaceVariant` text, weight 400

### Empty State
- `search_off` icon 40dp (`Outline`) centred + "Nenhuma sala encontrada" 14sp `OnSurfaceVariant`

---

## Screen 3 — Lounge Detail

**Route:** `loungeDetail/{loungeId}`  
**Purpose:** Full lounge info + access verification.

### Layout
```
┌── Top bar: [←] [AIRPORT_CODE badge] [bookmark] ─┐
├── Scrollable content ───────────────────────────-┤
│   [Hero image placeholder 130dp]                 │
│   Lounge name (20sp bold) + StarRating           │
│   Program chips row                              │
│   Section "COMODIDADES" + amenity tags grid      │
│   Info rows: hours, location, guests             │
│   Access rules card                              │
│   (100dp bottom padding for CTA)                 │
└──────────────────────────────────────────────────┘
┌── CTA bar (fixed bottom, 56dp + padding) ────────┐
│   [Verificar Acesso] button (filled, full-width) │
└──────────────────────────────────────────────────┘
```

### Top Bar
- Back button: 44dp touch target, `arrow_back` icon 22dp
- Airport code badge: `PrimaryContainer` bg, `1dp Outline` border, `20dp` radius, `13sp weight 800 Primary letterSpacing=1`
- Bookmark button: 40dp, `1dp Outline` border, `bookmark_border` icon 18dp `OnSurfaceVariant`

### Hero Placeholder
- `130dp` height, `14dp` radius, `Surface2→Surface3` gradient bg
- Striped pattern overlay (45° repeating gradient at low opacity)
- Centred: `photo_camera` icon (28dp, `Outline`) + "Foto do lounge" label (10sp, `Outline`)

### Amenity Tags
- Wrap-flow grid with `8dp` gap
- Each tag: `Surface2` bg, `10dp` radius, padding `8dp × 10dp`, min-width 54dp
- Icon 18dp (`Primary`) + label 10sp `OnSurfaceVariant`, centred column

### Info Rows
- Each: `1dp OutlineVariant` bottom border, `10dp` vertical padding, icon (18dp `Primary`) + label (11sp `OnSurfaceVariant`) / value (13sp `OnSurface`) in column

### Access Rules Card
- `Surface1` bg, `12dp` radius, `1dp OutlineVariant` border, `12dp × 14dp` padding
- `info` icon (16dp `Primary`) + "Regras de Acesso" (11sp weight 600 `Primary`) + rule text (12sp `OnSurfaceVariant`, lineHeight 1.6)

### CTA Button
- Full-width, `28dp` radius, `Primary` bg, white text, 14sp weight 600
- Left icon: `check_circle` 18dp white
- Text: "Verificar Acesso"
- Fixed in a bar: `Surface` bg, `1dp OutlineVariant` top border, `12dp top 20dp bottom 16dp horizontal` padding

### Access Bottom Sheet (Modal)
Triggered by CTA. Overlaid `ModalBottomSheet` (Compose).
- Scrim: `rgba(0,0,0,0.6)`
- Sheet bg: `Surface`, top corners `20dp` radius, padding `20dp × 32dp` bottom
- Drag handle: `36dp × 4dp`, `Outline`, `8dp` top margin centred

**Confirmed access state** (lounge has `cardAccess` containing a user card):
- Icon circle: 48dp, `rgba(76,174,132,0.15)` bg, `2dp Success` border, `check` icon 24dp filled `Success`
- Title: "Acesso Confirmado" 16sp weight 700 `OnSurface`
- Subtitle: "Você pode acessar este lounge" 12sp `OnSurfaceVariant`
- Card info block: `Surface2` bg, `12dp` radius, card name 14sp weight 600, program chips, `AccessDots`
- CTA: "Entendido" full-width filled `Primary`

**No access state:**
- Icon circle: `rgba(224,96,96,0.15)` bg, `2dp Error` border, `close` icon `Error`
- Title: "Sem Acesso Disponível" 16sp weight 700
- CTA: "Fechar" outlined (no bg, `Outline` border)

---

## Screen 4 — Cartões

**Route:** `cards`  
**Purpose:** View registered credit cards with access quotas and accessible lounges.

### Layout
```
┌── TopBar "Meus Cartões" ──────────── [+ button] ─┐
├── Scrollable ─────────────────────────────────────┤
│   Per card:                                       │
│   [CreditCardVisual - full width, aspect 1.586]  │
│   [Program chips row]                             │
│   [AccessDots]                                    │
│   [Expanded: accessible lounges list] (on tap)   │
└───────────────────────────────────────────────────┘
```

### CreditCardVisual Component
- Full-width, `aspectRatio = 1.586` (standard card), `16dp` radius
- Background: card-specific gradient (see data model)
- Two decorative radial gradient circles (top-right + bottom-left, low opacity)
- Top row: bank name (12sp weight 600 `rgba(255,255,255,0.65)`) / network name (10sp weight 700 accent color, letterSpacing 1.5)
- Chip rectangle: `30dp × 22dp`, `4dp` radius, accent gradient; `10dp` below top
- Card number: `•••• •••• •••• {last4}` monospace 13sp letterSpacing=3 `rgba(255,255,255,0.88)`
- Card label row: "CARTÃO" overline (9sp, uppercase, `rgba(255,255,255,0.35)`) + card name (13sp weight 600 `rgba(255,255,255,0.88)`)
- Shadow: `0dp 10dp 40dp rgba(0,0,0,0.45)`

### Expanded Card Section (on tap)
- Appears below AccessDots with animation
- `Surface1` bg, `12dp` radius, `1dp OutlineVariant` border, `12dp × 14dp` padding
- Header: "SALAS ACESSÍVEIS" overline
- Each lounge row: 36dp square icon (airport code, `PrimaryContainer` bg, `8dp` radius) + name/city column + `chevron_right`

---

## Screen 5 — Histórico

**Route:** `history`  
**Purpose:** Timeline of past lounge visits.

### Layout
- Vertical timeline: icon node + connecting line between nodes
- Node: 28dp circle `PrimaryContainer` bg + `1.5dp Primary` border, `flight_class` icon 14dp `Primary`
- Connecting line: `1.5dp` wide `OutlineVariant`, flex fills gap between nodes

### History Item Card
- `Surface1` bg, `12dp` radius, `1dp OutlineVariant`, padding `11dp × 13dp`
- Top row: lounge name (13sp weight 600 `OnSurface`) + airport code badge (10sp weight 700 `Primary`, `PrimaryContainer` bg, `10dp` radius, `2dp × 6dp` padding)
- Date · flight · duration: 11sp `OnSurfaceVariant`
- Guests line (if guests > 0): `group` icon 12dp + "{N} acompanhante(s)" 11sp
- Tags row: program chip (Surface3 bg, 10sp) + card identifier (10sp `OnSurfaceVariant`)

---

## Screen 6 — Configurações

**Route:** `settings`  
**Purpose:** Profile, appearance, data management, about.

### Sections
Each section: label (10sp weight 600 `OnSurfaceVariant` uppercase letterSpacing=1, `8dp top 4dp bottom`, `20dp horizontal`) + grouped list card (`Surface` bg, `14dp` radius, `1dp OutlineVariant`, `0 16dp 12dp` margin).

**Profile card:** avatar (48dp `Primary`, white 18sp weight 700) + name (15sp weight 700) + tier badge (11sp `Primary` weight 500)

**Aparência rows:**
- "Modo escuro" → `Toggle` switch component
- "Cor de destaque" → chevron (future: colour picker screen)
- "Tamanho do texto" → chevron

**Dados rows:** "Backup" → chevron (Em breve) / "Exportar dados" → chevron (Em breve)

**Sobre rows:** "Lounge Control" + "Versão 1.0.0 (Build 1)" / footer: "by **Dantweet**"

### Row Item Component
- Min height 56dp, `14dp horizontal 13dp vertical` padding, `1dp OutlineVariant` bottom border
- Leading icon container: 36dp circle `Surface2`, icon 18dp `Primary`
- Label (13sp weight 500 `OnSurface`) + optional sub (11sp `OnSurfaceVariant`)
- Trailing: Toggle / chevron / null

### Toggle Component
- Track: `46dp × 26dp`, `13dp` radius; active `Primary`, inactive `Outline`
- Thumb: `20dp`, white, shadow `0 1dp 4dp rgba(0,0,0,0.3)`; position animates left `3dp` (off) → `23dp` (on)

---

## App Logo (AppLogo)
SVG, 28dp default. Three elements, all use `Primary` color:
1. Arch path: `d="M6 25 L6 14 Q6 5 14 5 Q22 5 22 14 L22 25"`, strokeWidth 2.2, linecap round, no fill
2. Ground line: x1=3 y1=25 x2=25 y2=25, strokeWidth 2, linecap round
3. Premium dot: circle cx=14 cy=2.5 r=2.5, filled

This represents a lounge entrance arch (the passage into a VIP space) with a VIP indicator above it.

---

## Screen Transitions
- Tab switching (main nav): no animation (instant), or Material shared-axis horizontal (optional)
- Push to detail (LoungeDetail): slide in from right `250ms easeEmphasized`
- Bottom sheet: slide up `350ms easeEmphasized`
- Bottom sheet dismiss: slide down `250ms easeEmphasizedAccelerate`
- Screen fade-in on first load: `opacity 0→1 + translateY 6dp→0`, `200ms easeEmphasized`
