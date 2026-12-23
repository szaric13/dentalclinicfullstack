package com.dentalclinic.notification;

import com.dentalclinic.notification.Notification.Channel;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Sends queued messages. Delivery is at least once: a crash between sending and recording it repeats the message,
 * which for reminders and codes is better than losing it.
 */
@Slf4j
@Component
class NotificationDispatcher {

    private static final int BATCH = 20;

    private final NotificationQueue queue;
    private final Map<Channel, MessageSender> senders;

    NotificationDispatcher(NotificationQueue queue, List<MessageSender> senders) {
        this.queue = queue;
        this.senders = senders.stream().collect(Collectors.toMap(MessageSender::channel, Function.identity()));
    }

    @Scheduled(fixedDelayString = "${notification.poll-interval:5s}", initialDelayString = "${notification.initial-delay:5s}")
    void sendDue() {
        List<Notification> batch;
        do {
            batch = queue.claimDue(BATCH);
            batch.forEach(this::send);
        } while (batch.size() == BATCH);
    }

    @Scheduled(fixedDelayString = "24h", initialDelayString = "${notification.cleanup-initial-delay:10m}")
    void deleteOld() {
        int deleted = queue.deleteOld();
        if (deleted > 0) {
            log.info("Deleted {} old notifications", deleted);
        }
    }

    private void send(Notification n) {
        if (queue.isExpired(n)) {
            queue.markExpired(n.getId());
            return;
        }
        try {
            senders.get(n.getChannel()).send(n.getRecipient(), n.getSubject(), n.getBody());
        } catch (RuntimeException e) {
            queue.markAttemptFailed(n.getId(), e.getClass().getSimpleName() + ": " + e.getMessage());
            return;
        }
        queue.markSent(n.getId());
    }
}
