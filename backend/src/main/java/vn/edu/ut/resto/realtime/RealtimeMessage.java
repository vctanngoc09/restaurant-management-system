package vn.edu.ut.resto.realtime;

import java.time.Instant;
import java.util.UUID;

public record RealtimeMessage<T>(

        UUID eventId,

        RealtimeEventType type,

        Instant occurredAt,

        T data

) {

    public static <T> RealtimeMessage<T> of(
            RealtimeEventType type,
            T data
    ) {

        return new RealtimeMessage<>(
                UUID.randomUUID(),
                type,
                Instant.now(),
                data
        );
    }
}