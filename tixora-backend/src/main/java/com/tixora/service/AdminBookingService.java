package com.tixora.service;

import com.tixora.dto.admin.AdminBookingPageResponse;
import com.tixora.dto.admin.AdminBookingResponse;
import com.tixora.entity.Booking;
import com.tixora.entity.BookingSeat;
import com.tixora.entity.BookingStatus;
import com.tixora.entity.Payment;
import com.tixora.repository.BookingRepository;
import com.tixora.repository.BookingSeatRepository;
import com.tixora.repository.PaymentRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.util.List;
import java.util.Locale;

@Service
@Transactional(readOnly = true)
public class AdminBookingService {
    private static final int MAX_PAGE_SIZE = 100;
    private final BookingRepository bookingRepository;
    private final BookingSeatRepository bookingSeatRepository;
    private final PaymentRepository paymentRepository;

    public AdminBookingService(BookingRepository bookingRepository,
            BookingSeatRepository bookingSeatRepository,
            PaymentRepository paymentRepository) {
        this.bookingRepository = bookingRepository;
        this.bookingSeatRepository = bookingSeatRepository;
        this.paymentRepository = paymentRepository;
    }

    public AdminBookingPageResponse searchBookings(String search, BookingStatus status,
            int page, int size) {
        validatePaging(page, size);
        String normalizedSearch = (search == null || search.isBlank())
                ? null : search.trim().toLowerCase(Locale.ROOT);

        Page<Booking> result = bookingRepository.searchAdminBookings(
                status, normalizedSearch,
                PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt")));

        List<AdminBookingResponse> content = result.getContent().stream()
                .map(this::toResponse).toList();

        return new AdminBookingPageResponse(content, result.getNumber(),
                result.getSize(), result.getTotalElements(),
                result.getTotalPages(), result.isFirst(), result.isLast());
    }

    public List<AdminBookingResponse> getCustomerBookings(Long customerId) {
        return bookingRepository.findByCustomer_IdOrderByCreatedAtDesc(customerId)
                .stream().map(this::toResponse).toList();
    }

    public AdminBookingResponse getBookingDetails(String bookingReference) {
        if (bookingReference == null || bookingReference.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Booking reference is required");
        }
        Booking booking = bookingRepository.findWithDetailsByBookingReference(
                bookingReference.trim()).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Booking not found"));
        return toResponse(booking);
    }

    private AdminBookingResponse toResponse(Booking booking) {
        List<String> seats = bookingSeatRepository.findByBookingId(booking.getId())
                .stream().map(BookingSeat::getSeat)
                .map(seat -> seat.getRowLabel() + seat.getSeatNumber()).toList();

        Payment payment = paymentRepository
                .findFirstByBookingIdOrderByCreatedAtDesc(booking.getId()).orElse(null);
        var show = booking.getShow();

        return new AdminBookingResponse(
                booking.getId(), booking.getBookingReference(),
                booking.getCustomerName(), booking.getCustomerEmail(),
                show.getId(), show.getMovie().getTitle(),
                show.getScreen().getTheatre().getName(), show.getScreen().getName(),
                show.getStartAt(), show.getEndAt(), seats,
                booking.getTicketSubtotal(), booking.getConvenienceFeeAmount(),
                booking.getGstAmount(), booking.getTotalAmount(), booking.getStatus(),
                payment == null ? null : payment.getStatus(),
                payment == null ? null : payment.getRazorpayOrderId(),
                payment == null ? null : payment.getRazorpayPaymentId(),
                payment == null ? null : payment.getRazorpayRefundId(),
                payment == null ? null : payment.getAmount(),
                payment == null ? null : payment.getRefundAmount(),
                payment == null ? null : payment.getRefundFailureReason(),
                booking.getCreatedAt(), payment == null ? null : payment.getUpdatedAt());
    }

    private void validatePaging(int page, int size) {
        if (page < 0) throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                "Page must be zero or greater");
        if (size < 1 || size > MAX_PAGE_SIZE) throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST, "Page size must be between 1 and " + MAX_PAGE_SIZE);
    }
}
