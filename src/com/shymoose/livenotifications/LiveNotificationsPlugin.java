// SPDX-License-Identifier: Apache-2.0
package com.shymoose.livenotifications;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.View;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import me.jxl.kiosk.plugins.KioskPlugin;
import me.jxl.kiosk.plugins.KsTheme;
import me.jxl.kiosk.plugins.OverlayFactory;
import me.jxl.kiosk.plugins.OverlaySpec;
import me.jxl.kiosk.plugins.PluginHost;

public final class LiveNotificationsPlugin implements KioskPlugin {
    static final String OVERLAY = "notification";
    static final long PREVIEW_MS = 120_000;

    interface Scheduler {
        void post(Runnable runnable);
        void postDelayed(Runnable runnable, long delay);
        void removeCallbacks(Runnable runnable);
    }

    interface Clock {
        long now();
    }

    private final Scheduler main;
    private final Clock clock;
    private final Rotation rotation = new Rotation();
    private final Rotation previewRotation = new Rotation();
    private final Set<String> subscribed = new LinkedHashSet<>();
    private final Map<String, NotificationModel.Snapshot> snapshots = new LinkedHashMap<>();
    private PluginHost host;
    private NotificationModel.Config config;
    private NotificationModel.Item selected;
    private NotificationModel.Item liveSelected;
    private NotificationChip chip;
    private ActivityVisibility activityVisibility;
    private boolean running, shown, screenOn, screensaver, preview, previewSetting;
    private boolean foreground = true, overlayOnTop;
    private boolean cardActive;
    private boolean cardStateSupported, cardStateKnown;
    private int cardsWanted, cardRevision;
    /** Whether the card's sources run: while a card is wanted, and for RELEASE_MS after the last goes. */
    private boolean cardHeld;
    private Map<String, Object> lastCardData, pendingCardData;
    private long cardPublishedAt;
    private String cardTapToken;
    private boolean hostApiReady, appearanceSupported, appearanceReady;
    private boolean screenKnown, saverKnown;
    private ScreensaverAppearance appearance = ScreensaverAppearance.NORMAL;
    private int appearanceRevision, appearanceRead;
    private int screenRevision, saverRevision, session, overlayRevision;
    private String configError, runtimeError, lastStatus, sourceError;
    private boolean lastStatusError;

    public LiveNotificationsPlugin() {
        this(new Scheduler() {
            private final Handler handler = new Handler(Looper.getMainLooper());
            public void post(Runnable runnable) { handler.post(runnable); }
            public void postDelayed(Runnable runnable, long delay) { handler.postDelayed(runnable, delay); }
            public void removeCallbacks(Runnable runnable) { handler.removeCallbacks(runnable); }
        }, SystemClock::uptimeMillis);
    }

    LiveNotificationsPlugin(Scheduler main, Clock clock) {
        this.main = main;
        this.clock = clock;
    }

    // Both the plugin worker and UI tasks take this lock; host overlay calls never block.
    @Override public synchronized void start(PluginHost host, Map<String, Object> settings) {
        this.host = host;
        running = true;
        session++;
        screenOn = screensaver = preview = previewSetting = shown = false;
        foreground = true;
        screenRevision = saverRevision = 0;
        hostApiReady = appearanceSupported = appearanceReady = false;
        screenKnown = saverKnown = false;
        appearance = ScreensaverAppearance.NORMAL;
        appearanceRevision = appearanceRead = 0;
        configError = runtimeError = lastStatus = null;
        chip = null;
        liveSelected = null;
        cardActive = false;
        cardStateSupported = cardStateKnown = false;
        cardsWanted = cardRevision = 0;
        cardHeld = false;
        lastCardData = pendingCardData = null;
        cardTapToken = null;
        cardPublishedAt = clock.now() - DashboardCard.PUBLISH_MS;
        sourceError = null;
        subscribed.clear();
        snapshots.clear();
        rotation.reset();
        previewRotation.reset();
        Map<String, Object> initial = new LinkedHashMap<>(settings);
        initial.put("preview", false);
        try {
            if (NotificationModel.bool(settings, "preview", false)) {
                host.updateSettings(Collections.singletonMap("preview", false));
            }
            configure(initial);
            host.subscribe("screensaver.state");
            host.subscribe("screensaver.view");
            host.subscribe("screen.state");
            discoverHostApi();
            if (runtimeError == null) readInitialState();
        } catch (RuntimeException | LinkageError error) {
            fault("Cannot initialize the supported KS overlay API", error);
        }
    }

