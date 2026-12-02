# VOCABLOOM — Design System (`DESIGN_SYSTEM.md`)

**Implementation Packages:**
- Tokens & Theme: `com.example.ui.theme` (`Color.kt`, `ClayTokens.kt`, `Theme.kt`, `Type.kt`)
- Unified Design System Components: `com.example.ui.components.designsystem` (`App*` composables) wrapping and unifying `com.example.ui.components.clay.*`

---

## 1. Typography System (`Type.kt`)
- **Display / Headings:** `FredokaFontFamily` (`res/font/fredoka.ttf`) — rounded, friendly game hierarchy.
- **Body / UI / Thai Labels:** `NunitoFontFamily` (`res/font/nunito.ttf`, system Thai fallback on Android for crisp Thai diacritics & tone marks).
- **Numeric / Stats:** `JetBrainsMonoFontFamily` (`res/font/jetbrains_mono.ttf`) — tabular alignment for XP, streaks, coins, percentages.
- **Phonetics (IPA):** `IpaFontFamily` (`res/font/dejavu_sans_ipa.ttf`, `dejavu_sans_ipa_bold.ttf`) — accurate glyph coverage for `/θ/`, `/ð/`, `/ʃ/`, `/ŋ/`, `/ɪ/`, `/ə/`, `/æ/`.

## 2. Spacing, Radii & Elevation Tokens (`ClayTokens.kt`)
- **Spacing (`ClaySpacing` / `AppSpacing`):** `4.dp` (`xxs`), `8.dp` (`xs`), `12.dp` (`sm`), `16.dp` (`md`), `20.dp` (`lg`), `24.dp` (`xl`), `32.dp` (`xxl`).
- **Radii (`ClayRadius` / `AppRadius`):** Cards `22.dp`–`28.dp`, Buttons `18.dp`, Chips/Pills `50%`, Dialogs `28.dp`.
- **Clay Depth:** Soft top highlight border (`1.dp`–`1.5.dp`) + grounded bottom shadow lip (`3.dp`–`6.dp`) with tactile press-down animation (`ClayMotion`), automatically simplified under `GraphicsProfile.COMPATIBILITY`.

## 3. Core `App*` Component Catalog
| Component | Purpose | Touch Target / A11y |
|---|---|---|
| `AppButton` | Primary, Secondary, Success, Accent, Outline, Ghost tactile clay CTA | `minHeight >= 48.dp` |
| `AppIconButton` | Circular/squircle icon control with semantic border & ripple | `minSize = 48.dp`, non-null `contentDescription` |
| `AppCard` / `AppElevatedCard` | Standard & hero container with warm border & optional shadow lip | Supports `testTag`, click semantics |
| `AppDialog` / `AppBottomSheet` | Modal confirmation & node/item detail sheets | Bounded width `<= 560.dp`, dismissible |
| `AppTopBar` | Back navigation, screen title, optional coin/action slot | `48.dp` back hit area |
| `AppBottomNavigation` | Adaptive 5-tab `NavigationBar` (`Compact`/`Medium`) & `NavigationRail` (`Expanded >= 680.dp`) | Clear active indicator + badges |
| `AppProgressBar` / `AppCircularProgress` | Soft 3D rounded track + animated fill respecting `MotionQuality` | `height >= 8.dp` |
| `AppBadge` / `AppChip` | Status (`แนะนำ`, `Owned`, `Equipped`, `Locked`), CEFR, POS, filter pills | Min `32.dp` visual, `48.dp` touch padding |
| `AppTextField` | Warm rounded search & deck name inputs | High-contrast placeholder & clear button |
| `AppSegmentedControl` | Accent / Theme / Language / Mode segmented switchers | `minHeight = 44.dp` |
| `AppLoadingIndicator` / `AppEmptyState` / `AppErrorState` | Unified state placeholders with mascot illustration | Clear retry CTA |
| `AppMascot` | Semantic wrapper over `VocabloomAnimatedMascot` | Supports `FULL_BODY_STAGE` & `CIRCULAR_BADGE` |
| `AppRewardPopup` / `AppQuestCard` / `AppAchievementCard` / `AppItemCard` / `AppAvatarPreview` | Gamification & Wardrobe cards shared across Home, Play, Progress, Profile, Shop | Consistent `testTag` naming |
