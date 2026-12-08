package ru.itmo.web3;

import jakarta.inject.Inject;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.sql.SQLException;

public class HistoryExportServlet extends HttpServlet {
    @Inject History history;

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws IOException, ServletException {
        response.setContentType("text/csv;charset=UTF-8");
        response.setHeader("Content-Disposition", "attachment; filename=history.csv");
        try {
            history.export((String) request.getSession().getAttribute("login"), response.getWriter());
        } catch (SQLException ex) {
            throw new ServletException(ex);
        }
    }
}
