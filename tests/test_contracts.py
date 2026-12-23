"""Manifest and passive native overlay contracts; no Android runtime required."""
import json
from pathlib import Path
import unittest

ROOT = Path(__file__).resolve().parents[1]
MANIFEST = json.loads((ROOT / "kiosk-satellite-plugin.json").read_text(encoding="utf-8"))


class ContractsTest(unittest.TestCase):
    def test_least_privilege(self):
        self.assertEqual(MANIFEST["capabilities"], ["overlay", "host.read", "dashboard.card"])
        self.assertEqual([cmd["id"] for cmd in MANIFEST["commands"]], ["tapNotification"])
        self.assertEqual(MANIFEST["apiVersion"], 1)
        self.assertEqual(MANIFEST["minAppVersion"], "2026.12.18")
        self.assertLess((ROOT / "kiosk-satellite-plugin.json").stat().st_size, 32768)

    def test_native_card_shares_sources_and_routes_configured_taps(self):
        card, = MANIFEST["dashboard"]["cards"]
        self.assertEqual(card["key"], "live-notification")
        self.assertEqual(card["group"], "information")
        self.assertNotIn("settings", card)
        template = json.loads((ROOT / "assets" / card["template"]).read_text())
        self.assertEqual(template["type"], "box")
        self.assertEqual(template["padding"], "=config.grid_options.rows == 1 ? size.inset / 2 : size.inset")
        self.assertEqual(template["child"]["gap"], "=(config.grid_options.columns ?? 6) >= 4 ? size.gap : 0")
        self.assertEqual(template["tap"], {
            "action": "=data.notification.tapPath != null ? 'navigate' : 'none'",
            "navigation_path": "=data.notification.tapPath ?? ''",
        })
        self.assertEqual(template["hold"], {"action": "none"})
        self.assertEqual(template["double_tap"], {"action": "none"})
        settings = {s["key"]: s for s in MANIFEST["settings"]}
        self.assertEqual(settings["enabled"]["title"], "Show overlay")
        self.assertTrue(settings["enabled"]["default"])
        self.assertNotIn("cardEnabled", settings)
        expressions = []
        def verify(node):
            if isinstance(node, dict):
                if node.get("type") == "text":
                    self.assertEqual(node["max_lines"], 1)
                if node.get("type") == "progress":
                    self.assertEqual(node["color"], "skin.primary")
                    self.assertEqual(node["track"], "skin.box")
                self.assertNotEqual(node.get("type"), "texture")
                for value in node.values():
                    verify(value)
            elif isinstance(node, list):
                for value in node:
                    verify(value)
            elif isinstance(node, str) and node.startswith("="):
                expressions.append(node)
        verify(template)
        self.assertTrue(any("data.notification.progress" in e for e in expressions))
        self.assertIn("=config.grid_options.rows != 1 && data.notification.showState != false", expressions)
        self.assertIn("=(config.grid_options.columns ?? 6) >= 4", expressions)
        self.assertIn("=config.grid_options.rows == 1 ? size.disc * 0.75 : size.disc", expressions)
        for expression in expressions:
            for unwanted in ("state(", "entity(", "attr(", "now.", "{{"):
                self.assertNotIn(unwanted, expression)

    def test_settings_schema(self):
        groups = [field["group"] for field in MANIFEST["settings"]]
        self.assertEqual(list(dict.fromkeys(groups)),
                         ["Overlay", "Notifications", "Screensaver", "Rotation", "Placement"])
        self.assertEqual(sum(a != b for a, b in zip(groups, groups[1:])), 4)
        def verify(fields):
            previous = set()
            self.assertLessEqual(len(fields), 50)
            for field in fields:
                self.assertNotIn(field["key"], previous)
                condition = field.get("visibleWhen")
                if condition:
                    self.assertIn(condition["key"], previous)
                    self.assertEqual(len(condition), 2)
                previous.add(field["key"])
                if field["type"] == "list":
                    self.assertLessEqual(len(field["fields"]), 32)
                    self.assertLessEqual(field["maxItems"], 32)
                    row_keys = {item["key"] for item in field["fields"]}
                    self.assertIn(field["row"]["title"], row_keys)
                    verify(field["fields"])
                if field["type"] == "select":
                    self.assertIn(field["default"], field["options"])
                if field["type"] == "number":
                    self.assertLessEqual(field["min"], field["default"])
                    self.assertLessEqual(field["default"], field["max"])
        verify(MANIFEST["settings"])
        entries = next(field for field in MANIFEST["settings"] if field["key"] == "entries")
        action = next(field for field in entries["fields"] if field["key"] == "tapAction")
        self.assertEqual((action["type"], action["default"]), ("action", {}))

    def test_offsets_use_exact_signed_numeric_entry(self):
        settings = {field["key"]: field for field in MANIFEST["settings"]}
        for key, default in (("offsetX", 0), ("offsetY", -32)):
            field = settings[key]
            self.assertEqual(field["type"], "number")
            self.assertEqual(field["input"], "field")
            self.assertEqual(field["default"], default)
            self.assertEqual((field["min"], field["max"], field["step"]), (-2048, 2048, 1))
            self.assertEqual(field["unit"], "dp")
        self.assertEqual([field["key"] for field in MANIFEST["settings"]
                          if field.get("input") == "field"], ["offsetX", "offsetY"])

    def test_no_screensaver_control_or_touch_actions(self):
        source = (ROOT / "src/com/shymoose/livenotifications/LiveNotificationsPlugin.java").read_text()
        for disallowed in ("setContentInsets(", "publishScreensaver", "startScreensaver",
                           "stopScreensaver", "haCall(", "setOnClickListener"):
            self.assertNotIn(disallowed, source)
        self.assertIn(".onTop(onTop).touchable(touchable).closeOnBack(false)", source)
        self.assertIn("config.allows(screensaver)", source)
        chip = (ROOT / "src/com/shymoose/livenotifications/NotificationChip.java").read_text()
        self.assertIn("theme.card()", chip)
        self.assertIn('theme.color("onSurface")', chip)
        self.assertIn("setSingleLine(true)", chip)
        self.assertIn("setEllipsize(TextUtils.TruncateAt.END)", chip)
        self.assertIn("ValueAnimator.areAnimatorsEnabled()", chip)
        self.assertIn("setDuration(580)", chip)
        self.assertIn("setClipToOutline(true)", chip)
        self.assertIn('ofFloat(outgoing, "rotationX", 0, 60)', chip)
        self.assertIn('ofFloat(current, "rotationX", -60, 0)', chip)
        self.assertIn("getHeight() * 0.70f", chip)
        self.assertIn("label.setTextSize(13 * scale)", chip)
        self.assertIn("value.setTextSize(17 * scale)", chip)
        self.assertIn("theme.typeface(600)", chip)
        self.assertIn("value == null ? INVISIBLE : VISIBLE", chip)
        self.assertIn("getWidth() * percent / 100f", chip)

    def test_simple_settings_preserve_saved_choices(self):
        settings = {field["key"]: field for field in MANIFEST["settings"]}
        fields = {field["key"]: field for field in settings["entries"]["fields"]}
        self.assertEqual(settings["textScale"]["default"], 100)
        self.assertEqual(settings["motion"]["title"], "Motion")
        self.assertEqual(settings["motion"]["options"], ["Roller", "None"])
        self.assertIn("live indicator pulse", settings["motion"]["description"])
        self.assertEqual(fields["progressMode"]["options"], ["Automatic", "Off", "On"])
        self.assertIn("choose a progress source", fields["progressMode"]["description"])
        self.assertEqual(fields["showPercentage"]["visibleWhen"],
                         {"key": "progressMode", "notEquals": "Off"})
        self.assertTrue(fields["showPercentage"]["default"])
        self.assertFalse(fields["advanced"]["default"])
        self.assertFalse(fields["liveIndicator"]["default"])
        self.assertEqual(settings["displayScope"]["default"], "Always")
        self.assertEqual(settings["displayScope"]["options"],
                         ["Always", "Screensaver only", "Dashboard only"])
        self.assertEqual(settings["style"]["group"], "Overlay")
        self.assertEqual(settings["style"]["title"], "Style")
        self.assertEqual(settings["style"]["default"], "Native")
        self.assertEqual(settings["style"]["options"], ["Native", "Glass"])
        self.assertEqual(settings["screensaverStyle"]["group"], "Screensaver")
        self.assertEqual(settings["screensaverStyle"]["title"], "Notification style")
        self.assertEqual(settings["screensaverStyle"]["options"],
                         ["Default", "Native", "Glass"])
        self.assertEqual(settings["screensaverStyle"]["default"], "Default")
        for key in ("progressEntity", "progressAttribute"):
            self.assertEqual(fields[key]["visibleWhen"], {"key": "progressMode", "equals": "On"})
        for key in ("iconEntity", "valueEntity", "valueAttribute", "conditionEntity", "conditionAttribute"):
            self.assertEqual(fields[key]["visibleWhen"], {"key": "advanced", "equals": True})

    def test_wrapped_overlay_repaint_lifecycle(self):
        source = (ROOT / "src/com/shymoose/livenotifications/NotificationChip.java").read_text()
        self.assertIn("redrawAfterLayout = this::postInvalidateOnAnimation", source)
        self.assertIn("addOnGlobalLayoutListener(redrawAfterLayout)", source)
        self.assertIn("removeOnGlobalLayoutListener(redrawAfterLayout)", source)

    def test_appearance_uses_discovery_and_shared_palette_without_new_settings(self):
        source = (ROOT / "src/com/shymoose/livenotifications/LiveNotificationsPlugin.java").read_text()
        self.assertIn('executeCommand("getHostApi"', source)
        self.assertIn('api.get("commands")', source)
        self.assertIn('api.get("events")', source)
        self.assertIn('host.subscribe("screensaver.appearance");\n                        readAppearance();', source)
        self.assertIn("revision != appearanceRevision", source)
        self.assertIn("request != appearanceRead", source)
        self.assertIn("currentSession != session", source)
        chip = (ROOT / "src/com/shymoose/livenotifications/NotificationChip.java").read_text()
        self.assertIn("colors = new Colors(theme, darkSurface, appearance)", chip)
        self.assertIn("label.setTextColor(colors.label)", chip)
        self.assertIn("value.setTextColor(colors.value)", chip)
        self.assertIn("drawable.setTint(colors.icon)", chip)
        self.assertIn("progress.colors(colors.track, colors.fill)", chip)
        self.assertIn("indicator).setColor(colors.light)", chip)
        self.assertIn("outgoing.bind(outgoing.bound)", chip)
        self.assertFalse(any(field["key"].startswith("night") for field in MANIFEST["settings"]))

    def test_notification_editor_order_and_plain_language(self):
        entries = next(field for field in MANIFEST["settings"] if field["key"] == "entries")
        fields = entries["fields"]
        self.assertEqual([field["key"] for field in fields], [
            "enabled", "entity", "label", "showState", "advanced",
            "valueEntity", "valueAttribute", "iconEntity",
            "conditionEntity", "conditionAttribute", "rule", "operand",
            "progressMode", "progressEntity", "progressAttribute", "showPercentage",
            "liveIndicator", "tapAction",
        ])
        by_key = {field["key"]: field for field in fields}
        for key, title in (
            ("entity", "Primary entity"), ("label", "Notification label"),
            ("valueEntity", "Status source"), ("valueAttribute", "Status attribute"),
            ("iconEntity", "Icon source"), ("conditionEntity", "Visibility source"),
            ("conditionAttribute", "Visibility attribute"), ("progressEntity", "Progress source"),
        ):
            self.assertEqual(by_key[key]["title"], title)
        allowed_types = {"boolean", "entity", "string", "select", "action"}
        for field in fields:
            self.assertIn(field["type"], allowed_types)
            self.assertNotIn("group", field)
            copy = field["title"] + " " + field.get("description", "")
            for jargon in ("scalar", "top-level", "operand", "subscription"):
                self.assertNotIn(jargon, copy.lower())
        for key in ("valueAttribute", "conditionAttribute", "progressAttribute"):
            help_text = by_key[key]["description"]
            self.assertIn("leave blank", help_text.lower())
            self.assertIn("state", help_text)
            self.assertIn("attribute", help_text)
        self.assertIn("0 to 100", by_key["progressEntity"]["description"])

    def test_label_only_uses_existing_status_role_on_both_surfaces(self):
        entries = next(field for field in MANIFEST["settings"] if field["key"] == "entries")
        field = next(field for field in entries["fields"] if field["key"] == "showState")
        self.assertEqual((field["type"], field["default"], field["title"]), ("boolean", True, "Show state"))
        self.assertNotIn("visibleWhen", field)
        chip = (ROOT / "src/com/shymoose/livenotifications/NotificationChip.java").read_text()
        self.assertIn("label.setVisibility(item.showState ? VISIBLE : GONE)", chip)
        self.assertIn("value.setText(item.statusText())", chip)
        self.assertIn("valueSize.topMargin = item.showState ? theme.px(4) : 0", chip)
        self.assertIn("setContentDescription(next.description())", chip)
        self.assertNotIn('next.label + ", " + next.value', chip)
        template = json.loads((ROOT / "assets/cards/live-notification.json").read_text())
        heading, status, progress = template["child"]["children"][1]["children"]
        self.assertEqual(heading["visible"], "=config.grid_options.rows != 1 && data.notification.showState != false")
        self.assertNotIn("visible", status)
        self.assertEqual((status["size"], status["weight"]), ("=size.state", "semibold"))
        self.assertNotIn("showState", progress["visible"])

    def test_notification_rows_use_standard_duplicate_control(self):
        entries = next(field for field in MANIFEST["settings"] if field["key"] == "entries")
        self.assertIs(entries["duplicate"], True)
        self.assertEqual(entries["maxItems"], 32)
        self.assertEqual(entries["type"], "list")
        self.assertFalse(any(field["key"] == "duplicate" for field in entries["fields"]))


if __name__ == "__main__":
    unittest.main()