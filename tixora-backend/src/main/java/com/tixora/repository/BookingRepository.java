package com.tixora.repository;

import com.tixora.entity.Booking;
import com.tixora.entity.BookingStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface BookingRepository extends JpaRepository<Booking, Long> {
    Optional<Booking> findByBookingReference(String bookingReference);
    boolean existsByBookingReference(String bookingReference);
    long countByStatus(BookingStatus status);
    long countByShow_Id(Long showId);
    long countByCustomer_Id(Long customerId);

    @EntityGraph(attributePaths = {"show", "show.movie", "show.screen", "show.screen.theatre"})
    List<Booking> findByCustomer_IdOrderByCreatedAtDesc(Long customerId);

    @EntityGraph(attributePaths = {"show", "show.movie", "show.screen", "show.screen.theatre"})
    Optional<Booking> findWithDetailsByBookingReference(String bookingReference);

    @EntityGraph(attributePaths = {"show", "show.movie", "show.screen", "show.screen.theatre"})
    @Query("""
            SELECT b FROM Booking b
            WHERE (:status IS NULL OR b.status = :status)
              AND (:search IS NULL
                   OR LOWER(b.bookingReference) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(b.customerName) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(b.customerEmail) LIKE LOWER(CONCAT('%', :search, '%')))
            """)
    Page<Booking> searchAdminBookings(
            @Param("status") BookingStatus status,
            @Param("search") String search,
            Pageable pageable
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT b FROM Booking b
            WHERE b.status = :status AND b.expiresAt <= :currentTime
            ORDER BY b.id
            """)
    List<Booking> findExpiredBookingsForUpdate(
            @Param("status") BookingStatus status,
            @Param("currentTime") LocalDateTime currentTime
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT b FROM Booking b
            WHERE b.bookingReference = :bookingReference
            """)
    Optional<Booking> findByBookingReferenceForUpdate(
            @Param("bookingReference") String bookingReference
    );
}
