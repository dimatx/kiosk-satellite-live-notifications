// SPDX-License-Identifier: Apache-2.0
package com.shymoose.livenotifications;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import me.jxl.kiosk.plugins.OverlayFactory;
import me.jxl.kiosk.plugins.OverlaySpec;
import me.jxl.kiosk.plugins.PluginHost;

import static com.shymoose.livenotifications.CoreTest.*;

/** Real controller with the official SDK, a deterministic clock and a non-rendering host. */
public final class ControllerTest {
    public static void main(String[] args) throws Exception {
        lifecycleAndReuse();
        perNotificationTapActions();
        initialReadRaces();
        previewLifetime();
        invalidConfigurationAndFailures();
        progressSubscriptions();
        displayScopesAndVisibility();
        screensaverAppearance();
        appearanceReadRaces();
        nowPlayingVisibility();
        nowPlayingPreviewAndRaces();
        appearanceFailuresAndLegacyHosts();
        dashboardCardOnlyLifecycle();
        dashboardCardAndOverlay();
        dashboardCardPublicationAndFailures();
        dashboardCardEmptyAndSurfaceSwitches();
        dashboardCardVisibilityRaces();
        dashboardCardVisibilityValidation();
        dashboardCardSharedDemand();
        labelOnlyCardAndOverlay();
        stopAndRestart();
        System.out.println("ControllerTest: " + checkCount() + " lifecycle assertions passed");
    }

    private static void lifecycleAndReuse() throws Exception {
        Fixture f = new Fixture(Arrays.asList(row("sensor.a"), row("sensor.b"), row("sensor.a")));
        f.settings.put("displayScope", "Screensaver only");
        f.plugin.configure(f.settings);
        check(f.host.entities().isEmpty() && f.host.shows == 0, "inactive startup has no entity feed or overlay");
        check(f.host.subscriptions.containsAll(Arrays.asList("screen.state", "screensaver.state", "screensaver.view")),
            "fixed passive lifecycle subscriptions");
        f.host.complete("isScreensaverActive", true);
        check(f.host.entities().isEmpty(), "wait for confirmed screen state");
        f.host.complete("isScreenOn", true);
        check(f.host.entities().size() == 2, "deduplicated entity subscriptions after both reads");
        check(f.host.shows == 1, "one overlay created for active period");
        check(f.host.spec.onTop() && !f.host.spec.touchable() && !f.host.spec.closeOnBack(), "purely passive overlay");
        check(f.host.spec.width() == OverlaySpec.WRAP && f.host.spec.height() == OverlaySpec.WRAP && f.host.spec.offsetY() == -32,
            "placement defaults reach SDK");
        check(selected(f.plugin) == null, "wait for fresh entity snapshots");
        f.entity("sensor.a", "available", "one");
        check(selected(f.plugin).id == 0, "first row selected");
        f.entity("sensor.b", "available", "two");
        check(selected(f.plugin).id == 0, "new entry does not interrupt");
        f.scheduler.advance(9999);
        check(selected(f.plugin).id == 0, "full dwell");
        f.entity("sensor.a", "available", "changed");
        check(selected(f.plugin).value.equals("changed"), "value updates without interrupting");
        f.scheduler.advance(1);
        check(selected(f.plugin).id == 1, "update did not reset deadline");
        f.entity("sensor.b", "disconnected", null);
        check(selected(f.plugin).id == 2, "current invalidation immediately advances by row order");
        check(f.host.statusError && f.host.status.contains("disconnected"), "connection fault visible in status");
        f.entity("sensor.a", "unavailable", null);
        check(selected(f.plugin) == null && f.host.shows == 1 && f.host.hides == 0,
            "zero eligible items clears content without rebuilding");
        check(f.scheduler.pending() == 0, "zero eligible items has no rotation timer after pending render drains");
        f.entity("sensor.a", "available", "fresh");
        check(f.host.shows == 1 && selected(f.plugin) != null, "availability recovery reuses overlay");
        f.plugin.onEvent("ks.screensaver.view", map("view", null));
        check(f.host.shows == 1, "null saver view must not hide dim-mode overlay");
        f.plugin.onEvent("ks.screen.state", map("on", false));
        check(f.host.entities().isEmpty() && f.host.hides == 1, "screen off releases entity feeds and overlay");
        check(f.scheduler.pending() == 0, "screen off has no timers");
        f.entity("sensor.a", "available", "late old event");
        check(selected(f.plugin) == null, "unsubscribed late event ignored");
        f.plugin.onEvent("ks.screen.state", map("on", true));
        check(f.host.shows == 2 && selected(f.plugin) == null, "wake waits for fresh values instead of reusing stale data");
        f.plugin.onEvent("ks.screensaver.state", map("active", false));
        check(f.host.entities().isEmpty() && f.host.hides == 2, "saver exit tears down active work");
    }

    private static void perNotificationTapActions() throws Exception {
        Map<String, Object> action = map("type", "native_dashboard", "path", "home", "view", "laundry");
        Fixture f = new Fixture(Arrays.asList(map("enabled", false),
            map("entity", "sensor.a", "tapAction", action), row("sensor.b"),
            map("entity", "sensor.c", "tapAction", action)));
        f.host.complete("isScreenOn", true);
        f.host.complete("isScreensaverActive", false);
        f.plugin.onEvent("ks.dashboard.cards", cardState(1, 1));
        f.entity("sensor.a", "available", "a");
        f.entity("sensor.b", "available", "b");
        f.entity("sensor.c", "available", "c");
        f.scheduler.advance(DashboardCard.PUBLISH_MS);
        String path = (String) f.host.cardData.get("tapPath");
        check(path.startsWith("ks://plugin/ks-live-notifications/tapNotification/"), "card publishes a plugin link");
        Map<String, Object> click = map("args", Collections.singletonList(path.substring(path.lastIndexOf('/') + 1)));
        NotificationModel.Item a = selected(f.plugin);
        f.plugin.execute("tapNotification", Collections.emptyMap());
        check(f.host.actions.isEmpty(), "bare command cannot trigger an action");
        f.plugin.execute("tapNotification", click);
        f.plugin.tapOverlay(a);
        check(f.host.actions.equals(Arrays.asList("entries.1.tapAction", "entries.1.tapAction")),
            "both surfaces run the saved action at its original row index");
        f.scheduler.advance(10_000);
        f.plugin.execute("tapNotification", click);
        f.plugin.tapOverlay(a);
        f.plugin.tapOverlay(selected(f.plugin));
        check(f.host.actions.size() == 2 && !f.host.cardData.containsKey("tapPath"),
            "stale card/overlay clicks and unconfigured rows do nothing");
        f.scheduler.advance(10_000);
        f.plugin.tapOverlay(selected(f.plugin));
        check(f.host.actions.get(2).equals("entries.3.tapAction"), "another row runs its own action");
        f.scheduler.advance(10_000);
        f.plugin.execute("tapNotification", click);
        check(f.host.actions.size() == 3, "old token stays invalid after rotation returns to the same row");
        f.settings.put("preview", true);
        f.plugin.configure(f.settings);
        f.plugin.tapOverlay(selected(f.plugin));
        check(f.host.actions.size() == 3, "preview never runs an action");
    }

    private static void initialReadRaces() throws Exception {
        Fixture f = new Fixture(Collections.singletonList(row("sensor.a")));
        f.settings.put("displayScope", "Screensaver only");
        f.plugin.configure(f.settings);
        f.plugin.onEvent("ks.screen.state", map("on", true));
        f.plugin.onEvent("ks.screensaver.state", map("active", true));
        f.host.complete("isScreenOn", false);
        f.host.complete("isScreensaverActive", false);
        check(f.host.entities().size() == 1 && f.host.shows == 1, "events win over older initial reads");
        f.entity("sensor.a", "available", "a");
        f.settings.put("offsetX", 100);
        f.settings.put("width", 400);
        f.settings.put("widthMode", "Custom");
        f.plugin.configure(f.settings);
        check(f.host.spec.offsetX() == 100 && f.host.spec.width() == 400 && f.host.shows == 2,
            "placement changes rebuild exactly once");
        int shows = f.host.shows;
        f.settings.put("motion", "None");
        f.plugin.configure(f.settings);
        check(f.host.shows == shows, "motion changes do not rebuild container");
        f.settings.put("entries", Collections.singletonList(row("sensor.new")));
        f.plugin.configure(f.settings);
        check(f.host.entities().equals(Collections.singleton("ha.entity.sensor.new")), "configure removes unused sources");
        check(selected(f.plugin) == null, "changed entity waits for fresh state");
    }

