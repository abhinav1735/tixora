package com.tixora.service;

import com.tixora.dto.admin.DashboardStatsResponse;
import com.tixora.entity.BookingStatus;
import com.tixora.entity.PaymentStatus;
import com.tixora.entity.Role;
import com.tixora.repository.BookingRepository;
import com.tixora.repository.MovieRepository;
import com.tixora.repository.PaymentRepository;
import com.tixora.repository.ScreenRepository;
import com.tixora.repository.ShowRepository;
import com.tixora.repository.TheatreRepository;
import com.tixora.repository.UserRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class AdminDashboardService {

    private static final List<PaymentStatus> CAPTURED_LIFECYCLE_STATUSES =
            List.of(
                    PaymentStatus.CAPTURED,
                    PaymentStatus.REFUND_PENDING,
                    PaymentStatus.REFUND_FAILED,
                    PaymentStatus.REFUNDED
            );

    private final BookingRepository bookingRepository;
    private final PaymentRepository paymentRepository;
    private final UserRepository userRepository;
    private final MovieRepository movieRepository;
    private final ShowRepository showRepository;
    private final TheatreRepository theatreRepository;
    private final ScreenRepository screenRepository;

    public AdminDashboardService(
            BookingRepository bookingRepository,
            PaymentRepository paymentRepository,
            UserRepository userRepository,
            MovieRepository movieRepository,
            ShowRepository showRepository,
            TheatreRepository theatreRepository,
            ScreenRepository screenRepository
    ) {
        this.bookingRepository = bookingRepository;
        this.paymentRepository = paymentRepository;
        this.userRepository = userRepository;
        this.movieRepository = movieRepository;
        this.showRepository = showRepository;
        this.theatreRepository = theatreRepository;
        this.screenRepository = screenRepository;
    }

    public DashboardStatsResponse getDashboardStats() {
        long totalBookings = bookingRepository.count();
        long confirmedBookings = bookingRepository.countByStatus(BookingStatus.CONFIRMED);
        long pendingBookings = bookingRepository.countByStatus(BookingStatus.PENDING);
        long cancelledBookings = bookingRepository.countByStatus(BookingStatus.CANCELLED);
        long expiredBookings = bookingRepository.countByStatus(BookingStatus.EXPIRED);
        long paymentFailedBookings = bookingRepository.countByStatus(BookingStatus.PAYMENT_FAILED);

        long capturedPayments = paymentRepository.countByStatus(PaymentStatus.CAPTURED);
        long refundPendingPayments = paymentRepository.countByStatus(PaymentStatus.REFUND_PENDING);
        long refundFailedPayments = paymentRepository.countByStatus(PaymentStatus.REFUND_FAILED);
        long refundedPayments = paymentRepository.countByStatus(PaymentStatus.REFUNDED);

        BigDecimal grossCapturedAmount = zeroIfNull(
                paymentRepository.sumAmountByStatuses(CAPTURED_LIFECYCLE_STATUSES)
        );
        BigDecimal totalRefundedAmount = zeroIfNull(
                paymentRepository.sumRefundAmountByStatus(PaymentStatus.REFUNDED)
        );
        BigDecimal pendingRefundAmount = zeroIfNull(
                paymentRepository.sumRefundAmountByStatus(PaymentStatus.REFUND_PENDING)
        );

        BigDecimal netRevenue = grossCapturedAmount.subtract(totalRefundedAmount);

        return new DashboardStatsResponse(
                totalBookings,
                confirmedBookings,
                pendingBookings,
                cancelledBookings,
                expiredBookings,
                paymentFailedBookings,
                userRepository.countByRole(Role.CUSTOMER),
                movieRepository.count(),
                showRepository.count(),
                showRepository.countByActiveTrue(),
                theatreRepository.count(),
                screenRepository.count(),
                capturedPayments,
                refundPendingPayments,
                refundFailedPayments,
                refundedPayments,
                grossCapturedAmount,
                totalRefundedAmount,
                netRevenue,
                pendingRefundAmount,
                LocalDateTime.now()
        );
    }

    private BigDecimal zeroIfNull(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }
}
