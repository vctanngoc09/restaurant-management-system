package vn.edu.ut.resto.service.impl;

import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import vn.edu.ut.resto.exception.UnauthorizedException;
import vn.edu.ut.resto.model.User;
import vn.edu.ut.resto.repository.UserRepository;
import vn.edu.ut.resto.security.services.UserDetailsImpl;
import vn.edu.ut.resto.service.CurrentUserService;

import java.util.Optional;

@Service
public class CurrentUserServiceImpl implements CurrentUserService {

    private final UserRepository userRepository;

    public CurrentUserServiceImpl(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    public Optional<User> findCurrentUser() {
        Authentication authentication = requireAuthentication();
        if (authentication.getPrincipal() instanceof UserDetailsImpl userDetails && userDetails.getId() != null) {
            return userRepository.findById(userDetails.getId());
        }

        return userRepository.findByUsername(authentication.getName());
    }

    @Override
    public String getCurrentUsername() {
        return requireAuthentication().getName();
    }

    private Authentication requireAuthentication() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()
                || authentication instanceof AnonymousAuthenticationToken
                || "anonymousUser".equals(authentication.getPrincipal())) {
            throw new UnauthorizedException("Người dùng chưa đăng nhập.");
        }

        return authentication;
    }
}