    private static void previewLifetime() throws Exception {
        Fixture f = new Fixture(Collections.emptyList());
        f.host.complete("isScreenOn", true);
        f.host.complete("isScreensaverActive", false);
        f.settings.put("preview", true);
        f.plugin.configure(f.settings);
        check(selected(f.plugin).label.startsWith("Preview - "), "preview independent of configured entities and conditions");
        check(f.host.entities().isEmpty() && f.host.shows == 1, "preview never subscribes to HA");
        f.scheduler.advance(10_000);
        check(selected(f.plugin).id == 1, "sample preview actually rotates");
        f.plugin.onEvent("settings.page", map("open", false));
        f.scheduler.runReady();
        check(selected(f.plugin) == null && Boolean.FALSE.equals(f.host.saved.get("preview")), "closing settings ends and persists preview off");
        check(f.scheduler.pending() == 0, "closing preview cancels all timers");
        f.plugin.configure(f.settings);
        f.scheduler.advance(LiveNotificationsPlugin.PREVIEW_MS);
        check(selected(f.plugin) == null && f.scheduler.pending() == 0, "preview expires after exactly two minutes");
        f.plugin.configure(f.settings);
        f.plugin.onEvent("ks.screen.state", map("on", false));
        check(selected(f.plugin) == null && f.scheduler.pending() == 0, "screen off stops preview immediately");
        f.plugin.configure(f.settings);
        check(selected(f.plugin) == null, "preview cannot begin with screen off");
        Fixture persisted = new Fixture(Collections.emptyList(), true);
        persisted.host.complete("isScreenOn", true);
        persisted.host.complete("isScreensaverActive", false);
        check(selected(persisted.plugin) == null && Boolean.FALSE.equals(persisted.host.saved.get("preview")),
            "persisted preview never restarts after enabling or app restart");

        Fixture live = new Fixture(Collections.singletonList(row("sensor.a")));
        live.active();
        live.entity("sensor.a", "available", "real");
        live.settings.put("preview", true);
        live.plugin.configure(live.settings);
        check(live.host.entities().isEmpty() && selected(live.plugin).label.startsWith("Preview - "), "preview suspends live values");
        live.settings.put("preview", false);
        live.plugin.configure(live.settings);
        check(live.host.entities().size() == 1 && selected(live.plugin) == null, "preview exit resubscribes and waits for fresh data");
    }

    private static void invalidConfigurationAndFailures() throws Exception {
        List<Map<String, Object>> rows = new ArrayList<>();
        for (int i = 0; i < 17; i++) rows.add(row("sensor.a" + i));
        Fixture invalid = new Fixture(rows);
        invalid.active();
        check(invalid.host.entities().isEmpty() && invalid.host.shows == 0, "over-limit config subscribes to nothing");
        check(invalid.host.statusError && invalid.host.status.contains("17 unique"), "limit has actionable status");
        invalid.settings.put("entries", Collections.singletonList(row("sensor.ok")));
        invalid.plugin.configure(invalid.settings);
        check(invalid.host.entities().size() == 1 && invalid.host.shows == 1, "configuration errors recover when corrected");
        Fixture failed = new Fixture(Arrays.asList(row("sensor.a"), row("sensor.b")));
        failed.host.rejectSubscription = "ha.entity.sensor.b";
        failed.active();
        check(failed.host.entities().isEmpty(), "partial subscription failure rolls back");
        check(failed.host.statusError && failed.host.status.contains("Restart"), "runtime API failure reports recovery");
        check(failed.scheduler.pending() == 0, "runtime failure leaves no timers");
        Fixture badRead = new Fixture(Collections.singletonList(row("sensor.a")));
        badRead.host.callbacks.get("isScreenOn").onResult(false, null, "Read failed");
        check(badRead.host.statusError && badRead.host.status.contains("Read failed"), "failed initial state cannot masquerade as idle");
    }

    private static void stopAndRestart() throws Exception {
        Fixture f = new Fixture(Arrays.asList(row("sensor.a"), row("sensor.b")));
        f.active();
        f.entity("sensor.a", "available", "a");
        f.entity("sensor.b", "available", "b");
        int calls = f.host.hostCalls;
        f.plugin.stop();
        f.scheduler.advance(200_000);
        check(f.scheduler.pending() == 0, "stop cancels every owned callback");
        check(f.host.hostCalls == calls, "stop never uses revoked host");
        Fixture pending = new Fixture(Collections.singletonList(row("sensor.a")));
        FakeHost newer = new FakeHost();
        pending.plugin.stop();
        pending.plugin.start(newer, pending.settings);
        pending.host.complete("isScreenOn", true);
        pending.host.complete("isScreensaverActive", true);
        check(newer.shows == 0, "old-session callbacks ignored after restart");
    }

    private static void progressSubscriptions() throws Exception {
        Map<String, Object> row = row("sensor.activity");
        row.put("progressMode", "On");
        row.put("progressEntity", "sensor.progress");
        row.put("liveIndicator", true);
        Fixture f = new Fixture(Collections.singletonList(row));
        f.active();
        f.entity("sensor.activity", "available", "24 min remaining");
        f.entity("sensor.progress", "available", "65");
        check(f.host.entities().size() == 2 && selected(f.plugin).progress == 65, "controller subscribes to independent progress");
        check(selected(f.plugin).liveIndicator && !f.host.statusError, "valid progress enables live cue");
        f.entity("sensor.progress", "disconnected", "65");
        check(selected(f.plugin).progress == null && !selected(f.plugin).liveIndicator && f.host.statusError,
            "progress disconnect clears fill/light and reports fault without hiding readable value");
        row.put("progressMode", "Off");
        f.plugin.configure(f.settings);
        f.scheduler.runReady();
        check(f.host.entities().size() == 1 && !f.host.statusError, "Off releases extra subscription and clears source warning");
        f.plugin.onEvent("ks.screen.state", map("on", false));
        check(f.host.entities().isEmpty() && selected(f.plugin) == null, "screen off clears live cue model and sources");
    }

    private static void displayScopesAndVisibility() throws Exception {
        Fixture f = new Fixture(Collections.singletonList(row("sensor.a")));
        f.host.complete("isScreensaverActive", false);
        f.host.complete("isScreenOn", true);
        f.scheduler.runReady();
        check(f.host.entities().size() == 1 && !f.host.spec.onTop(), "Always shows in ordinary dashboard layer");
        f.entity("sensor.a", "available", "fresh");
        f.plugin.onEvent("ks.screensaver.state", map("active", true));
        check(f.host.spec.onTop() && f.host.shows == 2 && f.host.hides == 1,
            "screensaver entry replaces only the overlay layer");
        check(selected(f.plugin).value.equals("fresh") && f.host.entities().size() == 1,
            "Always retains its live feed across the layer transition");
        f.plugin.onEvent("ks.screensaver.state", map("active", false));
        check(!f.host.spec.onTop() && f.host.shows == 3, "screensaver exit restores ordinary dashboard layer");
        f.settings.put("displayScope", "Screensaver only");
        f.plugin.configure(f.settings);
        check(f.host.entities().isEmpty() && selected(f.plugin) == null, "screensaver-only pauses on dashboard");
        f.plugin.onEvent("ks.screensaver.state", map("active", true));
        check(f.host.entities().size() == 1 && selected(f.plugin) == null, "scope entry waits for fresh values");
        f.entity("sensor.a", "available", "new");
        f.settings.put("displayScope", "Dashboard only");
        f.plugin.configure(f.settings);
        check(f.host.entities().isEmpty() && selected(f.plugin) == null, "dashboard-only pauses on screensaver");
        f.plugin.onEvent("ks.screensaver.state", map("active", false));
        check(f.host.entities().size() == 1 && !f.host.spec.onTop() && selected(f.plugin) == null,
            "dashboard-only resumes below native surfaces with no stale flash");
        f.entity("sensor.a", "available", "visible");
        f.plugin.visibilityChanged(false);
        f.scheduler.runReady();
        check(f.host.entities().isEmpty() && selected(f.plugin) == null && f.scheduler.pending() == 0,
            "backgrounding stops feeds, content and timers");
        f.plugin.visibilityChanged(true);
        check(f.host.entities().size() == 1 && selected(f.plugin) == null, "foreground resume waits for fresh values");
        f.settings.put("enabled", false);
        f.plugin.configure(f.settings);
        check(f.host.entities().isEmpty() && selected(f.plugin) == null, "global disabled blocks dashboard live mode");
        f.settings.put("displayScope", "Always");
        f.plugin.configure(f.settings);
        f.plugin.onEvent("ks.screensaver.state", map("active", true));
        check(f.host.entities().isEmpty(), "global disabled blocks Always and screensaver live mode");
        f.settings.put("preview", true);
        f.plugin.configure(f.settings);
        check(selected(f.plugin) == null && Boolean.FALSE.equals(f.host.saved.get("preview")),
            "overlay off refuses preview and persists it off");
        f.settings.put("enabled", true);
        f.plugin.configure(f.settings);
        check(selected(f.plugin).label.startsWith("Preview - "), "enabled overlay still supports explicit sample preview");
        f.plugin.visibilityChanged(false);
        check(selected(f.plugin) == null && Boolean.FALSE.equals(f.host.saved.get("preview")),
            "backgrounding stops and clears preview");
    }

