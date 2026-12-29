package vn.edu.ut.resto.security;

import vn.edu.ut.resto.exception.CustomAccessDeniedHandler;
import vn.edu.ut.resto.security.jwt.AuthEntryPointJwt;
import vn.edu.ut.resto.security.jwt.AuthTokenFilter;
import vn.edu.ut.resto.security.services.UserDetailsServiceImpl;
import vn.edu.ut.resto.security.services.AccessAuthenticator;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpMethod;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.List;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class WebSecurityConfig {

    @Autowired
    private CustomAccessDeniedHandler accessDeniedHandler;

    @Autowired
    UserDetailsServiceImpl userDetailsService;

    @Autowired
    private AuthEntryPointJwt unauthorizedHandler;

    @Value("${app.frontend-url}")
    private String frontendUrl;

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration authConfig) throws Exception {
        return authConfig.getAuthenticationManager();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOrigins(List.of(frontendUrl));
        config.setExposedHeaders(List.of("Retry-After"));
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "PATCH", "OPTIONS"));
        config.setAllowedHeaders(List.of("*"));
        config.setAllowCredentials(true);
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }

    @Bean
    public SecurityFilterChain filterChain(
            HttpSecurity http, AccessAuthenticator authenticator
    ) throws Exception {

        http
                .cors(cors ->
                        cors.configurationSource(
                                corsConfigurationSource()
                        )
                )

                .csrf(csrf ->
                        csrf.disable()
                )

                .exceptionHandling(exception ->
                        exception

                                // Chưa login / token sai
                                // → 401
                                .authenticationEntryPoint(
                                        unauthorizedHandler
                                )

                                // Đã login nhưng không đủ quyền
                                // → 403
                                .accessDeniedHandler(
                                        accessDeniedHandler
                                )
                )

                .sessionManagement(session ->
                        session.sessionCreationPolicy(
                                SessionCreationPolicy.STATELESS
                        )
                )

                .authorizeHttpRequests(auth ->
                        auth
                                .requestMatchers(HttpMethod.POST, "/api/auth/login",
                                        "/api/auth/refresh-token", "/api/auth/logout")
                                .permitAll()
                                .requestMatchers(
                                        "/api/public/**"
                                )
                                .permitAll()

                                .requestMatchers(
                                        "/error"
                                )
                                .permitAll()

                                .requestMatchers(
                                        "/ws",
                                        "/ws/**"
                                )
                                .permitAll()

                                .requestMatchers(
                                        "/api/admin/**",
                                        "/api/expenses",
                                        "/api/expenses/**"
                                )
                                .hasRole("ADMIN")

                                .requestMatchers("/api/payments/payos/webhook").permitAll()
                                .anyRequest()
                                .authenticated()
                );
        http.authenticationProvider(
                authenticationProvider()
        );


        http.addFilterBefore(
                new AuthTokenFilter(authenticator),
                UsernamePasswordAuthenticationFilter.class
        );


        return http.build();
    }

    @Bean
    public DaoAuthenticationProvider authenticationProvider() {
        DaoAuthenticationProvider authProvider = new DaoAuthenticationProvider();
        authProvider.setUserDetailsService(userDetailsService);
        authProvider.setPasswordEncoder(passwordEncoder());
        return authProvider;
    }
}
