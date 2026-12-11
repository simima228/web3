package ru.itmo.web3;

import jakarta.annotation.*;
import jakarta.ejb.*;
import javax.sql.DataSource;
import java.nio.charset.StandardCharsets;
import java.sql.*;

@Singleton
@Startup
public class Database {
    @Resource(lookup = "java:/jdbc/Web3") DataSource db;

    @PostConstruct
    void migrate() {
        try (Connection c = db.getConnection(); Statement s = c.createStatement()) {
            s.execute("select pg_advisory_xact_lock(3456721)");
            s.execute("create table if not exists schema_history(version int primary key)");
            for (int version = 1; version == 1; version++) {
                try (ResultSet rs = s.executeQuery("select version from schema_history where version=" + version)) {
                    if (rs.next()) continue;
                }
                try (var sql = Database.class.getResourceAsStream("/db/V" + version + ".sql")) {
                    assert sql != null;
                    s.execute(new String(sql.readAllBytes(), StandardCharsets.UTF_8));
                }
                s.executeUpdate("insert into schema_history values(" + version + ")");
            }
            seedAdmin(c);
        } catch (Exception ex) {
            throw new IllegalStateException("Ошибка подготовки БД", ex);
        }
    }

    private void seedAdmin(Connection c) throws SQLException {
        try (var query = c.prepareStatement("select 1 from accounts where login='admin'")) {
            try (var rs = query.executeQuery()) { if (rs.next()) return; }
        }
        String password = System.getenv("ADMIN_PASSWORD");
        if (password == null || password.isBlank()) throw new IllegalStateException("ADMIN_PASSWORD");
        try (var insert = c.prepareStatement("insert into accounts(login,digest,admin) values('admin',?,true)")) {
            insert.setString(1, Passwords.create(password));
            insert.executeUpdate();
        }
    }
}
