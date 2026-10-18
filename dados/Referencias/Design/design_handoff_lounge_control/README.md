# Lounge Control — Developer Handoff Package

## Overview
**Lounge Control** is a personal Android app for managing airport VIP lounge access across multiple credit cards and loyalty programs. It consolidates all lounge access rules, remaining visit quotas, and program details into a single reference app — built for frequent travellers who carry multiple premium cards.

## About the Design Files
All `.html`, `.jsx`, and `.js` files in the `prototype/` folder are **high-fidelity design references** built in HTML/React. They demonstrate the intended look, feel, interactions, and data flow — but are **not production code**. The task is to recreate these designs in **native Android (Kotlin + Jetpack Compose)** using Material Design 3, following the architecture patterns described in this document.

## Fidelity
**High-fidelity.** The prototype uses exact hex colors, pixel-precise spacing (8dp grid), final copy, and realistic mock data. Recreate as pixel-accurately as possible using Compose + Material 3 equivalents. All measurements in this document use `dp`.

---

## File Index

| File | Purpose |
|---|---|
| `README.md` | This document — overview and orientation |
| `PRODUCT_SPEC.md` | Screen-by-screen specifications, interactions, navigation |
| `DESIGN_SYSTEM.md` | Design tokens, component specs, typography scale |
| `DATA_MODEL.md` | Data models, business logic, storage, API contracts |
| `design-tokens.json` | Machine-readable design tokens (colors, spacing, radii) |
| `prototype/Lounge Control.html` | Interactive prototype (open in browser) |
| `prototype/lc-data.js` | Complete mock data — use as seed data / schema reference |
| `prototype/lc-components.jsx` | All UI components with inline styles (exact values) |
| `prototype/lc-screens.jsx` | All 6 screen implementations (layouts + logic) |
| `prototype/lc-app.jsx` | App shell + routing + theme switching |

---

## Recommended Tech Stack

| Layer | Choice | Notes |
|---|---|---|
| Language | Kotlin | 100% Kotlin, no Java |
| UI | Jetpack Compose + Material 3 | `androidx.compose.material3` |
| Navigation | Navigation Compose | `NavHostController`, deep links |
| State | ViewModel + StateFlow | MVVM, one ViewModel per screen |
| Local DB | Room | Entities: Card, Program, Lounge, HistoryEntry |
| DI | Hilt | `@HiltViewModel` on all ViewModels |
| Async | Kotlin Coroutines + Flow | All DB/network calls |
| Theme | Dynamic Color optional | Static seed color: `#4A94D0` |
| Min SDK | 26 (Android 8.0) | Targets SDK 35 (Android 15) |

---

## Architecture

```
app/
├── data/
│   ├── local/
│   │   ├── db/           AppDatabase.kt (Room)
│   │   ├── dao/          CardDao, LoungeDao, ProgramDao, HistoryDao
│   │   └── entity/       CardEntity, LoungeEntity, ProgramEntity, HistoryEntity
│   ├── repository/       CardRepository, LoungeRepository, HistoryRepository
│   └── model/            Card, Lounge, Program, Trip, HistoryEntry (domain models)
├── ui/
│   ├── theme/
│   │   ├── Theme.kt      MaterialTheme setup, dark/light
│   │   ├── Color.kt      All colour tokens
│   │   ├── Type.kt       Typography scale
│   │   └── Shape.kt      Border radius tokens
│   ├── components/       Shared composables (LoungeCard, CreditCardVisual, AccessDots, etc.)
│   └── screens/
│       ├── home/         HomeScreen + HomeViewModel
│       ├── lounges/      LoungesScreen + LoungesViewModel
│       ├── lounge_detail/LoungeDetailScreen + LoungeDetailViewModel
│       ├── cards/        CardsScreen + CardsViewModel
│       ├── history/      HistoryScreen + HistoryViewModel
│       └── settings/     SettingsScreen + SettingsViewModel
├── navigation/           AppNavGraph.kt, Screen.kt (sealed class)
└── util/                 AccessChecker.kt, ThemeManager.kt
```

---

## Getting Started for Claude Code

1. Open `prototype/Lounge Control.html` in a browser to see and interact with the full design reference.
2. Read `PRODUCT_SPEC.md` for screen-by-screen layout and interaction specifications.
3. Read `DATA_MODEL.md` for Room entity definitions and business logic.
4. Import `design-tokens.json` or use `DESIGN_SYSTEM.md` for exact colour/spacing values.
5. The mock data in `prototype/lc-data.js` is the canonical data structure — use it to seed Room or write unit tests.
