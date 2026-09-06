package vn.edu.ut.resto.security.websocket;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;

import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;

import org.springframework.messaging.support.MessageBuilder;

import org.springframework.security.access.AccessDeniedException;

import org.springframework.security.authentication
        .UsernamePasswordAuthenticationToken;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority
        .SimpleGrantedAuthority;

import vn.edu.ut.resto.realtime.RealtimeTopics;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;


class WebSocketAuthorizationInterceptorTest {


    private WebSocketAuthorizationInterceptor interceptor;

    private MessageChannel channel;


    @BeforeEach
    void setUp() {

        interceptor =
                new WebSocketAuthorizationInterceptor();

        channel =
                mock(MessageChannel.class);
    }


    // ==================================================
    // CHEF
    // ==================================================

    @Test
    void chef_shouldSubscribeKitchen() {

        assertDoesNotThrow(() ->
                subscribe(
                        "ROLE_CHEF",
                        RealtimeTopics.KITCHEN
                )
        );
    }


    @Test
    void chef_shouldNotSubscribeAdmin() {

        assertThrows(
                AccessDeniedException.class,
                () ->
                        subscribe(
                                "ROLE_CHEF",
                                RealtimeTopics.ADMIN
                        )
        );
    }


    // ==================================================
    // WAITER
    // ==================================================

    @Test
    void waiter_shouldSubscribeWaiter() {

        assertDoesNotThrow(() ->
                subscribe(
                        "ROLE_WAITER",
                        RealtimeTopics.WAITER
                )
        );
    }


    @Test
    void waiter_shouldSubscribeTables() {

        assertDoesNotThrow(() ->
                subscribe(
                        "ROLE_WAITER",
                        RealtimeTopics.TABLES
                )
        );
    }


    @Test
    void waiter_shouldSubscribeMenu() {

        assertDoesNotThrow(() ->
                subscribe(
                        "ROLE_WAITER",
                        RealtimeTopics.MENU
                )
        );
    }


    @Test
    void waiter_shouldNotSubscribeKitchen() {

        assertThrows(
                AccessDeniedException.class,
                () ->
                        subscribe(
                                "ROLE_WAITER",
                                RealtimeTopics.KITCHEN
                        )
        );
    }


    // ==================================================
    // CASHIER
    // ==================================================

    @Test
    void cashier_shouldSubscribeCashier() {

        assertDoesNotThrow(() ->
                subscribe(
                        "ROLE_CASHIER",
                        RealtimeTopics.CASHIER
                )
        );
    }


    @Test
    void cashier_shouldSubscribeTables() {

        assertDoesNotThrow(() ->
                subscribe(
                        "ROLE_CASHIER",
                        RealtimeTopics.TABLES
                )
        );
    }


    @Test
    void cashier_shouldSubscribeMenu() {

        assertDoesNotThrow(() ->
                subscribe(
                        "ROLE_CASHIER",
                        RealtimeTopics.MENU
                )
        );
    }


    // ==================================================
    // ADMIN
    // ==================================================

    @Test
    void admin_shouldSubscribeAllKnownTopics() {

        assertDoesNotThrow(() -> {

            subscribe(
                    "ROLE_ADMIN",
                    RealtimeTopics.KITCHEN
            );

            subscribe(
                    "ROLE_ADMIN",
                    RealtimeTopics.WAITER
            );

            subscribe(
                    "ROLE_ADMIN",
                    RealtimeTopics.CASHIER
            );

            subscribe(
                    "ROLE_ADMIN",
                    RealtimeTopics.TABLES
            );

            subscribe(
                    "ROLE_ADMIN",
                    RealtimeTopics.MENU
            );

            subscribe(
                    "ROLE_ADMIN",
                    RealtimeTopics.ADMIN
            );
        });
    }


    // ==================================================
    // UNKNOWN TOPIC
    // ==================================================

    @Test
    void unknownTopic_shouldReject() {

        assertThrows(
                AccessDeniedException.class,
                () ->
                        subscribe(
                                "ROLE_ADMIN",
                                "/topic/hacker"
                        )
        );
    }


    // ==================================================
    // SEND
    // ==================================================

    @Test
    void clientSend_shouldAlwaysReject() {

        Authentication authentication =
                authentication(
                        "ROLE_ADMIN"
                );


        StompHeaderAccessor accessor =
                StompHeaderAccessor.create(
                        StompCommand.SEND
                );


        accessor.setDestination(
                "/app/orders"
        );


        accessor.setUser(
                authentication
        );


        accessor.setLeaveMutable(true);


        Message<byte[]> message =
                MessageBuilder.createMessage(
                        new byte[0],
                        accessor.getMessageHeaders()
                );


        assertThrows(
                AccessDeniedException.class,
                () ->
                        interceptor.preSend(
                                message,
                                channel
                        )
        );
    }


    // ==================================================
    // HELPERS
    // ==================================================

    private void subscribe(
            String role,
            String destination
    ) {

        Authentication authentication =
                authentication(role);


        StompHeaderAccessor accessor =
                StompHeaderAccessor.create(
                        StompCommand.SUBSCRIBE
                );


        accessor.setDestination(
                destination
        );


        accessor.setUser(
                authentication
        );


        accessor.setLeaveMutable(true);


        Message<byte[]> message =
                MessageBuilder.createMessage(
                        new byte[0],
                        accessor.getMessageHeaders()
                );


        interceptor.preSend(
                message,
                channel
        );
    }


    private Authentication authentication(
            String role
    ) {

        return new UsernamePasswordAuthenticationToken(
                "test-user",
                null,
                List.of(
                        new SimpleGrantedAuthority(
                                role
                        )
                )
        );
    }
}