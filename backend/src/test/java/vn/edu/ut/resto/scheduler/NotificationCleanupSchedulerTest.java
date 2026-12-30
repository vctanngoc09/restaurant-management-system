package vn.edu.ut.resto.scheduler;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.ut.resto.model.StaffNotification;
import vn.edu.ut.resto.realtime.RealtimeEventType;
import vn.edu.ut.resto.realtime.RealtimeMessage;
import vn.edu.ut.resto.repository.StaffNotificationRepository;
import vn.payos.PayOS;

import java.time.Instant;
import java.util.Set;
import java.util.UUID;

import static java.time.temporal.ChronoUnit.DAYS;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static vn.edu.ut.resto.realtime.RealtimeEventType.ORDER_CREATED;
import static vn.edu.ut.resto.realtime.RealtimeEventType.SERVICE_REQUEST_CREATED;

@SpringBootTest
@ActiveProfiles("test")
@AutoConfigureMockMvc
@Transactional
class NotificationCleanupSchedulerTest {
    @MockBean PayOS payOS;
    @Autowired StaffNotificationRepository notifications;
    @Autowired NotificationCleanupScheduler scheduler;

    private static final long USER = 90001L;
    private static final Instant NOW = Instant.parse("2025-01-01T17:10:00Z");
    private static final Instant OLD = NOW.minus(30, DAYS);

    private long insert(Instant created, Long requestId, Instant read) {
        RealtimeEventType type = requestId == null ? ORDER_CREATED : SERVICE_REQUEST_CREATED;
        var event = new RealtimeMessage<>(UUID.randomUUID(), type, created, null);
        var row = new StaffNotification(USER, event, "Test", "Test", null, null, requestId);
        long id = notifications.save(row).getId();
        if (read != null) notifications.markRead(USER, Set.of(type), id, id, read);
        return id;
    }

    @Test
    void usesSeparateCutoffsForReadAndUnreadAndCanRunTwice() {
        long read = insert(OLD, null, NOW.minus(3, DAYS));
        long justRead = insert(OLD, null, NOW.minus(3, DAYS).plusSeconds(1));
        long unread = insert(NOW.minus(7, DAYS), null, null);
        long recent = insert(NOW.minus(7, DAYS).plusSeconds(1), null, null);

        assertThat(scheduler.deleteExpired(NOW)).isEqualTo(2);
        assertThat(scheduler.deleteExpired(NOW)).isZero();
        assertThat(notifications.existsById(read)).isFalse();
        assertThat(notifications.existsById(unread)).isFalse();
        assertThat(notifications.existsById(justRead)).isTrue();
        assertThat(notifications.existsById(recent)).isTrue();
    }

    @Test
    void pendingCallsSurviveReadAllAndResolvedCallsExpireFromResolutionTime() {
        long unreadCall = insert(OLD, 81001L, null);
        long readCall = insert(OLD, 81002L, OLD);
        long expired = insert(OLD, 81003L, null);
        long recentlyResolved = insert(OLD, 81004L, OLD);
        notifications.resolve(81003L, NOW.minus(1, DAYS));
        notifications.resolve(81004L, NOW.minus(1, DAYS).plusSeconds(1));

        assertThat(scheduler.deleteExpired(NOW)).isOne();
        assertThat(notifications.existsById(expired)).isFalse();
        assertThat(notifications.existsById(recentlyResolved)).isTrue();
        assertThat(notifications.existsById(readCall)).isTrue();
        assertThat(notifications.existsById(unreadCall)).isTrue();
    }

    @Test
    void sameEventCanExpireForOneEmployeeWhileRemainingUnreadForAnother() {
        var event = new RealtimeMessage<>(UUID.randomUUID(), ORDER_CREATED, NOW.minus(5, DAYS), null);
        long read = notifications.save(new StaffNotification(USER, event, "Test", "Test", null, null, null)).getId();
        long unread = notifications.save(new StaffNotification(USER + 1, event, "Test", "Test", null, null, null)).getId();
        notifications.markRead(USER, Set.of(ORDER_CREATED), read, read, NOW.minus(4, DAYS));

        assertThat(scheduler.deleteExpired(NOW)).isOne();
        assertThat(notifications.existsById(read)).isFalse();
        assertThat(notifications.existsById(unread)).isTrue();
    }

    @Test
    void customRetentionIsAppliedAndInvalidValuesCannotPurgeHistory() {
        long id = insert(NOW.minus(2, DAYS), null, null);
        var invalid = new NotificationCleanupScheduler(notifications, 0, 1, 1);
        assertThatThrownBy(() -> invalid.deleteExpired(NOW)).isInstanceOf(IllegalArgumentException.class);
        assertThat(notifications.existsById(id)).isTrue();

        var custom = new NotificationCleanupScheduler(notifications, 1, 2, 1);
        assertThat(custom.deleteExpired(NOW)).isOne();
        assertThat(notifications.existsById(id)).isFalse();
    }
}
