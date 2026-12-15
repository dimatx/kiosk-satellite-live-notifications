<img src="assets/icon.png" alt="" width="64" align="right">

# Live notifications for Kiosk Satellite

**A rotating live-status bar for your [Kiosk Satellite](https://github.com/jxlarrea/kiosk-satellite) wall display.**
See the laundry's time remaining, a vacuum's progress or a vehicle's arrival time,
one notification at a time. It sits over your dashboard or existing screensaver,
without replacing the clock or getting in the way of a touch.
It can also be a native-dashboard card, with or without the overlay.

<p align="center">
  <img src="docs/screenshots/native-context.png" alt="Native notification above the existing Kiosk Satellite clock" width="360">
  <img src="docs/screenshots/glass-context.png" alt="Glass notification over a photo screensaver" width="360">
</p>

**Native** follows KS's theme. **Glass** is a translucent dark surface for photos.

## Why use it

- **One thing at a time.** Relevant notifications rotate in your chosen order,
  with time to read each one. A single notification stays still.
- **Start with one entity.** Its name, icon and state fill themselves in.
  Separate sources for text, icons, visibility and progress are optional.
- **Only when it matters.** Show an appliance while it's running, or a sensor
  above a threshold. Missing or unavailable data doesn't become a stale notice.
- **Dashboard, screensaver, or both.** Choose **Always**, **Screensaver only**
  or **Dashboard only**, without changing your screensaver.
- **Fits KS.** Native colors, icons and type, with an optional Glass style.
  A gentle roller changes the content inside a stationary chip; motion can be off.
- **Read-only.** No buttons, service calls, tap actions or touch interception.
  Nothing to dismiss and no notification history.

## Installation

Requires Kiosk Satellite **2026.12.18+**, Android
**8.0+**, and a KS connection to Home Assistant for live values.
The per-notification **Show state** setting needs the higher settings-field
limit first released in KS 2026.12.18.
For KS 2026.12.3–2026.12.17, [0.1.9](https://github.com/dimatx/kiosk-satellite-live-notifications/releases/tag/v0.1.9)
retains the manual card switch and label-plus-state display.
[0.1.8](https://github.com/dimatx/kiosk-satellite-live-notifications/releases/tag/v0.1.8)
remains the overlay-only option for KS 2026.10.42–2026.12.2.

[![Install in Kiosk Satellite](https://kiosksatellite.com/img/badges/plugin-add.svg)](https://kiosksatellite.com/redirect/plugin/?repository=dimatx/kiosk-satellite-live-notifications)

You can also open **Plugin Manager > Add plugin** and paste:

```text
https://github.com/dimatx/kiosk-satellite-live-notifications
```

Review the preview, confirm that you trust the plugin, install it, and enable
**Live notifications**. Repository installation includes update checks for new
stable versions.

### First steps

1. Open **Live notifications** and choose **Add notification**.
2. Pick a **Primary entity**. Leave **Use different sources** off to use its
   name, icon and state, then choose when it should show.
3. Under **Overlay**, leave **Show overlay** on, then choose **Show on** and **Style**.
4. Under **Placement**, turn on **Preview notifications** to position the
   chip. It uses clearly labeled sample data, even when your real conditions don't match.
5. Turn preview off. Your eligible notifications now appear in the chosen scope.

Settings are available on the kiosk and in Remote Admin, and take effect as you
save them. Preview also stops when settings close, the screen turns off, or two
minutes pass.

### Native-dashboard card

Add **Live notifications** from the native dashboard's card picker.
For card-only use, turn **Show overlay**
off; leave the plugin itself enabled. This also stops overlay preview.

The card shares your notification list, visibility rules and reading interval.
It follows the dashboard's skin, not the overlay's style, offsets or clock Night
colors. When both surfaces are live they show the same selected notification;
sample preview never reaches the card. Multiple cards mirror the same feed.
With no matches the card keeps its grid space and shows a quiet empty state.

Cards work automatically: their sources run while a card is on any of the kiosk's
dashboards, also under the screensaver, so a card is current the moment the kiosk
wakes, and pause a minute after the last card is removed. A live overlay can still use the same sources independently.
There is no separate card-enable setting.
See the [card reference](docs/reference.md#native-dashboard-card)
for lifecycle and compatibility details.

## Notifications

A notification starts with one entity. **Show when** can check availability, an
exact state, or a numeric comparison. For example, use the dryer's running state
to decide when to show it, and its remaining-time sensor for the text.

Leave **Show state** on for the usual label and state. Turn it off to show only
the entity's friendly name or your **Notification label**, in the larger status
text. Visibility rules, icons and progress bars still work the same way.

On supporting KS hosts, open an existing row and choose **Duplicate**, edit the
copy, then **Save** to append it. The original stays unchanged; the option is
unavailable at 32 rows.

**Progress bar > Automatic** recognizes a displayed percentage. Choose **On**
to use a separate completion sensor, reporting 0–100; choose **Off** to hide it.
Time remaining is not treated as progress. The optional **Live indicator** is
off by default.

See the [source and progress examples](docs/reference.md#practical-source-examples)
for dryers, vacuums and vehicle arrival, including how to use entity attributes.

## Settings

| Group | What it controls |
| --- | --- |
| Overlay | Overlay switch and scope, Native/Glass style and text/icon size |
| Notifications | What each row says, when to show it and optional progress |
| Screensaver | **Notification style**: Default, Native or Glass |
| Rotation | Reading time and motion |
| Placement | Position, offsets, width and sample preview |

**Screensaver > Notification style > Default** inherits **Overlay > Style**,
not the stock screensaver's style. Position,
size and rotation stay shared. On **KS 2026.11.1 or newer**, both Native and Glass
automatically follow the clock's active Night mode colors. When the clock hides
widgets at night, the overlay hides too. Normal colors return when Night
mode ends or you leave the clock. When KS reports full-screen Now Playing,
the overlay hides and preview stops. The card remains independent. A shared player layout keeps normal
notification eligibility and the clock's resolved Night colors.
Older hosts without the optional player fields retain their existing visibility;
hosts without the appearance API keep the usual plugin colors.

Placement is manual: use preview to leave room for clocks, widgets and bars.
There is **no automatic collision avoidance**. Adaptive width fits portrait and
landscape; long text stays on one line with an ellipsis.

Up to 32 rows can be configured, using **16 unique HA entities** across their
sources. Reused entities count once. See the [full reference](docs/reference.md)
for every setting, limits and upgrade behavior.

## Privacy

Live notifications reads only the entities you choose, through Kiosk Satellite's
own Home Assistant connection. It never sees a Home Assistant token, calls a
service, or sends data anywhere else. Its permissions are `overlay`, `host.read`
and `dashboard.card`; the card publishes the same evaluated values to KS locally.

## More Kiosk Satellite plugins

- [Navigation bar](https://github.com/dimatx/kiosk-satellite-navbar) — navigation for pages, menus and camera views.
- [Action bar](https://github.com/dimatx/kiosk-satellite-action-bar) — controls for lights, shades, locks and more.
- [Door card](https://github.com/dimatx/kiosk-satellite-door-card) — door and lock status at a glance.
- [Leak card](https://github.com/dimatx/ks-leak-card) — leak and battery status at a glance.

## Credits

Built with the [Kiosk Satellite plugin SDK](https://github.com/jxlarrea/kiosk-satellite-plugins)
by [@jxlarrea](https://github.com/jxlarrea). Conceptually inspired by
[ks-live-activities](https://github.com/jtscott/ks-live-activities).

## License

[Apache-2.0](LICENSE). See [NOTICE](NOTICE) for SDK/tooling attribution and
[screenshot credits](docs/screenshots/README.md) for the documentation images.

[Development guide](CONTRIBUTING.md) · [Changelog](CHANGELOG.md)
