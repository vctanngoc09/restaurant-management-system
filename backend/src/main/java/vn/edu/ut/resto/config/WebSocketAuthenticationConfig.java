package vn.edu.ut.resto.config;

import org.springframework.context.annotation.Configuration;

import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;

import org.springframework.messaging.simp.config.ChannelRegistration;

import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer;

import vn.edu.ut.resto.security.websocket.WebSocketAuthInterceptor;
import vn.edu.ut.resto.security.websocket.WebSocketAuthorizationInterceptor;


@Configuration
@Order(
        Ordered.HIGHEST_PRECEDENCE + 99
)
public class WebSocketAuthenticationConfig
        implements WebSocketMessageBrokerConfigurer {


    private final WebSocketAuthInterceptor
            webSocketAuthInterceptor;

    private final WebSocketAuthorizationInterceptor
            webSocketAuthorizationInterceptor;


    public WebSocketAuthenticationConfig(
            WebSocketAuthInterceptor webSocketAuthInterceptor,
            WebSocketAuthorizationInterceptor webSocketAuthorizationInterceptor
    ) {

        this.webSocketAuthInterceptor =
                webSocketAuthInterceptor;


        this.webSocketAuthorizationInterceptor =
                webSocketAuthorizationInterceptor;
    }


    @Override
    public void configureClientInboundChannel(
            ChannelRegistration registration
    ) {

        registration.interceptors(
                webSocketAuthInterceptor,
                webSocketAuthorizationInterceptor
        );
    }
}