package ru.itmo.web3;

import jakarta.servlet.*;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.util.UUID;

@WebFilter("/*")
public class Access extends HttpFilter {
    @Override
    protected void doFilter(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
            throws IOException, ServletException {
        String path = req.getServletPath();
        if (path.startsWith("/jakarta.faces.resource/")) {
            chain.doFilter(req, res);
            return;
        }
        res.setHeader("Cache-Control", "no-store");
        res.setHeader("X-Content-Type-Options", "nosniff");
        res.setHeader("X-Frame-Options", "DENY");
        HttpSession session = req.getSession();
        synchronized (session) {
            if (session.getAttribute("csrf") == null)
                session.setAttribute("csrf", UUID.randomUUID().toString());
        }
        boolean api = "/api".equals(path);
        String origin = req.getHeader("Origin");
        if (origin != null && !origin.equals(req.getScheme() + "://" + req.getHeader("Host"))) {
            res.sendError(403);
            return;
        }
        if ("POST".equals(req.getMethod())) {
            String csrf = api ? req.getHeader("X-CSRF-Token") : req.getParameter("csrf");
            if (!session.getAttribute("csrf").equals(csrf)) {
                res.sendError(403);
                return;
            }
        }
        if (!"/login.xhtml".equals(path) && !"/register.xhtml".equals(path)) {
            if (session.getAttribute("login") == null) {
                if (api || req.getHeader("Upgrade") != null) res.sendError(401);
                else res.sendRedirect(req.getContextPath() + "/login.xhtml");
                return;
            }
            if ("/admin.xhtml".equals(path) && !Boolean.TRUE.equals(session.getAttribute("admin"))) {
                res.sendError(403);
                return;
            }
        }
        chain.doFilter(req, res);
    }
}
