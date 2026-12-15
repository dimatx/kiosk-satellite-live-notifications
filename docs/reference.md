# Reference

Setup is in the [README](../README.md). This page covers sources, rules, progress, the card, appearance, limits and testing.

## Notifications

### First notification

1. Add a notification and pick a **Primary entity**. Its name, icon and state supply everything by default.
2. Leave **Use different sources** off and choose **Show when**.
3. Under **Overlay**, keep **Show overlay** on and choose **Show on**: **Always** (default), **Screensaver only** or **Dashboard only**.
4. Under **Placement**, turn on **Preview notifications** and adjust position, offsets and width.
5. Turn preview off. Eligible notifications appear in the chosen scope. No service calls or screensaver changes are needed.

**Duplicate** (hosts with the standard row action): open a row, choose **Duplicate**, edit the copy, then **Save** to append it. The original is unchanged, Cancel discards the copy, and the action is unavailable at 32 rows. Older hosts keep their usual row editor.

### Preview

- Cycles labeled `Preview` sample notifications at the **Time per notification** interval. Works without entities or matching conditions, and one sample includes a progress bar.
- Never reads HA, wakes the display or starts a screensaver.
- Stops when switched off, settings close, **Show overlay** is turned off, the screen turns off, the plugin stops, full-screen Now Playing is reported, or after two minutes. A saved preview never resumes after restart.

### Sources and conditions

- **Use different sources** reveals **Status source** and attribute, **Icon source**, and **Visibility source** and attribute (before **Show when** / **Compare with**). Progress controls follow. Blank sources use the **Primary entity**, not each other. Turning the option off ignores saved values without deleting them.
- An **attribute** is an extra value on an HA entity. Find its name under **Home Assistant > Developer tools > States**, for example `remaining` or `completion`. Blank uses the source's state. There is no attribute picker.
- Attributes are selected by exact top-level name. Only text, booleans and numbers work, not objects, lists, paths or templates. Missing attributes never match.
- State numbers use the device locale and the entity's `unit_of_measurement`; attribute values do not inherit the unit. Common binary states show readable labels (Open, Closed, Detected, Clear). Other states appear as HA supplies them, without HA's frontend translation.
- Labels and values collapse whitespace (including multiline indentation and Unicode spaces) before a 160-character limit. Raw values and exact comparisons are unchanged.
- The KS row editor is one ordered form with no section headings or field groups (a `group` on a row field is rejected), so related controls are kept adjacent.

| Show when | Comparison |
| --- | --- |
| Available | Primary, value and condition data are usable |
| Equals / Does not equal | Exact, case-sensitive raw HA state or selected attribute |
| Greater than / At least / Less than / At most | Finite plain decimals: `25.5`, not `25,5`, units or expressions |

`unknown`, `unavailable`, missing, connecting, disconnected, not-configured and oversized data never match, **even Does not equal**. Attribute booleans compare as `true` or `false`. A disconnected icon source uses a generic icon and reports the problem in status; unavailable primary, value or condition sources hide the row. Transport and configuration failures appear in plugin status, separate from ordinary nonmatching conditions.

### Examples

Illustrative only; use the entities and attributes your integrations provide.

| Notification | Status text | Visibility | Progress |
| --- | --- | --- | --- |
| Dryer | Primary entity reports `24 min remaining` | Optionally use its completion sensor as **Visibility source**, **Less than**, **100** | **Progress bar > On**, **Progress source** = completion sensor (0–100) |
| Vacuum | Primary is the vacuum. Use different sources: a sensor reporting `Cleaning - bedroom` as **Status source** | Vacuum as visibility source, compare state with `cleaning` | Separate 0–100 cleaning-progress sensor |
| Vehicle arrival | ETA sensor reports `12 min` or `Arrived` | **Available** keeps the arrived state eligible while the source is valid | Separate trip-completion sensor; arrival can report 100 |

Trip completion is not inferred from ETA minutes. The plugin does not invent room names, compute routes or create helpers.

### Progress

- **Automatic** recognizes HA `%` units or one explicit percentage in displayed text or attributes. **Off** hides the bar. **On** reveals **Progress source** and **Progress attribute**, read as 0–100 percent, so remaining-time text can have a separate completion bar. Empty overrides follow the displayed value source.
- Values outside 0–100, unavailable data and multiple percentages never fill the bar. Ordinary numbers such as ETA minutes are not progress.
- The track's space stays reserved on non-percent entries, so the chip never jumps during rotation.
- **Show percentage text** (default on) off removes percentage digits only while a matching valid bar shows, keeping text like `Cleaning - bedroom`. An unrelated percentage is kept when the bar uses an independent source. Hidden when **Progress bar** is **Off**; the saved value is kept.

