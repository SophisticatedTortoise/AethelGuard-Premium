## AethelGuard Premium v0.2.2-runic

This Runic update opens the real Player Search path inside the Admin Control Center. Staff can now search for online, registered, and cached offline players through a GUI keyboard, see live player-head results after a short query, and select a target player for the upcoming Command Center actions. 🔎

## ✨ What changed

- Activated the Player Search button in the Admin Control Center.
- Added a 6x9 GUI keyboard search screen with clickable `A-Z` and `_` keys.
- Added live player-head results after the configured minimum search length.
- Added a full paginated search results screen for larger result sets.
- Added a Selected Player entry screen with target details and placeholders for upcoming roadmap actions.
- Added protected chat search as an optional fallback from the keyboard screen.
- Kept admin inventory hidden across Admin Control Center and Player Search GUI handoffs.

## 🛠️ Technical details

- Search sources are limited to player/account data: online players, AethelGuard known account names, and the Bukkit offline player cache.
- World entities, mobs, armor stands, pets, and generic entity UUIDs are not scanned.
- Duplicate matches are merged by UUID when possible, then by player name.
- Result ordering prioritizes online players, registered AethelGuard accounts, prefix matches, and then alphabetical order.
- Added GUI settings for live-search length, input length, result limits, offline-cache scanning, materials, and protected chat input behavior.
- Added EN/TR message keys for every new visible Player Search GUI label, lore line, warning, and chat-input prompt.
- Updated config validation and diagnostics so new Player Search GUI material keys are auto-synced and checked.
- Updated the Premium roadmap entry for `v0.2.2.0`.

## ✅ Stability

This build has not been fully player-tested yet. The latest confirmed Premium stable version remains `AethelGuard Premium v0.2-aegis`.

## 📦 Assets

- `AethelGuard-v0.2.2-runic.jar`
- `AethelGuard-v0.2.2-runic-changelog.md`
