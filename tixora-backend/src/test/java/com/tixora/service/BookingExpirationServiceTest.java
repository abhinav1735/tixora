package com.tixora.service;

import com.tixora.entity.Booking;
import com.tixora.entity.BookingStatus;
import com.tixora.repository.BookingRepository;
import com.tixora.repository.SeatReservationRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BookingExpirationServiceTest {

    @Mock private BookingRepository bookingRepository;
    @Mock private SeatReservationRepository seatReservationRepository;

    private BookingExpirationService expirationService;

    @BeforeEach
    void setUp() {
        expirationService = new BookingExpirationService(
                bookingRepository, seatReservationRepository);
    }

    @Test
    void marksExpiredPendingBookingsAndReleasesTheirSeatReservations() {
        Booking first = booking(11L);
        Booking second = booking(12L);
        when(bookingRepository.findExpiredBookingsForUpdate(
                eq(BookingStatus.PENDING), any(LocalDateTime.class)))
                .thenReturn(List.of(first, second));

        expirationService.expirePendingBookings();

        assertEquals(BookingStatus.EXPIRED, first.getStatus());
        assertEquals(BookingStatus.EXPIRED, second.getStatus());
        ArgumentCaptor<List<Booking>> bookingsCaptor = ArgumentCaptor.forClass(List.class);
        verify(bookingRepository).saveAll(bookingsCaptor.capture());
        assertEquals(List.of(first, second), bookingsCaptor.getValue());
        verify(seatReservationRepository).deleteByBookingIdIn(List.of(11L, 12L));
    }

    @Test
    void doesNothingWhenNoPendingBookingsHaveExpired() {
        when(bookingRepository.findExpiredBookingsForUpdate(
                eq(BookingStatus.PENDING), any(LocalDateTime.class)))
                .thenReturn(List.of());

        expirationService.expirePendingBookings();

        verify(bookingRepository, never()).saveAll(anyList());
        verify(seatReservationRepository, never()).deleteByBookingIdIn(anyList());
    }

    private Booking booking(Long id) {
        Booking booking = new Booking();
        try {
            var field = Booking.class.getDeclaredField("id");
            field.setAccessible(true);
            field.set(booking, id);
        } catch (ReflectiveOperationException exception) {
            throw new AssertionError("Unable to assign test booking ID", exception);
        }
        booking.setStatus(BookingStatus.PENDING);
        booking.setExpiresAt(LocalDateTime.now().minusMinutes(1));
        return booking;
    }
}