    private void readInitialState() {
        int currentSession = session;
        int initialScreen = screenRevision, initialSaver = saverRevision;
        host.executeCommand("isScreenOn", Collections.emptyMap(), (ok, data, error) -> {
            synchronized (this) {
                if (!running || currentSession != session || runtimeError != null || screenRevision != initialScreen) return;
                if (!ok || !(data instanceof Boolean)) {
                    fault("Cannot read screen state: " + error, null);
                    return;
                }
                screenOn = Boolean.TRUE.equals(data);
                screenKnown = true;
                refreshSafely();
            }
        });
        host.executeCommand("isScreensaverActive", Collections.emptyMap(), (ok, data, error) -> {
            synchronized (this) {
                if (!running || currentSession != session || runtimeError != null || saverRevision != initialSaver) return;
                if (!ok || !(data instanceof Boolean)) {
                    fault("Cannot read screensaver state: " + error, null);
                    return;
                }
                try {
                    screensaverChanged(Boolean.TRUE.equals(data));
                    saverKnown = true;
                    refresh();
                } catch (RuntimeException | LinkageError failure) {
                    fault("Cannot initialize screensaver appearance", failure);
                }
            }
        });
    }

    private void discoverHostApi() {
        int currentSession = session;
        host.executeCommand("getHostApi", Collections.emptyMap(), (ok, data, error) -> {
            synchronized (this) {
                if (!running || currentSession != session || runtimeError != null) return;
                try {
                    if (!ok) throw new IllegalStateException("Cannot discover host API: " + error);
                    if (!(data instanceof Map)) throw new IllegalArgumentException("Expected host API map");
                    Map<?, ?> api = (Map<?, ?>) data;
                    if (!(api.get("commands") instanceof List) || !(api.get("events") instanceof List)) {
                        throw new IllegalArgumentException("Expected host command and event lists");
                    }
                    appearanceSupported = ((List<?>) api.get("commands")).contains("getScreensaverAppearance")
                        && ((List<?>) api.get("events")).contains("screensaver.appearance");
                    cardStateSupported = ((List<?>) api.get("commands")).contains("getCardState")
                        && ((List<?>) api.get("events")).contains("dashboard.cards");
                    if (!cardStateSupported) {
                        throw new IllegalStateException("Automatic dashboard cards require KS 2026.12.8+"
                            + " with getCardState and dashboard.cards");
                    }
                    hostApiReady = true;
                    int revision = cardRevision;
                    host.subscribe("dashboard.cards");
                    if (!running || currentSession != session || runtimeError != null) return;
                    readCardState(revision);
                    if (!running || currentSession != session || runtimeError != null) return;
                    if (appearanceSupported) {
                        host.subscribe("screensaver.appearance");
                        readAppearance();
                    }
                    refresh();
                } catch (RuntimeException | LinkageError failure) {
                    fault("Cannot initialize KS host API", failure);
                }
            }
        });
    }

    private void readCardState(int revision) {
        int currentSession = session;
        host.executeCommand("getCardState", Collections.emptyMap(), (ok, data, error) -> {
            synchronized (this) {
                if (!running || currentSession != session || runtimeError != null || revision != cardRevision) return;
                try {
                    if (!ok) throw new IllegalStateException("Cannot read dashboard card state: " + error);
                    cardsWanted(DashboardCard.wanted(data));
                    cardStateKnown = true;
                    refresh();
                } catch (RuntimeException | LinkageError failure) {
                    fault("Cannot initialize dashboard card visibility", failure);
                }
            }
        });
    }

