package vn.edu.ut.resto.security.websocket;

import lombok.RequiredArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.SimpMessageHeaderAccessor;
import org.springframework.messaging.simp.SimpMessageType;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.messaging.SessionConnectEvent;
import org.springframework.web.socket.messaging.SessionDisconnectEvent;
import vn.edu.ut.resto.realtime.RealtimeTopics;
import vn.edu.ut.resto.security.jwt.JwtUtils;
import vn.edu.ut.resto.security.services.AccessAuthenticator;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component
@RequiredArgsConstructor
public class EmployeeMessageGuard implements ChannelInterceptor {
    private final AccessAuthenticator authenticator;
    private final Map<String, JwtUtils.Access> connections = new ConcurrentHashMap<>();

    @EventListener
    public void connected(SessionConnectEvent event) {
        var headers = event.getMessage().getHeaders();
        String sessionId = SimpMessageHeaderAccessor.getSessionId(headers);
        if (sessionId != null && SimpMessageHeaderAccessor.getUser(headers) instanceof Authentication auth
                && auth.getDetails() instanceof JwtUtils.Access access) {
            connections.put(sessionId, access);
        }
    }

    @EventListener
    public void disconnected(SessionDisconnectEvent event) {
        connections.remove(event.getSessionId());
    }

    // Existing subscriptions must stop receiving staff data after revocation, rotation or expiry.
    @Override
    public Message<?> preSend(Message<?> message, MessageChannel channel) {
        var headers = message.getHeaders();
        if (SimpMessageHeaderAccessor.getMessageType(headers) != SimpMessageType.MESSAGE) return message;
        String topic = SimpMessageHeaderAccessor.getDestination(headers);
        if (RealtimeTopics.PUBLIC_MENU.equals(topic) || RealtimeTopics.isPublicTableTopic(topic)) return message;
        String id = SimpMessageHeaderAccessor.getSessionId(headers);
        JwtUtils.Access access = id == null ? null : connections.get(id);
        if (access != null && authenticator.stillActive(access)) return message;
        if (access != null) connections.remove(id, access);
        return null;
    }
}
