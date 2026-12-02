# VOCABLOOM — Color & Theme Specification (`COLOR_AND_THEME_SPEC.md`)

**Theme Modes Supported:** `ThemeMode.SYSTEM`, `ThemeMode.LIGHT`, `ThemeMode.DARK` (persisted via `SettingsDataStore`).  
**Design Rule:** Every Composable reads semantic tokens from `AppTheme.colors` / `ClayTheme.colors` or `MaterialTheme.colorScheme` — never hardcoded hex colors inside feature screens.

---

## 1. Semantic Palette Table

| Semantic Token | Light Theme | Dark Theme (Warm Plum-Charcoal) | Role |
|---|---|---|---|
| `background` | `#FFF8EF` | `#29232A` | Primary screen backdrop |
| `backgroundSecondary` | `#FFF1DF` | `#312832` | Subtle grouped backdrop / strips |
| `surface` | `#FFFFFF` | `#39313A` | Standard cards, lists, inputs |
| `surfaceSecondary` | `#FFF4E4` | `#453A42` | Muted tracks, secondary containers |
| `surfaceElevated` | `#FFFCF6` | `#4E424A` | Hero cards, dialogs, bottom sheets |
| `primary` | `#F5A044` | `#F5A044` | Main VOCABLOOM warm chicken orange CTAs |
| `primaryPressed` | `#D97736` | `#D97736` | Tactile bottom lip & pressed state |
| `primaryContainer` | `#FFE0B2` | `#5C3B1E` | Selected chips, highlights, soft badges |
| `onPrimary` | `#FFFFFF` | `#FFFFFF` | Text/icons on primary fill |
| `onPrimaryContainer` | `#49372F` | `#FFD49A` | Text/icons on primary container |
| `secondary` | `#E99B78` | `#E99B78` | Coral terracotta warm secondary accent |
| `secondaryPressed` | `#C97A57` | `#C97A57` | Secondary shadow lip |
| `secondaryContainer` | `#FDE5D8` | `#573831` | Secondary soft card/pill tint |
| `accent` | `#F3C75B` | `#F3C75B` | Coins, stars, chests, mastery highlights |
| `success` | `#55B987` | `#55B987` | Correct answers, `"แนะนำ"` badge, unlocked nodes |
| `successContainer` | `#DEF5E8` | `#234B39` | Success banner/badge fill |
| `warning` | `#E9AD4F` | `#E9AD4F` | Streaks, due reviews, caution alerts |
| `warningContainer` | `#FFF0CF` | `#574221` | Warning banner/badge fill |
| `error` | `#E56F62` | `#E56F62` | Wrong answers, destructive actions |
| `errorContainer` | `#FDE3DF` | `#5B2C28` | Error feedback surface |
| `textPrimary` | `#49372F` | `#FFF4E8` | Primary headings & readable copy |
| `textSecondary` | `#8D776B` | `#D1BEB4` | Subtitles, metadata, captions |
| `border` | `#F0E1D3` | `#544650` | Card outlines & soft clay divider lips |
| `shadow` | `#D9C2AE` | `#1C171D` | Subtle bottom elevation drop shadow |

## 2. Contrast & Accessibility Notes
- Light `textPrimary` (`#49372F`) on `background` (`#FFF8EF`) achieves > 10:1 contrast; on `surface` (`#FFFFFF`) achieves > 11:1 contrast.
- Dark `textPrimary` (`#FFF4E8`) on `background` (`#29232A`) and `surface` (`#39313A`) achieves > 10:1 contrast while eliminating harsh `#000000` OLED smearing or pure white inversion.
- Dark theme never swaps light cards directly to stark black: elevated cards progressively step warmer (`#39313A` -> `#453A42` -> `#4E424A`) to preserve clay depth.
