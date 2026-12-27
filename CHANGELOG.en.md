# Changelog — Active Frames (English)

Notable changes, newest first. Active Frames is a standalone recreation of
BlackBerry OS10's "Active Frames": tiles of the most recently used apps on the
home screen, showing the content of the latest notification and a red star for
anything new.

The German changelog [CHANGELOG.md](CHANGELOG.md) is the primary one (it is
also shown inside the app) and contains all older entries.

## 0.33.3
- Fixed: **Tiles no longer jump around.** Some apps briefly flash into the
  foreground for a fraction of a second without any user action (e.g. the
  companion app of a keyboard case on every USB reconnect). Such flashes were
  treated as "just opened", jumped to the front every few minutes and shifted
  the other tiles. An app now only counts as used once it has been visible for
  about one second (accessibility service) or one and a half seconds (usage
  stats).

## 0.33.2
- Fixed: **Tapping a tile opens the app again.** Since an Android update
  (newer Android versions block starting apps from the background), tapping a
  tile did nothing. The tile tap now launches via an invisible foreground
  trampoline activity instead of a background broadcast.

## 0.33.1
- Improved: The "permission missing" notification is now bilingual
  (German/English, follows the system language).

For older entries see the German [CHANGELOG.md](CHANGELOG.md).
