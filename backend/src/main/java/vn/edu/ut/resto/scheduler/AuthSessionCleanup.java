package vn.edu.ut.resto.scheduler;

import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.ut.resto.repository.AuthSessionRepository;

import java.time.Instant;

@Component
@RequiredArgsConstructor
public class AuthSessionCleanup {
    private final AuthSessionRepository sessions;

    @Scheduled(fixedDelayString = "PT5M")
    @Transactional
    public void deleteExpired() {
        sessions.deleteExpired(Instant.now());
    }
}
