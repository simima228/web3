package ru.itmo.web3;

import jakarta.enterprise.context.RequestScoped;
import jakarta.faces.application.FacesMessage;
import jakarta.faces.context.FacesContext;
import jakarta.inject.Inject;
import jakarta.inject.Named;
import jakarta.persistence.*;
import jakarta.servlet.http.*;
import java.util.UUID;

@Named
@RequestScoped
public class Login {
    @PersistenceContext EntityManager em;
    @Inject Registration registration;
    private String name;
    private String password;

    public String register() {
        var ctx = FacesContext.getCurrentInstance();
        if (name.isBlank() || name.length() > 64 || password.isBlank()) {
            ctx.addMessage(null, new FacesMessage("Введите логин до 64 символов и непустой пароль"));
            return null;
        }
        if (!registration.create(name, password)) {
            ctx.addMessage(null, new FacesMessage("Этот логин уже занят"));
            return null;
        }
        return signIn();
    }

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
    public void setName(String name) { this.name = name == null ? "" : name.strip(); }
    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }
}
