package com.dentalclinic.notification;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDateTime;
import java.util.List;

interface NotificationRepository extends JpaRepository<Notification, Long> {

    /** SKIP LOCKED lets several instances work on the queue without sending anything twice. */
    @Query(value = """
            SELECT * FROM notifications
            WHERE status = 'PENDING' AND next_attempt_at <= :now
            ORDER BY next_attempt_at, id LIMIT :limit FOR UPDATE SKIP LOCKED""", nativeQuery = true)
    List<Notification> lockDue(LocalDateTime now, int limit);

    @Modifying
    @Query("delete from Notification n where n.status <> com.dentalclinic.notification.Notification.Status.PENDING "
            + "and n.createdAt < :before")
    int deleteFinishedBefore(LocalDateTime before);
}
