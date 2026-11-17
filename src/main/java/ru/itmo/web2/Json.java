package ru.itmo.web2;

import java.util.List;

public final class Json {

    public static String error(String message) {
        return "{\"error\":" + quote(message) + "}";
    }

    public static String payload(Result current, List<Result> history, long serverTime) {
        StringBuilder sb = new StringBuilder();
        sb.append("{\"current\":").append(current == null ? "null" : result(current));
        sb.append(",\"serverTime\":").append(serverTime);
        sb.append(",\"history\":[");

        for (int i = 0; i < history.size(); i++) {
            if (i > 0) {
                sb.append(',');
            }
            sb.append(result(history.get(i)));
        }

        sb.append("]}");
        return sb.toString();
    }

    private static String result(Result r) {
        return "{\"x\":" + number(r.x())
                + ",\"y\":" + number(r.y())
                + ",\"r\":" + number(r.r())
                + ",\"hit\":" + r.hit()
                + ",\"at\":" + r.at()
                + ",\"durationNs\":" + r.durationNs()
                + "}";
    }

    private static String number(double value) {
        if (value == Math.rint(value) && !Double.isInfinite(value)) {
            return String.valueOf((long) value);
        }
        return String.valueOf(value);
    }

    private static String quote(String value) {
        if (value == null) {
            return "null";
        }
        StringBuilder escaped = new StringBuilder("\"");
        for (int i = 0; i < value.length(); i++) {
            char character = value.charAt(i);
            switch (character) {
                case '"' -> escaped.append("\\\"");
                case '\\' -> escaped.append("\\\\");
                case '\b' -> escaped.append("\\b");
                case '\f' -> escaped.append("\\f");
                case '\n' -> escaped.append("\\n");
                case '\r' -> escaped.append("\\r");
                case '\t' -> escaped.append("\\t");
                default -> {
                    if (character < 0x20) {
                        escaped.append(String.format("\\u%04x", (int) character));
                    } else {
                        escaped.append(character);
                    }
                }
            }
        }
        return escaped.append('"').toString();
    }

}
