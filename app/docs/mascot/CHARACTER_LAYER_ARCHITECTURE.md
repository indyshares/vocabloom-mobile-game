# Character Layer Architecture

## Deterministic Z-Order Stack (`CharacterLayerId`)
1. `GROUND_SHADOW` (`z = 0`)
2. `AURA_BACK` (`z = 10`)
3. `TRAIL_BACK` (`z = 20`)
4. `BACK_ACCESSORY` (`z = 30`) — Backpacks, wings, capes
5. `WINGS_BASE` (`z = 40`) — Used automatically when equipping sleeved outfits
6. `BODY_BASE` (`z = 50`) — `part_torso_head.png`, `part_feet.png`, expression overlay
7. `OUTFIT_BODY` (`z = 60`)
8. `BODY_ACCESSORY` (`z = 70`)
9. `ARMS_BASE` (`z = 80`) — Used when bare-chested, wearing `cos_outfit_001` poncho, or `INTEGRATED_CAPE`
10. `NECK_ACCESSORY` (`z = 90`) — Drawn above `OUTFIT_BODY` and `ARMS_BASE`
11. `HEAD_BASE` (`z = 100`) / `EYES_EYEBROWS_MOUTH` (`z = 110`)
12. `FACE_ACCESSORY` (`z = 120`)
13. `HEADWEAR` (`z = 130`) — `acc_head_leaf` anchors at `LEAF_ANCHOR`; hats/crowns anchor at `HEAD_ANCHOR`
14. `HANDHELD_OBJECT` (`z = 140`)
15. `AURA_FRONT` (`z = 150`) / `PARTICLES_AND_EMOTES` (`z = 160`)
