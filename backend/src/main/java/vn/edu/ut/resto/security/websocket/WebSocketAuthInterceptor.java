package vn.edu.ut.resto.security.websocket;

import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;

import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;

import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;

import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;

import org.springframework.security.core.userdetails.UserDetails;

import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import vn.edu.ut.resto.security.jwt.JwtUtils;
import vn.edu.ut.resto.security.services.UserDetailsServiceImpl;


@Component
public class WebSocketAuthInterceptor
        implements ChannelInterceptor {


    private final JwtUtils
            jwtUtils;


    private final UserDetailsServiceImpl
            userDetailsService;


    public WebSocketAuthInterceptor(
            JwtUtils jwtUtils,
            UserDetailsServiceImpl userDetailsService
    ) {

        this.jwtUtils =
                jwtUtils;

        this.userDetailsService =
                userDetailsService;
    }


    // ==================================================
    // PRE SEND
    // ==================================================

    @Override
    public Message<?> preSend(
            Message<?> message,
            MessageChannel channel
    ) {

        StompHeaderAccessor accessor =
                MessageHeaderAccessor
                        .getAccessor(
                                message,
                                StompHeaderAccessor.class
                        );


        if (accessor == null) {

            return message;
        }


        // ==================================================
        // CONNECT
        // ==================================================

        if (
                StompCommand.CONNECT
                        .equals(
                                accessor.getCommand()
                        )
        ) {

            authenticateConnect(
                    accessor
            );
        }


        return message;
    }


    // ==================================================
    // AUTHENTICATE CONNECT
    //
    // Có JWT:
    // -> Employee WebSocket
    //
    // Không JWT:
    // -> Guest WebSocket
    //
    // Guest sẽ bị AuthorizationInterceptor
    // giới hạn chỉ được PUBLIC topic.
    // ==================================================

    private void authenticateConnect(
            StompHeaderAccessor accessor
    ) {


        String authorization =
                accessor
                        .getFirstNativeHeader(
                                "Authorization"
                        );


        // ==================================================
        // ANONYMOUS GUEST
        // ==================================================

        if (
                !StringUtils.hasText(
                        authorization
                )
        ) {

            return;
        }


        // ==================================================
        // Nếu có Authorization thì phải đúng Bearer.
        // ==================================================

        if (
                !authorization.startsWith(
                        "Bearer "
                )
        ) {

            throw new BadCredentialsException(
                    "WebSocket Authorization không hợp lệ."
            );
        }


        String token =
                authorization
                        .substring(7)
                        .trim();


        if (
                !StringUtils.hasText(
                        token
                )
        ) {

            throw new BadCredentialsException(
                    "WebSocket token không hợp lệ."
            );
        }


        // ==================================================
        // JWT VALIDATE
        // ==================================================

        if (
                !jwtUtils
                        .validateJwtToken(
                                token
                        )
        ) {

            throw new BadCredentialsException(
                    "WebSocket token không hợp lệ hoặc đã hết hạn."
            );
        }


        String username =
                jwtUtils
                        .getUserNameFromJwtToken(
                                token
                        );


        if (
                !StringUtils.hasText(
                        username
                )
        ) {

            throw new BadCredentialsException(
                    "Không xác định được người dùng từ token."
            );
        }


        // ==================================================
        // USER
        // ==================================================

        UserDetails userDetails =
                userDetailsService
                        .loadUserByUsername(
                                username
                        );


        if (
                !userDetails.isEnabled()
        ) {

            throw new DisabledException(
                    "Tài khoản đã bị vô hiệu hóa."
            );
        }


        // ==================================================
        // AUTH
        // ==================================================

        UsernamePasswordAuthenticationToken authentication =
                new UsernamePasswordAuthenticationToken(

                        userDetails,

                        null,

                        userDetails.getAuthorities()
                );


        // ==================================================
        // PRINCIPAL
        // ==================================================

        accessor.setUser(
                authentication
        );
    }
}