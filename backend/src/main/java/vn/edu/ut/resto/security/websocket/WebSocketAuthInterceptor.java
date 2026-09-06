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


    private final JwtUtils jwtUtils;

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
        // ONLY AUTHENTICATE ON STOMP CONNECT
        //
        // Sau khi CONNECT thành công,
        // Spring sẽ giữ Principal cho session.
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
    // ==================================================

    private void authenticateConnect(
            StompHeaderAccessor accessor
    ) {

        // ==================================================
        // AUTHORIZATION HEADER
        //
        // Frontend sau này:
        //
        // connectHeaders: {
        //   Authorization: `Bearer ${token}`
        // }
        // ==================================================

        String authorization =
                accessor
                        .getFirstNativeHeader(
                                "Authorization"
                        );


        if (
                !StringUtils.hasText(
                        authorization
                )
                        ||
                        !authorization.startsWith(
                                "Bearer "
                        )
        ) {

            throw new BadCredentialsException(
                    "WebSocket chưa được xác thực."
            );
        }


        // ==================================================
        // TOKEN
        // ==================================================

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
        // VALIDATE JWT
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


        // ==================================================
        // USERNAME FROM JWT
        // ==================================================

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
        // USER DETAILS
        // ==================================================

        UserDetails userDetails =
                userDetailsService
                        .loadUserByUsername(
                                username
                        );


        // ==================================================
        // ACCOUNT STATUS
        //
        // UserDetailsImpl của bạn trả:
        //
        // true khi status == ACTIVE.
        // ==================================================

        if (
                !userDetails.isEnabled()
        ) {

            throw new DisabledException(
                    "Tài khoản đã bị vô hiệu hóa."
            );
        }


        // ==================================================
        // AUTHENTICATION
        //
        // Giống AuthTokenFilter của REST.
        // ==================================================

        UsernamePasswordAuthenticationToken authentication =
                new UsernamePasswordAuthenticationToken(
                        userDetails,
                        null,
                        userDetails.getAuthorities()
                );


        // ==================================================
        // ATTACH PRINCIPAL TO STOMP SESSION
        //
        // Quan trọng nhất PHASE 9.
        // ==================================================

        accessor.setUser(
                authentication
        );
    }
}