### Label-only (**Show state** off)

On by default, including for older rows. Off promotes the friendly name or **Notification label** into the larger semibold status role, with no small heading. It applies to Native and Glass overlays and to normal, one-row and narrow cards. The overlay does not announce hidden state text. The source state still controls eligibility, availability and automatic progress.

This is the seventeenth row field. KS 2026.12.17 and earlier reject more than 16 fields. The limit became 32 in [jxlarrea/kiosk-satellite#1925](https://github.com/jxlarrea/kiosk-satellite/issues/1925) ([`e921c441`](https://github.com/jxlarrea/kiosk-satellite/commit/e921c441ef716cd89ad36cdcf01ee196addf267f)), first released in [2026.12.18](https://github.com/jxlarrea/kiosk-satellite/releases/tag/2026.12.18) ([`10ab3d8d`](https://github.com/jxlarrea/kiosk-satellite/commit/10ab3d8d0c73a02c772eea4accb79265c972ad8b)), which sets this plugin's minimum.

## Rotation and behavior

- At most one eligible row shows. None: the chip disappears. One: it stays still. Several rotate in configured order.
- **Time per notification**: 10 s default, 3–120 s. New eligible rows don't interrupt the current reading; clearing the current row advances promptly. Live name, icon and value changes don't restart the dwell.
- **Roller** is a clipped 580 ms cylinder transition inside a stationary chip. **Motion** also controls the live-indicator pulse: **None** disables both and keeps an enabled light static. Android's disabled-animations setting is respected.
- The chip has a circular icon and two single-line, ellipsized text fields. Adaptive width is 480 dp landscape and 320 dp portrait, capped by the viewport. Height is 84 dp, growing only with text scaling. KS **Scale UI** applies to the whole overlay.
- **Text and icon size** defaults to 100%; saved sizes are kept. Title and status use At a Glance's 13/17 proportions. To match stock **Row scaling**, set the same percentage (the SDK can't read it).
- **Live indicator** (off by default): a feathered light with one slow pulse; the icon stays static. It appears only with valid subscribed sources, never for preview, is static with **None** or disabled animations, and stops when the row, view or screen disappears. It shows subscription availability, not how often the integration measures.
- **Show overlay** off disables all overlay scopes and stops preview; the card keeps working. Live overlay needs the screen on and KS in the foreground. **Dashboard only** excludes the screensaver; it doesn't mean over other apps, menus or cameras.
- Layers: on the dashboard the overlay sits in KS's ordinary layer, below native menus, cameras and voice surfaces. On screensavers it uses the upper layer; on KS 2026.11.1+, native notification, intercom and announcement cards sit above it. Switching layers keeps subscriptions and rotation. Leaving the allowed scope, screen-off or backgrounding releases overlay-only sources and timers, and resuming waits for fresh data. Stock covers and Lockdown follow KS's layer rules.
- KS has no "covered by menu" event, so feeds can stay live under a KS surface.
- Preview never subscribes to HA.

### Placement

Nine anchors, horizontal and vertical offsets, and adaptive or custom width. Custom is 220–640 dp. Positive offsets move right/down. Offsets accept exact entry from -2048 to 2048 dp in 1 dp steps: tap the value on the kiosk, or type it in Remote Admin and leave the field or press Enter. Saved offsets are kept. KS caps the chip to available space with a 12 dp edge inset.

**There is no automatic clock or widget avoidance.** The SDK doesn't expose stock clock bounds and the clock can move. Check your screensaver layouts with preview. The plugin doesn't inspect private views, change screensaver settings or reserve dashboard insets.

## Appearance

| Group | Controls |
| --- | --- |
| Overlay | Overlay switch, scope, style, text/icon size |
| Notifications | Each row's content, visibility and progress |
| Screensaver | **Notification style**: **Default**, **Native** or **Glass** |
| Rotation | Shared reading time and motion |
| Placement | Shared position, width and preview |

