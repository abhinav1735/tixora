package com.tixora.service;

import com.tixora.dto.admin.AdminPaymentPageResponse;
import com.tixora.dto.admin.AdminPaymentResponse;
import com.tixora.dto.admin.AdminPaymentSummaryResponse;
import com.tixora.entity.Payment;
import com.tixora.entity.PaymentStatus;
import com.tixora.repository.PaymentRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
@Transactional(readOnly = true)
public class AdminPaymentService {
    private static final int MAX_PAGE_SIZE = 100;
    private final PaymentRepository paymentRepository;

    public AdminPaymentService(PaymentRepository paymentRepository) {
        this.paymentRepository = paymentRepository;
    }

    public AdminPaymentPageResponse searchPayments(
            String search, PaymentStatus status, int page, int size) {
        validatePaging(page, size);
        String normalizedSearch = search == null || search.isBlank()
                ? null : search.trim().toLowerCase(Locale.ROOT);

        Page<Payment> result = paymentRepository.searchAdminPayments(
                status, normalizedSearch,
                PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt")));

        List<AdminPaymentResponse> content = result.getContent().stream()
                .map(this::toResponse).toList();

        return new AdminPaymentPageResponse(content, result.getNumber(),
                result.getSize(), result.getTotalElements(),
                result.getTotalPages(), result.isFirst(), result.isLast());
    }

    public AdminPaymentResponse getPaymentDetails(Long paymentId) {
        if (paymentId == null || paymentId < 1) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Payment ID must be a positive number");
        }
        Payment payment = paymentRepository.findAdminDetailsById(paymentId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Payment not found"));
        return toResponse(payment);
    }

    public AdminPaymentSummaryResponse getSummary() {
        Map<String, Long> counts = new LinkedHashMap<>();
        for (PaymentStatus status : PaymentStatus.values()) {
            counts.put(status.name(), paymentRepository.countByStatus(status));
        }

        BigDecimal captured = paymentRepository.sumAmountByStatuses(List.of(
                PaymentStatus.CAPTURED, PaymentStatus.REFUND_PENDING,
                PaymentStatus.REFUND_FAILED, PaymentStatus.REFUNDED));
        BigDecimal refunded = paymentRepository.sumRefundAmountByStatus(
                PaymentStatus.REFUNDED);
        BigDecimal pending = paymentRepository.sumRefundAmountByStatus(
                PaymentStatus.REFUND_PENDING);
        BigDecimal failed = paymentRepository.sumRefundAmountByStatus(
                PaymentStatus.REFUND_FAILED);

        return new AdminPaymentSummaryResponse(counts, captured, refunded, pending, failed);
    }

    private AdminPaymentResponse toResponse(Payment payment) {
        var booking = payment.getBooking();
        var show = booking.getShow();

        return new AdminPaymentResponse(
                payment.getId(),
                booking.getBookingReference(),
                booking.getCustomerName(),
                booking.getCustomerEmail(),
                show.getMovie().getTitle(),
                show.getScreen().getTheatre().getName(),
                show.getScreen().getName(),
                payment.getRazorpayOrderId(),
                payment.getRazorpayPaymentId(),
                payment.getRazorpayRefundId(),
                payment.getCurrency(),
                payment.getAmount(),
                payment.getRefundAmount(),
                payment.getStatus(),
                payment.isCancellationProcessed(),
                payment.getRefundFailureReason(),
                payment.getRefundInitiatedAt(),
                payment.getRefundUpdatedAt(),
                payment.getCreatedAt(),
                payment.getUpdatedAt());
    }

    private void validatePaging(int page, int size) {
        if (page < 0) throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                "Page must be zero or greater");
        if (size < 1 || size > MAX_PAGE_SIZE) throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST, "Page size must be between 1 and " + MAX_PAGE_SIZE);
    }
}
