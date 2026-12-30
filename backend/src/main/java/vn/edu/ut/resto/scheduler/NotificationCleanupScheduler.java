package vn.edu.ut.resto.scheduler;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import vn.edu.ut.resto.repository.StaffNotificationRepository;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

@Slf4j
@Component
public class NotificationCleanupScheduler {
    private final StaffNotificationRepository notifications;
    private final int readDays;
    private final int unreadDays;
    private final int resolvedDays;

    public NotificationCleanupScheduler(
            StaffNotificationRepository notifications,
            @Value("${app.notifications.read-retention-days}") int readDays,
            @Value("${app.notifications.unread-retention-days}") int unreadDays,
            @Value("${app.notifications.resolved-retention-days}") int resolvedDays) {
        this.notifications = notifications;
        this.readDays = readDays;
        this.unreadDays = unreadDays;
        this.resolvedDays = resolvedDays;
    }

    // Also catch up when the POS computer was switched off overnight.
    @EventListener(ApplicationReadyEvent.class)
    @Scheduled(cron = "0 10 0 * * *", zone = "Asia/Ho_Chi_Minh")
    public void cleanup() {
        try {
            int deleted = deleteExpired(Instant.now());
            log.info("Đã dọn {} thông báo hết hạn.", deleted);
        } catch (RuntimeException ex) {
            log.error("Không thể dọn thông báo. Sẽ thử lại vào lần chạy tiếp theo.", ex);
        }
    }

    int deleteExpired(Instant now) {
        if (readDays < 1 || unreadDays < 1 || resolvedDays < 1) {
            throw new IllegalArgumentException("Thời gian lưu thông báo phải từ 1 ngày trở lên.");
        }
        return notifications.deleteExpired(
                now.minus(readDays, ChronoUnit.DAYS),
                now.minus(unreadDays, ChronoUnit.DAYS),
                now.minus(resolvedDays, ChronoUnit.DAYS));
    }
}