    private static NotificationModel.Item selected(LiveNotificationsPlugin plugin) throws Exception {
        Field field = LiveNotificationsPlugin.class.getDeclaredField("selected");
        field.setAccessible(true);
        return (NotificationModel.Item) field.get(plugin);
    }

    private static ScreensaverAppearance appearance(LiveNotificationsPlugin plugin) throws Exception {
        java.lang.reflect.Method method = LiveNotificationsPlugin.class.getDeclaredMethod("effectiveAppearance");
        method.setAccessible(true);
        return (ScreensaverAppearance) method.invoke(plugin);
    }

    private static Map<String, Object> night(boolean hidden) {
        return map("view", "clock", "night", true, "textColor", 0xffff0000L,
            "backgroundColor", 0xff050607L, "cardColor", null, "widgetsHidden", hidden);
    }

    private static Map<String, Object> day(String view) {
        return map("view", view, "night", false, "textColor", null,
            "backgroundColor", null, "cardColor", null, "widgetsHidden", false);
    }

    private static void screensaverAppearance() throws Exception {
        Fixture f = new Fixture(Arrays.asList(row("sensor.a"), row("sensor.b")), false, true);
        check(f.host.subscriptions.contains("screensaver.appearance"), "advertised appearance event subscribed");
        check(f.host.appearanceSubscribedBeforeRead, "subscribe appearance before initial snapshot");
        f.host.complete("isScreenOn", true);
        f.host.complete("isScreensaverActive", true);
        check(f.host.shows == 0 && f.host.entities().isEmpty(), "no bright chip or HA feeds before initial night snapshot");
        f.host.complete("getScreensaverAppearance", night(false));
        check(f.host.shows == 1 && f.host.entities().size() == 2, "initial active night attaches through normal layer");
        check(appearance(f.plugin).night && appearance(f.plugin).textColor == 0xffff0000,
            "unsigned Number ARGB retains its full bits");
        f.entity("sensor.a", "available", "a");
        f.entity("sensor.b", "available", "b");
        f.scheduler.advance(5000);
        Map<String, Object> custom = night(false);
        custom.put("textColor", Integer.valueOf(0xffb84c17));
        custom.put("backgroundColor", 0xff121314L);
        custom.put("cardColor", 0xff202122L);
        f.plugin.onEvent("ks.screensaver.appearance", custom);
        check(appearance(f.plugin).textColor == 0xffb84c17 && appearance(f.plugin).cardColor == 0xff202122,
            "custom signed/unsigned night and Flip colors update");
        check(f.host.shows == 1 && selected(f.plugin).id == 0, "color-only change neither rebuilds nor interrupts current item");
        f.scheduler.advance(5000);
        check(selected(f.plugin).id == 1, "night recolor preserves dwell deadline");
        f.plugin.onEvent("ks.screensaver.appearance", day("clock"));
        check(!appearance(f.plugin).night && appearance(f.plugin).cardColor == null,
            "night exit restores normal palette despite underlying clock view");
        check(f.host.shows == 1 && selected(f.plugin).id == 1, "legacy palette-only snapshot keeps passive rotation and layer");
        f.plugin.onEvent("ks.screensaver.appearance", night(true));
        check(f.host.entities().isEmpty() && selected(f.plugin) == null && f.host.hides == 1,
            "clock hide-widgets preference hides overlay and releases sources");
        check(f.scheduler.pending() == 0 && !f.host.statusError && f.host.status.contains("hides widgets"),
            "hidden night is intentional paused status with no timers");
        f.settings.put("preview", true);
        f.plugin.configure(f.settings);
        check(selected(f.plugin) == null && Boolean.FALSE.equals(f.host.saved.get("preview")),
            "preview cannot override hide-widgets preference and is stopped");
        f.plugin.onEvent("ks.screensaver.appearance", night(false));
        check(f.host.shows == 2 && f.host.entities().size() == 2 && selected(f.plugin) == null,
            "unhiding resumes only with fresh subscribed data");
        f.entity("sensor.a", "available", "fresh");
        f.plugin.onEvent("ks.screensaver.state", map("active", false));
        check(!appearance(f.plugin).night && !f.host.spec.onTop(), "dashboard never inherits screensaver night tint");
        check(f.host.entities().size() == 2, "Always keeps live sources on dashboard");
        f.plugin.onEvent("ks.screensaver.appearance", night(true));
        check(!appearance(f.plugin).night && f.host.entities().size() == 2,
            "late appearance cannot hide or tint dashboard");
        f.plugin.onEvent("ks.screensaver.state", map("active", true));
        check(f.host.entities().isEmpty() && selected(f.plugin) == null, "new saver session cannot reuse prior night snapshot");
        f.host.complete("getScreensaverAppearance", day("slideshow"));
        check(!appearance(f.plugin).night && f.host.spec.onTop(), "other screensavers retain chosen material and upper layer");
        f.plugin.onEvent("ks.screensaver.view", map("view", null));
        f.host.complete("getScreensaverAppearance", day(null));
        check(f.host.entities().size() == 2 && f.host.spec.onTop(), "dim's null view remains eligible");
        f.plugin.onEvent("ks.screensaver.appearance", night(false));
        f.entity("sensor.a", "available", "night");
        f.plugin.visibilityChanged(false);
        check(f.host.entities().isEmpty() && f.scheduler.pending() == 0, "backgrounding during night releases live work");
        f.plugin.visibilityChanged(true);
        check(appearance(f.plugin).night && selected(f.plugin) == null,
            "foreground keeps current subscribed appearance but waits for fresh entity data");
        f.plugin.onEvent("ks.screen.state", map("on", false));
        check(f.host.entities().isEmpty() && f.scheduler.pending() == 0, "night screen-off leaves no live work");
        f.plugin.stop();
        check(!appearance(f.plugin).night, "stop clears the night snapshot");
    }

    private static void appearanceReadRaces() throws Exception {
        Fixture f = new Fixture(Collections.singletonList(row("sensor.a")), false, true);
        f.host.complete("isScreenOn", true);
        PluginHost.CommandCallback firstRead = f.host.callbacks.get("getScreensaverAppearance");
        f.host.complete("isScreensaverActive", true);
        PluginHost.CommandCallback newSessionRead = f.host.callbacks.get("getScreensaverAppearance");
        firstRead.onResult(true, day(null), null);
        check(f.host.shows == 0, "obsolete attach snapshot cannot override new screensaver session");
        f.plugin.onEvent("ks.screensaver.appearance", night(false));
        newSessionRead.onResult(true, day("clock"), null);
        check(appearance(f.plugin).night, "appearance event wins over older initial snapshot");
        f.plugin.onEvent("ks.screensaver.view", map("view", "slideshow"));
        check(f.host.entities().isEmpty() && !appearance(f.plugin).night,
            "view change cannot render stale clock colors while appearance is pending");
        PluginHost.CommandCallback slideRead = f.host.callbacks.get("getScreensaverAppearance");
        f.plugin.onEvent("ks.screensaver.appearance", day("slideshow"));
        f.entity("sensor.a", "available", "fresh");
        slideRead.onResult(false, null, "obsolete failed snapshot");
        check(!f.host.statusError && f.host.entities().size() == 1, "new event also supersedes stale read failure");
        f.plugin.onEvent("ks.screensaver.view", map("view", "clock"));
        PluginHost.CommandCallback stoppedRead = f.host.callbacks.get("getScreensaverAppearance");
        f.plugin.stop();
        int calls = f.host.hostCalls;
        stoppedRead.onResult(true, night(false), null);
        check(f.host.hostCalls == calls, "revoked session's appearance callback does no host work");
        f.plugin.start(f.host, f.settings);
        stoppedRead.onResult(true, night(true), null);
        check(!appearance(f.plugin).night, "previous start's callback cannot contaminate restarted plugin");
        f.host.complete("isScreenOn", true);
        f.host.complete("isScreensaverActive", true);
        f.host.complete("getScreensaverAppearance", night(false));
        check(appearance(f.plugin).night, "restart reads current appearance");

        TestScheduler scheduler = new TestScheduler();
        FakeHost host = new FakeHost();
        host.delayDiscovery = true;
        LiveNotificationsPlugin plugin = new LiveNotificationsPlugin(scheduler, () -> scheduler.now);
        plugin.start(host, settings(Collections.singletonList(row("sensor.a"))));
        host.complete("isScreenOn", true);
        host.complete("isScreensaverActive", true);
        check(host.shows == 0, "screen state reads cannot bypass pending capability discovery");
        host.complete("getHostApi", map("commands", Arrays.asList("getScreensaverAppearance", "getCardState"),
            "events", Arrays.asList("screensaver.appearance", "dashboard.cards")));
        host.complete("getScreensaverAppearance", night(true));
        check(host.shows == 0 && host.entities().isEmpty(), "delayed discovery attaches directly into hidden night state");
        Fixture early = new Fixture(Collections.singletonList(row("sensor.a")), false, true);
        early.host.complete("getScreensaverAppearance", night(false));
        early.host.complete("isScreenOn", true);
        check(early.host.shows == 0, "early appearance snapshot cannot bypass unconfirmed screensaver state");
        early.host.complete("isScreensaverActive", true);
        check(early.host.shows == 0, "confirming a new active saver requires a current appearance snapshot");
        early.host.complete("getScreensaverAppearance", night(false));
        check(appearance(early.plugin).night && early.host.shows == 1, "early snapshot ordering never attaches in day colors");
    }

