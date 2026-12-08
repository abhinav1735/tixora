package com.tixora.repository;

import com.tixora.entity.RazorpayWebhookEvent;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.LocalDateTime;
import java.util.Optional;

public interface RazorpayWebhookEventRepository extends JpaRepository<RazorpayWebhookEvent, Long> {
    boolean existsByEventId(String eventId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select e from RazorpayWebhookEvent e where e.status = :status and e.nextAttemptAt <= :now order by e.receivedAt")
    Optional<RazorpayWebhookEvent> lockNextPending(@Param("status") RazorpayWebhookEvent.Status status, @Param("now") LocalDateTime now);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select e from RazorpayWebhookEvent e where e.status = :status and e.processingStartedAt < :staleBefore order by e.receivedAt")
    Optional<RazorpayWebhookEvent> lockStaleProcessing(@Param("status") RazorpayWebhookEvent.Status status, @Param("staleBefore") LocalDateTime staleBefore);
}
