package com.tixora.service;

import com.tixora.dto.BookingRequest;
import com.tixora.dto.BookingResponse;
import com.tixora.entity.*;
import com.tixora.repository.*;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class BookingServiceTest {

    @Mock private BookingRepository bookingRepository;
    @Mock private BookingSeatRepository bookingSeatRepository;
    @Mock private SeatRepository seatRepository;
    @Mock private SeatReservationRepository seatReservationRepository;
    @Mock private ShowRepository showRepository;
    @Mock private BookingExpirationService bookingExpirationService;
    @Mock private PaymentRepository paymentRepository;
    @Mock private UserRepository userRepository;
    @Mock private PricingSettingsRepository pricingSettingsRepository;
    @Mock private PaymentTransactionService paymentTransactionService;
    @Mock private PaymentService paymentService;

    private BookingService bookingService;
    private User customer;
    private Show show;
    private Screen screen;
    private Seat seatOne;
    private Seat seatTwo;

    @BeforeEach
    void setUp() {
        bookingService = new BookingService(
                bookingRepository, bookingSeatRepository, seatRepository,
                seatReservationRepository, showRepository, bookingExpirationService,
                paymentRepository, userRepository, pricingSettingsRepository,
                paymentTransactionService, paymentService
        );

        SecurityContextHolder.getContext().setAuthentication(
                UsernamePasswordAuthenticationToken.authenticated(
                        "customer@example.com", null, List.of()
                )
        );

        customer = new User();
        customer.setFullName("Test Customer");
        customer.setEmail("customer@example.com");
        customer.setEnabled(true);

        screen = mock(Screen.class);
        when(screen.getId()).thenReturn(10L);
        when(screen.isActive()).thenReturn(true);
        when(screen.getName()).thenReturn("Screen 1");

        Theatre theatre = mock(Theatre.class);
        when(theatre.getName()).thenReturn("Tixora Theatre");
        when(screen.getTheatre()).thenReturn(theatre);

        Movie movie = mock(Movie.class);
        when(movie.getTitle()).thenReturn("Test Movie");

        show = mock(Show.class);
        when(show.getId()).thenReturn(20L);
        when(show.getScreen()).thenReturn(screen);
        when(show.getMovie()).thenReturn(movie);
        when(show.getStartAt()).thenReturn(LocalDateTime.now().plusDays(1));
        when(show.getEndAt()).thenReturn(LocalDateTime.now().plusDays(1).plusHours(2));
        when(show.getTicketPrice()).thenReturn(new BigDecimal("250.00"));
        when(show.isActive()).thenReturn(true);

        seatOne = seat(101L, "A", 1);
        seatTwo = seat(102L, "A", 2);
    }

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void createsBookingWithServerCalculatedPriceAndTenMinuteReservation() {
        authenticateCustomerAndShow();
        when(seatRepository.findAllByIdInForUpdate(List.of(101L, 102L)))
                .thenReturn(List.of(seatOne, seatTwo));
        when(seatReservationRepository.findReservedSeatIdsByShowId(20L))
                .thenReturn(List.of());
        when(pricingSettingsRepository.findById(1L))
                .thenReturn(Optional.of(pricingSettings()));
        when(bookingRepository.save(any(Booking.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(bookingSeatRepository.saveAll(anyList()))
                .thenAnswer(invocation -> invocation.getArgument(0));

        BookingResponse response = bookingService.createBooking(request(101L, 102L));

        assertEquals(new BigDecimal("500.00"), response.getTicketSubtotal());
        assertEquals(new BigDecimal("60.00"), response.getConvenienceFeeAmount());
        assertEquals(new BigDecimal("90.00"), response.getGstOnTicketAmount());
        assertEquals(new BigDecimal("10.80"), response.getGstOnConvenienceFeeAmount());
        assertEquals(new BigDecimal("100.80"), response.getGstAmount());
        assertEquals(new BigDecimal("660.80"), response.getTotalAmount());
        assertEquals(BookingStatus.PENDING, response.getStatus());
        assertEquals(List.of("A1", "A2"), response.getSeats());

        ArgumentCaptor<Booking> bookingCaptor = ArgumentCaptor.forClass(Booking.class);
        verify(bookingRepository).save(bookingCaptor.capture());
        Booking savedBooking = bookingCaptor.getValue();
        assertEquals(customer, savedBooking.getCustomer());
        assertEquals("customer@example.com", savedBooking.getCustomerEmail());
        assertEquals(PricingSettings.FeeType.PER_TICKET, savedBooking.getFeeTypeSnapshot());
        assertEquals(new BigDecimal("18.00"), savedBooking.getGstPercentageSnapshot());
        assertEquals(10, savedBooking.getCancellationThresholdHoursSnapshot());
        assertNotNull(savedBooking.getExpiresAt());
        assertTrue(savedBooking.getExpiresAt().isAfter(LocalDateTime.now().plusMinutes(9)));
        assertTrue(savedBooking.getExpiresAt().isBefore(LocalDateTime.now().plusMinutes(11)));

        ArgumentCaptor<List<SeatReservation>> reservationCaptor =
                ArgumentCaptor.forClass(List.class);
        verify(seatReservationRepository).saveAllAndFlush(reservationCaptor.capture());
        assertEquals(2, reservationCaptor.getValue().size());
        assertTrue(reservationCaptor.getValue().stream()
                .allMatch(reservation -> reservation.getBooking() == savedBooking));
    }

    @Test
    void rejectsDuplicateSeatIdsBeforeLockingOrSaving() {
        authenticateCustomerAndShow();

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> bookingService.createBooking(request(101L, 101L))
        );

        assertEquals("Duplicate seat IDs are not allowed.", exception.getMessage());
        verify(seatRepository, never()).findAllByIdInForUpdate(anyList());
        verify(bookingRepository, never()).save(any());
    }

    @Test
    void rejectsSeatThatBelongsToAnotherScreen() {
        authenticateCustomerAndShow();
        Screen anotherScreen = mock(Screen.class);
        when(anotherScreen.getId()).thenReturn(99L);
        when(seatOne.getScreen()).thenReturn(anotherScreen);
        when(seatRepository.findAllByIdInForUpdate(List.of(101L)))
                .thenReturn(List.of(seatOne));

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> bookingService.createBooking(request(101L))
        );

        assertTrue(exception.getMessage().contains("does not belong"));
        verify(pricingSettingsRepository, never()).findById(anyLong());
        verify(bookingRepository, never()).save(any());
    }

    @Test
    void rejectsAlreadyReservedSeat() {
        authenticateCustomerAndShow();
        when(seatRepository.findAllByIdInForUpdate(List.of(101L)))
                .thenReturn(List.of(seatOne));
        when(seatReservationRepository.findReservedSeatIdsByShowId(20L))
                .thenReturn(List.of(101L));

        IllegalStateException exception = assertThrows(
                IllegalStateException.class,
                () -> bookingService.createBooking(request(101L))
        );

        assertTrue(exception.getMessage().contains("already reserved"));
        verify(pricingSettingsRepository, never()).findById(anyLong());
        verify(bookingRepository, never()).save(any());
    }

    private void authenticateCustomerAndShow() {
        when(userRepository.findByEmail("customer@example.com"))
                .thenReturn(Optional.of(customer));
        when(showRepository.findById(20L)).thenReturn(Optional.of(show));
    }

    private Seat seat(Long id, String row, int number) {
        Seat seat = mock(Seat.class);
        when(seat.getId()).thenReturn(id);
        when(seat.getRowLabel()).thenReturn(row);
        when(seat.getSeatNumber()).thenReturn(number);
        when(seat.isActive()).thenReturn(true);
        when(seat.getScreen()).thenReturn(screen);
        return seat;
    }

    private BookingRequest request(Long... ids) {
        BookingRequest request = new BookingRequest();
        request.setShowId(20L);
        request.setSeatIds(List.of(ids));
        return request;
    }

    private PricingSettings pricingSettings() {
        PricingSettings settings = new PricingSettings();
        settings.setConvenienceFee(new BigDecimal("30.00"));
        settings.setFeeType(PricingSettings.FeeType.PER_TICKET);
        settings.setGstEnabled(true);
        settings.setGstPercentage(new BigDecimal("18.00"));
        settings.setGstOnTicketPrice(true);
        settings.setGstOnConvenienceFee(true);
        settings.setCancellationThresholdHours(10);
        settings.setCancellationPercentageBeforeThreshold(new BigDecimal("10.00"));
        settings.setCancellationPercentageWithinThreshold(new BigDecimal("100.00"));
        return settings;
    }
}
