# VOCABLOOM Mascot Asset Integration Guide

## 1. Runtime Rendering (`VocabloomAnimatedMascot`)
Any screen displaying the mascot should invoke:
```kotlin
VocabloomAnimatedMascot(
    animationState = MascotAnimationState.IDLE,
    equippedCosmetics = equippedMap,
    motionQuality = settings.motionQuality,
    size = 84.dp,
    listenToReactionBus = true,
    onTap = { /* optional greeting audio */ }
)
```
- **Canonical Starter Optimization**: When `OUTFIT == null`, `NECK == acc_neck_001`, and `BACK == acc_back_001`, the renderer displays the full artist-drawn packed sprite sheets (`anim_idle_4x3.png` / `anim_reactions_4x3.png`) while still drawing equipped `AURA`, `TRAIL`, `HEADWEAR`, `FACE`, `BODY_ACCESSORY`, `HANDHELD`, and `EMOTE` overlays anchored via `CharacterRig.solve(...)`.
- **Custom Loadout Mode**: Whenever any custom outfit is equipped or starter scarf/backpack is changed/removed, the renderer composes `base_clean.png` + `part_leaf.png` (respecting occlusion) + the sorted `RenderLayerEntry` PNG/vector stack.

## 2. Connecting Learning & Progression Reactions
Trigger mascot reactions cleanly from ViewModels using `MascotReactionBus`:
```kotlin
MascotReactionBus.emit(MascotAnimationState.CORRECT, "quiz_answer")
```
Active learning screens (`FlashcardsScreen`, `QuizScreen`, `ReviewScreen`, `PronunciationScreen`) enable `listenToReactionBus = true` so `CharacterAnimationEngine` handles priority interruptions and returns smoothly to the screen's base pose once the clip expires.

## 3. Offline & Update-Ready Asset Resolution
`CharacterAssetCache.getInstance(context)` checks downloaded Source Game modules (`filesDir/source_game/<module>/active/<path>`) before reading bundled `assets/source_game/<path>`. Source Game packages (`source_game_core`, `source_game_cosmetics`, `source_game_animations`, `source_game_effects`, `source_game_scenes`) can therefore be updated independently without losing local offline availability.