    private static Map<String, Object> player(boolean shared, boolean night) {
        Map<String, Object> result = night ? night(false) : day("clock");
        result.put("nowPlaying", true);
        result.put("nowPlayingShared", shared);
        return result;
    }

    private static void nowPlayingVisibility() throws Exception {
        Fixture f = new Fixture(Arrays.asList(row("sensor.a"), row("sensor.b")), false, true);
        f.active();
        f.entity("sensor.a", "available", "a");
        f.entity("sensor.b", "available", "b");
        f.scheduler.advance(4000);
        f.plugin.onEvent("ks.screensaver.appearance", player(true, true));
        check(appearance(f.plugin).night && appearance(f.plugin).nowPlayingShared,
            "shared Now Playing keeps the resolved clock night palette");
        check(f.host.shows == 1 && selected(f.plugin).id == 0 && f.host.entities().size() == 2,
            "shared layout retains current reading, layer and live sources");
        f.plugin.onEvent("ks.screensaver.appearance", player(true, false));
        check(!appearance(f.plugin).night && selected(f.plugin).id == 0 && f.host.shows == 1,
            "shared daytime layout keeps eligibility and restores normal palette without rebuilding");
        f.scheduler.advance(6000);
        check(selected(f.plugin).id == 1, "entering shared layout does not reset dwell");
        f.plugin.onEvent("ks.screensaver.appearance", player(false, false));
        check(selected(f.plugin) == null && f.host.entities().isEmpty() && f.host.hides == 1,
            "full-screen player hides live overlay and releases sources");
        check(f.scheduler.pending() == 0 && !f.host.statusError && f.host.status.contains("Now Playing"),
            "full-screen player leaves no timers and reports intentional paused status");
        int coveredCalls = f.host.hostCalls;
        f.plugin.onEvent("ks.screensaver.appearance", player(false, false));
        check(f.host.hostCalls == coveredCalls && f.scheduler.pending() == 0,
            "unchanged full-screen snapshot, including a paused player, stays hidden without host churn");
        f.entity("sensor.b", "available", "stale while covered");
        check(selected(f.plugin) == null, "late unsubscribed entity event cannot show over player");
        f.plugin.onEvent("ks.screensaver.appearance", player(true, true));
        check(f.host.shows == 2 && f.host.entities().size() == 2 && selected(f.plugin) == null
            && appearance(f.plugin).night, "delayed shared-layout report resumes night colors with fresh sources");
        f.entity("sensor.a", "available", "fresh a");
        f.entity("sensor.b", "available", "fresh b");
        f.scheduler.advance(9999);
        check(selected(f.plugin).id == 0, "return from full-screen starts a full reading interval");
        f.scheduler.advance(1);
        check(selected(f.plugin).id == 1, "rotation resumes in configured order after fresh snapshots");
        f.plugin.onEvent("ks.screensaver.appearance", player(false, false));
        check(selected(f.plugin) == null && f.host.entities().isEmpty(), "orientation ending shared layout hides again");
        f.plugin.onEvent("ks.screensaver.appearance", night(false));
        check(appearance(f.plugin).night && f.host.entities().size() == 2 && selected(f.plugin) == null,
            "player exit returns to resolved clock appearance without reusing stale data");
        f.entity("sensor.a", "available", "clock");
        Map<String, Object> hiddenShared = player(true, true);
        hiddenShared.put("widgetsHidden", true);
        f.plugin.onEvent("ks.screensaver.appearance", hiddenShared);
        check(f.host.entities().isEmpty() && selected(f.plugin) == null && f.host.status.contains("hides widgets"),
            "shared layout still respects clock hide-widgets preference");
        f.plugin.onEvent("ks.screensaver.appearance", player(false, false));
        f.plugin.onEvent("ks.screensaver.state", map("active", false));
        check(f.host.entities().size() == 2 && !f.host.spec.onTop() && !appearance(f.plugin).nowPlaying,
            "screensaver exit restores Always dashboard even after takeover");
        f.entity("sensor.a", "available", "dashboard");
        f.plugin.onEvent("ks.screensaver.appearance", player(false, false));
        check(selected(f.plugin).value.equals("dashboard") && !appearance(f.plugin).nowPlaying,
            "late player appearance cannot hide dashboard");
        f.plugin.onEvent("ks.screensaver.state", map("active", true));
        check(f.host.entities().isEmpty(), "new saver session waits for fresh takeover state");
        f.host.complete("getScreensaverAppearance", player(false, false));
        check(f.host.entities().isEmpty() && selected(f.plugin) == null, "new full-screen saver remains hidden");
        f.plugin.onEvent("ks.screen.state", map("on", false));
        f.plugin.onEvent("ks.screensaver.appearance", player(true, true));
        check(f.host.entities().isEmpty() && f.scheduler.pending() == 0,
            "shared player update cannot resume work while screen is off");
        f.plugin.stop();
        check(!appearance(f.plugin).nowPlaying && !appearance(f.plugin).nowPlayingShared,
            "stop clears player and shared-layout snapshot");
    }

    private static void nowPlayingPreviewAndRaces() throws Exception {
        Fixture f = new Fixture(Collections.emptyList(), false, true);
        f.host.complete("isScreenOn", true);
        f.host.complete("isScreensaverActive", true);
        PluginHost.CommandCallback initialRead = f.host.callbacks.get("getScreensaverAppearance");
        f.settings.put("preview", true);
        f.plugin.configure(f.settings);
        f.plugin.onEvent("ks.screensaver.appearance", player(false, false));
        initialRead.onResult(true, day("clock"), null);
        check(f.host.shows == 0 && selected(f.plugin) == null && f.scheduler.pending() == 0,
            "takeover event beats pending initial snapshot and prevents preview attachment flash");
        check(Boolean.FALSE.equals(f.host.saved.get("preview")) && f.host.status.contains("Now Playing"),
            "full-screen takeover stops and persists preview off even with no configured rows");
        f.plugin.configure(f.settings);
        check(selected(f.plugin) == null && f.scheduler.pending() == 0,
            "new preview request cannot override full-screen player");
        f.plugin.onEvent("ks.screensaver.appearance", player(true, true));
        check(selected(f.plugin) == null, "shared layout does not silently restart stopped preview");
        f.plugin.configure(f.settings);
        check(selected(f.plugin).label.startsWith("Preview - ") && appearance(f.plugin).night,
            "explicit preview in shared layout uses resolved night tint");
        f.plugin.onEvent("ks.screensaver.appearance", player(false, false));
        check(selected(f.plugin) == null && f.scheduler.pending() == 0 && f.host.entities().isEmpty(),
            "shared-to-full transition cancels preview rotation and expiry");
        f.plugin.onEvent("ks.screensaver.appearance", day("clock"));
        check(selected(f.plugin) == null, "player exit cannot restart canceled preview");

        Fixture initial = new Fixture(Collections.singletonList(row("sensor.a")), false, true);
        initial.host.complete("isScreenOn", true);
        initial.host.complete("isScreensaverActive", true);
        initial.host.complete("getScreensaverAppearance", player(false, false));
        check(initial.host.shows == 0 && initial.host.entities().isEmpty() && !initial.host.statusError,
            "initial full-screen snapshot attaches neither overlay nor HA subscriptions");
        initial.plugin.onEvent("ks.screensaver.view", map("view", "slideshow"));
        PluginHost.CommandCallback pending = initial.host.callbacks.get("getScreensaverAppearance");
        initial.plugin.onEvent("ks.screensaver.appearance", player(true, true));
        pending.onResult(true, player(false, false), null);
        check(initial.host.entities().size() == 1 && appearance(initial.plugin).nowPlayingShared,
            "new shared-layout event wins over older full-screen read");
        initial.plugin.onEvent("ks.screensaver.view", map("view", "slideshow"));
        PluginHost.CommandCallback stoppedRead = initial.host.callbacks.get("getScreensaverAppearance");
        initial.plugin.stop();
        int calls = initial.host.hostCalls;
        stoppedRead.onResult(true, player(true, true), null);
        check(initial.host.hostCalls == calls, "late shared-layout read does no work after stop");
        initial.plugin.start(initial.host, initial.settings);
        stoppedRead.onResult(true, player(false, false), null);
        initial.host.complete("isScreenOn", true);
        initial.host.complete("isScreensaverActive", true);
        initial.host.complete("getScreensaverAppearance", night(false));
        check(initial.host.entities().size() == 1 && !appearance(initial.plugin).nowPlaying,
            "restart discards old takeover callbacks and reads current state");
    }

