package com.tixora.controller.admin;

import com.tixora.dto.admin.AdminBookingResponse;
import com.tixora.dto.admin.AdminUserPageResponse;
import com.tixora.dto.admin.AdminUserResponse;
import com.tixora.service.AdminBookingService;
import com.tixora.service.AdminUserService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin/users")
public class AdminUserController {
    private final AdminUserService adminUserService;
    private final AdminBookingService adminBookingService;

    public AdminUserController(AdminUserService adminUserService,
                               AdminBookingService adminBookingService) {
        this.adminUserService = adminUserService;
        this.adminBookingService = adminBookingService;
    }

    @GetMapping
    public ResponseEntity<AdminUserPageResponse> searchCustomers(
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(adminUserService.searchCustomers(search, page, size));
    }

    @GetMapping("/{userId}")
    public ResponseEntity<AdminUserResponse> getCustomer(@PathVariable Long userId) {
        return ResponseEntity.ok(adminUserService.getCustomer(userId));
    }

    @GetMapping("/{userId}/bookings")
    public ResponseEntity<List<AdminBookingResponse>> getCustomerBookings(
            @PathVariable Long userId) {
        adminUserService.ensureCustomerExists(userId);
        return ResponseEntity.ok(adminBookingService.getCustomerBookings(userId));
    }
}
