package vn.edu.ut.resto.config;

import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.messaging.simp.config.ChannelRegistration;
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer;
import vn.edu.ut.resto.security.websocket.EmployeeMessageGuard;
import vn.edu.ut.resto.security.websocket.WebSocketAuthInterceptor;
import vn.edu.ut.resto.security.websocket.WebSocketAuthorizationInterceptor;

@Configuration
@RequiredArgsConstructor
@Order(Ordered.HIGHEST_PRECEDENCE + 99)
public class WebSocketAuthenticationConfig implements WebSocketMessageBrokerConfigurer {
    private final WebSocketAuthInterceptor authentication;
    private final WebSocketAuthorizationInterceptor authorization;
    private final EmployeeMessageGuard employeeMessageGuard;

    @Override
    public void configureClientInboundChannel(ChannelRegistration registration) {
        registration.interceptors(authentication, authorization);
    }

    @Override
    public void configureClientOutboundChannel(ChannelRegistration registration) {
        registration.interceptors(employeeMessageGuard);
    }
}
