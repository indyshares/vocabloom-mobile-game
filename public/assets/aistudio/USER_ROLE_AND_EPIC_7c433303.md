# User Roles and Epics — English Flashcard
**Version:** 1.3

## 1. User roles
### Player
The only in-app end-user role. A player uses the application as a local guest without registration or login.

Capabilities:
- Start learning immediately.
- Use downloaded content offline.
- Play Flashcards, Quiz, Pronunciation, and Review.
- Maintain local XP, levels, streaks, quests, achievements, favorites, collections, and statistics.
- Configure settings.
- Export and restore local backup.
- Check and install vocabulary updates.

### Content operator
An operational role outside the player application. Uses Supabase Dashboard and scripts to maintain content.

Capabilities:
- Import source data.
- Generate AI enrichment suggestions.
- Validate records.
- Review and approve content.
- Build dataset packages.
- Publish releases and media.

### Content reviewer
A person responsible for checking accuracy, provenance, translations, examples, pronunciation, classifications, and licensing. May be the same person as the content operator.

## 2. Explicitly absent roles
- No registered user role.
- No administrator role inside a custom Admin Dashboard.
- No moderator for player-generated content.
- No friend or competitor role.
- No multiplayer host or participant.

## 3. Epics
### EP-01 — Immediate Play
As a player, I want to open the game and start without registration so that I can learn immediately.

### EP-02 — Game Menu
As a player, I want a friendly game menu so that I can quickly choose what to do.

### EP-03 — Flashcard Learning
As a player, I want to reveal a word's information only when I press PICK so that I can test recall before seeing the answer.

### EP-04 — Linguistic Detail
As a player, I want IPA, meanings, examples, translations, syllables, stress, and audio so that I understand each word entry.

### EP-05 — POS-specific Vocabulary
As a player, I want different parts of speech to be separate entries so that each form can be learned and reviewed accurately.

### EP-06 — Quiz
As a player, I want quiz practice and immediate feedback so that I can test my understanding.

### EP-07 — Pronunciation
As a player, I want UK and US audio options so that I can hear supported pronunciation variants.

### EP-08 — Spaced Repetition
As a player, I want to rate how well I remembered a word so that the app can schedule future reviews.

### EP-09 — Personal Progress
As a player, I want XP, levels, streaks, quests, achievements, and statistics so that I can see my own improvement.

### EP-10 — Favorites and Collection
As a player, I want to save words and organize a personal collection for later practice.

### EP-11 — Offline Learning
As a player, I want downloaded vocabulary to remain available offline so that I can learn without an internet connection.

### EP-12 — Dataset Updates
As a player, I want to see and install new vocabulary releases so that my offline library can stay current.

### EP-13 — Settings and Storage
As a player, I want to control theme, sound, accent, notifications, downloads, and storage.

### EP-14 — Backup and Restore
As a player, I want to export and restore my local progress so that I can manually preserve it.

### EP-15 — Content Pipeline
As a content operator, I want scripts to import, enrich, validate, review, package, and publish vocabulary without a custom Admin Dashboard.

### EP-16 — Content Trust
As a reviewer, I want sources, licensing, and approval status recorded so that unverified or unauthorized content is not published.

## 4. Product-wide restrictions
All epics must preserve:
- Single-player gameplay.
- No multiplayer or PvP.
- No ranking or leaderboard.
- No player accounts or cloud save.
- Local-only player progress.
- Human approval before content publication.
