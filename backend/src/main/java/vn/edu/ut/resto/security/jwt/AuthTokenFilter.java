package vn.edu.ut.resto.security.jwt;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;
import vn.edu.ut.resto.exception.InvalidSessionException;
import vn.edu.ut.resto.security.services.AccessAuthenticator;

import java.io.IOException;

@RequiredArgsConstructor
public class AuthTokenFilter extends OncePerRequestFilter {
    private final AccessAuthenticator authenticator;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String header = request.getHeader("Authorization");
        if (header != null && header.startsWith("Bearer ")) {
            try {
                var auth = authenticator.authenticate(header.substring(7).trim());
                SecurityContextHolder.getContext().setAuthentication(auth);
            } catch (InvalidSessionException ex) {
                // Public endpoints and cookie refresh must still work with an expired bearer.
                SecurityContextHolder.clearContext();
            }
        }
        chain.doFilter(request, response);
    }
}
