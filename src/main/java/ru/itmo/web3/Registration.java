package ru.itmo.web3;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.transaction.Transactional;

@ApplicationScoped
public class Registration {
    @PersistenceContext EntityManager em;

    @Transactional
    public boolean create(String login, String password) {
        return em.createNativeQuery("""
            insert into accounts(login, digest, admin)
            values (?1, ?2, false)
            on conflict (login) do nothing
            """)
            .setParameter(1, login)
            .setParameter(2, Passwords.create(password))
            .executeUpdate() == 1;
    }
}