    private static void appearanceFailuresAndLegacyHosts() throws Exception {
        Fixture legacy = new Fixture(Collections.singletonList(row("sensor.a")));
        legacy.active();
        check(!legacy.host.callbacks.containsKey("getScreensaverAppearance")
            && !legacy.host.subscriptions.contains("screensaver.appearance") && legacy.host.logs.isEmpty(),
            "legacy host is not sent unsupported commands/subscriptions or warning spam");
        legacy.plugin.onEvent("ks.screensaver.appearance", night(true));
        check(legacy.host.entities().size() == 1 && !appearance(legacy.plugin).night, "unadvertised event ignored");
        Fixture failed = new Fixture(Collections.singletonList(row("sensor.a")), false, true);
        failed.host.complete("isScreenOn", true);
        failed.host.complete("isScreensaverActive", true);
        failed.host.callbacks.get("getScreensaverAppearance").onResult(false, null, "snapshot unavailable");
        check(failed.host.statusError && failed.host.status.contains("snapshot unavailable")
            && failed.host.shows == 0 && failed.host.entities().isEmpty(),
            "advertised API failure is explicit, not a success-shaped fallback");
        Fixture bad = new Fixture(Collections.singletonList(row("sensor.a")), false, true);
        bad.active();
        Map<String, Object> malformed = night(false);
        malformed.put("textColor", "red");
        bad.plugin.onEvent("ks.screensaver.appearance", malformed);
        check(bad.host.statusError && bad.host.status.contains("numeric night ARGB")
            && bad.host.entities().isEmpty(), "malformed event fails closed with actionable status");
        TestScheduler scheduler = new TestScheduler();
        FakeHost host = new FakeHost();
        host.delayDiscovery = true;
        LiveNotificationsPlugin plugin = new LiveNotificationsPlugin(scheduler, () -> scheduler.now);
        plugin.start(host, settings(Collections.singletonList(row("sensor.a"))));
        host.callbacks.get("getHostApi").onResult(false, null, "discovery failed");
        check(host.statusError && host.status.contains("discovery failed"), "discovery failure is visible");
        Fixture rejected = new Fixture(Collections.singletonList(row("sensor.a")), false, true);
        rejected.host.rejectCommand = "getScreensaverAppearance";
        rejected.host.complete("isScreensaverActive", true);
        check(rejected.host.statusError && rejected.host.status.contains("Test command refused"),
            "synchronous appearance dispatch failure in initial saver callback is caught");
        FakeHost stoppedHost = new FakeHost();
        stoppedHost.delayDiscovery = true;
        LiveNotificationsPlugin stopped = new LiveNotificationsPlugin(scheduler, () -> scheduler.now);
        stopped.start(stoppedHost, settings(Collections.singletonList(row("sensor.a"))));
        PluginHost.CommandCallback discovery = stoppedHost.callbacks.get("getHostApi");
        stopped.stop();
        int calls = stoppedHost.hostCalls;
        discovery.onResult(true, map("commands", Arrays.asList("getScreensaverAppearance"),
            "events", Arrays.asList("screensaver.appearance")), null);
        check(stoppedHost.hostCalls == calls, "late discovery cannot subscribe or read a revoked host");
        FakeHost partial = new FakeHost();
        partial.delayDiscovery = true;
        LiveNotificationsPlugin partialPlugin = new LiveNotificationsPlugin(scheduler, () -> scheduler.now);
        partialPlugin.start(partial, settings(Collections.singletonList(row("sensor.a"))));
        partial.complete("getHostApi", map("commands", Arrays.asList("getScreensaverAppearance", "getCardState"),
            "events", Arrays.asList("dashboard.cards")));
        check(!partial.callbacks.containsKey("getScreensaverAppearance")
            && !partial.subscriptions.contains("screensaver.appearance"), "both advertised names are required");
    }

    private static final class Fixture {
        final TestScheduler scheduler = new TestScheduler();
        final FakeHost host;
        final LiveNotificationsPlugin plugin = new LiveNotificationsPlugin(scheduler, () -> scheduler.now);
        final Map<String, Object> settings;

        Fixture(List<Map<String, Object>> rows) {
            this(rows, false);
        }

        Fixture(List<Map<String, Object>> rows, boolean preview) {
            this(rows, preview, false);
        }

        Fixture(List<Map<String, Object>> rows, boolean preview, boolean supportsAppearance) {
            host = new FakeHost();
            host.supportsAppearance = supportsAppearance;
            settings = settings(rows);
            settings.put("preview", preview);
            plugin.start(host, settings);
            scheduler.runReady();
        }

        void active() {
            host.complete("isScreenOn", true);
            host.complete("isScreensaverActive", true);
            if (host.supportsAppearance) host.complete("getScreensaverAppearance", day("clock"));
            scheduler.runReady();
        }

        void entity(String id, String status, String value) {
            plugin.onEvent("ks.ha.entity." + id, map("status", status, "state", value, "attributes", map()));
            scheduler.runReady();
        }

        void cards(int placed, int shown) {
            plugin.onEvent("ks.dashboard.cards", cardState(placed, shown));
            scheduler.runReady();
        }
    }

    private static final class TestScheduler implements LiveNotificationsPlugin.Scheduler {
        final Map<Runnable, Long> tasks = new LinkedHashMap<>();
        long now;
        public void post(Runnable runnable) { tasks.put(runnable, now); }
        public void postDelayed(Runnable runnable, long delay) { tasks.put(runnable, now + delay); }
        public void removeCallbacks(Runnable runnable) { tasks.remove(runnable); }
        int pending() { runReady(); return tasks.size(); }
        void advance(long delta) { now += delta; runReady(); }
        void runReady() {
            for (int guard = 0; guard < 100; guard++) {
                Runnable ready = null;
                for (Map.Entry<Runnable, Long> entry : tasks.entrySet()) {
                    if (entry.getValue() <= now) { ready = entry.getKey(); break; }
                }
                if (ready == null) return;
                tasks.remove(ready);
                ready.run();
            }
            throw new AssertionError("Unbounded scheduling loop");
        }
    }

    private static void dashboardCardOnlyLifecycle() throws Exception {
        Fixture f = new Fixture(Arrays.asList(row("sensor.a"), row("sensor.a")));
        check(f.host.cardPublishes == 0, "no shown cards means no dashboard publication");
        f.settings.put("enabled", false);
        f.settings.put("cardEnabled", false);
        f.settings.put("displayScope", "Screensaver only");
        f.plugin.configure(f.settings);
        f.host.complete("isScreenOn", true);
        f.cards(1, 1);
        check(f.host.entities().size() == 1 && f.host.shows == 0,
            "visible card subscribes once without overlay/saver snapshot and ignores legacy saved false");
        f.entity("sensor.a", "available", "65%");
        f.scheduler.advance(DashboardCard.PUBLISH_MS);
        check(Boolean.TRUE.equals(f.host.cardData.get("active")) && Double.valueOf(.65).equals(f.host.cardData.get("progress")),
            "card publishes evaluated live item and normalized optional progress");
        check(f.host.cardData.get("label").equals("sensor.a") && !f.host.statusError,
            "card-only publishes actual configured data and healthy status");
        f.plugin.onEvent("ks.screensaver.appearance", player(false, false));
        f.plugin.visibilityChanged(false);
        check(f.host.entities().size() == 1, "overlay suppression cannot stop visible card feed");
        f.plugin.onEvent("ks.screen.state", map("on", false));
        check(f.host.entities().size() == 1, "a placed card keeps its sources while the screen is off");
        f.entity("sensor.a", "available", "while off");
        f.plugin.onEvent("ks.screen.state", map("on", true));
        f.scheduler.advance(DashboardCard.PUBLISH_MS);
        check(f.host.cardData.get("value").equals("while off"), "the card is current the moment the screen wakes");
        // Under the screensaver the card is placed but not shown: its sources stay, as the SDK advises.
        f.cards(1, 0);
        f.entity("sensor.a", "available", "under saver");
        f.scheduler.advance(DashboardCard.PUBLISH_MS);
        check(f.host.entities().size() == 1 && f.host.cardData.get("value").equals("under saver") && f.host.shows == 0,
            "a placed card hidden by the screensaver stays live without the overlay");
        f.cards(0, 0);
        f.scheduler.advance(DashboardCard.RELEASE_MS - 1);
        check(f.host.entities().size() == 1, "sources stay for a grace period after the last card goes");
        f.scheduler.advance(1);
        check(f.host.entities().isEmpty() && f.host.cardData == null && f.scheduler.pending() == 0,
            "no card for a minute releases sources, card data and timers");
        f.cards(0, 1);
        f.scheduler.advance(DashboardCard.PUBLISH_MS);
        check(f.host.entities().size() == 1 && Boolean.FALSE.equals(f.host.cardData.get("active")),
            "native unsaved editor card can be shown with zero placed and waits for fresh data");
        f.entity("sensor.a", "available", "reshown");
        f.scheduler.advance(DashboardCard.PUBLISH_MS);
        check(f.host.cardData.get("value").equals("reshown"), "reshown card reacquires current source data");
        f.plugin.stop();
    }

