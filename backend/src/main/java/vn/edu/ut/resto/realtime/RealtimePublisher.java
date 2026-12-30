package vn.edu.ut.resto.realtime;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;

import java.util.Arrays;

@Service
public class RealtimePublisher {

    private final ApplicationEventPublisher eventPublisher;

    public RealtimePublisher(
            ApplicationEventPublisher eventPublisher
    ) {
        this.eventPublisher = eventPublisher;
    }

    public void publish(
            RealtimeEventType type,
            Object data,
            String... destinations
    ) {

        RealtimeMessage<Object> message =
                RealtimeMessage.of(
                        type,
                        data
                );

        // Persist once per business event, before fan-out and in the caller's transaction.
        eventPublisher.publishEvent(message);

        Arrays.stream(destinations)
                .distinct()
                .forEach(destination ->

                        eventPublisher.publishEvent(
                                new RealtimeDispatchEvent(
                                        destination,
                                        message
                                )
                        )
                );
    }
}
