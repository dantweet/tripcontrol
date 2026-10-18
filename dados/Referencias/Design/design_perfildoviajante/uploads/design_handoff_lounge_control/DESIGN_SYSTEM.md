# Design System — Lounge Control

## Philosophy
Material Design 3 as the foundation, with a premium travel identity layered on top.
- Dark mode primary, light mode supported
- Petroleum blue accent — refined, not electric
- Roboto Flex variable font for native Android feel
- 8dp base grid throughout
- Minimal colour usage: accent appears only on interactive/key elements

---

## Colour Tokens

### Dark Theme (default)
| Token | Hex | Usage |
|---|---|---|
| `Background` | `#080B0F` | App background, page fill |
| `Surface` | `#0D1218` | Cards, nav bar, top bars |
| `Surface1` | `#131C27` | Elevated cards, list items |
| `Surface2` | `#192330` | Input fills, amenity tags |
| `Surface3` | `#1F2B3A` | Chips, secondary containers |
| `Primary` | `#4A94D0` | CTAs, active icons, links, dots |
| `PrimaryContainer` | `rgba(74,148,208,0.15)` | Nav indicator pill, badge fills |
| `OnSurface` | `#DFE8F2` | Primary text |
| `OnSurfaceVariant` | `#8B9BAD` | Secondary text, inactive icons |
| `Outline` | `#2B3A4B` | Borders, disabled dots |
| `OutlineVariant` | `#1B2B3B` | Subtle dividers, card borders |
| `Success` | `#4CAE84` | Access confirmed, available |
| `Warning` | `#E8A54A` | Star ratings, caution states |
| `Error` | `#E06060` | No access, destructive actions |
| `Scrim` | `rgba(0,0,0,0.6)` | Modal overlay |

### Light Theme
| Token | Hex |
|---|---|
| `Background` | `#EFF4FA` |
| `Surface` | `#FFFFFF` |
| `Surface1` | `#F5F8FD` |
| `Surface2` | `#ECF2FA` |
| `Surface3` | `#E2EBF5` |
| `OnSurface` | `#1A2232` |
| `OnSurfaceVariant` | `#4A5870` |
| `Outline` | `#C5D2E0` |
| `OutlineVariant` | `#D8E3EE` |
| `PrimaryContainer` | `rgba(74,148,208,0.12)` |
| `Scrim` | `rgba(0,0,0,0.4)` |
| *(All other tokens identical to dark)* | |

### Accent Variants (user-selectable)
| Name | Hex | Character |
|---|---|---|
| **Azul Petróleo** (default) | `#4A94D0` | Refined, cool, premium |
| Azul Executivo | `#2E72AD` | Deeper, more corporate |
| Dourado | `#C4974A` | Warm, exclusive, golden |

---

## Typography

**Font family:** `Roboto Flex` (variable, 100–900 weight)  
**Import:** `https://fonts.googleapis.com/css2?family=Roboto+Flex:opsz,wght@8..144,100..900`

### Type Scale (Material Design 3 aligned)
| Role | Size (sp) | Weight | Letter Spacing | Usage |
|---|---|---|---|---|
| `displayLarge` | 36 | 800 | 2.0 | Airport codes on trip card |
| `headlineLarge` | 28 | 700 | 0 | Airport codes (large contexts) |
| `headlineMedium` | 24 | 700 | 0 | — |
| `titleLarge` | 20 | 700 | 0 | Screen titles, lounge name |
| `titleMedium` | 18 | 700 | 0 | Header bar titles |
| `titleSmall` | 16 | 600 | 0 | Card titles, stat values |
| `bodyLarge` | 14 | 400 | 0 | Primary body text |
| `bodyMedium` | 13 | 400/500 | 0 | List items, card body |
| `bodySmall` | 12 | 400 | 0 | Secondary descriptions |
| `labelLarge` | 11 | 500–600 | 0.5 | Chips, tabs, section labels |
| `labelMedium` | 10 | 400–600 | 1.0–1.2 | Overlines, tiny labels |
| `labelSmall` | 9 | 400–600 | 1.0 | T-codes, sub-labels |
| `mono` | 13–14 | 400 | 3.0 | Card numbers (Monospace family) |

