<div align="center">

<img src="assets/icon.png" alt="Live notifications" width="96">

# Live notifications for Kiosk Satellite

### Know what matters without opening a dashboard.

<p>
<a href="https://github.com/jxlarrea/kiosk-satellite"><img src="https://img.shields.io/badge/Kiosk%20Satellite-2026.12.18%2B-41BDF5.svg" alt="Kiosk Satellite 2026.12.18 or newer"></a>
<a href="https://github.com/dimatx/kiosk-satellite-live-notifications/releases/latest"><img src="https://img.shields.io/github/v/release/dimatx/kiosk-satellite-live-notifications?label=Release&color=e2702f" alt="The latest release"></a>
<a href="https://github.com/dimatx/kiosk-satellite-live-notifications/actions/workflows/build.yml"><img src="https://img.shields.io/github/actions/workflow/status/dimatx/kiosk-satellite-live-notifications/build.yml?branch=main&label=Build" alt="The state of the build"></a>
<a href="https://github.com/dimatx/kiosk-satellite-live-notifications/blob/main/LICENSE"><img src="https://img.shields.io/badge/License-Apache--2.0-green.svg" alt="Apache-2.0 license"></a>
</p>

A [Kiosk Satellite](https://github.com/jxlarrea/kiosk-satellite) plugin that shows one live update at a time on your dashboards and screensavers, and as a native-dashboard card.

<p>
<a href="https://kiosksatellite.com/redirect/plugin/?repository=dimatx/kiosk-satellite-live-notifications"><img src="https://kiosksatellite.com/img/badges/plugin-add.svg" alt="Install in Kiosk Satellite"></a>
</p>

<p>
<a href="https://github.com/dimatx/kiosk-satellite-live-notifications#get-started">Get started</a> &middot;
<a href="https://github.com/dimatx/kiosk-satellite-live-notifications#what-it-shows">What it shows</a> &middot;
<a href="https://github.com/dimatx/kiosk-satellite-live-notifications#layout">Layout</a> &middot;
<a href="https://github.com/dimatx/kiosk-satellite-live-notifications/blob/main/CHANGELOG.md">Changelog</a> &middot;
<a href="https://github.com/dimatx/kiosk-satellite-live-notifications#contributing">Contributing</a>
</p>

<p>
<img src="docs/screenshots/native-context.png" alt="A native notification above the clock" width="380">
<img src="docs/screenshots/glass-context.png" alt="A glass notification over a photo screensaver" width="380">
</p>

</div>

## Features

- **Show only what's relevant.** Rules check state or numbers, and unknown or unavailable data never appears.
- **Stay in the flow.** Notifications rotate in your order, 3–120 s each; a single one stays still.
- **Match your screen.** Native follows the KS theme; Glass is dark and translucent.
- **Track progress at a glance.** A progress bar reads a displayed percentage or a 0–100 source.

Also built in:

- 🧺 **Laundry, vacuum, arrivals.** Show time left, progress or a vehicle on its way.
- 🃏 **A dashboard card.** The same list, rules and timing on a native dashboard.
- 🌙 **Night colors.** Native and Glass follow the clock's Night colors on KS 2026.11.1+.
- 📍 **Placement.** Nine anchors with offsets and an adaptive or custom width.
- 🔒 **Read-only.** It reads only the entities you choose.

<details>
<summary><b>Every feature in detail</b></summary>

- **One at a time.** Notifications rotate in your order, 3–120 s each. A single notification stays still.
- **Visibility rules.** Show when an entity is available, in an exact state or past a numeric comparison. Unknown or unavailable data never shows.
- **Name only or name and state.** **Show state** on displays the label and state; off shows only the name or **Notification label**, in larger text.
- **Progress bars.** **Automatic** reads a displayed percentage; **On** uses a separate 0–100 source; **Off** hides it.
- **Live indicator.** An optional light shows while the data is live. Off by default.
- **Two styles.** **Native** follows the KS theme; **Glass** is dark and translucent. A separate screensaver style defaults to **Overlay > Style**.
- **Motion.** Choose **Roller** or **None**.
- **Duplicate rows.** Open a row, choose **Duplicate**, edit, then **Save**. Not available at 32 rows.
- **Night-aware overlay.** The overlay hides when the clock hides widgets at night or a full-screen player is shown. The card is unaffected.
- **A card that matches.** The card shares the overlay's list, rules and timing, follows the dashboard skin and shows **No notifications right now** when nothing matches. It needs no separate switch.
- **Limits.** Up to 32 rows, using up to 16 unique entities.

See the [reference](docs/reference.md) for every setting, source examples, limits and card details.

</details>

## Get started

You need [Kiosk Satellite](https://github.com/jxlarrea/kiosk-satellite) **2026.12.18** or newer (Android 8.0+).

1. **Install it.** Use the install badge above, or open **Settings → Plugin Manager → Add plugin** and paste `https://github.com/dimatx/kiosk-satellite-live-notifications`.
2. **Turn it on.** Enable **Live notifications** on each kiosk.
3. **Add a notification.** Open **Live notifications**, choose **Add notification**, and pick a **Primary entity**. Its name, icon and state fill in automatically. Choose **Show when** to control visibility.
4. **Set the overlay.** Under **Overlay**, set **Show on** (Always, Screensaver only, Dashboard only) and **Style**.
5. **Place it.** Under **Placement**, turn on **Preview notifications** to position the chip, then turn it off.

To make a notification interactive, edit its row and choose **Tap action**. The KS action picker can navigate to a dashboard view, open an app, or run a Home Assistant action. Tapping the live overlay or native dashboard card runs the action for the notification on screen. Preview samples never run actions.

For a card, add **Live notifications** from the native dashboard's card picker. For card-only use, turn **Show overlay** off and leave the plugin enabled.

Older Kiosk Satellite: [0.1.9](https://github.com/dimatx/kiosk-satellite-live-notifications/releases/tag/v0.1.9) for 2026.12.3–2026.12.17, [0.1.8](https://github.com/dimatx/kiosk-satellite-live-notifications/releases/tag/v0.1.8) (overlay only) for 2026.10.42–2026.12.2.

## What it shows

| Setting | Behavior |
| --- | --- |
| Rotation | One notification at a time, in your order, 3–120 s each. A single notification stays still. |
| Show when | Available, exact state, or numeric comparison. Unknown or unavailable data never shows. |
| Show state | On: label and state. Off: only the name or **Notification label**, in larger text. |
| Progress bar | **Automatic** reads a displayed percentage; **On** uses a separate 0–100 source; **Off** hides it. |
| Live indicator | Optional light while the data is live. Off by default. |
| Style | **Native** follows the KS theme; **Glass** is dark and translucent. |
| Screensaver style | **Default** follows **Overlay > Style**. |
| Motion | **Roller** or **None**. |
| Duplicate | Open a row and choose **Duplicate**, edit, then **Save**. Not available at 32 rows. |

The card shares the overlay's list, rules, timing and tap actions. Up to 32 rows, using up to 16 unique entities. See the [reference](docs/reference.md) for every setting, source examples, limits and card details.

## Layout

| Control | Options |
| --- | --- |
| Position | Nine anchors, plus horizontal and vertical offsets |
| Width | Adaptive or custom |

Placement is manual, with no automatic clock or widget avoidance. Use preview to leave room.

## Where data goes

It reads only the entities you choose, through Kiosk Satellite's Home Assistant connection. It never sees your token, calls services or sends data elsewhere. Permissions: `overlay`, `host.read`, `dashboard.card`.

## Contributing

- **Test:** `python tools\test.py`
- **Build:** `python tools\build.py --android-platform 35 --android-build-tools 35.0.0`, then `python tools\verify_package.py`
- **Release:** publish a `vX.Y.Z` release and the **Release** workflow attaches the assets. Never upload them by hand.
- **More:** [CONTRIBUTING.md](CONTRIBUTING.md), [changelog](CHANGELOG.md) and [Issues](https://github.com/dimatx/kiosk-satellite-live-notifications/issues).
## More Kiosk Satellite plugins

- [Navigation bar](https://github.com/dimatx/kiosk-satellite-navbar) — navigation for pages, menus and camera views
- [Action bar](https://github.com/dimatx/kiosk-satellite-action-bar) — controls for lights, shades, locks and more
- [Uptime card](https://github.com/dimatx/kiosk-satellite-uptime-card) — monitor status at a glance
- [Door card](https://github.com/dimatx/kiosk-satellite-door-card) — door and lock status at a glance
- [Leak card](https://github.com/dimatx/ks-leak-card) — leak and battery status at a glance
- [Vehicle card](https://github.com/dimatx/kiosk-satellite-vehicle-card) — battery, charging and controls for your car
- [Battery card](https://github.com/dimatx/kiosk-satellite-battery-card) — low and critical batteries at a glance
- [Days until card](https://github.com/dimatx/ks-days-until-card) — countdown to your next event

## Credits

Built with the [Kiosk Satellite plugin SDK](https://github.com/jxlarrea/kiosk-satellite-plugins) by [@jxlarrea](https://github.com/jxlarrea). Inspired by [ks-live-activities](https://github.com/jtscott/ks-live-activities). Screenshot credits: [docs/screenshots](docs/screenshots/README.md).

## License

Apache-2.0. See [LICENSE](LICENSE) and [NOTICE](NOTICE).