    private static void dashboardCardAndOverlay() throws Exception {
        Fixture f = new Fixture(Arrays.asList(row("sensor.a"), row("sensor.b")), false, true);
        f.settings.put("cardEnabled", true);
        f.plugin.configure(f.settings);
        f.cards(2, 1);
        f.active();
        f.entity("sensor.a", "available", "one");
        f.entity("sensor.b", "available", "two");
        f.scheduler.advance(DashboardCard.PUBLISH_MS);
        check(f.host.entities().size() == 2 && f.host.cardData.get("value").equals(selected(f.plugin).value),
            "card and overlay share deduplicated sources, evaluation and live selection");
        int shows = f.host.shows;
        f.plugin.onEvent("ks.screensaver.appearance", player(false, false));
        f.scheduler.advance(3000);
        check(selected(f.plugin) == null && f.host.hides == 1 && f.host.entities().size() == 2,
            "full-screen player hides overlay but never blocks native dashboard data");
        f.plugin.onEvent("ks.screensaver.appearance", player(true, true));
        check(f.host.shows == shows + 1 && selected(f.plugin).value.equals(f.host.cardData.get("value")),
            "shared Night layout restores overlay on the same live selection");
        f.settings.put("preview", true);
        f.plugin.configure(f.settings);
        check(selected(f.plugin).label.startsWith("Preview - ") && f.host.entities().size() == 2,
            "overlay preview keeps card's live sources subscribed");
        f.entity("sensor.a", "available", "new");
        f.scheduler.advance(DashboardCard.PUBLISH_MS);
        check(f.host.cardData.get("value").equals("new") && !f.host.cardData.get("label").toString().startsWith("Preview"),
            "preview samples never leak into dashboard card data");
        f.settings.put("enabled", false);
        f.plugin.configure(f.settings);
        check(selected(f.plugin) == null && Boolean.FALSE.equals(f.host.saved.get("preview")),
            "Show overlay off stops and persists preview off");
        check(f.host.entities().size() == 2, "turning off overlay leaves active card feed intact");
        f.scheduler.advance(6600);
        check(f.host.cardData.get("value").equals("two"),
            "overlay/player/preview changes did not reset card's original ten-second dwell");
        f.entity("sensor.b", "unavailable", null);
        f.scheduler.advance(DashboardCard.PUBLISH_MS);
        check(f.host.cardData.get("value").equals("new") && f.host.statusError,
            "cleared current eligibility advances promptly while source error remains visible in status");
        f.plugin.stop();
        int calls = f.host.hostCalls;
        f.scheduler.advance(100_000);
        check(calls == f.host.hostCalls && f.scheduler.pending() == 0,
            "stopped card/session cannot publish or call revoked host");
    }

    private static void dashboardCardPublicationAndFailures() throws Exception {
        Fixture f = new Fixture(Collections.singletonList(row("sensor.a")));
        f.settings.put("enabled", false);
        f.plugin.configure(f.settings);
        f.host.complete("isScreenOn", true);
        f.cards(1, 1);
        int initial = f.host.cardPublishes;
        for (int i = 0; i < 80; i++) f.entity("sensor.a", "available", "value " + i);
        check(f.host.cardPublishes == initial, "burst entity updates coalesce instead of exceeding host ten-per-second budget");
        f.scheduler.advance(DashboardCard.PUBLISH_MS);
        check(f.host.cardPublishes == initial + 1 && f.host.cardData.get("value").equals("value 79"),
            "bounded publication flush uses latest snapshot rather than replaying obsolete values");
        int published = f.host.cardPublishes;
        f.entity("sensor.a", "available", "value 79");
        f.scheduler.advance(1000);
        check(f.host.cardPublishes == published && f.scheduler.pending() == 0,
            "unchanged single notification causes no redundant card publication or timer");
        long start = f.scheduler.now;
        for (int i = 0; i < 100; i++) {
            f.entity("sensor.a", "available", "burst " + i);
            f.scheduler.advance(10);
        }
        check(f.scheduler.now - start == 1000 && f.host.cardPublishes - published <= 6,
            "measured sustained changing input remains below ten publications per second");
        f.entity("sensor.a", "disconnected", null);
        f.scheduler.advance(DashboardCard.PUBLISH_MS);
        check(Boolean.FALSE.equals(f.host.cardData.get("active")) && Boolean.TRUE.equals(f.host.cardData.get("error")),
            "lost source replaces live card with explicit unavailable state");
        List<Map<String, Object>> tooMany = new ArrayList<>();
        for (int i = 0; i < 17; i++) tooMany.add(row("sensor.limit_" + i));
        f.settings.put("entries", tooMany);
        f.plugin.configure(f.settings);
        f.scheduler.advance(DashboardCard.PUBLISH_MS);
        check(f.host.entities().isEmpty() && f.host.statusError
            && f.host.cardData.get("value").equals("Check plugin settings"),
            "card does not bypass shared sixteen-source validation or retain old data after invalid config");
        f.settings.put("entries", Collections.singletonList(row("sensor.a")));
        f.plugin.configure(f.settings);
        f.entity("sensor.a", "available", "recovered");
        f.scheduler.advance(DashboardCard.PUBLISH_MS);
        check(f.host.cardData.get("value").equals("recovered"), "card config error recovers with fresh data");
        f.host.rejectCard = true;
        f.entity("sensor.a", "available", "cannot publish");
        f.scheduler.advance(DashboardCard.PUBLISH_MS);
        check(f.host.statusError && f.host.status.contains("Cannot publish dashboard card data")
            && f.host.entities().isEmpty() && f.host.cardRemoves == 1 && f.host.cardData == null,
            "publication failure is explicit, clears stale data and releases producers");
        check(f.scheduler.pending() == 0, "card publication fault does not retry in a timer loop");
        int attempts = f.host.cardAttempts;
        f.plugin.onEvent("ks.screen.state", map("on", true));
        f.plugin.onEvent("ks.screensaver.state", map("active", true));
        f.scheduler.advance(1000);
        check(f.host.cardAttempts == attempts, "faulted runtime does not retry publication on later host events");

        Fixture first = new Fixture(Collections.emptyList());
        first.host.rejectCard = true;
        first.host.complete("isScreenOn", true);
        first.cards(1, 1);
        check(first.host.statusError && first.host.cardRemoves == 1 && first.scheduler.pending() == 0,
            "first-publication failure explicitly fails and cleans session data before any successful snapshot");
    }

