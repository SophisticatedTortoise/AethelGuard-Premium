## AethelGuard Premium v0.2.4-runic

This update turns the selected-player session section into a real admin action panel, giving staff a safer way to review and control auth sessions from inside the GUI. 🧭

## ✨ What changed

- Added a new Session Actions GUI for the selected player flow.
- Staff can now review session system settings, the target's stored session, online/auth state and auto-login preference in one panel.
- Added a confirmed Clear Session action for removing a target player's stored auth session.
- Added a confirmed Force Unlogin action for sending an online authenticated player back to the login flow.
- The Admin Control Center Session Management shortcut now opens the player selection flow instead of showing a future-version notice.

## 🛠️ Technical details

- Reused the existing in-memory auth session API for session lookup, remaining time, clear and force-unlogin behavior.
- Added a dedicated confirmation screen before either destructive session action runs.
- Added safe GUI material customization keys for the new session panel and confirmation buttons.
- Added matching English and Turkish message keys for every new session status, warning and result message.
- Kept actions target-scoped through Player Search to avoid accidental global session changes.

## ✅ Stability

This build has not been fully player-tested yet. The latest confirmed Premium stable version remains `AethelGuard Premium v0.2-aegis`.

## 📦 Assets

- `AethelGuard-v0.2.4-runic.jar`
- `AethelGuard-v0.2.4-runic-changelog.md`
