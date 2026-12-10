package ru.itmo.web3;

import jakarta.annotation.PostConstruct;
import jakarta.faces.context.FacesContext;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.*;
import jakarta.persistence.OptimisticLockException;
import java.io.Serializable;

@Named
@ViewScoped
public class Editor implements Serializable {
    @Inject Shapes shapes;
    private double dx, dy, angle;
    private long revision;
    private String message;
    private boolean conflict;

    private void requireAdmin() {
        var session = FacesContext.getCurrentInstance().getExternalContext().getSessionMap();
        if (!Boolean.TRUE.equals(session.get("admin"))) throw new SecurityException();
    }

    @PostConstruct
    public void load() {
        requireAdmin();
        Draft draft = shapes.draft();
        revision = draft.revision;
        dx = draft.dx;
        dy = draft.dy;
        angle = draft.degrees;
        message = "";
        conflict = false;
    }

    public void save() { update(false); }
    public void publish() { update(true); }

    private void update(boolean publish) {
        requireAdmin();
        try {
            shapes.edit(revision, new Transform(dx, dy, angle), publish);
            load();
            message = publish ? "Создана неизменяемая версия области" : "Черновик сохранён";
        } catch (IllegalArgumentException ex) {
            message = "Введите конечные числа";
        } catch (RuntimeException ex) {
            Throwable cause = ex;
            while (!(cause instanceof OptimisticLockException) && cause.getCause() != null)
                cause = cause.getCause();
            if (!(cause instanceof OptimisticLockException) && shapes.draft().revision == revision)
                throw ex;
            conflict = true;
            message = "Черновик изменён в другой вкладке. Ваши правки не записаны. Скопируйте их перед обновлением.";
        }
    }

    public String getMessage() { return message; }
    public long getRevision() { return revision; }
    public boolean isConflict() { return conflict; }
    public double getDx() { return dx; }
    public void setDx(double value) { dx = value; }
    public double getDy() { return dy; }
    public void setDy(double value) { dy = value; }
    public double getAngle() { return angle; }
    public void setAngle(double value) { angle = value; }
}
