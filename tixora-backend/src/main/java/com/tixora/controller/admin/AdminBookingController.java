package com.tixora.controller.admin;

import com.tixora.dto.admin.AdminBookingPageResponse;
import com.tixora.dto.admin.AdminBookingResponse;
import com.tixora.entity.BookingStatus;
import com.tixora.service.AdminBookingService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/bookings")
public class AdminBookingController {
    private final AdminBookingService adminBookingService;

    public AdminBookingController(AdminBookingService adminBookingService) {
        this.adminBookingService = adminBookingService;
    }

    @GetMapping
    public ResponseEntity<AdminBookingPageResponse> searchBookings(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) BookingStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(
                adminBookingService.searchBookings(search, status, page, size));
    }

    @GetMapping("/{bookingReference}")
    public ResponseEntity<AdminBookingResponse> getBookingDetails(
            @PathVariable String bookingReference) {
        return ResponseEntity.ok(
                adminBookingService.getBookingDetails(bookingReference));
    }
}