**Overline style:** weight 600, 10sp, ALL CAPS, letterSpacing 1.2, `OnSurfaceVariant`

---

## Spacing (8dp grid)
| Token | Value | Usage |
|---|---|---|
| `space4` | 4dp | Icon-to-text gaps, dot gaps |
| `space8` | 8dp | Internal padding (compact), chip gaps |
| `space10` | 10dp | Card padding horizontal (compact) |
| `space12` | 12dp | Card padding, row vertical padding |
| `space14` | 14dp | Card horizontal padding |
| `space16` | 16dp | Screen horizontal margin (standard) |
| `space20` | 20dp | Screen horizontal margin (comfortable) |
| `space24` | 24dp | Section spacing |
| `space32` | 32dp | Large section gap |

---

## Border Radius
| Token | Value | Usage |
|---|---|---|
| `radiusXS` | 4dp | Chip indicator dot |
| `radiusS` | 8dp | Airport icon in card detail |
| `radiusSM` | 10dp | Amenity tags |
| `radiusM` | 12dp | Stats cards, history cards, settings rows |
| `radiusL` | 14dp | Lounge list cards |
| `radiusXL` | 16dp | Trip card, credit card, detail hero |
| `radiusXXL` | 20dp | Sheet top corners |
| `radiusFull` | 999dp | Buttons, chips, nav indicator pill, badges |

---

## Elevation / Shadows
| Token | Shadow | Usage |
|---|---|---|
| `elevation0` | none | Flat surfaces |
| `elevation1` | `0 1px 3px rgba(0,0,0,0.3)` | List cards |
| `elevation3` | `0 4px 16px rgba(0,0,0,0.35)` | Modals, tooltips |
| `elevation4` | `0 10px 40px rgba(0,0,0,0.45)` | Credit cards |
| `elevationSheet` | `0 -4px 24px rgba(0,0,0,0.4)` | Bottom sheets |

---

## Component Specs

### LoungeCard (boarding-pass style)
```
┌── 68dp ──┬──────────── flex 1 ────────────┐
│          │                           [icon]│
│  IATA    │  Lounge name (bold)            │
│  code    │  City · Hours                  │
│  T{n}    │  [PP chip] [VAC chip]          │
│  ★       │                               │
└──────────┴────────────────────────────────┘
```
- Container: `Surface1` bg, `14dp` radius, `1dp OutlineVariant` border
- Left column (68dp fixed): `linear-gradient(160deg, rgba(74,148,208,0.12), rgba(74,148,208,0.03))` bg; `1dp dashed Outline` right border; flex column centred
  - Airport code: 15sp weight 800 `Primary` letterSpacing=1
  - Terminal: 9sp `OnSurfaceVariant`
  - Star icon (if favourite): `star` 11dp filled `Warning`
- Right column: padding `11dp × 13dp`
  - Name: 13sp weight 600 `OnSurface`
  - Access icon (top-right): `check_circle` filled `Success` (has access) OR `radio_button_unchecked` `Outline` (no access), 16dp
  - City: 10sp `OnSurfaceVariant`
  - Program chips row: gap 4dp, marginTop 7dp

### ProgramChip
- `inline-flex`, `3dp × 9dp` padding, `20dp` radius
- `Surface3` bg, `1dp Outline` border
- 5dp coloured dot (`Primary`) + program short name
- Normal: 11sp; small: 10sp / 2dp × 6dp padding

### AccessDots
- **Finite:** row of N circles (7dp each), filled `Primary` for remaining, `Outline` for used; "{remaining} de {total}" label 11sp `OnSurfaceVariant`
- **Infinite:** `all_inclusive` icon 15dp `Primary` + "Ilimitado" 12sp weight 600 `Primary`

