package vn.edu.ut.resto.security.websocket;

import org.junit.jupiter.api.Test;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.MessageBuilder;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import vn.edu.ut.resto.exception.InvalidSessionException;
import vn.edu.ut.resto.realtime.RealtimeTopics;
import vn.edu.ut.resto.repository.RestaurantTableRepository;
import vn.edu.ut.resto.security.services.AccessAuthenticator;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class WebSocketAuthInterceptorTest {
    private final AccessAuthenticator auth = mock(AccessAuthenticator.class);
    private final MessageChannel channel = mock(MessageChannel.class);
    private final WebSocketAuthInterceptor interceptor = new WebSocketAuthInterceptor(auth);

    @Test
    void validSessionSetsPrincipal() {
        var principal = UsernamePasswordAuthenticationToken.authenticated("waiter01", null, List.of());
        when(auth.authenticate("valid")).thenReturn(principal);
        var result = interceptor.preSend(connect("Bearer valid"), channel);
        assertSame(principal, MessageHeaderAccessor.getAccessor(result, StompHeaderAccessor.class).getUser());
    }

    @Test
    void guestCanConnectForQrMenuButNotSubscribeToEmployeeTopics() {
        var result = interceptor.preSend(connect(null), channel);
        assertNull(MessageHeaderAccessor.getAccessor(result, StompHeaderAccessor.class).getUser());
        var authorization = new WebSocketAuthorizationInterceptor(mock(RestaurantTableRepository.class));
        assertNotNull(authorization.preSend(subscribe(RealtimeTopics.PUBLIC_MENU), channel));
        assertThrows(AccessDeniedException.class,
                () -> authorization.preSend(subscribe(RealtimeTopics.KITCHEN), channel));
        verifyNoInteractions(auth);
    }

    @Test
    void invalidOrRevokedSessionIsNotTreatedAsGuest() {
        when(auth.authenticate("revoked")).thenThrow(new InvalidSessionException());
        assertThrows(InvalidSessionException.class, () -> interceptor.preSend(connect("Bearer revoked"), channel));
        assertThrows(BadCredentialsException.class, () -> interceptor.preSend(connect("Bearer "), channel));
        assertThrows(BadCredentialsException.class, () -> interceptor.preSend(connect("Basic invalid"), channel));
    }

    private Message<byte[]> connect(String header) {
        var accessor = StompHeaderAccessor.create(StompCommand.CONNECT);
        accessor.setLeaveMutable(true);
        if (header != null) accessor.addNativeHeader("Authorization", header);
        return MessageBuilder.createMessage(new byte[0], accessor.getMessageHeaders());
    }

    private Message<byte[]> subscribe(String destination) {
        var accessor = StompHeaderAccessor.create(StompCommand.SUBSCRIBE);
        accessor.setDestination(destination);
        return MessageBuilder.createMessage(new byte[0], accessor.getMessageHeaders());
    }
}
