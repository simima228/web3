package ru.itmo.web3;

import jakarta.inject.Inject;
import jakarta.json.*;
import jakarta.servlet.http.*;
import java.io.*;
import java.security.*;
import java.util.*;

public class AreaCheckServlet extends HttpServlet {
    @Inject Checks checks;

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse res) throws IOException {
        res.setContentType("application/json;charset=UTF-8");
        if (!"application/json".equalsIgnoreCase(String.valueOf(req.getContentType()).split(";")[0].trim())) {
            error(res, 415, "Ожидается application/json");
            return;
        }
        byte[] body = req.getInputStream().readNBytes(1048577);
        if (body.length > 1048576) {
            error(res, 413, "Слишком большой файл");
            return;
        }
        try (var reader = Json.createReader(new ByteArrayInputStream(body))) {
            var json = reader.readValue();
            List<Point> points = new ArrayList<>();
            if (json instanceof JsonArray array) {
                for (var item : array) points.add(parse(item));
            } else points.add(parse(json));
            String login = (String) req.getSession().getAttribute("login");
            String digest = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(body));
            String response = checks.run(login, points, req.getHeader("Idempotency-Key"), digest, null);
            res.getWriter().write(response);
        } catch (Checks.Conflict conflict) {
            error(res, 409, "Ключ уже использован для другого запроса");
        } catch (IllegalArgumentException ex) {
            error(res, 400, ex.getMessage());
        } catch (JsonException | ClassCastException ex) {
            error(res, 400, "Некорректный JSON");
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException(ex);
        }
    }

    private Point parse(JsonValue value) {
        if (!(value instanceof JsonObject obj) || !(obj.get("x") instanceof JsonNumber x)
                || !(obj.get("y") instanceof JsonNumber y) || !(obj.get("r") instanceof JsonNumber r))
            throw new IllegalArgumentException("Нужны числовые x, y, r");
        return new Point(x.doubleValue(), y.doubleValue(), r.doubleValue());
    }

    private void error(HttpServletResponse res, int code, String message) throws IOException {
        res.setStatus(code);
        res.getWriter().write(Json.createObjectBuilder().add("error", message).build().toString());
    }
}