    private void readAppearance() {
        int currentSession = session, revision = appearanceRevision, request = ++appearanceRead;
        host.executeCommand("getScreensaverAppearance", Collections.emptyMap(), (ok, data, error) -> {
            synchronized (this) {
                if (!running || currentSession != session || runtimeError != null
                    || request != appearanceRead || revision != appearanceRevision) return;
                try {
                    if (!ok) throw new IllegalStateException("Cannot read screensaver appearance: " + error);
                    appearance = ScreensaverAppearance.read(data);
                    appearanceReady = true;
                    refresh();
                } catch (RuntimeException | LinkageError failure) {
                    fault("Cannot update screensaver appearance", failure);
                }
            }
        });
    }

    private void screensaverChanged(boolean active) {
        if (screensaver == active) return;
        screensaver = active;
        appearanceRevision++;
        appearance = ScreensaverAppearance.NORMAL;
        appearanceReady = false;
        if (active && appearanceSupported) readAppearance();
    }

    private ScreensaverAppearance effectiveAppearance() {
        return screensaver && appearanceReady ? appearance : ScreensaverAppearance.NORMAL;
    }

    @Override public synchronized void configure(Map<String, Object> settings) {
        if (!running) return;
        NotificationModel.Config previous = config;
        configError = null;
        // A runtime API failure is latched until restart; configuration errors are recoverable.
        try {
            config = new NotificationModel.Config(settings);
        } catch (IllegalArgumentException error) {
            config = null;
            configError = error.getMessage();
            host.log("Configuration: " + configError);
        }
        try {
            boolean requested = NotificationModel.bool(settings, "preview", false);
            if (requested && !previewSetting && config != null && runtimeError == null) {
                preview = true;
                main.removeCallbacks(endPreview);
                main.postDelayed(endPreview, PREVIEW_MS);
            } else if (!requested) {
                preview = false;
                main.removeCallbacks(endPreview);
            }
            previewSetting = requested;
            if (!screenOn || config == null || !config.enabled) stopPreview();
            if (config == null || !config.sameRotation(previous)) rotation.reset();
            previewRotation.reset();
            if (shown && (config == null || !config.samePlacement(previous))) hide();
            refresh();
        } catch (RuntimeException | LinkageError error) {
            fault("Cannot apply notification settings", error);
        }
    }

    @Override public synchronized void execute(String command, Map<String, Object> arguments) {
        if (!"tapNotification".equals(command) || !canRunActions() || !cardActive
            || cardTapToken == null || liveSelected == null) return;
        Object args = arguments.get("args");
        if (args instanceof List<?> && ((List<?>) args).equals(Collections.singletonList(cardTapToken))) {
            runTap(liveSelected.entry);
        }
    }

    private boolean canRunActions() {
        return running && runtimeError == null && config != null;
    }

    synchronized void tapOverlay(NotificationModel.Item item) {
        if (canRunActions() && shown && !preview && selected != null && item.entry == selected.entry) {
            runTap(item.entry);
        }
    }

    private void runTap(NotificationModel.Entry entry) {
        if (entry == null || !entry.hasTapAction || !config.entries.contains(entry)) return;
        try {
            host.runAction("entries." + entry.id + ".tapAction", (ok, data, error) -> {
                // The host handles permission checks and owns the configured action.
            });
        } catch (RuntimeException | LinkageError error) {
            host.log("Cannot start notification tap action: " + error.getClass().getSimpleName());
        }
    }

