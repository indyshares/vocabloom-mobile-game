# Character Dressing Room UX (`MascotDressingRoomScreen`)

Replaces the legacy circular avatar preview with a full-body interactive Dressing Room (`MascotStageMode.FULL_BODY_STAGE`):
- **Adaptive Illustrated Room Backdrops**: `img_dressing_room_light` (daylight study) and `img_dressing_room_dark` (evening lamp glow).
- **Zero Circular Clipping**: Mascot stands full-body on the floor rug with an articulated ground contact shadow.
- **Interactive Hotspots**:
  - Wardrobe (left) -> filters `EquipmentSlot.OUTFIT`.
  - Shelves (right) -> filters `EquipmentSlot.HEADWEAR`.
  - Mirror chip -> toggles smooth spring-animated close-up zoom (`1.28x`) vs Full-Body view.
  - Starter Look chip -> quick reset to starter leaf + scarf + backpack.
  - Tap Mascot -> plays greeting sound + joyful `WAVE` animation.
- **Controls & Discovery**: Save Look, Restore Prev, Reset, Randomize, 19 Pose chips, Rank Titles, Search field, Rarity filters, Owned-Only vs Try-All Preview mode, and Try-On Buy CTA banner.
