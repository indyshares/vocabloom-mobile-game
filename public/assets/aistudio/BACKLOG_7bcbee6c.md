# Product Backlog — English Flashcard
**Version:** 1.3  
**Planning note:** Milestones are implementation groupings for the complete product. They do not define an MVP or remove approved product scope.

## Priority definitions
- **P0:** Required for a reliable complete product.
- **P1:** Important product capability.
- **P2:** Optional enhancement within the approved scope.

## Milestone 1 — Foundation and Android project
| ID | Task | Priority |
|---|---|---:|
| EF-001 | Create Native Android project using Kotlin and Jetpack Compose | P0 |
| EF-002 | Configure Gradle, build variants, and dependency conventions | P0 |
| EF-003 | Establish MVVM + Clean Architecture modules/packages | P0 |
| EF-004 | Configure Hilt dependency injection | P0 |
| EF-005 | Configure navigation and app-wide UI state | P0 |
| EF-006 | Establish Material 3 theme tokens and typography | P1 |
| EF-007 | Configure lint, formatting, and static analysis | P1 |
| EF-008 | Configure unit and Compose UI test infrastructure | P0 |
| EF-009 | Document Google AI Studio to Android Studio development workflow | P1 |

## Milestone 2 — Game shell and onboarding
| ID | Task | Priority |
|---|---|---:|
| EF-010 | Create first-launch welcome flow | P1 |
| EF-011 | Create local guest profile | P0 |
| EF-012 | Build Game Menu home screen | P0 |
| EF-013 | Add prominent Play action | P0 |
| EF-014 | Add navigation to Flashcards, Quiz, Pronunciation, Review | P0 |
| EF-015 | Add Progress, Collection, Updates, and Settings entry points | P1 |
| EF-016 | Implement Light / Dark / System themes | P1 |
| EF-017 | Add accessible loading, empty, and error states | P1 |

## Milestone 3 — Local data foundation
| ID | Task | Priority |
|---|---|---:|
| EF-018 | Define Room entities for vocabulary | P0 |
| EF-019 | Define DAOs and repository implementations | P0 |
| EF-020 | Define local player and progress entities | P0 |
| EF-021 | Define Room database and migration strategy | P0 |
| EF-022 | Add migration tests | P0 |
| EF-023 | Configure DataStore preferences | P0 |
| EF-024 | Add local search and indexed vocabulary queries | P1 |
| EF-025 | Add stable cloud-to-local content ID mapping | P0 |

## Milestone 4 — Vocabulary content model
| ID | Task | Priority |
|---|---|---:|
| EF-026 | Define Headword and Word Entry domain models | P0 |
| EF-027 | Support multiple POS-specific Word Entries per headword | P0 |
| EF-028 | Implement meanings and ordered senses | P0 |
| EF-029 | Implement IPA and Thai pronunciation guide fields | P0 |
| EF-030 | Implement syllable and stress representation | P1 |
| EF-031 | Implement examples, translations, and highlights | P0 |
| EF-032 | Implement UK / US pronunciation metadata | P0 |
| EF-033 | Implement CEFR classification metadata | P0 |
| EF-034 | Implement verified Oxford 3000 / 5000 classification metadata | P0 |
| EF-035 | Implement content source and license provenance | P0 |

## Milestone 5 — Flashcard gameplay
| ID | Task | Priority |
|---|---|---:|
| EF-036 | Build flashcard component and states | P0 |
| EF-037 | Show only headword and POS on front | P0 |
| EF-038 | Implement PICK reveal interaction | P0 |
| EF-039 | Display IPA, meanings, examples, translation, syllables, and stress | P0 |
| EF-040 | Add audio playback controls | P0 |
| EF-041 | Add UK / US accent selection where available | P1 |
| EF-042 | Add next / previous / session navigation | P0 |
| EF-043 | Add favorite action | P1 |
| EF-044 | Add flashcard UI tests | P0 |

## Milestone 6 — Learning modes
| ID | Task | Priority |
|---|---|---:|
| EF-045 | Implement Flashcards mode flow | P0 |
| EF-046 | Define quiz question model and supported question types | P0 |
| EF-047 | Implement Quiz mode | P0 |
| EF-048 | Implement answer feedback and session summary | P0 |
| EF-049 | Implement Pronunciation mode | P1 |
| EF-050 | Implement Review mode | P0 |
| EF-051 | Add session configuration and selection filters | P1 |
| EF-052 | Add mode-level tests | P0 |

## Milestone 7 — SRS and learning logic
| ID | Task | Priority |
|---|---|---:|
| EF-053 | Define review rating scale and semantics | P0 |
| EF-054 | Implement SRS scheduling algorithm | P0 |
| EF-055 | Persist due dates and review state locally | P0 |
| EF-056 | Implement due-review query | P0 |
| EF-057 | Preserve review state through dataset updates | P0 |
| EF-058 | Test edge cases including lapse and overdue reviews | P0 |