    @Override public synchronized void onEvent(String event, Map<String, Object> payload) {
        if (!running || runtimeError != null) return;
        try {
            switch (event) {
                case "ks.screen.state":
                    screenRevision++;
                    screenKnown = true;
                    screenOn = Boolean.TRUE.equals(payload.get("on"));
                    if (!screenOn) stopPreview();
                    break;
                case "ks.screensaver.state":
                    saverRevision++;
                    saverKnown = true;
                    screensaverChanged(Boolean.TRUE.equals(payload.get("active")));
                    break;
                case "ks.screensaver.view":
                    // A null view also describes dim mode. Only screensaver.state decides eligibility.
                    if (appearanceSupported && !Objects.equals(appearance.view, payload.get("view"))) {
                        appearanceRevision++;
                        appearanceReady = false;
                        appearance = ScreensaverAppearance.NORMAL;
                        readAppearance();
                    }
                    break;
                case "ks.screensaver.appearance":
                    if (!appearanceSupported) return;
                    appearanceRevision++;
                    appearance = ScreensaverAppearance.read(payload);
                    appearanceReady = true;
                    break;
                case "ks.dashboard.cards":
                    if (!cardStateSupported) return;
                    cardRevision++;
                    cardsWanted(DashboardCard.wanted(payload));
                    cardStateKnown = true;
                    break;
                case "settings.page":
                    if (Boolean.FALSE.equals(payload.get("open"))) stopPreview();
                    break;
                default:
                    if (!event.startsWith("ks.ha.entity.")) return;
                    String entity = event.substring("ks.ha.entity.".length());
                    if (!subscribed.contains(entity)) return;
                    snapshots.put(entity, new NotificationModel.Snapshot(payload));
                    break;
            }
            refresh();
        } catch (RuntimeException | LinkageError error) {
            fault("Cannot update live notifications", error);
        }
    }

    private void stopPreview() {
        if (!preview && !previewSetting) return;
        preview = previewSetting = false;
        main.removeCallbacks(endPreview);
        previewRotation.reset();
        host.updateSettings(Collections.singletonMap("preview", false));
    }

    private final Runnable endPreview = () -> {
        synchronized (this) {
            if (!running) return;
            try {
                stopPreview();
                refresh();
            } catch (RuntimeException | LinkageError error) {
                fault("Cannot end notification preview", error);
            }
        }
    };

    private void cardsWanted(int wanted) {
        cardsWanted = wanted;
        if (wanted > 0) {
            main.removeCallbacks(releaseCards);
            cardHeld = true;
        } else if (cardHeld) {
            main.removeCallbacks(releaseCards);
            main.postDelayed(releaseCards, DashboardCard.RELEASE_MS);
        }
    }

    private final Runnable releaseCards = () -> {
        synchronized (this) {
            if (!running || cardsWanted > 0) return;
            cardHeld = false;
            refreshSafely();
        }
    };

    private final Runnable rotate = () -> {
        synchronized (this) {
            if (running) refreshSafely();
        }
    };

    private final Runnable render = () -> {
        synchronized (this) {
            if (!running || chip == null || config == null || runtimeError != null) return;
            try {
                chip.show(selected, config.motion, config.textScale, config.darkSurface(screensaver), effectiveAppearance());
            } catch (RuntimeException | LinkageError error) {
                fault("Cannot render the notification chip", error);
            }
        }
    };

    private void refreshSafely() {
        try {
            refresh();
        } catch (RuntimeException | LinkageError error) {
            fault("Cannot refresh live notifications", error);
        }
    }

    synchronized void visibilityChanged(boolean visible) {
        if (!running || foreground == visible) return;
        foreground = visible;
        try {
            if (!visible) stopPreview();
            refresh();
        } catch (RuntimeException | LinkageError error) {
            fault("Cannot update notification visibility", error);
        }
    }

