package ru.itmo.web3;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Event;
import jakarta.inject.Inject;
import jakarta.json.*;
import jakarta.persistence.*;
import jakarta.transaction.Transactional;
import jakarta.validation.Validator;
import java.time.Instant;
import java.util.*;

@ApplicationScoped
public class Checks {
    @PersistenceContext EntityManager em;
    @Inject Shapes shapes;
    @Inject Validator validator;
    @Inject Event<Changed> events;

    public record Changed(String login) {}
    public static class Conflict extends RuntimeException {}

    @Transactional
    public String run(String login, List<Point> points, String key, String digest, Long displayedVersion) {
        if (points.isEmpty() || points.size() > 500) throw new IllegalArgumentException("Нужно от 1 до 500 точек");
        if (key != null) {
            if (key.isBlank() || key.length() > 200) throw new IllegalArgumentException("Некорректный ключ");
            em.find(Account.class, login, LockModeType.PESSIMISTIC_WRITE);
            List<?> previous = em.createNativeQuery("select digest,response from requests where owner=?1 and token=?2")
                .setParameter(1, login).setParameter(2, key).getResultList();
            if (!previous.isEmpty()) {
                Object[] stored = (Object[]) previous.get(0);
                if (!digest.equals(stored[0])) throw new Conflict();
                return (String) stored[1];
            }
        }
        Shape shape = displayedVersion == null ? shapes.latest() : em.find(Shape.class, displayedVersion);
        if (shape == null) throw new IllegalArgumentException("Версия не найдена");
        var results = Json.createArrayBuilder();
        int index = 0;
        for (Point point : points) {
            index++;
            if (!validator.validate(point).isEmpty())
                throw new IllegalArgumentException("Точка " + index + ": проверьте X, Y и R");
            Attempt row = new Attempt();
            row.owner = login;
            row.x = point.x();
            row.y = point.y();
            row.r = point.r();
            row.shape = shape.id;
            row.hit = shape.transform().contains(row.x, row.y, row.r);
            row.checked = Instant.now();
            em.persist(row);
            results.add(Json.createObjectBuilder().add("id", row.id).add("shape", row.shape)
                .add("x", row.x).add("y", row.y).add("r", row.r).add("hit", row.hit));
        }
        String response = results.build().toString();
        if (key != null) {
            em.createNativeQuery("insert into requests(owner,token,digest,response) values(?1,?2,?3,?4)")
                .setParameter(1, login).setParameter(2, key).setParameter(3, digest)
                .setParameter(4, response).executeUpdate();
        }
        events.fire(new Changed(login));
        return response;
    }
}
