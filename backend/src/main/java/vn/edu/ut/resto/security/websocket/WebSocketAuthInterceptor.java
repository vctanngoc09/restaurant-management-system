package vn.edu.ut.resto.security.websocket;

import lombok.RequiredArgsConstructor;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.stereotype.Component;
import vn.edu.ut.resto.security.services.AccessAuthenticator;

@Component
@RequiredArgsConstructor
public class WebSocketAuthInterceptor implements ChannelInterceptor {
    private final AccessAuthenticator authenticator;

    @Override
    public Message<?> preSend(Message<?> message, MessageChannel channel) {
        var accessor = MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);
        if (accessor == null || accessor.getCommand() != StompCommand.CONNECT) return message;

        String header = accessor.getFirstNativeHeader("Authorization");
        // Guests may only subscribe to public destinations via WebSocketAuthorizationInterceptor.
        if (header == null) return message;
        if (!header.startsWith("Bearer ") || header.substring(7).isBlank()) {
            throw new BadCredentialsException("WebSocket Authorization không hợp lệ.");
        }
        accessor.setUser(authenticator.authenticate(header.substring(7).trim()));
        return message;
    }
}
