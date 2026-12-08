// SPDX-License-Identifier: Apache-2.0
package com.shymoose.livenotifications;

import java.util.LinkedHashMap;
import java.util.Map;

/** One session-wide snapshot; every native template instance reads the same live selection. */
final class DashboardCard {
    static final String KEY = "notification";
    static final long PUBLISH_MS = 200;

    static Map<String, Object> data(NotificationModel.Item item, String state, boolean error) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("active", item != null);
        data.put("label", item == null ? "Live notifications" : item.label);
        data.put("value", item == null ? state : item.value);
        data.put("icon", item == null ? (error ? "mdi:alert-circle-outline" : "mdi:bell-outline") : item.icon);
        data.put("progress", item == null || item.progress == null ? null : item.progress / 100.0);
        data.put("live", item != null && item.liveIndicator);
        data.put("error", error);
        return data;
    }

    private DashboardCard() {}
}
