// SPDX-License-Identifier: Apache-2.0
package com.shymoose.livenotifications;

import java.util.LinkedHashMap;
import java.util.Map;

/** One session-wide snapshot; every native template instance reads the same live selection. */
final class DashboardCard {
    static final String KEY = "notification";
    static final String CARD_KEY = "live-notification";
    static final long PUBLISH_MS = 200;

    static int shown(Object data) {
        if (!(data instanceof Map)) throw new IllegalArgumentException("Expected a dashboard card state map");
        Map<?, ?> state = (Map<?, ?>) data;
        count(state, "placed");
        count(state, "shown");
        if (!(state.get("cards") instanceof Map)) throw new IllegalArgumentException("Expected dashboard card counts");
        Map<?, ?> cards = (Map<?, ?>) state.get("cards");
        int shown = 0;
        for (Map.Entry<?, ?> entry : cards.entrySet()) {
            if (!(entry.getKey() instanceof String) || !(entry.getValue() instanceof Map)) {
                throw new IllegalArgumentException("Invalid dashboard card key or counts");
            }
            Map<?, ?> counts = (Map<?, ?>) entry.getValue();
            count(counts, "placed");
            int visible = count(counts, "shown");
            if (CARD_KEY.equals(entry.getKey())) shown = visible;
        }
        return shown;
    }

    private static int count(Map<?, ?> data, String key) {
        Object value = data.get(key);
        if (!(value instanceof Number)) throw new IllegalArgumentException("Expected numeric card count: " + key);
        double number = ((Number) value).doubleValue();
        if (!Double.isFinite(number) || number < 0 || number > Integer.MAX_VALUE || number != Math.rint(number)) {
            throw new IllegalArgumentException("Invalid card count: " + key);
        }
        return (int) number;
    }

    static Map<String, Object> data(NotificationModel.Item item, String state, boolean error) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("active", item != null);
        data.put("label", item == null ? "Live notifications" : item.label);
        data.put("value", item == null ? state : item.statusText());
        data.put("showState", item == null || item.showState);
        data.put("icon", item == null ? (error ? "mdi:alert-circle-outline" : "mdi:bell-outline") : item.icon);
        data.put("progress", item == null || item.progress == null ? null : item.progress / 100.0);
        data.put("live", item != null && item.liveIndicator);
        data.put("error", error);
        return data;
    }

    private DashboardCard() {}
}