**Native** uses the KS card surface, typeface and theme colors, like the Navigation bar and Action bar. **Glass** is a translucent dark chip with light text, suited to photos; it doesn't blur the screen behind it. **Screensaver > Notification style > Default** follows **Overlay > Style**, not the stock screensaver's style. Style never changes placement, size, motion or rotation, and Night mode doesn't change your saved style.

**Upgrading from an earlier developer build:** configurations without **Show on** default to **Always**, with **Native** style and the screensaver following it. Choose **Screensaver only** and **Glass** to keep the old look. Disabled settings, sizes, sources, progress and percentage-text choices are kept.

### Clock Night mode (KS 2026.11.1+)

- Follows the **actual active** Night mode, including custom colors and the clock's light-level hysteresis, not theme, time of day or the enabled flag.
- Text, icons, progress and an enabled live indicator use the resolved Night color. The chip uses the Night background (Night card color with the Flip clock). Native keeps its card shape and opacity; Glass keeps its translucent material. Icon circle, progress track and outline use subdued night tints. Your night colors are not brightened or contrast-corrected.
- **Hide widgets and At a Glance** also hides the overlay in Night mode: overlay-only sources and rotation pause, preview stops, and resuming waits for fresh data. The card and dashboard notifications are unaffected. Night exit or another screensaver restores the normal palette.

### Now Playing

On hosts reporting the optional `nowPlaying` / `nowPlayingShared` appearance fields:

- A full-screen player (including a paused one filling the screensaver) hides the overlay, stops preview, and releases overlay-only subscriptions and timers. The card continues.
- Closing the player or entering a shared layout resumes eligibility with fresh data, not cached values or restarted preview. A shared clock keeps its Night colors and hide-widgets preference; shared-layout color changes don't reset a dwell.
- Shared layout may be reported after the player appears, and rotation can return it to full-screen, so every appearance event is followed.
- `view` still names the screensaver under the player and isn't used to infer playback. A player without the shared-layout flag is full-screen. Playback never hides or tints dashboard notifications.
- Without either field, older appearance hosts keep existing visibility and palette. Without the appearance API, plugin colors are used.

### Appearance API

