package ru.itmo.web3;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.*;
import jakarta.transaction.Transactional;
import java.util.List;

@ApplicationScoped
@Transactional
public class Shapes {
    @PersistenceContext EntityManager em;

    public List<Shape> all() {
        return em.createQuery("select s from Shape s order by id desc", Shape.class).getResultList();
    }

    public Shape latest() {
        return em.createQuery("select s from Shape s order by id desc", Shape.class)
            .setMaxResults(1).getSingleResult();
    }

    public Draft draft() { return em.find(Draft.class, 1); }

    public void edit(long revision, Transform t, boolean publish) {
        Draft draft = em.find(Draft.class, 1, LockModeType.OPTIMISTIC_FORCE_INCREMENT);
        if (draft.revision != revision) throw new OptimisticLockException();
        if (!Double.isFinite(t.dx()) || !Double.isFinite(t.dy()) || !Double.isFinite(t.degrees())) {
            throw new IllegalArgumentException();
        }
        draft.dx = t.dx();
        draft.dy = t.dy();
        draft.degrees = t.degrees();
        em.flush();
        if (publish) {
            Shape version = new Shape();
            version.dx = draft.dx;
            version.dy = draft.dy;
            version.degrees = draft.degrees;
            em.persist(version);
        }
    }
}
