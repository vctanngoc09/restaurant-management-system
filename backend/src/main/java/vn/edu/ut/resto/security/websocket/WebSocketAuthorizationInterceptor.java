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


@Component
public class WebSocketAuthorizationInterceptor
        implements ChannelInterceptor {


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
        //
        // Kiểm tra role trước khi cho client
        // subscribe vào topic.
        // ==================================================

        if (
                StompCommand.SUBSCRIBE
                        .equals(command)
        ) {

            authorizeSubscription(
                    accessor
            );
        }


        // ==================================================
        // SEND
        //
        // Project này:
        //
        // business command đi REST.
        //
        // Không cho client gửi command qua STOMP.
        // ==================================================

        if (
                StompCommand.SEND
                        .equals(command)
        ) {

            throw new AccessDeniedException(
                    "Không được phép gửi business command qua WebSocket."
            );
        }


        return message;
    }


    // ==================================================
    // AUTHORIZE SUBSCRIPTION
    // ==================================================

    private void authorizeSubscription(
            StompHeaderAccessor accessor
    ) {

        Authentication authentication =
                getAuthentication(
                        accessor
                );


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
        // ADMIN
        //
        // Admin có quyền xem tất cả realtime topics.
        // ==================================================

        if (
                hasAuthority(
                        authentication,
                        "ROLE_ADMIN"
                )
        ) {

            validateKnownTopic(
                    destination
            );

            return;
        }


        // ==================================================
        // CHEF
        // ==================================================

        if (
                RealtimeTopics.KITCHEN
                        .equals(destination)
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
                        .equals(destination)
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
                        .equals(destination)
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
        //
        // Waiter + Cashier cần theo dõi
        // trạng thái bàn realtime.
        // ==================================================

        if (
                RealtimeTopics.TABLES
                        .equals(destination)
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
        //
        // Waiter + Cashier cần cập nhật
        // AVAILABLE / OUT_OF_STOCK realtime.
        //
        // Chef nhận thay đổi qua /topic/kitchen.
        // ==================================================

        if (
                RealtimeTopics.MENU
                        .equals(destination)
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
        //
        // Đến đây chắc chắn user không phải ADMIN.
        // ==================================================

        if (
                RealtimeTopics.ADMIN
                        .equals(destination)
        ) {

            throwAccessDenied(
                    destination
            );
        }


        // ==================================================
        // UNKNOWN TOPIC
        //
        // Default DENY.
        // ==================================================

        throw new AccessDeniedException(
                "Không được phép subscribe destination: "
                        + destination
        );
    }


    // ==================================================
    // AUTHENTICATION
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
    // REQUIRE ROLE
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
    // HAS ROLE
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
                                        grantedAuthority.getAuthority()
                                )
                );
    }


    // ==================================================
    // HAS ANY ROLE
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
    // KNOWN TOPIC
    //
    // Dùng cho ADMIN.
    //
    // Admin được tất cả topic hiện tại,
    // nhưng không được subscribe destination lạ.
    // ==================================================

    private void validateKnownTopic(
            String destination
    ) {

        boolean known =
                RealtimeTopics.KITCHEN.equals(destination)
                        ||
                        RealtimeTopics.WAITER.equals(destination)
                        ||
                        RealtimeTopics.CASHIER.equals(destination)
                        ||
                        RealtimeTopics.TABLES.equals(destination)
                        ||
                        RealtimeTopics.MENU.equals(destination)
                        ||
                        RealtimeTopics.ADMIN.equals(destination);


        if (!known) {

            throw new AccessDeniedException(
                    "WebSocket destination không được hỗ trợ: "
                            + destination
            );
        }
    }


    // ==================================================
    // ACCESS DENIED
    // ==================================================

    private void throwAccessDenied(
            String destination
    ) {

        throw new AccessDeniedException(
                "Bạn không có quyền subscribe: "
                        + destination
        );
    }
}