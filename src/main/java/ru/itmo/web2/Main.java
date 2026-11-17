package ru.itmo.web2;

import com.fastcgi.FCGIInterface;

import java.nio.charset.StandardCharsets;
import java.util.List;

public final class Main {

    private static final ResultStore STORE = new ResultStore();

    public static void main(String[] args) {
        FCGIInterface fcgi = new FCGIInterface();

        while (fcgi.FCGIaccept() >= 0) {
            long started = System.nanoTime();

            try {
                handle(started);
            } catch (Exception e) {
                System.err.println(e);
                send(500, Json.error("internal error"));
            }
        }
    }

    private static void handle(long started) {
        String method = param("REQUEST_METHOD", "GET");
        String query = param("QUERY_STRING", "");

        if ("action=history".equals(query)) {
            if ("DELETE".equals(method)) {
                STORE.clear();
            } else if (!"GET".equals(method)) {
                send(405, Json.error("history works only with GET and DELETE"));
                return;
            }
            send(200, Json.payload(null, STORE.all(), System.currentTimeMillis()));
            return;
        }

        if (!"GET".equalsIgnoreCase(method)) {
            send(405, Json.error("only GET"));
            return;
        }

        Request request;
        try {
            request = Request.parse(query);
        } catch (IllegalArgumentException exception) {
            send(400, Json.error("incorrect request: " + exception.getMessage()));
            return;
        }

        List<String> errors = Validator.check(request);
        if (!errors.isEmpty()) {
            send(400, Json.error(String.join(". ", errors)));
            return;
        }

        boolean hit = Area.isHit(request.x(), request.y(), request.r());

        Result result = new Result(
                request.x(),
                request.y(),
                request.r(),
                hit,
                System.currentTimeMillis(),
                System.nanoTime() - started
        );

        STORE.add(result);
        send(200, Json.payload(result, STORE.all(), System.currentTimeMillis()));
    }

    private static String param(String name, String fallback) {
        var params = FCGIInterface.request != null ? FCGIInterface.request.params : null;
        if (params == null) {
            return fallback;
        }
        String value = params.getProperty(name);
        return value != null ? value : fallback;
    }

    private static void send(int status, String body) {
        int length = body.getBytes(StandardCharsets.UTF_8).length;

        String response = "Status: " + status + " " + reason(status) + "\r\n"
                + "Content-Type: application/json; charset=utf-8\r\n"
                + "Content-Length: " + length + "\r\n"
                + "Cache-Control: no-store\r\n"
                + "\r\n"
                + body;

        byte[] bytes = response.getBytes(StandardCharsets.UTF_8);
        System.out.write(bytes, 0, bytes.length);
        System.out.flush();
    }

    private static String reason(int status) {
        return switch (status) {
            case 200 -> "OK";
            case 400 -> "Bad Request";
            case 405 -> "Method Not Allowed";
            default -> "Internal Server Error";
        };
    }
}