    private void refresh() {
        main.removeCallbacks(rotate);
        if (effectiveAppearance().widgetsHidden || effectiveAppearance().fullScreenNowPlaying()) stopPreview();
        boolean ready = runtimeError == null && config != null && screenKnown && screenOn && foreground;
        boolean active = ready && saverKnown && hostApiReady
            && (!screensaver || !appearanceSupported || appearanceReady)
            && !effectiveAppearance().widgetsHidden
            && !effectiveAppearance().fullScreenNowPlaying()
            && config.enabled && (preview || (config.allows(screensaver) && !config.entries.isEmpty()));
        cardActive = runtimeError == null && config != null && cardStateKnown && cardHeld;
        boolean watch = cardActive || (active && !preview);
        syncSources(watch ? config.sources : Collections.emptySet());
        List<NotificationModel.Item> items = watch
            ? NotificationModel.eligible(config, snapshots, Locale.getDefault()) : Collections.emptyList();
        NotificationModel.Item next = watch ? rotation.select(items, clock.now(), config.dwellMs) : null;
        if (!cardActive || next == null || !next.entry.hasTapAction) cardTapToken = null;
        else if (cardTapToken == null || liveSelected == null || liveSelected.entry != next.entry) {
            // Fresh on each selection/config change; a delayed click may not act on a different row.
            cardTapToken = UUID.randomUUID().toString();
        }
        liveSelected = next;
        if (!watch) rotation.reset();
        sourceError = watch ? sourceProblems() : null;
        if (!active) {
            selected = null;
            previewRotation.reset();
            hide();
        } else {
            selected = preview ? previewRotation.select(NotificationModel.samples(), clock.now(), config.dwellMs)
                : liveSelected;
            if (!preview) previewRotation.reset();
            if (shown && overlayOnTop != screensaver) hide();
            boolean touchable = selected != null && selected.entry != null && selected.entry.hasTapAction;
            if (shown && overlayTouchable != touchable) hide();
            if (!shown) show(touchable);
            main.removeCallbacks(render);
            main.post(render);
        }
        long liveDeadline = watch ? rotation.nextDeadline() : 0;
        long previewDeadline = active && preview ? previewRotation.nextDeadline() : 0;
        long deadline = liveDeadline == 0 ? previewDeadline : previewDeadline == 0
            ? liveDeadline : Math.min(liveDeadline, previewDeadline);
        if (deadline != 0) main.postDelayed(rotate, Math.max(1, deadline - clock.now()));
        updateCard();
        publishStatus();
    }

    private String sourceProblems() {
        int problems = 0;
        String first = null;
        for (NotificationModel.Entry entry : config.entries) {
            String problem = entry.problem(snapshots);
            if (problem != null) {
                problems++;
                if (first == null) first = problem;
            }
        }
        return problems == 0 ? null : problems + " notification(s) have source problems. " + first;
    }

    private void updateCard() {
        if (runtimeError != null) return;
        if (!cardStateKnown || !cardHeld) {
            main.removeCallbacks(publishCard);
            pendingCardData = null;
            if (lastCardData != null) {
                host.removeCardData(DashboardCard.KEY);
                lastCardData = null;
            }
            return;
        }
        String state;
        boolean error = configError != null;
        NotificationModel.Item item = cardActive && !error ? liveSelected : null;
        if (error) state = "Check plugin settings";
        else if (config.entries.isEmpty()) state = "Add notifications in plugin settings";
        else if (sourceError != null && item == null) {
            state = "Sources unavailable; check plugin settings";
            error = true;
        } else state = "No notifications right now";
        pendingCardData = DashboardCard.data(item, state, error);
        if (item != null && cardTapToken != null) {
            pendingCardData.put("tapPath", "ks://plugin/ks-live-notifications/tapNotification/" + cardTapToken);
        }
        main.removeCallbacks(publishCard);
        if (pendingCardData.equals(lastCardData)) {
            pendingCardData = null;
        } else if (clock.now() - cardPublishedAt >= DashboardCard.PUBLISH_MS) {
            publishPendingCard();
        } else {
            main.postDelayed(publishCard, DashboardCard.PUBLISH_MS - (clock.now() - cardPublishedAt));
        }
    }

    private void publishPendingCard() {
        if (pendingCardData == null) return;
        host.publishCardData(DashboardCard.KEY, pendingCardData);
        lastCardData = pendingCardData;
        pendingCardData = null;
        cardPublishedAt = clock.now();
    }

    private final Runnable publishCard = () -> {
        synchronized (this) {
            if (!running || runtimeError != null) return;
            try {
                publishPendingCard();
            } catch (RuntimeException | LinkageError error) {
                fault("Cannot publish dashboard card data", error);
            }
        }
    };

    private void syncSources(Set<String> wanted) {
        for (String id : new ArrayList<>(subscribed)) {
            if (!wanted.contains(id)) {
                host.unsubscribe("ha.entity." + id);
                subscribed.remove(id);
                snapshots.remove(id);
            }
        }
        for (String id : wanted) {
            if (!subscribed.contains(id)) {
                host.subscribe("ha.entity." + id);
                subscribed.add(id);
            }
        }
    }

