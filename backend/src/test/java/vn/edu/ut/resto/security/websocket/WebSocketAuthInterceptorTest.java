package vn.edu.ut.resto.security.websocket;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;

import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;

import org.springframework.messaging.support.MessageBuilder;
import org.springframework.messaging.support.MessageHeaderAccessor;

import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;

import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;

import vn.edu.ut.resto.security.jwt.JwtUtils;
import vn.edu.ut.resto.security.services.UserDetailsServiceImpl;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;


class WebSocketAuthInterceptorTest {


    private JwtUtils jwtUtils;

    private UserDetailsServiceImpl
            userDetailsService;

    private MessageChannel channel;

    private WebSocketAuthInterceptor interceptor;


    @BeforeEach
    void setUp() {

        jwtUtils =
                mock(JwtUtils.class);

        userDetailsService =
                mock(UserDetailsServiceImpl.class);

        channel =
                mock(MessageChannel.class);


        interceptor =
                new WebSocketAuthInterceptor(
                        jwtUtils,
                        userDetailsService
                );
    }


    // ==================================================
    // VALID JWT
    // ==================================================

    @Test
    void connectWithValidJwt_shouldAuthenticate() {

        String token =
                "valid-token";


        UserDetails userDetails =
                User
                        .withUsername("waiter01")
                        .password("password")
                        .authorities("ROLE_WAITER")
                        .build();


        when(
                jwtUtils.validateJwtToken(token)
        ).thenReturn(true);


        when(
                jwtUtils.getUserNameFromJwtToken(token)
        ).thenReturn("waiter01");


        when(
                userDetailsService
                        .loadUserByUsername("waiter01")
        ).thenReturn(userDetails);


        Message<byte[]> message =
                connectMessage(
                        "Bearer " + token
                );


        Message<?> result =
                interceptor.preSend(
                        message,
                        channel
                );


        StompHeaderAccessor accessor =
                MessageHeaderAccessor.getAccessor(
                        result,
                        StompHeaderAccessor.class
                );


        assertNotNull(accessor);
        assertNotNull(accessor.getUser());

        assertEquals(
                "waiter01",
                accessor.getUser().getName()
        );
    }


    // ==================================================
    // NO TOKEN
    // ==================================================

    @Test
    void connectWithoutJwt_shouldReject() {

        Message<byte[]> message =
                connectMessage(null);


        assertThrows(
                BadCredentialsException.class,
                () ->
                        interceptor.preSend(
                                message,
                                channel
                        )
        );
    }


    // ==================================================
    // INVALID JWT
    // ==================================================

    @Test
    void connectWithInvalidJwt_shouldReject() {

        String token =
                "invalid-token";


        when(
                jwtUtils.validateJwtToken(token)
        ).thenReturn(false);


        Message<byte[]> message =
                connectMessage(
                        "Bearer " + token
                );


        assertThrows(
                BadCredentialsException.class,
                () ->
                        interceptor.preSend(
                                message,
                                channel
                        )
        );
    }


    // ==================================================
    // DISABLED USER
    // ==================================================

    @Test
    void disabledUser_shouldReject() {

        String token =
                "valid-disabled-token";


        UserDetails userDetails =
                User
                        .withUsername("chef01")
                        .password("password")
                        .authorities("ROLE_CHEF")
                        .disabled(true)
                        .build();


        when(
                jwtUtils.validateJwtToken(token)
        ).thenReturn(true);


        when(
                jwtUtils.getUserNameFromJwtToken(token)
        ).thenReturn("chef01");


        when(
                userDetailsService
                        .loadUserByUsername("chef01")
        ).thenReturn(userDetails);


        Message<byte[]> message =
                connectMessage(
                        "Bearer " + token
                );


        assertThrows(
                DisabledException.class,
                () ->
                        interceptor.preSend(
                                message,
                                channel
                        )
        );
    }


    // ==================================================
    // HELPER
    // ==================================================

    private Message<byte[]> connectMessage(
            String authorization
    ) {

        StompHeaderAccessor accessor =
                StompHeaderAccessor.create(
                        StompCommand.CONNECT
                );


        accessor.setLeaveMutable(true);


        if (authorization != null) {

            accessor.addNativeHeader(
                    "Authorization",
                    authorization
            );
        }


        return MessageBuilder.createMessage(
                new byte[0],
                accessor.getMessageHeaders()
        );
    }
}