# Rig & Anchor Specification (`anchor_manifest.json`)

All 14 attachment anchors are computed per frame in `CharacterRig.solve()` from normalized `(normX, normY)` bind poses on a `512x512` logical canvas and hierarchical bone parents (`root_bone`, `torso_bone`, `neck_bone`, `left_arm_bone`, `right_arm_bone`, `head_bone`, `leaf_sprout_bone`):

| Anchor ID | Norm X | Norm Y | Parent Bone |
| --- | --- | --- | --- |
| `ground_anchor` | 0.500 | 0.890 | `root_bone` |
| `aura_anchor` | 0.500 | 0.540 | `root_bone` |
| `back_anchor` | 0.275 | 0.590 | `torso_bone` |
| `body_anchor` | 0.515 | 0.690 | `torso_bone` |
| `neck_anchor` | 0.530 | 0.560 | `neck_bone` |
| `left_wing_anchor` | 0.340 | 0.620 | `left_arm_bone` |
| `right_wing_anchor` | 0.675 | 0.600 | `right_arm_bone` |
| `left_hand_anchor` | 0.210 | 0.680 | `left_arm_bone` |
| `right_hand_anchor` | 0.785 | 0.630 | `right_arm_bone` |
| `face_anchor` | 0.555 | 0.422 | `head_bone` |
| `forehead_anchor` | 0.525 | 0.285 | `head_bone` |
| `head_anchor` | 0.515 | 0.205 | `head_bone` |
| `leaf_anchor` | 0.435 | 0.205 | `leaf_sprout_bone` |
| `emote_anchor` | 0.800 | 0.180 | `head_bone` |
