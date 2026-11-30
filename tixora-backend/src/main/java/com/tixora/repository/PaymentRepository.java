package com.tixora.repository;

import com.tixora.entity.Payment;
import com.tixora.entity.PaymentStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

public interface PaymentRepository extends JpaRepository<Payment, Long> {

    Optional<Payment> findByRazorpayOrderId(String razorpayOrderId);

    @EntityGraph(attributePaths = {"booking"})
    Optional<Payment> findWithBookingById(Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM Payment p WHERE p.razorpayPaymentId = :paymentId")
    Optional<Payment> findByRazorpayPaymentIdForUpdate(@Param("paymentId") String paymentId);

    List<Payment> findAllByBookingIdOrderByCreatedAtDesc(Long bookingId);

    boolean existsByRazorpayOrderId(String razorpayOrderId);

    Optional<Payment> findFirstByBookingIdAndStatusOrderByCreatedAtDesc(
            Long bookingId, PaymentStatus status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM Payment p WHERE p.razorpayOrderId = :orderId")
    Optional<Payment> findByRazorpayOrderIdForUpdate(@Param("orderId") String orderId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM Payment p WHERE p.id = :paymentId")
    Optional<Payment> findByIdForUpdate(@Param("paymentId") Long paymentId);

    Optional<Payment> findFirstByBookingIdOrderByCreatedAtDesc(Long bookingId);

    @EntityGraph(attributePaths = {"booking"})
    Optional<Payment> findWithBookingByRazorpayOrderId(String razorpayOrderId);

    Optional<Payment> findByReceipt(String receipt);

    List<Payment> findAllByStatusOrderByRefundInitiatedAtAsc(PaymentStatus status);

    // Dashboard aggregate methods already used by AdminDashboardService.
    long countByStatus(PaymentStatus status);

    @Query("SELECT COALESCE(SUM(p.amount), 0) FROM Payment p WHERE p.status IN :statuses")
    BigDecimal sumAmountByStatuses(@Param("statuses") List<PaymentStatus> statuses);

    @Query("SELECT COALESCE(SUM(p.refundAmount), 0) FROM Payment p WHERE p.status = :status")
    BigDecimal sumRefundAmountByStatus(@Param("status") PaymentStatus status);

    // Admin payment/refund monitoring. Search is applied to payment and booking identifiers.
    @EntityGraph(attributePaths = {
            "booking", "booking.show", "booking.show.movie",
            "booking.show.screen", "booking.show.screen.theatre"
    })
    @Query("""
            SELECT p FROM Payment p
            WHERE (:status IS NULL OR p.status = :status)
              AND (:search IS NULL
                   OR LOWER(p.razorpayOrderId) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(p.razorpayPaymentId) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(p.razorpayRefundId) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(p.booking.bookingReference) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(p.booking.customerName) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(p.booking.customerEmail) LIKE LOWER(CONCAT('%', :search, '%')))
            """)
    Page<Payment> searchAdminPayments(
            @Param("status") PaymentStatus status,
            @Param("search") String search,
            Pageable pageable
    );

    @EntityGraph(attributePaths = {
            "booking", "booking.show", "booking.show.movie",
            "booking.show.screen", "booking.show.screen.theatre"
    })
    Optional<Payment> findAdminDetailsById(Long id);
}