The plugin checks `getHostApi` command **and** event lists, subscribes to `screensaver.appearance` before its initial `getScreensaverAppearance` read, and ignores snapshots superseded by newer events or a stopped session. It waits for confirmed startup screen, screensaver and appearance state before showing over an active screensaver. Advertised API failures appear in plugin status, never as day mode. Older hosts keep existing behavior with no unsupported reads, subscriptions or repeated warnings. See the [API contract](https://github.com/jxlarrea/kiosk-satellite-plugins/blob/main/docs/ks-api.md#clock-night-mode).

## Native-dashboard card

- **Versions:** this package needs KS 2026.12.18+. Automatic cards use the card-visibility API from KS 2026.12.8. [0.1.9](https://github.com/dimatx/kiosk-satellite-live-notifications/releases/tag/v0.1.9) is the manual-switch option for 2026.12.3–2026.12.17; [0.1.8](https://github.com/dimatx/kiosk-satellite-live-notifications/releases/tag/v0.1.8) is overlay-only for 2026.10.42–2026.12.2. Overlay settings keep their keys and defaults on upgrade. The old `cardEnabled` value is ignored: a card activates when placed or shown and stops when all are removed or hidden.
- **Setup:** add **Live notifications** from the card picker. For card-only use, turn **Show overlay** off, not the plugin switch. Keep the plugin enabled for either surface.
- **Appearance:** uses the dashboard skin's surface, text, icon and spacing. Shows one label and state with an icon disc, optional progress bar and static live indicator. No tap, hold or double-tap actions. Default size is 6×2. A one-row card shows state only with a smaller icon; below four columns the icon and live cue are omitted; two-row cards keep label and progress. Text ellipsizes.
- **Independent of the overlay:** placement, Native/Glass material, text scale, motion, scope, screensaver colors, hidden clock widgets and Now Playing suppression don't affect the card. Cards change content without the roller.
- **Shared feed:** the overlay and cards share one deduplicated HA feed, evaluation and rotation, with the same 16-source limit and order. When both are live they show the same row. Toggling a surface or preview doesn't reset a live dwell; editing rows or dwell does. Preview uses its own samples and never reaches the card. Multiple cards mirror the same snapshot; there are no per-card lists.
- **States:** no matches shows **No notifications right now** and keeps its grid space. If no valid row remains, the card shows an unavailable/error state with details in plugin status; other valid rows continue. Invalid configuration clears live data and points to settings. Screen-off clears the selection and sources; screen-on waits for fresh data. Updates coalesce within 200 ms. Plugin stop relies on KS's session-owned card-data cleanup.
- **Lifecycle:** the plugin discovers `getCardState` and `dashboard.cards` (`host.read`), subscribes before its initial read, and ignores superseded snapshots. Card work runs while the `live-notification` card's **placed** count is above zero, or its **shown** count is (an unsaved editor card), regardless of screen or screensaver. A card under the screensaver keeps its sources and is current when the kiosk wakes. One minute after the last card leaves every dashboard, pending publication is canceled, card data is removed, and card-only subscriptions and rotation stop. A live overlay keeps its own, and neither suppression nor preview blocks a card. No polling or fallback; malformed visibility data or missing APIs produce explicit errors. See the [visibility contract](https://github.com/jxlarrea/kiosk-satellite-plugins/blob/41ae5727cef12998cb158b8777032fa8b023c9aa/docs/dashboard-cards.md#know-when-the-cards-show).

## Limits and permissions

- Up to 32 rows, but the SDK allows **16 unique HA entity subscriptions per plugin**. All active row sources count, including overrides and progress sources; duplicates share one. Disabled rows don't count.
- An over-limit configuration is rejected as a whole with a status message, never silently truncated. Fixing configuration errors recovers automatically; a runtime SDK failure asks you to check compatibility and restart the plugin.
- Permissions: `overlay`, `host.read`, `dashboard.card`. Card data is a local, session-owned publication to KS, not a second HA connection. There are no service calls, credentials, device control, content actions, dismissal, history or network libraries. KS owns HA authentication and reconnection, and provides settings controls, entity pickers and row reordering.

## Build and test

Needs Python 3, JDK 17+, and Android SDK platform 35 with build-tools 35.0.0 (`JAVA_HOME`, `ANDROID_HOME` or `ANDROID_SDK_ROOT`). No Gradle, external Java libraries or Python packages.

```powershell
python tools\test.py
python tools\build.py --android-platform 35 --android-build-tools 35.0.0
python tools\verify_package.py
```

Outputs in `dist/`: `ks-live-notifications-<version>.zip`, a byte-identical standalone `kiosk-satellite-plugin.json`, and `ks-live-notifications-<version>.zip.sha256`.

- The official SDK and build helpers are vendored at the revision in [NOTICE](../NOTICE), Apache-2.0. SDK classes are compile-time only. The implementation is original Java under `src/`.
- Tests compile all production sources against the SDK and Android platform, then run a fake host with a deterministic clock. They cover eligibility, formatting, subscription limits, ordered rotation, stale-read races, live updates, preview expiry, cleanup and restart; the palette resolver for both materials (signed/unsigned ARGB, custom and Flip colors, restoration, theme changes); controller paths (attach, event/read ordering, hidden widgets, Now Playing, preview cancellation, Night restoration, screen-off, older hosts, API failures); and card lifecycle (overlay-off independence, screen gating, shared selection, preview isolation, coalesced publications, error cleanup).
- They do **not** render Android views or replace testing in KS. Package verification checks the checksum, manifest identity, license, size limits, card-template bytes and DEX class definitions (rejecting classes outside the plugin namespace).
- **Build and test** CI uploads the developer ZIP as an artifact on pushes and pull requests. **Release** runs only for a published release or a retry against an existing tag, builds the tagged source and attaches the three assets as the GitHub Actions bot. Build scripts never create releases or pull requests.
- Both workflows select build-tools 35.0.0 explicitly, because a runner may otherwise pick a newer preinstalled DEX compiler. 35.0.0 matches the device-tested builds.

## On-device acceptance checks

Before calling a release device-tested, install the ZIP on a KS test device and check:

- Live mode over several screensavers (including dim) without changing their settings; stock screen-off, cover and Lockdown behavior intact.
- Touch and Back pass through; the chip never wakes or dismisses anything.
- Screen sizes and orientations, KS UI scales, Android font sizes, light and dark KS themes, long labels and values, and the full roller with animations disabled.
- Two-minute preview expiry, stopping via toggle, settings close or screen-off, accurate placement.
- HA disconnect and reconnect, entity removal, unknown, unavailable or large data, conditions clearing, live updates without flicker or dwell resets.
- On KS 2026.11.1+: attach during Night mode, custom colors in Native and Glass, Night exit, Flip cards, Hide widgets, Now Playing takeover, notification, intercom and announcement layering.
- With the Now Playing fields: full-screen and paused takeover during live display and preview, delayed shared-layout reporting, orientation changes, shared Night colors, return to normal. In kiosk and Remote Admin editors: Duplicate, Save and Cancel with different sources, and the 31-to-32-row boundary.

JVM and build checks imply no device rendering verification. Remote Admin screenshots may omit native overlays; use a device screenshot to verify visuals.

## Verification history

Fictional entities only; temporary plugin IDs and views were removed and production settings, packages and dashboards verified unchanged afterward.

| Version | Setup | Covered |
| --- | --- | --- |
| 0.1.10 / 0.1.11 / 0.1.13 | Exact-source fixture, physical KS 2026.12.8 (26 observations, shown-based lifecycle) and KS 2026.12.18 (placed-based lifecycle, label-only) | Startup/off-page, one/two/last card instances, recovery, overlay and preview independence, two screensaver returns, screen off/wake, hidden/visible reloads; no publications while no card shown; install, row defaults, Native/Glass label-only, normal/one-row/narrow cards, progress, predicates, source errors, rotation, scope; native editor **Show state** toggle saved (host read confirmed); Remote Admin editor with 17 fields. Not induced: app-background and closed-popup transitions (covered by controller tests only). Native accessibility tree not inspected. |
| 0.1.9 | KS 2026.12.7: unsaved editor draft, then a temporary saved view on the fleet leader | Card picker, two mirrored instances, rotation, 3/6/12 columns, 1/2 rows, progress, empty/error/recovery, card/overlay/preview isolation, coexistence, six saver cycles, four screen-off/on cycles, six plugin reloads, three native-view returns. Found and fixed a same-color track, missing insets and clipped one-row content. Card taps stayed passive, Glass passed touch through, and a native more-info dialog covered the chip, with both surfaces returning on close. Card templates match the KS 2026.12.7 renderer. |
| 0.1.8 | Android 17, KS 2026.11.29 (2000×1200) | 14 detached SDK scenarios with framebuffer captures: Night attach, full-screen and paused-player suppression, shared day/Night colors, hidden widgets, preview stop, clock exit and re-entry. Duplicate flow in Remote Admin components (draft copy, hidden fields, validation, Save/Cancel, 31-to-32 rows). Native Flutter Duplicate is source-verified only. |
| 0.1.7 | Android 17, KS 2026.11.3 | Multiline ETA rendered as "Home in 7 min"; Native/Glass, Night/day, hidden widgets, signed 1 dp placement. |
| 0.1.6 | Android 17, KS 2026.11.3 | Night attach and events, custom and Flip colors in Native and Glass, restoration, widget hiding, older-host fallback, signed 1 dp placement, real API discovery and appearance read. Remote Admin number renderer checked offline (typed signed and boundary values, rejected fractional, out-of-range and empty). |
| Earlier | Android 8.1 (Lenovo StarView, 1280×800 and 800×1280) and Android 17 (Fire Max 11, 2000×1200), KS 2026.10.45 | Simulated HA values; transitions, all scopes and both styles, inheritance, screen-off, background/resume; 100/130/180% size pixel-matched with motion off and after the roller; demo icons; portrait width, long text, offsets, rotation and progress; light-theme Native and Glass over a public photo screensaver; induced entity and HA connection failure with recovery. Remote Admin editor order and labels checked; native Settings editor not reachable on the test device. |

Notes:

- Night, Now Playing and appearance payloads were detached SDK fixtures, not real lux, media or orientation changes. Native keyboard offset entry and notification/intercom/announcement precedence are source-verified, not exercised with real messages or calls.
- None of this fixes or validates the separate Flutter Skia external-texture defect.
- Not covered: other dashboard skins, other screensaver renderers, abrupt shared-server outages, prolonged network loss, other Android versions or GPUs. Frame timings are not a performance baseline. The early demo video predates scopes, styles and the light-off preference.
- KS supplies vector icon outlines drawn at final bounds; the plugin doesn't upscale cached bitmaps.

See [CONTRIBUTING.md](../CONTRIBUTING.md) for the release checklist and [CHANGELOG.md](../CHANGELOG.md) for changes.
