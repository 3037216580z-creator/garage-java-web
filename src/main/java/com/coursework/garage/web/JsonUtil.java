package com.coursework.garage.web;

import com.coursework.garage.model.Owner;
import com.coursework.garage.model.ParkingRecord;
import com.coursework.garage.model.ParkingSpace;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class JsonUtil {
    private JsonUtil() {
    }

    public static String toJson(Object value) {
        if (value == null) {
            return "null";
        }
        if (value instanceof String text) {
            return quote(text);
        }
        if (value instanceof Number || value instanceof Boolean) {
            return value.toString();
        }
        if (value instanceof Owner owner) {
            Map<String, Object> map = new LinkedHashMap<>();
            map.put("id", owner.getId());
            map.put("name", owner.getName());
            map.put("phone", owner.getPhone());
            map.put("plateNumber", owner.getPlateNumber());
            map.put("carColor", owner.getCarColor());
            map.put("dedicatedSpaceCode", owner.getDedicatedSpaceCode());
            map.put("cardNumber", owner.getCardNumber());
            return toJson(map);
        }
        if (value instanceof ParkingSpace space) {
            Map<String, Object> map = new LinkedHashMap<>();
            map.put("code", space.getCode());
            map.put("type", space.getType());
            map.put("typeName", "DEDICATED".equals(space.getType()) ? "业主专用车位" : "临时车位");
            map.put("area", space.getArea());
            map.put("rentedByPlate", space.getRentedByPlate());
            map.put("occupiedByPlate", space.getOccupiedByPlate());
            map.put("free", space.isFree());
            return toJson(map);
        }
        if (value instanceof ParkingRecord record) {
            Map<String, Object> map = new LinkedHashMap<>();
            map.put("id", record.getId());
            map.put("plateNumber", record.getPlateNumber());
            map.put("cardNumber", record.getCardNumber());
            map.put("spaceCode", record.getSpaceCode());
            map.put("spaceType", record.getSpaceType());
            map.put("spaceTypeName", "DEDICATED".equals(record.getSpaceType()) ? "专用" : "临时");
            map.put("entryGate", record.getEntryGate());
            map.put("exitGate", record.getExitGate());
            map.put("entryTime", formatTime(record.getEntryTime()));
            map.put("exitTime", formatTime(record.getExitTime()));
            map.put("fee", record.getFee());
            map.put("status", record.getStatus());
            map.put("statusName", "PARKING".equals(record.getStatus()) ? "停车中" : "已出场");
            return toJson(map);
        }
        if (value instanceof Map<?, ?> map) {
            List<String> parts = new ArrayList<>();
            for (Map.Entry<?, ?> entry : map.entrySet()) {
                parts.add(quote(String.valueOf(entry.getKey())) + ":" + toJson(entry.getValue()));
            }
            return "{" + String.join(",", parts) + "}";
        }
        if (value instanceof Iterable<?> iterable) {
            List<String> parts = new ArrayList<>();
            for (Object item : iterable) {
                parts.add(toJson(item));
            }
            return "[" + String.join(",", parts) + "]";
        }
        return quote(String.valueOf(value));
    }

    public static Map<String, String> parseObject(String json) {
        Map<String, String> result = new LinkedHashMap<>();
        if (json == null || json.isBlank()) {
            return result;
        }
        String text = json.trim();
        if (text.startsWith("{")) {
            text = text.substring(1);
        }
        if (text.endsWith("}")) {
            text = text.substring(0, text.length() - 1);
        }
        StringBuilder current = new StringBuilder();
        List<String> pairs = new ArrayList<>();
        boolean inString = false;
        boolean escape = false;
        for (int i = 0; i < text.length(); i++) {
            char ch = text.charAt(i);
            if (escape) {
                current.append(ch);
                escape = false;
                continue;
            }
            if (ch == '\\') {
                current.append(ch);
                escape = true;
                continue;
            }
            if (ch == '"') {
                inString = !inString;
                current.append(ch);
                continue;
            }
            if (ch == ',' && !inString) {
                pairs.add(current.toString());
                current.setLength(0);
                continue;
            }
            current.append(ch);
        }
        if (!current.isEmpty()) {
            pairs.add(current.toString());
        }
        for (String pair : pairs) {
            int idx = findColon(pair);
            if (idx < 0) {
                continue;
            }
            String key = unquote(pair.substring(0, idx).trim());
            String value = unquote(pair.substring(idx + 1).trim());
            result.put(key, value);
        }
        return result;
    }

    private static int findColon(String pair) {
        boolean inString = false;
        boolean escape = false;
        for (int i = 0; i < pair.length(); i++) {
            char ch = pair.charAt(i);
            if (escape) {
                escape = false;
                continue;
            }
            if (ch == '\\') {
                escape = true;
                continue;
            }
            if (ch == '"') {
                inString = !inString;
            } else if (ch == ':' && !inString) {
                return i;
            }
        }
        return -1;
    }

    private static String formatTime(LocalDateTime time) {
        return time == null ? "" : time.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"));
    }

    private static String quote(String text) {
        if (text == null) {
            return "null";
        }
        StringBuilder sb = new StringBuilder("\"");
        for (int i = 0; i < text.length(); i++) {
            char ch = text.charAt(i);
            switch (ch) {
                case '"' -> sb.append("\\\"");
                case '\\' -> sb.append("\\\\");
                case '\n' -> sb.append("\\n");
                case '\r' -> sb.append("\\r");
                case '\t' -> sb.append("\\t");
                default -> sb.append(ch);
            }
        }
        sb.append('"');
        return sb.toString();
    }

    private static String unquote(String text) {
        if (text == null || "null".equals(text)) {
            return "";
        }
        String value = text;
        if (value.startsWith("\"") && value.endsWith("\"") && value.length() >= 2) {
            value = value.substring(1, value.length() - 1);
        }
        return value.replace("\\\"", "\"")
                .replace("\\n", "\n")
                .replace("\\r", "\r")
                .replace("\\t", "\t")
                .replace("\\\\", "\\");
    }
}