    private static void dashboardCardEmptyAndSurfaceSwitches() throws Exception {
        Fixture f = new Fixture(Collections.emptyList());
        f.settings.put("enabled", false);
        f.plugin.configure(f.settings);
        f.host.complete("isScreenOn", true);
        f.cards(1, 1);
        f.scheduler.advance(DashboardCard.PUBLISH_MS);
        check(!f.host.statusError && f.host.entities().isEmpty()
            && f.host.cardData.get("value").equals("Add notifications in plugin settings"),
            "empty card-only configuration has calm setup state and no entity work");
        Map<String, Object> row = row("sensor.a");
        row.put("rule", "Equals");
        row.put("operand", "running");
        f.settings.put("entries", Collections.singletonList(row));
        f.plugin.configure(f.settings);
        f.entity("sensor.a", "available", "idle");
        f.scheduler.advance(DashboardCard.PUBLISH_MS);
        check(Boolean.FALSE.equals(f.host.cardData.get("active")) && !f.host.statusError
            && f.host.cardData.get("value").equals("No notifications right now"),
            "false visibility predicate shows no matches, not a source/configuration failure");
        f.settings.put("enabled", true);
        f.plugin.configure(f.settings);
        f.active();
        f.entity("sensor.a", "available", "running");
        f.scheduler.advance(DashboardCard.PUBLISH_MS);
        f.settings.put("preview", true);
        f.plugin.configure(f.settings);
        f.entity("sensor.a", "disconnected", null);
        check(f.host.statusError && f.host.status.contains("source problems")
            && selected(f.plugin).label.startsWith("Preview - "),
            "sample preview cannot mask independent card source errors in plugin status");
        f.entity("sensor.a", "available", "running");
        f.settings.put("preview", false);
        f.plugin.configure(f.settings);
        f.cards(0, 0);
        check(f.host.entities().size() == 1 && selected(f.plugin).value.equals("running"),
            "removing the card does not unsubscribe or suppress a live overlay");
        f.scheduler.advance(DashboardCard.RELEASE_MS);
        check(f.host.cardData == null && f.host.entities().size() == 1,
            "a removed card's data goes after the grace period while the live overlay continues");
        f.plugin.stop();
    }

    private static Map<String, Object> cardState(int placed, int shown) {
        return map("placed", placed, "shown", shown, "cards",
            map(DashboardCard.CARD_KEY, map("placed", placed, "shown", shown)));
    }

    private static void dashboardCardVisibilityRaces() throws Exception {
        TestScheduler scheduler = new TestScheduler();
        FakeHost host = new FakeHost();
        host.delayCardRead = true;
        LiveNotificationsPlugin plugin = new LiveNotificationsPlugin(scheduler, () -> scheduler.now);
        Map<String, Object> settings = settings(Collections.singletonList(row("sensor.a")));
        settings.put("enabled", false);
        host.onCardSubscribe = () -> plugin.onEvent("ks.dashboard.cards", cardState(1, 1));
        plugin.start(host, settings);
        host.complete("isScreenOn", true);
        check(host.cardSubscribedBeforeRead && host.entities().size() == 1,
            "subscribe precedes initial read and synchronous subscribe event establishes visible demand");
        host.complete("getCardState", cardState(0, 0));
        check(host.entities().size() == 1, "older initial snapshot cannot overwrite event during subscription");
        plugin.onEvent("ks.dashboard.cards", cardState(2, 2));
        plugin.onEvent("ks.ha.entity.sensor.a", map("status", "available", "state", "fresh", "attributes", map()));
        scheduler.advance(DashboardCard.PUBLISH_MS);
        int published = host.cardPublishes;
        plugin.onEvent("ks.dashboard.cards", cardState(2, 1));
        check(host.entities().size() == 1 && host.cardPublishes == published,
            "multiple shown instances share one feed and nonzero count change does not republish");
        plugin.onEvent("ks.ha.entity.sensor.a", map("status", "available", "state", "queued", "attributes", map()));
        plugin.onEvent("ks.dashboard.cards", cardState(2, 0));
        scheduler.advance(DashboardCard.PUBLISH_MS);
        check(host.entities().size() == 1 && host.cardPublishes == published + 1,
            "placed cards hidden by the screensaver keep their feed");
        plugin.onEvent("ks.dashboard.cards", cardState(0, 0));
        scheduler.advance(DashboardCard.RELEASE_MS);
        check(host.entities().isEmpty() && host.cardData == null && scheduler.pending() == 0,
            "no placed card releases producers after the grace period");
        plugin.onEvent("ks.dashboard.cards", map("placed", 1, "shown", 1, "cards",
            map("other-card", map("placed", 1, "shown", 1))));
        check(host.entities().isEmpty() && host.cardData == null,
            "other own card keys and plugin totals cannot activate this card's producers");
        PluginHost.CommandCallback oldRead = host.callbacks.get("getCardState");
        plugin.stop();
        host.onCardSubscribe = null;
        host.subscriptions.clear();
        plugin.start(host, settings);
        host.complete("isScreenOn", true);
        oldRead.onResult(true, cardState(1, 1), null);
        check(host.entities().isEmpty(), "previous session's delayed card read cannot activate restarted plugin");
        host.complete("getCardState", cardState(1, 1));
        check(host.entities().size() == 1, "restart waits for its own visibility snapshot");
        plugin.stop();
        int calls = host.hostCalls;
        host.complete("getCardState", cardState(1, 1));
        scheduler.advance(1000);
        check(host.hostCalls == calls && scheduler.pending() == 0, "stopped card read cannot call revoked host");

        Fixture rapid = new Fixture(Collections.singletonList(row("sensor.a")));
        rapid.settings.put("enabled", false);
        rapid.plugin.configure(rapid.settings);
        rapid.host.complete("isScreenOn", true);
        for (int i = 0; i < 50; i++) {
            rapid.cards(1, 1);
            rapid.entity("sensor.a", "available", "value " + i);
            rapid.cards(0, 0);
        }
        check(rapid.host.cardPublishes <= 1 && rapid.host.entities().size() == 1,
            "rapid add/remove cannot bypass the publication budget or drop sources inside the grace period");
        rapid.scheduler.advance(DashboardCard.RELEASE_MS);
        check(rapid.host.entities().isEmpty() && rapid.scheduler.pending() == 0, "rapid add/remove leaks no queued work");
        rapid.plugin.stop();
    }

    private static void dashboardCardVisibilityValidation() throws Exception {
        List<Object> malformed = Arrays.asList(null, "unknown", map(), map("placed", 0, "shown", 0),
            map("placed", 0, "shown", 0, "cards", "unknown"), cardState(-1, 0), cardState(1, -1),
            map("placed", 1, "shown", .5, "cards", map()), map("placed", 1, "shown", Double.NaN, "cards", map()),
            map("placed", 1, "shown", 1, "cards", map(DashboardCard.CARD_KEY, map("placed", 1, "shown", "1"))));
        for (Object value : malformed) {
            TestScheduler scheduler = new TestScheduler();
            FakeHost host = new FakeHost();
            host.delayCardRead = true;
            LiveNotificationsPlugin plugin = new LiveNotificationsPlugin(scheduler, () -> scheduler.now);
            Map<String, Object> settings = settings(Collections.singletonList(row("sensor.a")));
            settings.put("enabled", false);
            plugin.start(host, settings);
            host.complete("isScreenOn", true);
            check(host.entities().isEmpty(), "unknown initial visibility never starts card producers");
            host.complete("getCardState", value);
            check(host.statusError && host.entities().isEmpty() && scheduler.pending() == 0,
                "malformed card snapshot fails explicitly without producers or retry loop");
            plugin.stop();
        }
        Fixture badEvent = new Fixture(Collections.singletonList(row("sensor.a")));
        badEvent.active();
        badEvent.cards(1, 1);
        badEvent.plugin.onEvent("ks.dashboard.cards", map("placed", 1, "shown", 1, "cards", map("broken", null)));
        check(badEvent.host.statusError && badEvent.host.entities().isEmpty() && badEvent.host.shows == badEvent.host.hides,
            "malformed event reports an error and removes active overlay/card work");
        badEvent.plugin.stop();

        for (boolean command : Arrays.asList(false, true)) {
            TestScheduler scheduler = new TestScheduler();
            FakeHost host = new FakeHost();
            host.delayDiscovery = true;
            LiveNotificationsPlugin plugin = new LiveNotificationsPlugin(scheduler, () -> scheduler.now);
            plugin.start(host, settings(Collections.emptyList()));
            host.complete("getHostApi", map("commands", command ? Arrays.asList("getCardState") : Collections.emptyList(),
                "events", command ? Collections.emptyList() : Arrays.asList("dashboard.cards")));
            check(host.statusError && host.status.contains("2026.12.8") && !host.callbacks.containsKey("getCardState"),
                "required command AND event are discovered; missing API has no always-on fallback");
            plugin.stop();
        }
        TestScheduler scheduler = new TestScheduler();
        FakeHost failed = new FakeHost();
        failed.delayCardRead = true;
        LiveNotificationsPlugin plugin = new LiveNotificationsPlugin(scheduler, () -> scheduler.now);
        plugin.start(failed, settings(Collections.emptyList()));
        failed.callbacks.get("getCardState").onResult(false, null, "visibility unavailable");
        check(failed.statusError && failed.status.contains("visibility unavailable"), "card read error is explicit");
        plugin.stop();
        for (boolean subscription : Arrays.asList(false, true)) {
            FakeHost refused = new FakeHost();
            if (subscription) refused.rejectSubscription = "dashboard.cards";
            else refused.rejectCommand = "getCardState";
            plugin.start(refused, settings(Collections.emptyList()));
            check(refused.statusError && refused.entities().isEmpty(), "card subscribe/dispatch exception is explicit");
            plugin.stop();
        }
    }

