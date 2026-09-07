package vn.edu.ut.resto.security.websocket;


import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;

import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;

import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;

import org.springframework.stereotype.Component;

import vn.edu.ut.resto.realtime.RealtimeTopics;

import vn.edu.ut.resto.repository.RestaurantTableRepository;


@Component
public class WebSocketAuthorizationInterceptor
        implements ChannelInterceptor {


    private final RestaurantTableRepository
            tableRepository;


    public WebSocketAuthorizationInterceptor(
            RestaurantTableRepository tableRepository
    ) {

        this.tableRepository =
                tableRepository;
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


        StompCommand command =
                accessor.getCommand();


        if (command == null) {

            return message;
        }


        // ==================================================
        // SUBSCRIBE
        // ==================================================

        if (
                StompCommand.SUBSCRIBE
                        .equals(
                                command
                        )
        ) {

            authorizeSubscription(
                    accessor
            );
        }


        // ==================================================
        // SEND
        //
        // Business command vẫn phải đi REST.
        // Guest cũng không được SEND qua STOMP.
        // ==================================================

        if (
                StompCommand.SEND
                        .equals(
                                command
                        )
        ) {

            throw new AccessDeniedException(
                    "Không được phép gửi business command qua WebSocket."
            );
        }


        return message;
    }


    // ==================================================
    // SUBSCRIBE
    // ==================================================

    private void authorizeSubscription(
            StompHeaderAccessor accessor
    ) {


        String destination =
                accessor.getDestination();


        if (
                destination == null
                        ||
                        destination.isBlank()
        ) {

            throw new AccessDeniedException(
                    "WebSocket destination không hợp lệ."
            );
        }


        // ==================================================
        // PUBLIC MENU
        //
        // Menu bản thân cũng là dữ liệu public.
        // ==================================================

        if (
                RealtimeTopics.PUBLIC_MENU
                        .equals(
                                destination
                        )
        ) {

            return;
        }


        // ==================================================
        // PUBLIC TABLE
        //
        // /topic/public/tables/{qrToken}
        //
        // Guest chỉ subscribe được topic
        // có qrToken tồn tại thật.
        // ==================================================

        if (
                RealtimeTopics
                        .isPublicTableTopic(
                                destination
                        )
        ) {


            String qrToken =
                    RealtimeTopics
                            .extractPublicTableToken(
                                    destination
                            );


            if (
                    qrToken == null
                            ||
                            qrToken.isBlank()
                            ||
                            !tableRepository
                                    .existsByQrToken(
                                            qrToken
                                    )
            ) {

                throw new AccessDeniedException(
                        "Mã QR bàn không hợp lệ."
                );
            }


            return;
        }


        // ==================================================
        // TỪ ĐÂY TRỞ XUỐNG:
        // BẮT BUỘC EMPLOYEE AUTHENTICATION
        // ==================================================

        Authentication authentication =
                getAuthentication(
                        accessor
                );


        // ==================================================
        // ADMIN
        // ==================================================

        if (
                hasAuthority(
                        authentication,
                        "ROLE_ADMIN"
                )
        ) {

            validateEmployeeTopic(
                    destination
            );

            return;
        }


        // ==================================================
        // CHEF
        // ==================================================

        if (
                RealtimeTopics.KITCHEN
                        .equals(
                                destination
                        )
        ) {

            requireAuthority(
                    authentication,
                    "ROLE_CHEF",
                    destination
            );

            return;
        }


        // ==================================================
        // WAITER
        // ==================================================

        if (
                RealtimeTopics.WAITER
                        .equals(
                                destination
                        )
        ) {

            requireAuthority(
                    authentication,
                    "ROLE_WAITER",
                    destination
            );

            return;
        }


        // ==================================================
        // CASHIER
        // ==================================================

        if (
                RealtimeTopics.CASHIER
                        .equals(
                                destination
                        )
        ) {

            requireAuthority(
                    authentication,
                    "ROLE_CASHIER",
                    destination
            );

            return;
        }


        // ==================================================
        // TABLES
        // ==================================================

        if (
                RealtimeTopics.TABLES
                        .equals(
                                destination
                        )
        ) {


            if (
                    hasAnyAuthority(
                            authentication,
                            "ROLE_WAITER",
                            "ROLE_CASHIER"
                    )
            ) {

                return;
            }


            throwAccessDenied(
                    destination
            );
        }


        // ==================================================
        // MENU
        // ==================================================

        if (
                RealtimeTopics.MENU
                        .equals(
                                destination
                        )
        ) {


            if (
                    hasAnyAuthority(
                            authentication,
                            "ROLE_WAITER",
                            "ROLE_CASHIER"
                    )
            ) {

                return;
            }


            throwAccessDenied(
                    destination
            );
        }


        // ==================================================
        // ADMIN TOPIC
        // ==================================================

        if (
                RealtimeTopics.ADMIN
                        .equals(
                                destination
                        )
        ) {

            throwAccessDenied(
                    destination
            );
        }


        // ==================================================
        // UNKNOWN
        // ==================================================

        throw new AccessDeniedException(
                "Không được phép subscribe destination: "
                        + destination
        );
    }


    // ==================================================
    // AUTH
    // ==================================================

    private Authentication getAuthentication(
            StompHeaderAccessor accessor
    ) {

        if (
                !(accessor.getUser()
                        instanceof Authentication authentication)
        ) {

            throw new AccessDeniedException(
                    "WebSocket chưa được xác thực."
            );
        }


        if (
                !authentication.isAuthenticated()
        ) {

            throw new AccessDeniedException(
                    "WebSocket chưa được xác thực."
            );
        }


        return authentication;
    }


    // ==================================================
    // REQUIRE
    // ==================================================

    private void requireAuthority(
            Authentication authentication,
            String authority,
            String destination
    ) {

        if (
                !hasAuthority(
                        authentication,
                        authority
                )
        ) {

            throwAccessDenied(
                    destination
            );
        }
    }


    // ==================================================
    // HAS AUTHORITY
    // ==================================================

    private boolean hasAuthority(
            Authentication authentication,
            String authority
    ) {

        return authentication
                .getAuthorities()
                .stream()
                .anyMatch(
                        grantedAuthority ->
                                authority.equals(
                                        grantedAuthority
                                                .getAuthority()
                                )
                );
    }


    // ==================================================
    // HAS ANY
    // ==================================================

    private boolean hasAnyAuthority(
            Authentication authentication,
            String... authorities
    ) {

        for (
                String authority
                : authorities
        ) {

            if (
                    hasAuthority(
                            authentication,
                            authority
                    )
            ) {

                return true;
            }
        }


        return false;
    }


    // ==================================================
    // ADMIN EMPLOYEE TOPIC
    //
    // Admin vẫn chỉ được các topic nội bộ đã biết.
    // Public topic đã return ở phía trên.
    // ==================================================

    private void validateEmployeeTopic(
            String destination
    ) {


        boolean known =
                RealtimeTopics.KITCHEN
                        .equals(destination)

                        ||

                        RealtimeTopics.WAITER
                                .equals(destination)

                        ||

                        RealtimeTopics.CASHIER
                                .equals(destination)

                        ||

                        RealtimeTopics.TABLES
                                .equals(destination)

                        ||

                        RealtimeTopics.MENU
                                .equals(destination)

                        ||

                        RealtimeTopics.ADMIN
                                .equals(destination);


        if (!known) {

            throw new AccessDeniedException(
                    "WebSocket destination không được hỗ trợ: "
                            + destination
            );
        }
    }


    private void throwAccessDenied(
            String destination
    ) {

        throw new AccessDeniedException(
                "Bạn không có quyền subscribe: "
                        + destination
        );
    }
}