    private boolean overlayTouchable;

    private void show(boolean touchable) {
        overlayTouchable = touchable;
        final int revision = ++overlayRevision;
        final boolean adaptiveWidth = config.autoWidth;
        final int textScale = config.textScale;
        final boolean onTop = screensaver;
        final boolean darkSurface = config.darkSurface(screensaver);
        final int currentSession = session;
        OverlaySpec spec = OverlaySpec.at(anchor(config.anchor))
            .size(config.autoWidth ? OverlaySpec.WRAP : config.width, OverlaySpec.WRAP)
            .inset(12).offset(config.offsetX, config.offsetY)
            .onTop(onTop).touchable(touchable).closeOnBack(false);
        shown = true;
        overlayOnTop = onTop;
        host.showOverlay(OVERLAY, spec, new OverlayFactory() {
            @Override public View create(Context context, KsTheme theme) {
                synchronized (LiveNotificationsPlugin.this) {
                    NotificationChip created = new NotificationChip(context, theme, adaptiveWidth, textScale,
                        darkSurface, item -> {
                            synchronized (LiveNotificationsPlugin.this) {
                                if (shown && overlayRevision == revision) tapOverlay(item);
                            }
                        });
                    if (running && shown && overlayRevision == revision && runtimeError == null) {
                        if (activityVisibility == null) {
                            activityVisibility = new ActivityVisibility(visible -> main.post(() -> {
                                synchronized (LiveNotificationsPlugin.this) {
                                    if (running && session == currentSession) visibilityChanged(visible);
                                }
                            }));
                        }
                        activityVisibility.attach(context);
                        chip = created;
                        created.show(selected, config.motion, config.textScale, config.darkSurface(screensaver),
                            effectiveAppearance());
                    }
                    return created;
                }
            }

            @Override public void onThemeChanged(View view, KsTheme theme) {
                ((NotificationChip) view).restyle(theme);
            }

            @Override public void onDestroy(View view) {
                synchronized (LiveNotificationsPlugin.this) {
                    ((NotificationChip) view).dispose();
                    if (chip == view) chip = null;
                }
            }
        });
    }

    private void hide() {
        main.removeCallbacks(render);
        if (!shown) return;
        shown = false;
        overlayRevision++;
        chip = null;
        host.hideOverlay(OVERLAY);
    }

    private void publishStatus() {
        String message;
        boolean error = false;
        if (runtimeError != null || configError != null) {
            message = runtimeError != null ? runtimeError : configError;
            error = true;
        } else if (cardActive && (!preview || sourceError != null)) {
            error = sourceError != null;
            message = error ? sourceError : config.entries.isEmpty() ? "Add a notification in plugin settings."
                : liveSelected == null ? "No notifications currently match their visibility conditions."
                : "Showing eligible notifications in the dashboard card (" + subscribed.size() + "/16 unique entities).";
        } else if (effectiveAppearance().fullScreenNowPlaying()) {
            message = "Now Playing fills the screensaver. Live notifications and preview are paused.";
        } else if (preview) {
            message = "Preview: sample data, not live Home Assistant values. Stops after two minutes or when settings close.";
        } else if (config == null || config.entries.isEmpty()) {
            message = "Add a notification, or enable the sample-data preview to check placement.";
        } else if (!config.enabled) {
            message = !cardStateKnown ? "Waiting for Kiosk Satellite's dashboard card visibility."
                : "Live overlay is off. Card sources pause a minute after no dashboard holds a Live notifications card.";
        } else if (!screenOn || !foreground) {
            message = "Waiting for the screen and Kiosk Satellite to be visible. Live sources are paused.";
        } else if (!hostApiReady || (screensaver && appearanceSupported && !appearanceReady)) {
            message = "Waiting for Kiosk Satellite's screensaver appearance. Live sources are paused.";
        } else if (effectiveAppearance().widgetsHidden) {
            message = "Clock Night mode hides widgets and live notifications. Live sources are paused.";
        } else if (!config.allows(screensaver)) {
            message = "Waiting for " + (config.displayScope.equals("Screensaver only")
                ? "the screensaver" : "the dashboard") + ". Live sources are paused.";
        } else {
            error = sourceError != null;
            message = error ? sourceError
                : selected == null ? "No notifications currently match their visibility conditions."
                : "Showing eligible notifications in configured order (" + subscribed.size() + "/16 unique entities).";
        }
        if (!message.equals(lastStatus) || error != lastStatusError) {
            host.status(message, error);
            lastStatus = message;
            lastStatusError = error;
        }
    }

