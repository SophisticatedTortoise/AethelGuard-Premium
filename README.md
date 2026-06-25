# AethelGuard Premium

**AethelGuard Premium** is the private Premium line of AethelGuard, focused on a stronger auth core, cleaner administration, safer configuration handling, and future web-panel readiness.

## Current Premium Build

- Version: `v0.2.1.2-runic`
- Category family: `Aegis` for category releases only
- Update track: `v0.2` Command Center
- Current feature: `v0.2.1.2` Premium GUI layout standard polish
- Codename: `Runic`
- Release JAR: `AethelGuard-v0.2.1.2-runic.jar`

## Highlights

- Password, PIN, captcha, 2FA, recovery, session, and diagnostics systems.
- Split configuration files:
  - `config.yml` for core auth/security behavior.
  - `gui.yml` for GUI visuals and interaction settings.
  - `sounds.yml` for sound presets.
- Config sync system restores missing keys and comments while preserving existing values.
- `config.yml` now uses real top-level auth categories for auth-flow, registration, password, PIN, captcha, 2FA, prompts, timeout, restrictions, allowed commands, and wrong-password settings.
- PIN GUI config migration now also recovers misplaced `pin-gui` settings from `config.yml` into `gui.yml`.
- Messages and security question files sync missing template keys for every existing language file.
- PIN policy is fixed to 4 digits for the current PIN GUI template.
- Admin customization keys cover prompt timing, captcha generation, recovery behavior, 2FA timing/QR details, timeout clamps, and safe PIN GUI behavior/material settings.
- Admin repair tools for PIN and auth mode recovery.
- Personal account security center with authentication method selection, password management, PIN management, 2FA management and read-only account details.
- Compact 3x3 2FA management GUI with protected setup and disable code input flows.
- 27-slot Recovery Management GUI with protected security-question input, recovery-method selection and backup-code regeneration controls.
- Config layout correction logs can be disabled entirely or switched between concise counts and detailed moved-key lists.
- Refresh buttons can briefly recolor GUI filler backgrounds globally or per screen so players can see that data was refreshed.
- Session / Auto Login Management provides a 27-slot player GUI for preference changes, remaining-time display and session revocation.
- Account Security GUIs temporarily hide player inventory contents with crash-safe disk snapshots and safe restoration.
- PIN-only accounts can securely create their first password after keypad or protected-chat PIN verification.
- Staff can open a 5x9 Admin Control Center shell with `/aethelguard` or `/aethelguard admin`.
- Admin Control Center feature tiles show their planned Command Center versions until their implementation stages arrive.
- GUI click warnings can now be shown directly on background filler items, with optional chat suppression while visible.
- Main and sub GUI navigation now follows the Premium bottom-control-row layout standard with a filler breathing row.
- Console style follows Premium rules: warning logs are green, normal logs are purple, and the prefix has its own accent color.

## Premium Release Rules

Premium releases follow `vX.X.X.X` versioning.

- First `X`: milestone.
- Second `X`: category update.
- Third `X`: ara update.
- Fourth `X`: small fixes or extra ideas after the current ara update.

Checked category releases use the **Aegis** family and omit the trailing `.0.0` in release names, for example `AethelGuard-v0.1-aegis.jar`. Ara updates do not use the old `-dev` tag and instead carry a codename such as `AethelGuard-v0.1.1-runic.jar`. If the final version segment is `0`, it is omitted from the public tag, file name, and changelog name.

Builds are taken only after bug-check, config check, messages check, console language/style check, version update, and changelog preparation.
Each package build also archives that build's non-cumulative change list under `jars/changelogs` beside the local JAR archive structure.

## Installation

1. Download the release JAR from the private GitHub Releases page.
2. Put the JAR into the server `plugins` folder.
3. Start the server once.
4. Configure `plugins/AethelGuard/config.yml`, `gui.yml`, `sounds.yml`, message files, and security question files.
5. Use `/aethelguard reload` after safe runtime config edits.

Some database and core auth changes may still require a full server restart.
