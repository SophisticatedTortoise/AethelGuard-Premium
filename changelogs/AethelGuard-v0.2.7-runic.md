## AethelGuard Premium v0.2.7-runic

Small but important Player Search safety update: this release adds the Account Unregister action to the Premium admin GUI flow. It is designed as a deliberate, double-confirmed action so staff can remove an account without relying on commands, while still avoiding accidental deletes. 🛡️

### ✨ What changed

- Added a new `Unregister Account` action inside the Player Search selected-player screen.
- Added a dedicated Account Unregister GUI with target account details, security summary and danger-zone warning.
- Added a second confirmation GUI before deletion.
- Added protected chat input that requires the admin to type the target player name exactly before the account is deleted.
- Added self-protection in the GUI so staff cannot unregister their own account from this flow.
- Added configurable materials for the new unregister GUI items in `gui.yml`.
- Added full English and Turkish message keys for every new screen, warning, success and failure state.

### 🔧 Technical details

- The GUI action uses the central AethelGuard account deletion helper instead of duplicating storage logic in the GUI.
- Local YAML accounts are deleted from the user store and the local user index is rebuilt after a successful delete.
- MySQL-backed accounts are deleted from the configured auth table when database storage is enabled.
- Runtime auth state is cleared after deletion, including login/session/captcha/2FA/security-question state.
- If the target player is online, they are kicked with the existing admin unregister kick message after the account record is removed.
- Protected chat input follows the existing Player Search chat-input settings for timeout, command blocking and chat hiding.

### ✅ Stability note

This version has passed code review/build checks, but it still needs manual in-game verification for the new GUI screens and protected exact-name unregister flow. Latest stable remains `v0.2-aegis` until you confirm the runic update in-game.

### 📦 Assets

- `AethelGuard-v0.2.7-runic.jar`
- `AethelGuard-v0.2.7-runic-changelog.md`
