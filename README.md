<img src="assets/icon.png" alt="" width="64" align="right">

# Live notifications for Kiosk Satellite

<p align="center">
  <img src="docs/screenshots/native-context.png" alt="Native notification above the clock" width="360">
  <img src="docs/screenshots/glass-context.png" alt="Glass notification over a photo screensaver" width="360">
</p>

**Know what matters without opening a dashboard.**

Laundry time left, vacuum progress, a vehicle arriving: your kiosk shows one live update at a time, on dashboards and screensavers. Add the same list as a native-dashboard card. **Requires [Kiosk Satellite](https://github.com/jxlarrea/kiosk-satellite) 2026.12.18 or newer** (Android 8.0+).

## Highlights

- **Show only what's relevant.** Rules check state or numbers, and unknown or unavailable data never appears.
- **Stay in the flow.** Notifications rotate in your order, 3–120 s each; a single one stays still.
- **Match your screen.** Native follows the KS theme; Glass is dark and translucent.
- **Track progress at a glance.** A progress bar reads a displayed percentage or a 0–100 source.

## Install

[![Install in Kiosk Satellite](https://kiosksatellite.com/img/badges/plugin-add.svg)](https://kiosksatellite.com/redirect/plugin/?repository=dimatx/kiosk-satellite-live-notifications)

Or open **Settings → Plugin Manager → Add plugin** and paste `https://github.com/dimatx/kiosk-satellite-live-notifications`. Enable **Live notifications** on each kiosk.

Older KS: [0.1.9](https://github.com/dimatx/kiosk-satellite-live-notifications/releases/tag/v0.1.9) for 2026.12.3–2026.12.17, [0.1.8](https://github.com/dimatx/kiosk-satellite-live-notifications/releases/tag/v0.1.8) (overlay only) for 2026.10.42–2026.12.2.

## Set up

1. Open **Live notifications** and choose **Add notification**.
2. Pick a **Primary entity**. Its name, icon and state fill in automatically. Choose **Show when** to control visibility.
3. Under **Overlay**, set **Show on** (Always, Screensaver only, Dashboard only) and **Style**.
4. Under **Placement**, turn on **Preview notifications** to position the chip, then turn it off.

For a card, add **Live notifications** from the native dashboard's card picker. For card-only use, turn **Show overlay** off and leave the plugin enabled.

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

Native and Glass follow the clock's Night colors on KS 2026.11.1+. The overlay hides when the clock hides widgets at night or a full-screen player is shown. The card is unaffected.

The card shares the overlay's list, rules and timing, follows the dashboard skin, and shows **No notifications right now** when nothing matches. It is read-only and needs no separate switch.

Up to 32 rows, using up to 16 unique entities. See the [reference](docs/reference.md) for every setting, source examples, limits and card details.

## Layout

| Control | Options |
| --- | --- |
| Position | Nine anchors, plus horizontal and vertical offsets |
| Width | Adaptive or custom |

Placement is manual, with no automatic clock or widget avoidance. Use preview to leave room.

## Privacy

Private by design: it reads only the entities you choose, through Kiosk Satellite's Home Assistant connection, and never sees your token, calls services or sends data elsewhere. Permissions: `overlay`, `host.read`, `dashboard.card`.

## Development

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