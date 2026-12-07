package com.controlaccess.util;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.util.HashMap;
import java.util.Map;

public class EquipmentConfigHelper {

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    public static Map<String, Object> parseConfig(String configJson) {
        if (configJson == null || configJson.trim().isEmpty()) {
            return new HashMap<>();
        }
        try {
            return OBJECT_MAPPER.readValue(configJson, new TypeReference<Map<String, Object>>() {});
        } catch (Exception e) {
            return new HashMap<>();
        }
    }

    public static String getLogin(String configJson) {
        Map<String, Object> map = parseConfig(configJson);
        Object login = map.get("login");
        return login != null ? login.toString() : null;
    }

    public static String getPassword(String configJson) {
        Map<String, Object> map = parseConfig(configJson);
        Object password = map.get("password");
        return password != null ? password.toString() : null;
    }

    public static String updateCredentials(String existingConfigJson, String login, String password) {
        Map<String, Object> map = parseConfig(existingConfigJson);
        if (login != null && !login.trim().isEmpty()) {
            map.put("login", login);
        } else {
            map.remove("login");
        }
        if (password != null && !password.trim().isEmpty()) {
            map.put("password", password);
        } else {
            map.remove("password");
        }
        try {
            return OBJECT_MAPPER.writeValueAsString(map);
        } catch (Exception e) {
            return "{}";
        }
    }
}
