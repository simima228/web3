package ru.itmo.web3;

import jakarta.servlet.*;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;

@WebServlet("/api/*")
public class ControllerServlet extends HttpServlet {
    @Override
    protected void service(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String target = switch (String.valueOf(request.getPathInfo())) {
            case "/check" -> "AreaCheckServlet";
            case "/history.csv" -> "HistoryExportServlet";
            default -> null;
        };
        if (target == null) {
            response.sendError(404);
            return;
        }
        getServletContext().getNamedDispatcher(target).forward(request, response);
    }
}
