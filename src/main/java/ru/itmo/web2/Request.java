package ru.itmo.web2;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

public record Request(Double x, Double y, Double r, boolean fromCanvas) {

    public static Request parse(String queryString) {
        Map<String, String> params = split(queryString);
        return new Request(
                number(params.get("x")),
                number(params.get("y")),
                number(params.get("r")),
                "canvas".equals(params.get("source"))
        );
    }

    private static Map<String, String> split(String queryString) {
        Map<String, String> params = new HashMap<>();
        if (queryString == null || queryString.isEmpty()) {
            return params;
        }

        for (String pair : queryString.split("&")) {
            int eq = pair.indexOf('=');
            if (eq <= 0) {
                continue;
            }
            String key = decode(pair.substring(0, eq));
            String value = decode(pair.substring(eq + 1));
            if (params.putIfAbsent(key, value) != null) {
                throw new IllegalArgumentException("Параметр " + key + " передан несколько раз");
            }
        }

        return params;
    }

    private static String decode(String raw) {
        return URLDecoder.decode(raw, StandardCharsets.UTF_8);
    }

    private static Double number(String raw) {
        if (raw == null) {
            return null;
        }
        if (!raw.trim().matches("-?\\d+([.,]\\d+)?([eE][+-]?\\d+)?")) {
            return null;
        }
        try {
            double value = Double.parseDouble(raw.trim().replace(',', '.'));
            return Double.isFinite(value) ? value : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