## Milestone 8 — Gamification and personal progress
| ID | Task | Priority |
|---|---|---:|
| EF-059 | Define XP rules and event types | P1 |
| EF-060 | Implement XP and level progression | P1 |
| EF-061 | Implement daily streak calculation | P1 |
| EF-062 | Implement daily quest definitions and progress | P1 |
| EF-063 | Implement achievement conditions and unlock state | P1 |
| EF-064 | Implement collection system | P1 |
| EF-065 | Implement favorites screen | P1 |
| EF-066 | Implement personal learning statistics | P1 |
| EF-067 | Add progress UI and visual feedback | P1 |
| EF-068 | Verify all progression is local-only | P0 |
| EF-069 | Confirm there are no ranking, leaderboard, or multiplayer surfaces | P0 |

## Milestone 9 — Supabase content backend
| ID | Task | Priority |
|---|---|---:|
| EF-070 | Create Supabase development and production projects | P0 |
| EF-071 | Implement PostgreSQL content schema | P0 |
| EF-072 | Implement published content views / read policies | P0 |
| EF-073 | Configure RLS for all exposed tables | P0 |
| EF-074 | Create Supabase Storage buckets and access policies | P0 |
| EF-075 | Define dataset release and manifest schema | P0 |
| EF-076 | Implement Android Supabase data source | P0 |
| EF-077 | Confirm no service-role key is included in APK | P0 |

## Milestone 10 — Content import and publishing pipeline
| ID | Task | Priority |
|---|---|---:|
| EF-078 | Define canonical JSON / CSV import format | P0 |
| EF-079 | Build bulk import script | P0 |
| EF-080 | Build normalization and duplicate detection | P0 |
| EF-081 | Build AI enrichment suggestion workflow | P1 |
| EF-082 | Ensure AI suggestions cannot auto-publish | P0 |
| EF-083 | Build schema and content validation script | P0 |
| EF-084 | Build human review report/export | P1 |
| EF-085 | Add explicit approval step | P0 |
| EF-086 | Build dataset package generator | P0 |
| EF-087 | Generate SHA-256 checksum and release manifest | P0 |
| EF-088 | Build controlled publish script | P0 |
| EF-089 | Document Oxford source verification and licensing workflow | P0 |

## Milestone 11 — Offline dataset and update manager
| ID | Task | Priority |
|---|---|---:|
| EF-090 | Implement initial dataset download | P0 |
| EF-091 | Implement dataset package verification | P0 |
| EF-092 | Implement staging import and safe activation | P0 |
| EF-093 | Implement rollback / retain previous dataset | P0 |
| EF-094 | Implement manifest version check | P0 |
| EF-095 | Build in-app Updates screen | P1 |
| EF-096 | Implement download progress and failure recovery | P0 |
| EF-097 | Implement Wi-Fi-only preference | P1 |
| EF-098 | Implement WorkManager background check/download | P1 |
| EF-099 | Implement optional FCM update notification | P2 |
| EF-100 | Test learning with network disabled | P0 |

## Milestone 12 — Settings, storage, backup, restore
| ID | Task | Priority |
|---|---|---:|
| EF-101 | Implement theme settings | P1 |
| EF-102 | Implement sound and audio preferences | P1 |
| EF-103 | Implement preferred pronunciation accent | P1 |
| EF-104 | Implement notification preferences and permission flow | P1 |
| EF-105 | Implement update behavior preferences | P1 |
| EF-106 | Implement storage usage view and media cleanup | P1 |
| EF-107 | Show app and dataset version information | P1 |
| EF-108 | Define versioned JSON backup format | P0 |
| EF-109 | Implement backup export | P0 |
| EF-110 | Implement backup validation and restore | P0 |
| EF-111 | Test malformed backup and restore recovery | P0 |

## Milestone 13 — Quality, release, and maintenance
| ID | Task | Priority |
|---|---|---:|
| EF-112 | Run full unit test suite | P0 |
| EF-113 | Run Compose UI and navigation tests | P0 |
| EF-114 | Run Room migration tests across supported versions | P0 |
| EF-115 | Run offline / reconnect / update failure tests | P0 |
| EF-116 | Run backup and restore round-trip tests | P0 |
| EF-117 | Review privacy, RLS, and secret handling | P0 |
| EF-118 | Test on representative physical Android devices | P0 |
| EF-119 | Optimize startup, memory, database queries, and media handling | P1 |
| EF-120 | Prepare signed release build and installation guide | P0 |
| EF-121 | Prepare user guide and troubleshooting documentation | P1 |
| EF-122 | Establish dataset release and app maintenance procedures | P1 |

## Cross-cutting definition of done
A backlog item is complete when:
- Its acceptance criteria are met.
- Relevant automated tests pass.
- Error, loading, and empty states are handled where applicable.
- Offline behavior is considered.
- Privacy and security boundaries are preserved.
- Documentation is updated.
- No implementation introduces player ranking, multiplayer, accounts, or cloud progress sync.
