# Configuration and reference

Start with the [README](../README.md) for installation and a quick overview.
This guide covers source choices, visibility rules, progress, lifecycle behavior
and development checks.

## Your first notification

1. Open **Live notifications** settings and add a notification. Pick a **Primary entity**:
   its friendly name, icon and state supply everything by default.
2. Leave **Use different sources** off. Choose **Show when**: `Available` shows
   while all required data is usable. Exact state comparisons or numeric thresholds
   can restrict visibility.
3. Under **Overlay**, leave **Show overlay** on and choose
   **Show on**: **Always**, **Screensaver only**, or **Dashboard only**.
   The default is **Always**. **Style > Native** uses KS's own card and theme.
4. Under **Placement**, enable **Preview notifications** and adjust the position,
   offsets and width. Samples are explicitly labeled `Preview` and do not read HA.
5. Turn preview off. Eligible notifications appear in your chosen display scope.
   No HA service calls or changes to your screensaver are needed.

On KS versions with the standard **Duplicate** row action, open an existing
notification and choose **Duplicate** to copy the fields currently in its editor.
Adjust the copy and **Save** to append it; the original row stays unchanged.
Cancel discards the copy. Duplicate is not offered at the 32-row limit.
Older hosts ignore the opt-in flag and keep their usual row editor.

Preview works without configured entities or matching conditions. It cycles sample
notifications at the selected dwell interval and stops when switched off, settings
close, **Show overlay** is turned off, the screen turns off, the plugin stops,
or two minutes elapse. A saved preview
never resumes after restart. One sample includes a progress bar so you can check
its appearance too. Full-screen Now Playing also stops preview when the host
reports it. Preview does not wake the display or start a screensaver.

## Native-dashboard card

The current package requires **KS 2026.12.18+** for its notification settings.
Automatic cards use the public card-visibility API introduced in KS 2026.12.8.
Release **0.1.9** remains the manual-switch option for
KS 2026.12.3 through 2026.12.17; **0.1.8** is overlay-only for KS 2026.10.42 through
2026.12.2. Existing overlay settings keep their saved keys/defaults when upgrading.
The old saved `cardEnabled` choice is ignored: adding/showing a card now activates
it automatically; removing/hiding all cards stops their independent feed.

1. Add **Live notifications** from the native dashboard's card picker.
2. For card-only use, turn **Show overlay** off, not the plugin's main enable switch.
   Overlay preview stops, but the card continues with your real notification list.

The native information card uses the dashboard skin's surface, text, icon and
spacing tokens. It shows one bounded label/state with an icon disc, optional
completion bar and static live indicator. It has no tap/hold/double-tap actions.
The default size is six columns by two rows. A one-row card uses a compact
state-only layout with a smaller icon; widths below four columns omit the icon
and live cue to keep the state bounded. Normal two-row cards keep the label and
optional progress bar. Narrow text still ellipsizes.
Overlay placement, Native/Glass material, text scale, motion, display scope,
screensaver colors, hidden clock widgets and Now Playing suppression do not alter
the card. Card rotation changes content without the overlay's roller animation.

Both surfaces share one deduplicated HA feed, predicate evaluation and live
rotation, including the same 16-source limit and configured order. If both are
live, they show the same row. Starting/stopping preview or toggling a surface does
not reset an ongoing live dwell; editing notification rows or dwell does.
Preview uses a separate sample rotation and never publishes samples to the card.
Multiple card instances intentionally mirror the same plugin-global snapshot;
there are no separate per-card lists or subscriptions.

With no matches the card stays in the grid and says **No notifications right now**.
Missing required data is not displayed as live: the card shows unavailable/error
state if no valid row remains, with details in plugin status. Other valid rows may
continue. Invalid configuration clears live data and directs you to settings.
Screen-off clears the live selection and sources; screen-on waits for fresh data.
Updates are deduplicated/coalesced within 200 ms, below the host's publication
limit. Plugin stop relies on KS's session-owned card-data cleanup.

