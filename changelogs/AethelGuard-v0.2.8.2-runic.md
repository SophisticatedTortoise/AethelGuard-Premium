## AethelGuard Premium v0.2.8.2-runic

Small but important live-test bugfix. This patch fixes the wrong-password warning path so failed login attempts show the player message normally instead of throwing a MiniMessage parsing exception. It also finishes the missing-setting log cleanup started in `v0.2.8.1-runic`. 🛠️

### ✨ What changed

- Fixed wrong-password chat feedback not appearing after an incorrect `/login` password.
- Removed the MiniMessage parsing exception caused by mixing a legacy-colored prefix with MiniMessage text.
- Routed the wrong-password message through the standard AethelGuard message sender.
- Removed the old one-by-one `Missing config key: ...` warning from config default sync.
- Kept missing config additions controlled by the new summary/detail console logging keys.

### 🔧 Technical details

- `AuthCommand` now sends `messages.wrong-password` through `plugin.sendMessage(...)` with placeholders.
- The old manual `MiniMessage.deserialize(...)` call for the already-prefixed wrong-password string was removed.
- Config default sync no longer prints a separate warning per missing key; it now relies on the unified missing-setting summary/detail log helper.

### ✅ Stability note

This version has passed code review/build checks. Please retest wrong password attempts in-game and confirm that the player receives the remaining-attempt message without a console stacktrace.

### 📦 Assets

- `AethelGuard-v0.2.8.2-runic.jar`
- `AethelGuard-v0.2.8.2-runic-changelog.md`
