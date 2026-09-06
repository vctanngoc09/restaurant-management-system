package vn.edu.ut.resto.realtime;

import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
public class RealtimeBroadcastListener {

    private final SimpMessagingTemplate messagingTemplate;

    public RealtimeBroadcastListener(
            SimpMessagingTemplate messagingTemplate
    ) {
        this.messagingTemplate = messagingTemplate;
    }

    @TransactionalEventListener(
            phase = TransactionPhase.AFTER_COMMIT,
            fallbackExecution = true
    )
    public void handle(
            RealtimeDispatchEvent event
    ) {

        messagingTemplate.convertAndSend(
                event.destination(),
                event.message()
        );
    }
}