package ru.itmo.web3;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.*;
import jakarta.servlet.http.*;
import jakarta.servlet.annotation.WebListener;
import jakarta.websocket.*;
import jakarta.websocket.server.*;
import java.io.IOException;
import java.util.concurrent.ConcurrentHashMap;

@ServerEndpoint(value = "/updates", configurator = HistorySocket.Handshake.class)
public class HistorySocket {
    private static final ConcurrentHashMap<Session, HttpSession> clients = new ConcurrentHashMap<>();

    public static class Handshake extends ServerEndpointConfig.Configurator {
        @Override
        public void modifyHandshake(ServerEndpointConfig config, HandshakeRequest request, HandshakeResponse response) {
            if (request.getHttpSession() instanceof HttpSession session)
                config.getUserProperties().put("session", session);
        }
    }

    @OnOpen
    public void open(Session socket, EndpointConfig config) throws IOException {
        HttpSession session = (HttpSession) config.getUserProperties().get("session");
        if (session == null || session.getAttribute("login") == null) {
            socket.close(new CloseReason(CloseReason.CloseCodes.VIOLATED_POLICY, "Login required"));
            return;
        }
        clients.put(socket, session);
    }

    @OnClose
    public void close(Session socket) { clients.remove(socket); }

    @WebListener
    public static class Logout implements HttpSessionListener {
        @Override
        public void sessionDestroyed(HttpSessionEvent event) {
            clients.forEach((socket, session) -> {
                if (session.getId().equals(event.getSession().getId())) {
                    clients.remove(socket);
                    try { socket.close(); } catch (IOException ignored) { }
                }
            });
        }
    }

    @ApplicationScoped
    public static class Notifications {
        public void committed(@Observes(during = TransactionPhase.AFTER_SUCCESS) Checks.Changed changed) {
            clients.forEach((socket, session) -> {
                try {
                    if (socket.isOpen() && changed.login().equals(session.getAttribute("login")))
                        socket.getAsyncRemote().sendText("history");
                } catch (IllegalStateException expired) {
                    clients.remove(socket);
                }
            });
        }
    }
}
