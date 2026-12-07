# PebbleShift

Offline-first Android habit and task tracker. The Gradle 8.9 wrapper is included. This revision has not been built or device-tested.

## Structure
- `data/Database.kt`: Room entities, DAOs and version 2 database; the v1→v2 migration adds an archived flag.
- `data/Repository.kt`: IO data operations.
- `ui/HabitViewModel.kt`: reactive stats, schedule-aware streaks, and achievement calculations on a background dispatcher.
- `ui/Screens.kt` and `ui/Components.kt`: habits, tasks, stats and shared components.
- `ui/Profile.kt`: local settings, milestones and transactional JSON backup/restore.
- `reminders/Reminders.kt`: local alarms and notifications.

## Metric definitions
Only active habits count in the Stats overview, per-habit breakdown and achievement badges. Completion rate is completed scheduled habit-days divided by scheduled habit-days through today. Charts show seven individual days or six five-day blocks. A block with no scheduled habits displays 0%. Current and best streak cards show the highest individual habit streak. A streak counts consecutive scheduled occurrences; a pending today doesn't break it until the day passes. The Never Miss Twice indicator considers consecutive days with at least one scheduled habit where not all were completed; it resets when a scheduled day is fully completed.

Achievements are calculated from the current active-habit history, not permanent awards. Edits, archiving and deletion can change badges. A perfect week requires at least seven calendar days of history, at least one scheduled occurrence in the last seven days, and completion of every occurrence in that period. Schedule edits currently apply retroactively. Archived habits and their history remain available for restoration, but are excluded from the statistics and milestones until restored.

## Limitations
Daily progress reminders and achievement notifications are not implemented. Account/cloud features are not included. JSON restore (format v2) replaces existing habit, task, and profile/settings data while remaining compatible with older v1 backups. Exact alarms and notifications are controlled by Android and can be delayed.

## Typography
Plus Jakarta Sans is bundled locally in four static weights for offline use. The font is licensed under the SIL Open Font License; see `licenses/PlusJakartaSans-OFL.txt`. Android supplies fallback glyphs and native date/time pickers use the system font. Text sizes use scalable `sp` units.
