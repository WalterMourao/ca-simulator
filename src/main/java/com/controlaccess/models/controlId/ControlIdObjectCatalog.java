package com.controlaccess.models.controlId;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public final class ControlIdObjectCatalog {

    private ControlIdObjectCatalog() {
    }

    public static final List<String> ALL_OBJECTS = Collections.unmodifiableList(Arrays.asList(
            "users",
            "change_logs",
            "templates",
            "cards",
            "qrcodes",
            "uhf_tags",
            "pins",
            "alarm_zones",
            "user_roles",
            "groups",
            "user_groups",
            "scheduled_unlocks",
            "actions",
            "areas",
            "portals",
            "portal_actions",
            "access_rules",
            "portal_access_rules",
            "group_access_rules",
            "scheduled_unlock_access_rules",
            "time_zones",
            "time_spans",
            "contingency_cards",
            "contingency_card_access_rules",
            "holidays",
            "alarm_zone_time_zones",
            "access_rule_time_zones",
            "access_logs",
            "access_log_access_rules",
            "alarm_logs",
            "devices",
            "user_access_rules",
            "area_access_rules",
            "catra_infos",
            "log_types",
            "sec_boxs",
            "contacts",
            "timed_alarms",
            "access_events",
            "custom_thresholds",
            "network_interlocking_rules"
    ));

    public static boolean isValidObject(String objectName) {
        if (objectName == null) return false;
        return ALL_OBJECTS.contains(objectName.trim());
    }
}