    private void fault(String message, Throwable error) {
        runtimeError = message + (error == null ? "" : ": " + error.getClass().getSimpleName()
            + (error.getMessage() == null ? "" : " - " + error.getMessage()))
            + ". Restart the plugin after checking the KS version and configuration.";
        main.removeCallbacks(rotate);
        main.removeCallbacks(endPreview);
        main.removeCallbacks(render);
        main.removeCallbacks(publishCard);
        pendingCardData = null;
        selected = null;
        liveSelected = null;
        cardActive = false;
        appearance = ScreensaverAppearance.NORMAL;
        appearanceReady = hostApiReady = appearanceSupported = false;
        preview = false;
        // Do not turn API failures into a success-shaped empty overlay.
        host.log(runtimeError);
        try {
            syncSources(Collections.emptySet());
        } catch (RuntimeException | LinkageError cleanupError) {
            host.log("Cannot release notification subscriptions: " + cleanupError.getClass().getSimpleName());
        }
        try {
            hide();
        } catch (RuntimeException | LinkageError cleanupError) {
            host.log("Cannot remove notification overlay: " + cleanupError.getClass().getSimpleName());
        }
        subscribed.clear();
        snapshots.clear();
        shown = false;
        chip = null;
        if (lastCardData != null || (cardStateKnown && cardHeld)) {
            try {
                host.removeCardData(DashboardCard.KEY);
                lastCardData = null;
            } catch (RuntimeException | LinkageError cleanupError) {
                host.log("Cannot remove failed dashboard card data: " + cleanupError.getClass().getSimpleName());
            }
        }
        try {
            publishStatus();
        } catch (RuntimeException | LinkageError statusError) {
            // Host revocation can race a UI runnable; never escape into Android's main loop.
            host.log("Cannot publish notification failure status: " + statusError.getClass().getSimpleName());
        }
    }

    @Override public synchronized void stop() {
        running = false;
        session++;
        overlayRevision++;
        main.removeCallbacks(rotate);
        main.removeCallbacks(endPreview);
        main.removeCallbacks(render);
        main.removeCallbacks(publishCard);
        lastCardData = pendingCardData = null;
        cardActive = false;
        cardStateKnown = cardStateSupported = false;
        cardsWanted = 0;
        cardHeld = false;
        main.removeCallbacks(releaseCards);
        liveSelected = null;
        NotificationChip previous = chip;
        ActivityVisibility previousVisibility = activityVisibility;
        activityVisibility = null;
        chip = null;
        if (previous != null) main.post(previous::dispose);
        if (previousVisibility != null) main.post(previousVisibility::dispose);
        shown = preview = previewSetting = false;
        subscribed.clear();
        snapshots.clear();
        selected = null;
        rotation.reset();
        previewRotation.reset();
        appearance = ScreensaverAppearance.NORMAL;
        appearanceReady = hostApiReady = appearanceSupported = false;
        // KS has already revoked the host and removes its overlays/subscriptions.
    }

    static String anchor(String value) {
        switch (value) {
            case "Top left": return OverlaySpec.TOP_LEFT;
            case "Top": return OverlaySpec.TOP;
            case "Top right": return OverlaySpec.TOP_RIGHT;
            case "Left": return OverlaySpec.LEFT;
            case "Center": return OverlaySpec.CENTER;
            case "Right": return OverlaySpec.RIGHT;
            case "Bottom left": return OverlaySpec.BOTTOM_LEFT;
            case "Bottom right": return OverlaySpec.BOTTOM_RIGHT;
            default: return OverlaySpec.BOTTOM;
        }
    }
}