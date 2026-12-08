package ru.itmo.web3;

import jakarta.annotation.Resource;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.*;
import jakarta.transaction.Transactional;
import javax.sql.DataSource;
import java.io.*;
import java.sql.*;
import java.time.*;
import java.util.*;

@ApplicationScoped
@Transactional
public class History {
    @PersistenceContext EntityManager em;
    @Resource(lookup = "java:/jdbc/Web3") DataSource db;

    public record Page(List<Attempt> rows, long count) {}

    public Page find(String login, Long shape, String hit, String from, String to, String order, int page) {
        String where = " where a.owner=:login";
        Map<String, Object> args = new HashMap<>();
        args.put("login", login);
        if (shape != null) {
            where += " and a.shape=:shape";
            args.put("shape", shape);
        }
        if (!hit.isBlank()) {
            where += " and a.hit=:hit";
            args.put("hit", Boolean.valueOf(hit));
        }
        ZoneId zone = ZoneId.of("Europe/Moscow");
        if (!from.isBlank()) {
            where += " and a.checked>=:start";
            args.put("start", LocalDateTime.parse(from).atZone(zone).toInstant());
        }
        if (!to.isBlank()) {
            where += " and a.checked<:end";
            args.put("end", LocalDateTime.parse(to).plusMinutes(1).atZone(zone).toInstant());
        }
        String sort = switch (order) {
            case "old" -> "a.checked asc, a.id asc";
            case "shape" -> "a.shape desc, a.id desc";
            case "hit" -> "a.hit desc, a.id desc";
            default -> "a.checked desc, a.id desc";
        };
        var count = em.createQuery("select count(a) from Attempt a" + where, Long.class);
        var query = em.createQuery("select a from Attempt a" + where + " order by " + sort, Attempt.class);
        args.forEach(count::setParameter);
        args.forEach(query::setParameter);
        return new Page(query.setFirstResult(page * 10).setMaxResults(10).getResultList(), count.getSingleResult());
    }

    public void export(String login, Writer out) throws SQLException, IOException {
        String sql = "select id, shape, x, y, r, hit, checked from checks where owner=? order by id desc";
        try (var connection = db.getConnection(); var query = connection.prepareStatement(sql)) {
            query.setString(1, login);
            query.setFetchSize(100);
            try (var rows = query.executeQuery()) {
                out.write("id,shape,x,y,r,hit,checked_utc\r\n");
                while (rows.next()) {
                    for (int i = 1; i <= 6; i++) out.write(rows.getString(i) + ",");
                    out.write(rows.getTimestamp(7).toInstant() + "\r\n");
                }
            }
        }
    }
}
