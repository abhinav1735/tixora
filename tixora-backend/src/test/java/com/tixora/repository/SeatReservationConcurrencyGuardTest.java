package com.tixora.repository;

import com.tixora.entity.SeatReservation;
import jakarta.persistence.LockModeType;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import org.junit.jupiter.api.Test;
import org.springframework.data.jpa.repository.Lock;

import java.lang.reflect.Method;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.*;

class SeatReservationConcurrencyGuardTest {

    @Test
    void seatSelectionQueryUsesPessimisticWriteLock() throws Exception {
        Method method = SeatRepository.class.getMethod(
                "findAllByIdInForUpdate", java.util.List.class);

        Lock lock = method.getAnnotation(Lock.class);

        assertNotNull(lock, "Seat selection must be protected by a database lock");
        assertEquals(LockModeType.PESSIMISTIC_WRITE, lock.value());
    }

    @Test
    void databaseEnforcesOneReservationPerShowAndSeat() {
        Table table = SeatReservation.class.getAnnotation(Table.class);
        assertNotNull(table);

        boolean hasExpectedUniqueConstraint = Arrays.stream(table.uniqueConstraints())
                .anyMatch(constraint ->
                        constraint.name().equals("uk_reservation_show_seat")
                                && Arrays.equals(
                                        constraint.columnNames(),
                                        new String[]{"show_id", "seat_id"}));

        assertTrue(hasExpectedUniqueConstraint,
                "Database must prevent duplicate reservations for the same show and seat");
    }
}
