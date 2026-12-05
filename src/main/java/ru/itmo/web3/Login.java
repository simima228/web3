package ru.itmo.web3;

import jakarta.enterprise.context.RequestScoped;
import jakarta.faces.application.FacesMessage;
import jakarta.faces.context.FacesContext;
import jakarta.inject.Named;
import jakarta.persistence.*;
import jakarta.servlet.http.*;
import java.util.UUID;

@Named
@RequestScoped
public class Login {
    @PersistenceContext EntityManager em;
    private String name;
    private String password;

    public String signIn() {
        var ctx = FacesContext.getCurrentInstance();
        Account account = em.find(Account.class, name);
        if (account == null || !Passwords.matches(password, account.digest)) {
            ctx.addMessage(null, new FacesMessage("Неверный логин или пароль"));
            return null;
        }
        var request = (HttpServletRequest) ctx.getExternalContext().getRequest();
        request.changeSessionId();
        var session = request.getSession();
        session.setAttribute("login", account.login);
        session.setAttribute("admin", account.admin);
        session.setAttribute("csrf", UUID.randomUUID().toString());
        return "/index.xhtml?faces-redirect=true";
    }

    public String signOut() {
        FacesContext.getCurrentInstance().getExternalContext().invalidateSession();
        return "/login.xhtml?faces-redirect=true";
    }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }
    public String getStudent() { return env("STUDENT", "ФИО не указано"); }
    public String getGroup() { return env("STUDENT_GROUP", "—"); }
    public String getVariant() { return env("VARIANT", "10854"); }

    private String env(String name, String fallback) {
        String value = System.getenv(name);
        return value == null || value.isBlank() ? fallback : value;
    }
}