The plugin discovers both `getCardState` and `dashboard.cards` using `host.read`,
subscribes before its initial read, and ignores snapshots superseded by an event
or a stopped session. Card work runs while the `live-notification` key's
**placed** count is above zero, or its **shown** count is (an unsaved card in the
dashboard editor), whatever the screen or screensaver does. As the SDK advises
for Home Assistant subscriptions since 0.1.11, a card under the screensaver keeps
its sources and is current the moment the kiosk wakes. One minute after the last
card leaves every dashboard, pending publication is canceled, old card data is
removed and card-only HA subscriptions and rotation stop. A live overlay keeps its
shared subscriptions/rotation, and its suppression or sample preview cannot block
a card. There is no polling and no hidden always-on compatibility fallback.
Malformed visibility data or missing required APIs produce explicit plugin errors.
Keep the plugin enabled for either surface. See the
[official visibility contract](https://github.com/jxlarrea/kiosk-satellite-plugins/blob/41ae5727cef12998cb158b8777032fa8b023c9aa/docs/dashboard-cards.md#know-when-the-cards-show).

The 0.1.10 shown-based lifecycle was covered by deterministic controller
regressions and 26 recorded physical observations on His office with
**KS 2026.12.8**; 0.1.11's placed-based lifecycle by updated controller
regressions and a His office check on **KS 2026.12.18**. An isolated
test plugin used byte-identical production sources, fictional HA inputs and the
real native renderer, `getCardState` and `dashboard.cards` events. Startup/off-page,
one/two/last instances, fresh recovery, overlay/preview independence, two real
screensaver returns, screen off/wake and visible/hidden reloads passed. The traces
contained no publications while no card was shown. Actual app-background and
closed-popup transitions were not induced; those paths rely on the public host
contract and zero-count controller tests, not physical acceptance claims.
The temporary plugin/view were removed; saved dashboard content and revision,
production packages/settings and original visible view were verified unchanged.
The earlier detailed physical acceptance below applies separately to 0.1.9 on
KS 2026.12.7.

### Label-only notifications (0.1.10)

Each notification has **Show state**, on by default, including for previously
saved rows. Turn it off to promote the entity's friendly name or custom
**Notification label** into the larger, semibold status role, with no duplicate
small heading. Native and Glass overlays and normal, one-row and narrow cards
use the same label-only content. Hidden state text is not announced by the overlay.
The source state still controls eligibility, availability checks and automatic
progress; optional progress, icon and live-indicator settings are unchanged.
**Show percentage text** keeps its existing saved behavior when state is shown.

This adds a seventeenth row field without moving or changing any existing key.
Upstream [jxlarrea/kiosk-satellite#1925](https://github.com/jxlarrea/kiosk-satellite/issues/1925)
raised the limit to 32 in
[`e921c441`](https://github.com/jxlarrea/kiosk-satellite/commit/e921c441ef716cd89ad36cdcf01ee196addf267f).
KS **2026.12.17 and earlier** still reject more than 16 fields. The first
supporting release is
[2026.12.18](https://github.com/jxlarrea/kiosk-satellite/releases/tag/2026.12.18);
its tagged source
[`10ab3d8d`](https://github.com/jxlarrea/kiosk-satellite/commit/10ab3d8d0c73a02c772eea4accb79265c972ad8b)
contains the 32-field limit, establishing this plugin's minimum.

An isolated exact-source fixture on a physical KS 2026.12.18 display verified
manifest installation, old-row default normalization, Native/Glass label-only
rendering, normal/one-row/narrow cards, progress, raw visibility predicates,
source errors/recovery, rotation, card-only source release and screensaver scope.
Only fictional entity data was supplied. The user opened the native notification
editor, switched **Show state** off and saved; a fresh host read verified the
saved false value. The shipped Remote Admin row editor also opened successfully
with all 17 fields. The native accessibility tree was not inspected because the
paired debugging connection became unavailable; local accessibility-content and
render-contract regressions passed.

The temporary plugin and saved test view were removed. All production package
hashes/settings/loaded states, global settings, dashboard contents and revision,
profiles, original shown view and screen/screensaver state matched the fresh
pre-test baseline. This was acceptance testing, not a production plugin rollout.

## Find the right setting

| Group | What it controls |
| --- | --- |
| Overlay | Overlay switch, scope, style, text/icon size; cards activate automatically |
| Notifications | What each row says, when it is relevant, and optional progress |
| Screensaver | **Notification style**: **Default**, **Native**, or **Glass** |
| Rotation | Shared reading time and motion |
| Placement | Shared position/width and sample preview |

**Native** uses the KS card surface, typeface and theme colors, consistent with
Navbar and Action Bar. **Glass** is the translucent dark chip with light text,
useful over photos. It does not blur or inspect the screen behind it.
**Screensaver > Notification style > Default** follows **Overlay > Style**,
not the stock screensaver's style. Changing style
does not duplicate or change placement, size, motion or rotation. Clock Night
mode can tint either material as described below; it does not change your saved
style preference.

**Upgrading an earlier developer build:** configurations without **Show on** now
default to **Always**, and the style defaults to **Native** with the screensaver
following it. Choose **Screensaver only** and **Glass** to retain the earlier
presentation. Existing disabled settings, explicit sizes, source picks, progress
choices and percentage-text preferences are retained.

### Clock Night mode (KS 2026.11.1+)

Live notifications follows KS's **actual active** Clock Night mode, including
custom colors and the clock's light-level hysteresis. It does not guess from a
dark theme, time of day, or the fact that Night mode is enabled.

Text, icons, progress and an enabled live indicator use the resolved Night color.
The chip uses the Night background, or the Night card color with the Flip clock.
Native keeps its KS card shape and opacity; Glass keeps its translucent material
and row shape. The icon circle, progress track and outline use subdued night-tinted
colors rather than bright white accents. User-selected night colors are honored,
not brightened or contrast-corrected by the plugin.

**Hide widgets and At a Glance** also hides Live notifications while Clock Night
mode is active. Overlay-only sources and rotation pause, sample preview stops,
and resuming waits for fresh HA data. An enabled card keeps its shared feed and
live rotation. This preference does not hide dashboard notifications or the card.
Night mode exit or another screensaver restores the normal palette for your
chosen style.

On hosts reporting the optional `nowPlaying` / `nowPlayingShared` appearance
fields, a full-screen player hides the overlay, stops preview, and releases
overlay-only entity subscriptions and rotation timers. An enabled card continues.
This includes a paused player that
still fills the screensaver. Closing the player or entering a shared layout
resumes normal eligibility with fresh data, not cached values or a restarted
preview. A shared clock keeps its resolved Night colors and hide-widgets
preference; shared-layout color changes do not reset an ongoing dwell.
Shared layout may be reported after the player first appears, and rotation can
return it to full-screen, so the plugin follows every appearance event.

The `view` field still names the screensaver under the player; it is not used to
guess playback. With neither optional field present, older appearance hosts keep
their existing visibility and palette behavior. A player with no shared-layout
flag is treated as full-screen. Screensaver playback events never
hide or tint dashboard notifications.

The plugin checks the command **and** event lists returned by `getHostApi`,
subscribes to `screensaver.appearance` before its initial `getScreensaverAppearance`
read, and ignores snapshots superseded by newer events or a stopped session.
It waits for confirmed startup screen/screensaver state and appearance before
showing over an active screensaver. Advertised API failures are reported in plugin
status, not treated as normal day mode. Older supported hosts keep their existing
behavior without unsupported appearance reads, subscriptions, or repeated warnings.
Automatic card visibility needs the KS 2026.12.8 APIs independently of this
appearance fallback; the current package's settings require KS 2026.12.18.
See the [official API contract](https://github.com/jxlarrea/kiosk-satellite-plugins/blob/main/docs/ks-api.md#clock-night-mode).

## Behavior

- At most one eligible row is visible. With none, the chip disappears; with one,
  it stays still. Multiple eligible rows rotate in configured order.
- **Time per notification** defaults to 10 seconds (3–120 seconds). New eligible
  rows do not interrupt the current reading; clearing the current row advances
  promptly. Live name, icon and value changes do not restart its dwell.
- **Roller** is a clipped 580 ms cylinder transition with clear vertical travel and
  perspective inside a stationary chip, not a whole-card rotation.
  The **Motion** setting also controls the live-indicator pulse: **None** disables
  both animations and keeps an enabled light static. Android's disabled animations
  setting is respected too.
- The native surface, KS typeface, circular icon and two single-line,
  ellipsized text fields stay bounded. Adaptive width is 480 dp in landscape and
  320 dp in portrait, capped by the available viewport. Height is normally
  84 dp and grows only for text scaling, never because a notification is long.
  KS's **Scale UI** applies to the whole overlay.
- **Text and icon size** defaults to a neutral 100% for new configurations.
  Existing explicitly saved sizes are preserved. The title and status use At a
  Glance's 13/17 proportions and regular/semibold hierarchy. Set this percentage to the
  current stock **Row scaling** to match manually; the SDK cannot read that setting.
- Each row's **Progress bar** can be **Automatic**, **Off**, or **On**. Automatic
  recognizes HA `%` units or one explicit percentage in displayed text/attributes;
  Off keeps the bar hidden. On reveals optional progress entity/attribute picks
  for a custom source, read as 0–100 percent, so remaining-time text can have a
  separate completion bar. Empty progress overrides follow the displayed value source.
  Progress sources share subscriptions and count toward the same 16-entity limit.
  Values outside 0–100, unavailable data and ambiguous multiple percentages never produce a fill;
  ordinary numbers such as ETA minutes are not progress. The track's space stays
  reserved on non-percent entries so the chip and clock never jump during rotation.
- **Show percentage text** is on by default. Turn it off to let a valid progress
  bar replace its matching percentage digits while retaining useful activity or
  remaining-time text. With no valid bar (including Off), percent text is retained;
  an unrelated percentage is not removed when the bar uses an independent source.
  The option is hidden when **Progress bar** is **Off**, without clearing its saved
  preference.
- **Live indicator is off by default.** An optional per-row light has a softly
  feathered halo and one slow brightness pulse;
  the entity icon stays static. It only appears with valid subscribed sources,
  never for preview samples, and becomes static with **None** or disabled system
  animations. It stops when the row/view/screen disappears. It indicates current
  subscription availability, not a guarantee of how frequently an integration
  measures its physical appliance.
- **Show overlay** off disables all overlay scopes and stops sample preview,
  without disabling the independent dashboard card. Overlay live mode requires the screen to be on and
  Kiosk Satellite to be in the foreground. **Dashboard only** excludes the screensaver; it does not mean
  displaying over other apps, menus or camera screens.
- On the dashboard the overlay uses KS's ordinary layer, below native menus,
  cameras and voice surfaces. Screensaver mode uses its upper overlay layer.
  On KS 2026.11.1+, native notification, intercom and announcement cards are above
  that upper layer too; the plugin needs no temporary layer or redraw workaround.
  Switching layers retains live subscriptions and the current rotation; leaving
  the allowed scope, screen-off or backgrounding releases overlay-only sources and timers.
  Resuming waits for fresh data. Stock covers/Lockdown follow KS's own layer rules.
- Preview itself never subscribes to HA; an enabled card keeps its real feed.
  KS does not expose a general "covered by menu"
  event: feeds can remain live while a KS surface temporarily covers the ordinary
  layer. Activity backgrounding and screen-off are tracked separately.

### Optional sources and conditions

Each row has an optional **Notification label**. **Use different sources** reveals
**Status source** and its attribute, **Icon source**, then **Visibility source**
and its attribute immediately before **Show when** / **Compare with**. Progress
controls follow together. Blank sources use the **Primary entity**, not each other.
Turning different sources off ignores their saved values without deleting them.

The current KS notification editor renders one ordered form: its list-row schema
does not support section headings or field groups (and rejects `group` on row
fields). This plugin keeps related controls adjacent and names their purpose rather
than declaring unsupported headings. True in-editor sections require host support;
the plugin does not replace the native settings system.

An **attribute** is an extra value attached to an entity in Home Assistant.
Leave each attribute field blank to use that source's state. If you need an
attribute, look at that entity under **Home Assistant > Developer tools > States**
and copy its name, for example `remaining` or `completion` if it provides one.
There is no automatic attribute picker in this version.

Value and condition sources can select an exact **top-level attribute name**.
Only scalar text, booleans and numbers are supported, not objects, lists, paths
or templates. Missing attributes fail closed. Displayed state numbers use the
device locale and the value entity's `unit_of_measurement`; attribute values do
not inherit that unit. Common binary states have readable labels such as Open,
Closed, Detected and Clear. Other integration state strings are shown as supplied
by HA; this is not HA's full frontend translation/formatting engine.

| Show when | Comparison |
| --- | --- |
| Available | Primary, value and condition data are available and usable |
| Equals / Does not equal | Exact, case-sensitive raw HA state or selected scalar attribute |
| Greater than / At least / Less than / At most | Finite plain decimal numbers; use `25.5`, not `25,5`, units or expressions |

`unknown`, `unavailable`, missing, connecting, disconnected, not-configured and
oversized data never match, **even Does not equal**. Booleans in attributes compare
as `true` or `false`. A disconnected icon source uses a generic icon while status
reports the problem; unavailable primary/value/condition sources hide that row.
Transport and configuration failures appear in the plugin's runtime status,
separately from ordinary nonmatching conditions.

### Practical source examples

These are illustrative mappings, not entities installed by this plugin. Use the
entities and attributes your own integrations provide.

| Notification | Status text | Visibility | Progress |
| --- | --- | --- | --- |
| Dryer | Primary entity reports `24 min remaining`; no override needed | Optionally choose its completion sensor as **Visibility source**, **Show when > Less than**, **Compare with > 100** | **Progress bar > On**, **Progress source** = the completion sensor, reporting 0–100 |
| Vacuum | Primary entity is the vacuum. Enable different sources and choose a status sensor reporting `Cleaning - bedroom` as **Status source** | Keep the vacuum as the visibility source and compare its state with `cleaning` | Choose its separate 0–100 cleaning-progress sensor |
| Vehicle arrival | A status/ETA sensor reports `12 min` or `Arrived` | **Available** keeps the arrived state eligible while that source remains valid | Choose a separate trip-completion sensor; arrival can report exactly 100 |

Trip completion is **not** inferred from ETA minutes. The plugin does not invent
room names, compute routes or create helpers. **Automatic** progress recognizes a
valid percentage in the displayed value; use **On** when progress comes from a
different entity or a plain numeric attribute. These numbers always mean 0–100
percent, not an arbitrary minimum/maximum range.

Turn **Show percentage text** off to remove redundant percent digits only while a
matching valid bar is shown. Status such as `Cleaning - bedroom` and time remaining
stays readable. The live light is optional; leave it off for a quiet default.

### Placement is manual

Choose any of nine anchors, horizontal and vertical offsets, and adaptive or custom
width. Adaptive width responds to orientation; Custom keeps your explicit
220–640 dp width. Positive offsets move right/down; negative offsets move left/up. KS caps
the chip to available screen space and keeps it within a 12 dp edge inset.

Horizontal and vertical offsets use exact numeric entry in 1 dp increments,
from -2048 to 2048 dp. Tap the current value on the kiosk to edit it; in Remote
Admin, type the value and leave the field or press Enter. Existing saved offsets
keep their values.

**There is no automatic clock/widget avoidance.** The current SDK does not expose
stock clock bounds, and the clock can move independently. Check your screensaver's
different layouts using preview and leave adequate space. The plugin does not
inspect private view trees, alter stock screensaver settings, or reserve dashboard
content insets.

### Limits and permissions

Up to 32 notification rows can be configured, but the SDK allows **16 unique HA
entity subscriptions per plugin**. All active row sources count, including overrides;
duplicates share one subscription. Disabled rows do not count. An over-limit
configuration is rejected as a whole with an actionable status message, not silently
truncated. Correcting configuration errors recovers automatically; a runtime SDK
failure asks you to check compatibility and restart the plugin.

Only `overlay`, `host.read` and `dashboard.card` are requested. The card data is
local, session-owned publication to KS, not a second HA connection.
There are no HA service calls, credentials, device-control capability, content actions, dismissal, history or network
libraries in the implementation. KS owns HA authentication and reconnection.
The host provides plugin settings controls, entity pickers and row reordering.

## Build and validate

Install **Python 3**, **JDK 17+**, and an Android SDK with platform 35 and build-tools
35.0.0. Set `ANDROID_HOME` (or `ANDROID_SDK_ROOT`) and `JAVA_HOME` to installed versions.
No Gradle, external Java libraries or Python packages are needed.

```powershell
python tools\test.py
python tools\build.py --android-platform 35 --android-build-tools 35.0.0
python tools\verify_package.py
```

Outputs:

- `dist/ks-live-notifications-0.1.8.zip` — local developer installation package.
- `dist/kiosk-satellite-plugin.json` — byte-identical standalone manifest.
- `dist/ks-live-notifications-0.1.8.zip.sha256` — SHA-256 checksum.

The official SDK and build helpers are vendored at the revision recorded in
[NOTICE](../NOTICE), with their Apache-2.0 licensing intact. SDK classes are compile-time
only, never packaged. The implementation is original Java under `src/`.

The tests compile **all production sources** against the official SDK and Android
platform, then exercise eligibility, formatting, exact subscription limits, ordered
rotation, stale-read races, live updates, preview expiry, subscription changes,
cleanup and restart with a fake host and deterministic clock. Appearance tests
exercise the native chip's actual palette resolver for both materials, signed and
unsigned ARGB, custom/Flip colors, restoration and host theme changes. Controller
tests cover initial attach, event/read ordering, hidden widgets, full-screen/shared
Now Playing transitions, preview cancellation, rotation and Night palette
restoration, screen-off, restart, older hosts and explicit API failures. Card cases
cover independent overlay-off lifecycle, screen-state gating, shared selection,
preview isolation, preserved dwell, bounded/coalesced publications and error cleanup.
They do **not** render
Android views or replace testing in KS. Package verification checks the checksum,
manifest identity, license, size limits, declared card-template bytes and actual
DEX class definitions. Card templates were checked against the shipped KS
2026.12.7 renderer contract. Bounded physical acceptance on KS 2026.12.7 used a
unique temporary plugin ID, byte-identical production Java and detached sources,
initially in an **unsaved** native editor draft. The actual picker,
two mirrored instances, rotation, 3/6/12-column and 1/2-row sizes, progress,
empty/error/recovery, card switches and preview-data isolation were exercised.
This caught and corrected a same-color progress track, missing content insets
and clipped one-row content. Production plugins were left untouched.

Because the editor covers the classic overlay, a separately authorized temporary
**saved view** then verified actual normal-view coexistence on the fleet leader.
The native card and classic overlay matched all three fixture rows and progress.
Card-only, overlay-only, neither/both, preview isolation, no matches,
disconnection and recovery passed. Across both passes, six actual saver/dashboard
cycles, four screen-off/on cycles and six supported plugin disable/enable reloads
passed, including visible card-plus-overlay recovery. Three repeated native-view
returns also passed. Card taps remained passive, classic overlays stayed single,
and the Glass overlay passed touch through to safe native view navigation.
A real native more-info dialog for a fictional sensor covered the classic chip,
and both surfaces returned on close.

A concurrent external saved change was preserved before the quiet-window pass.
The temporary saved view was added/removed with revision-guarded narrow edits;
final saved content **and revision**, production plugin/host settings, fleet
profiles and prior displayed view/screen/saver state matched the fresh baseline.
The test plugin and named runtime idle hold were removed. Followers were not
navigated or given the test plugin; the temporary view was fleet-shared only
during the explicitly approved saved-view pass.

Player/Night cases used detached SDK appearance events, not real playback or
light changes. Other dashboard skins remain unverified. Whole-app frame timings
were recorded, but do not establish a performance baseline or a
rendering-corruption fix. No confirmed upstream host defect emerged.

Display formatting collapses whitespace in labels and values before the
160-character limit, including multiline template indentation and Unicode spaces.
Raw Home Assistant values and exact visibility comparisons are unchanged.
Regression coverage includes the retained indented ETA value, attribute values,
units and length-limit ordering.

**Build and test** CI produces the developer ZIP as an Actions artifact on pushes
and pull requests. The separate **Release** workflow runs only for an explicitly
published release or a retry against an existing release tag; it builds tagged
source and attaches the three required assets with GitHub Actions' bot identity.
No release or pull request is created by the build scripts.

Both workflows explicitly select build-tools 35.0.0, not just Android platform 35.
Installing that package alone does not stop a runner from selecting a newer
preinstalled DEX compiler. The pinned compiler matches the device-tested builds;
the verifier continues to reject classes outside the plugin's namespace.

## On-device acceptance checks

Before calling a release device-tested, install the ZIP on a KS test device and check:

- Live mode over more than one existing screensaver (including dim), without
  changing its settings; stock screen-off, cover and Lockdown behavior remains intact.
- Touches and Back go through normally; the chip neither wakes nor dismisses anything.
- Different screen sizes/orientations, KS UI scales, Android font sizes, light/dark
  KS themes, long labels/values, and the full 580 ms roller with animation disabled too.
- Two-minute preview expiry, stopping via its toggle/settings close/screen-off,
  accurate placement, and no implication of automatic collision avoidance.
- HA disconnection/reconnection, entity removal, unknown/unavailable/large data,
  conditions clearing, and live updates without flicker or dwell resets.
- On KS 2026.11.1+, initial attach during Clock Night mode, custom colors in Native
  and Glass, Night mode exit, Flip cards, Hide widgets, Now Playing takeover and
  native notification/intercom/announcement layering.
- With the optional Now Playing fields, full-screen and paused-player takeover
  during live display and preview; delayed shared-layout reporting, orientation
  changes, shared Night colors and return to normal eligibility. In both kiosk
  and Remote Admin row editors, Duplicate/Save/Cancel with advanced sources and
  the 31-to-32-row boundary. Native kiosk-editor interactions and real media/
  orientation transitions remain unexercised; bounded fixture acceptance is
  described below.

No physical-device or emulator rendering verification is implied by the JVM/build
checks. KS Remote Admin screenshots may omit native overlays; use a device screenshot
when verifying visuals.

The new Duplicate flow was checked in a local browser using the unmodified KS
2026.11.29 Remote Admin list/editor components and this plugin's actual schema.
Unsaved-draft copying, advanced and hidden fields, required-field validation,
Save/Cancel and the 31-to-32-row boundary passed with loopback-only fixture data;
no kiosk or Home Assistant was contacted. This does not verify the native Flutter
row editor or Android overlay rendering. The real production controller and
palette resolver cover full-screen, unchanged/paused, shared day/night and
initial/event race scenarios in the deterministic JVM harness.

Version 0.1.8 additionally used an isolated temporary plugin ID on Android 17 /
KS 2026.11.29 (2000x1200 landscape), with byte-identical production Java sources.
Fourteen bounded detached SDK scenarios and native framebuffer captures checked
Night attachment, full-screen and unchanged paused-player suppression, shared
day/Night colors in Native and Glass, hidden widgets, preview stopping without
automatic restart, clock exit/reentry and subsequent rotation. The fixture was
removed; production Live settings, host renderer and profile membership were
preserved. These are native View checks using synthetic appearance/entity inputs,
not actual media playback, lux or orientation changes. Native Flutter Duplicate
interactions remain source-verified rather than physically tapped.

Version 0.1.6 was additionally checked on Android 17 (2000x1200 landscape),
KS 2026.11.3, using an isolated temporary plugin ID with identical production Java
and a private acceptance adapter. Native framebuffer captures confirmed initial
night attachment, night/day events, custom foreground/background/Flip colors in
Native and Glass, palette restoration, hidden/unhidden widgets, dashboard palette,
older-host fallback and signed 1 dp placement. The real host API discovery and
initial appearance read succeeded. Night and Now Playing transition payloads were
detached SDK fixtures, not forced sensor, HA, clock or media states; real lux-driven
transitions and actual media takeover were not induced. The temporary ID was removed,
and production plugin binaries/source/settings, host settings, Fleet membership and
renderer were verified unchanged.

The exact KS 2026.11.3 Remote Admin number renderer was exercised offline with
typed signed/boundary/1 dp values and fractional/out-of-range/empty rejections.
Native offset changes were checked in framebuffer captures; native keyboard
interaction remains source-verified rather than physically exercised.
Native notification/intercom/announcement precedence is verified in the shipped
host layer implementation, not by generating household messages or calls.
These checks do not claim to fix or validate the separate Flutter Skia
external-texture defect.

After releasing 0.1.7, an isolated temporary plugin ID on the same Android 17 / KS
2026.11.3 test device rendered the retained multiline ETA as "Home in 7 min" in
native framebuffer captures. The hash-identical production Java used detached SDK
entity/appearance fixtures, with no real Home Assistant subscriptions or state
changes. Native/Glass, night/day restoration, hidden widgets and signed 1 dp
placement were also checked. The fixture was removed, leaving production plugin
settings, host settings, profile membership and renderer unchanged.

The broader physical checks below predate the Night mode integration.

Physical coverage is Android 8.1 (Lenovo StarView, 1280×800 landscape and
800×1280 portrait) and Android 17 (Fire Max 11, 2000×1200 landscape), on KS
2026.10.45. The Android 8.1 display
was checked with isolated simulated HA values, dashboard/screensaver transitions,
all three scopes, both styles, inheritance, screen-off and background/resume.
Both devices were checked with the washer icon, text and progress at 100%, 130%
and 180% plugin text/icon size using native-resolution ADB framebuffer captures.
Settled content matched pixel-for-pixel with motion off and after the roller,
including reuse of both content rows. KS supplies vector icon outlines drawn at
their final bounds; this plugin does not upscale cached icon bitmaps.
The vehicle, dryer and vacuum demo icons were also inspected on Android 17.
Single static notifications were checked across screensaver-to-dashboard changes
without relying on another value update or rotation to paint the first frame.

The portrait pass checked adaptive width, a custom width capped to the viewport,
long labels/status, 180% text/icon size, offsets, three-row rotation and progress.
Native styling was checked on the light-theme dashboard, and Glass over the
built-in Image URL screensaver using a public nature photograph, not household
photos. An isolated demo source was made unavailable and restored. A separate
device-local HA connection failure was induced by temporarily pointing only the
test kiosk at a verified closed loopback port, then restoring its connection:
stale content hid and fresh content returned without restarting the plugin.
Shared HA, credentials and network configuration were untouched. Exact host,
plugin and demo-helper settings were restored, preserving portrait and lights off.

Remote Admin's actual notification editor was checked for field order, plain
labels, conditional progress controls and canceled-draft preservation. The test
device's restricted menu did not expose native Settings; its editor rendering
remains an acceptance gap rather than a claimed pass. Native list-row headings
are unsupported in the verified host schema/renderer.

Core/controller tests also cover disconnect and lifecycle behavior. Additional
screensaver renderers, KS UI scales/Android font sizes, abrupt shared-server
outages and prolonged intermittent network loss remain broader coverage gaps.
These two devices do not establish sharpness on every Android version or GPU.
The earlier demo video predates the new light-off preference, display scopes and
Native/Glass style controls; it is not evidence of those newer changes.

See [CONTRIBUTING.md](../CONTRIBUTING.md) for development and the manual release
checklist, and [CHANGELOG.md](../CHANGELOG.md) for release changes.