### FilterChip (Lounges screen)
- Horizontal scroll row
- Active: `Primary` bg + border, white text weight 600
- Inactive: `Surface2` bg, `Outline` border, `OnSurfaceVariant` text weight 400
- `5dp × 12dp` padding, `20dp` radius, 12sp

### Filled Button (Primary CTA)
- Full width, `28dp` radius, `Primary` bg, white text 14sp weight 600
- Icon + text row, `8dp` gap
- Touch feedback: `0.75` opacity on press

### Outlined Button (Secondary)
- `1dp Outline` border, transparent bg, `OnSurface` text 14sp weight 600
- Same geometry as filled

### Toggle Switch
- Track: `46dp × 26dp`, `13dp` radius; `Primary` when on, `Outline` when off
- Thumb: 20dp white circle; left=3dp (off), left=23dp (on); animated `200ms`

### AmenityTag
- `54dp` min-width, flex column centred
- `Surface2` bg, `10dp` radius, `8dp × 10dp` padding
- Icon 18dp `Primary` + label 10sp `OnSurfaceVariant`

### StarRating
- 5 × `star` icons 13dp; filled/`Warning` up to rounded value; outline/`Outline` after
- Rating value 12sp `OnSurfaceVariant` with `2dp` left gap

### TopBar (detail screens)
- Height 56dp, `Surface` bg, `1dp OutlineVariant` bottom border
- Back: 44dp touch target, `arrow_back` 22dp `OnSurface`
- Title: 18sp weight 700 `OnSurface`, flex-1
- Right slot: custom per screen

---

## Iconography
**Library:** Material Symbols Rounded  
**Import:** `https://fonts.googleapis.com/css2?family=Material+Symbols+Rounded:opsz,wght,FILL,GRAD@20..48,100..700,0..1,-50..200`  
**Default size:** 24dp  
**Active (filled):** `font-variation-settings: 'FILL' 1, 'wght' 500`  
**Inactive (outlined):** `font-variation-settings: 'FILL' 0, 'wght' 400`

Key icons used throughout the app:
`home` · `flight_class` · `credit_card` · `history` · `settings` · `arrow_back` · `search` · `tune` · `close` · `add` · `chevron_right` · `check_circle` · `check` · `radio_button_unchecked` · `star` · `bookmark_border` · `flight` · `schedule` · `calendar_today` · `meeting_room` · `confirmation_number` · `group` · `location_on` · `info` · `wifi` · `restaurant` · `local_bar` · `shower` · `headphones` · `spa` · `all_inclusive` · `dark_mode` · `palette` · `text_fields` · `cloud_upload` · `download` · `photo_camera` · `search_off` · `do_not_disturb`

---

## Lounge Detail — Special Visual: Boarding Pass Divider
Full-bleed dashed line with half-circle notches at each side edge. In Compose:
```kotlin
Canvas(modifier = Modifier.fillMaxWidth().height(14.dp)) {
    // Left notch (semi-circle cut from left edge)
    drawArc(topLeft = Offset(-9.dp.toPx(), 0f), size = Size(18.dp.toPx(), 14.dp.toPx()),
        startAngle = -90f, sweepAngle = 180f, useCenter = true, color = backgroundColor)
    // Dashed line
    drawLine(color = dividerColor, start = Offset(9.dp.toPx(), 7.dp.toPx()),
        end = Offset(size.width - 9.dp.toPx(), 7.dp.toPx()),
        strokeWidth = 1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 4f)))
    // Right notch
    drawArc(topLeft = Offset(size.width - 9.dp.toPx(), 0f), size = Size(18.dp.toPx(), 14.dp.toPx()),
        startAngle = 90f, sweepAngle = 180f, useCenter = true, color = backgroundColor)
}
```
