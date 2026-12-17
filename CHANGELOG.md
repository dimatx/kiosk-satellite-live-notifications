# Changelog

## 0.1.15

- README rewritten for clarity.

## 0.1.14

- Redrawn plugin icon.

## 0.1.13

- Docs and copy cleanup for consistency. Settings text and docs are shorter;
  saved settings and behavior are unchanged.

## 0.1.12

- Simplify settings labels and help, and clarify that the default screensaver
  notification style follows the overlay style, not the stock screensaver.
  Saved settings and behavior are unchanged.

## 0.1.11

- Dashboard cards keep their Home Assistant sources while a card is placed on any
  of the kiosk's dashboards, not only while one is on screen, as the plugin SDK
  now advises: a card under the screensaver or with the screen off is current the
  moment the kiosk wakes instead of showing nothing until its sources return.
  Sources stop a minute after the last card is removed.

## 0.1.10

- Add per-notification **Show state**, on by default. Turning it off shows the
  friendly name/custom label once in the main status styling, in overlays and
  dashboard cards, without changing source rules, progress or live rotation.
- Require KS **2026.12.18+**, the first released host with the higher list-row
  field limit needed by this seventeenth field
  ([upstream fix](https://github.com/jxlarrea/kiosk-satellite/issues/1925)).
- Make native-dashboard cards automatic; remove **Enable dashboard card**.
  Showing a card starts its live feed, hiding the last one pauses card-only
  sources/rotation and clears stale data, and returning cards refresh. The
  independent **Show overlay** setting and shared live selection are preserved.
  Previous saved card-enable choices no longer gate cards.
- Use KS's `getCardState` and `dashboard.cards` APIs (introduced in 2026.12.8). Subscribe
  before the first read, reject stale replies, and report invalid/missing API
  state rather than keeping an always-on fallback. Release 0.1.9 remains the
  manual-switch option for KS 2026.12.3–2026.12.17.
- Shorten the card-picker description to **Live updates, one at a time.**
- Verify automatic demand on His office running KS 2026.12.8, using isolated
  fictional sources and real card-visibility events. Temporary test state was
  removed and production settings/dashboard restoration verified.
- Verify label-only Native/Glass overlays, normal/compact/narrow cards and shared
  lifecycle on released KS 2026.12.18, including a user-performed native editor
  toggle/save. Isolated fictional test data and temporary state were removed;
  production packages, settings, dashboards and profiles were unchanged.

## 0.1.9

- Add an optional native-dashboard information card using the same notification
  list, live selection and deduplicated HA sources. Card-only and both-surface
  use are supported; preview samples stay separate. Native dashboard skin supplies
  the material and type; empty/error states retain the card's grid space.
- Rename the existing enable control to **Show overlay**, preserving its saved
  key/default. Turning it off also stops preview. **Enable dashboard card** is a
  separate, default-off feed that follows logical screen state independently of
  overlay scopes, Night widgets and Now Playing.
- Require KS **2026.12.3+**, where `dashboard.card` shipped. Older hosts reject
  that capability; release 0.1.8 remains their overlay-only option.
- Physical native-card testing corrected the progress track, content insets and
  one-row/narrow layout. Actual picker, mirrored cards, rotation and empty/error
  states were checked in an unsaved native editor draft with detached data.
  A confirmed quiet window also covered real screen/saver transitions, supported
  reloads, preview isolation and classic-overlay touch-through. A separately
  approved, revision-guarded temporary saved view verified actual simultaneous
  card/overlay state and progress, independent toggles, lifecycle recovery and
  native-dialog layering. Saved content/revision and production settings were
  restored exactly; no test state was retained.

## 0.1.8

- Hide live notifications and stop sample preview while KS reports full-screen
  Now Playing. Pause sources/rotation and resume with fresh data when it closes
  or changes to a shared layout; shared clocks keep their resolved Night colors.
  Older hosts without the optional player fields retain their existing behavior.
- Enable the standard **Duplicate** action in notification row editors on
  supporting KS hosts. Save appends the copy; the 32-row and 16-source limits stay.
- Isolated Android acceptance with identical production Java and detached SDK
  fixtures covers full-screen/paused/shared visibility, Native/Glass Night colors,
  preview cancellation and cleanup. The shipped Remote Admin Duplicate editor
  passed draft/advanced fields, Save/Cancel and the 32-row boundary offline.
  Real media/orientation changes and native kiosk-editor taps were not induced.

## 0.1.7

- Collapse display whitespace before truncating labels and values, so indented
  multiline Home Assistant templates do not hide useful text behind an ellipsis.
  Raw source values and visibility comparisons are unchanged.

## 0.1.6

- Horizontal and vertical placement offsets use exact signed numeric entry
  instead of wide sliders, preserving saved values and the full 1 dp range.
- On KS 2026.11.1+, Native and Glass follow the Clock screensaver's active Night
  mode foreground/background and Flip card colors. Normal palettes return on
  exit or full-screen Now Playing takeover, without changing saved styles.
- Respect Clock Night mode's Hide widgets preference: hide live notifications,
  stop preview, pause sources/rotation and resume with fresh data.
- Discover the supported appearance command/event before subscribing and reading;
  protect initial attachment from stale snapshots and retain older-host behavior.
  Regression coverage for lifecycle races, both materials and explicit API failures.
- Native Android acceptance with an isolated temporary plugin ID on KS 2026.11.3:
  Night/custom/Flip palettes, restoration, hidden widgets and precise 1 dp placement.
  Transitions used detached SDK fixtures; production profiles and settings were unchanged.

## 0.1.5

- Vacuums without an explicit Home Assistant icon now use a robot-vacuum icon
  instead of the generic information icon.
- Regression coverage for active-only vacuum notifications with independent
  current-room and cleaning-percentage sources.

## 0.1.4

- Original notification/status-bar icon in the Navigation bar and Action bar
  family: orange background, dark pill, teal icon circle and a bell/status motif.
- Icon included in the manifest, installation preview, plugin package and README.
- Package verification checks the declared icon's bytes, dimensions and path,
  while still rejecting undeclared assets and non-plugin DEX definitions.
- Notification runtime and settings are unchanged.

## 0.1.3

First stable release, with the same runtime as the verified 0.1.3-rc.1 candidate.

- Repository installation and update checks through KS's normal Add plugin flow.
- A concise setup-focused README, installation button and contextual screenshots.

## 0.1.3-rc.1

First public release candidate. Install its downloaded ZIP through Developer
Tools; KS's repository installation flow intentionally excludes prereleases.

- Original passive Home Assistant notification overlay with ordered rotation,
  explicit state/numeric visibility rules, bounded text and a clipped roller.
- Display scopes: Always, Screensaver only, and Dashboard only. Screen-off and
  Activity backgrounding stop active work; resuming waits for fresh values.
- Native KS theme/card appearance or the translucent dark Glass chip.
  Style on screensaver offers Default (inherit general Style), Native and Glass.
- Independent status, icon, visibility and progress sources, with shared entity
  subscriptions and explicit validation of the 16-entity limit.
- Optional 0–100 progress bars, redundant percentage-text suppression, and a live
  light that is off by default. No-motion disables the roller and light pulse.
- Shared manual placement, adaptive landscape/portrait width, text/icon scale,
  and a bounded sample preview including progress. No automatic clock avoidance.
- Purpose-oriented settings labels, adjacent related fields, plain attribute help,
  and compatible saved Off/On and Roller/None choices.
- Progress ambiguity is checked before display truncation; percentage suppression
  handles localized digits. Disabling motion cancels an active roller immediately.
- Repaint after the host sizes a wrapped native overlay, so a single static
  notification does not wait for a later value update or rotation to appear.
- Build/test workflows, verified developer packages, licensing and release docs.
- Device acceptance on Android 8.1 and 17, including native-resolution settled
  icon/text/progress checks. The Android 8.1 pass also covers portrait, light KS
  theme, an Image URL photo screensaver, isolated unavailable/recovery and a
  device-local HA connection failure/recovery. See the device coverage in
  `docs/reference.md` for the exact limits.
- Explicit platform and DEX compiler selection in both workflows keeps release
  builds on the verified Android 35/build-tools 35.0.0 toolchain, even when
  GitHub runners have newer compilers preinstalled.

Earlier 0.1.0–0.1.2 versions were local developer iterations, not public releases.
When updating those builds, missing display scope defaults to Always, general
style to Native, and screensaver style to Default. Existing explicit values remain
saved, including disabled notifications and opt-in indicator choices.