    private static void dashboardCardSharedDemand() throws Exception {
        Fixture f = new Fixture(Arrays.asList(row("sensor.a"), row("sensor.b")));
        f.settings.put("cardEnabled", true);
        f.plugin.configure(f.settings);
        f.active();
        f.entity("sensor.a", "available", "one");
        f.entity("sensor.b", "available", "two");
        check(f.host.cardData == null, "legacy true cannot run an invisible card publisher");
        f.cards(2, 1);
        check(f.host.cardData.get("value").equals("one"), "newly visible card immediately uses continuously live overlay data");
        f.scheduler.advance(4000);
        f.cards(2, 0);
        check(f.host.entities().size() == 2 && selected(f.plugin).value.equals("one") && f.host.cardData != null,
            "last hidden but placed card keeps its data, and the overlay feed and selection are untouched");
        f.scheduler.advance(6000);
        check(selected(f.plugin).value.equals("two"), "hiding cards does not restart shared overlay dwell");
        f.cards(2, 2);
        check(f.host.cardData.get("value").equals("two") && f.host.entities().size() == 2,
            "returning multiple cards mirrors ongoing rotation without duplicate feeds");
        f.settings.put("displayScope", "Dashboard only");
        f.plugin.configure(f.settings);
        check(selected(f.plugin) == null && f.host.entities().size() == 2,
            "overlay scope suppression cannot gate a host-reported shown card");
        f.cards(0, 0);
        f.scheduler.advance(DashboardCard.RELEASE_MS);
        check(f.host.entities().isEmpty() && f.scheduler.pending() == 0,
            "no placed card and out-of-scope overlay release all producers and dwell");
        f.settings.put("displayScope", "Always");
        f.settings.put("preview", true);
        f.plugin.configure(f.settings);
        check(f.host.entities().isEmpty() && selected(f.plugin).label.startsWith("Preview - "),
            "hidden card does not keep HA sources alive for a sample-only overlay");
        f.cards(2, 1);
        f.entity("sensor.a", "available", "fresh");
        f.scheduler.advance(DashboardCard.PUBLISH_MS);
        check(f.host.cardData.get("value").equals("fresh") && selected(f.plugin).label.startsWith("Preview - "),
            "card reacquires real values independently of sample preview");
        f.cards(0, 0);
        f.scheduler.advance(DashboardCard.RELEASE_MS);
        check(f.host.entities().isEmpty() && selected(f.plugin).label.startsWith("Preview - "),
            "removing the last card releases only live work and leaves preview running");
        f.plugin.stop();
    }

    private static void labelOnlyCardAndOverlay() throws Exception {
        Map<String, Object> first = row("sensor.a");
        first.putAll(map("showState", false, "label", "Laundry ready", "progressMode", "Off"));
        Map<String, Object> second = row("sensor.b");
        second.putAll(map("showState", false, "label", "Arrival", "progressMode", "Off"));
        Fixture f = new Fixture(Arrays.asList(first, second));
        f.active();
        f.cards(2, 2);
        f.entity("sensor.a", "available", "one");
        f.entity("sensor.b", "available", "two");
        f.scheduler.advance(DashboardCard.PUBLISH_MS);
        check(selected(f.plugin).statusText().equals("Laundry ready")
            && f.host.cardData.get("value").equals("Laundry ready") && f.host.entities().size() == 2,
            "both surfaces use promoted label and keep shared deduplicated sources");
        int published = f.host.cardPublishes;
        f.entity("sensor.a", "available", "changed but not displayed");
        f.scheduler.advance(4000);
        check(f.host.cardPublishes == published && selected(f.plugin).id == 0,
            "hidden state-only updates do not republish unchanged card or reset dwell");
        f.scheduler.advance(5800);
        check(selected(f.plugin).id == 1 && f.host.cardData.get("value").equals("Arrival"),
            "label-only rows retain configured-order ten-second rotation");
        f.cards(0, 0);
        check(f.host.entities().size() == 2 && selected(f.plugin).statusText().equals("Arrival"),
            "removing label-only card leaves live overlay untouched");
        f.settings.put("enabled", false);
        f.plugin.configure(f.settings);
        f.scheduler.advance(DashboardCard.RELEASE_MS);
        check(f.host.entities().isEmpty() && f.scheduler.pending() == 0,
            "label-only presentation cannot bypass automatic producer release");
        f.cards(2, 1);
        f.entity("sensor.a", "disconnected", null);
        f.entity("sensor.b", "disconnected", null);
        f.scheduler.advance(DashboardCard.PUBLISH_MS);
        check(f.host.statusError && f.host.cardData.get("value").equals("Sources unavailable; check plugin settings")
            && Boolean.TRUE.equals(f.host.cardData.get("showState")),
            "label-only input failures still publish normal explicit error content");
        f.plugin.stop();
    }

    private static final class FakeHost implements PluginHost {
        final Set<String> subscriptions = new LinkedHashSet<>();
        final Map<String, CommandCallback> callbacks = new LinkedHashMap<>();
        final Map<String, Object> saved = new LinkedHashMap<>();
        OverlaySpec spec;
        int shows, hides, hostCalls;
        String status, rejectSubscription, rejectCommand;
        boolean statusError;
        boolean supportsAppearance, delayDiscovery, appearanceSubscribedBeforeRead;
        boolean delayCardRead, cardSubscribedBeforeRead;
        Runnable onCardSubscribe;
        Map<String, Object> cardData;
        int cardPublishes, cardRemoves, cardAttempts;
        boolean rejectCard;
        final List<String> logs = new ArrayList<>();
        final List<String> actions = new ArrayList<>();
        public void runAction(String setting, CommandCallback callback) {
            actions.add(setting);
            callback.onResult(true, null, null);
        }

        public void executeCommand(String command, Map<String, Object> args, CommandCallback callback) {
            hostCalls++;
            if (command.equals(rejectCommand)) throw new IllegalStateException("Test command refused");
            callbacks.put(command, callback);
            if (command.equals("getHostApi") && !delayDiscovery) {
                callback.onResult(true, map("commands", supportsAppearance
                    ? Arrays.asList("getScreensaverAppearance", "getCardState") : Arrays.asList("getCardState"),
                    "events", supportsAppearance ? Arrays.asList("screensaver.appearance", "dashboard.cards")
                        : Arrays.asList("dashboard.cards")), null);
            }
            if (command.equals("getScreensaverAppearance")) {
                appearanceSubscribedBeforeRead = subscriptions.contains("screensaver.appearance");
            }
            if (command.equals("getCardState")) {
                cardSubscribedBeforeRead = subscriptions.contains("dashboard.cards");
                if (!delayCardRead) callback.onResult(true, cardState(0, 0), null);
            }
        }
        void complete(String command, Object data) { callbacks.get(command).onResult(true, data, null); }
        public void subscribe(String event) {
            hostCalls++;
            if (event.equals(rejectSubscription)) throw new IllegalStateException("Test subscription refused");
            subscriptions.add(event);
            if (event.equals("dashboard.cards") && onCardSubscribe != null) onCardSubscribe.run();
        }
        public void unsubscribe(String event) { hostCalls++; subscriptions.remove(event); }
        public void showOverlay(String key, OverlaySpec spec, OverlayFactory factory) { hostCalls++; shows++; this.spec = spec; }
        public void hideOverlay(String key) { hostCalls++; hides++; }
        public void publishCardData(String key, Map<String, Object> data) {
            hostCalls++;
            cardAttempts++;
            if (rejectCard) throw new IllegalStateException("Card data rejected");
            if (!key.equals(DashboardCard.KEY)) throw new AssertionError("Unexpected card key");
            cardPublishes++;
            cardData = new LinkedHashMap<>(data);
        }
        public void removeCardData(String key) { hostCalls++; cardRemoves++; cardData = null; }
        public void status(String message, boolean error) { hostCalls++; status = message; statusError = error; }
        public void updateSettings(Map<String, Object> values) { hostCalls++; saved.putAll(values); }
        public void showWindow(String title, String message, String button) { throw new AssertionError("No floating windows"); }
        public void hideWindow() { throw new AssertionError("No floating windows"); }
        public void log(String message) { logs.add(message); }
        Set<String> entities() {
            Set<String> result = new LinkedHashSet<>();
            for (String value : subscriptions) if (value.startsWith("ha.entity.")) result.add(value);
            return result;
        }
    }
}