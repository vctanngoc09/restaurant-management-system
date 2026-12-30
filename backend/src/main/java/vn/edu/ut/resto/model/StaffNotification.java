package vn.edu.ut.resto.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import vn.edu.ut.resto.realtime.RealtimeEventType;
import vn.edu.ut.resto.realtime.RealtimeMessage;

import java.time.Instant;
import java.util.UUID;

@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(name = "staff_notifications",
        uniqueConstraints = @UniqueConstraint(columnNames = {"recipient_id", "event_id"}),
        indexes = {
                @Index(columnList = "recipient_id, id"),
                @Index(columnList = "recipient_id, read_at"),
                @Index(columnList = "request_id")
        })
public class StaffNotification {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @JsonIgnore
    @Column(name = "recipient_id", nullable = false)
    private Long recipientId;

    @Column(name = "event_id", nullable = false)
    private UUID eventId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private RealtimeEventType type;

    @Column(nullable = false)
    private Instant occurredAt;
    @Column(name = "read_at")
    private Instant readAt;
    private Instant resolvedAt;

    @Column(nullable = false)
    private String title;
    @Column(nullable = false, length = 1024)
    private String detail;
    private Long orderId;
    private Long tableId;
    @Column(name = "request_id")
    private Long requestId;

    public StaffNotification(Long recipientId, RealtimeMessage<?> event, String title, String detail,
                             Long orderId, Long tableId, Long requestId) {
        this.recipientId = recipientId;
        this.eventId = event.eventId();
        this.type = event.type();
        this.occurredAt = event.occurredAt();
        this.title = title;
        this.detail = detail;
        this.orderId = orderId;
        this.tableId = tableId;
        this.requestId = requestId;
    }
}
