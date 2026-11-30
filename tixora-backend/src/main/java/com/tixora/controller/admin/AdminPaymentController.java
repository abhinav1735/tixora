package com.tixora.controller.admin;

import com.tixora.dto.admin.AdminPaymentPageResponse;
import com.tixora.dto.admin.AdminPaymentResponse;
import com.tixora.dto.admin.AdminPaymentSummaryResponse;
import com.tixora.entity.PaymentStatus;
import com.tixora.service.AdminPaymentService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/payments")
public class AdminPaymentController {
    private final AdminPaymentService adminPaymentService;

    public AdminPaymentController(AdminPaymentService adminPaymentService) {
        this.adminPaymentService = adminPaymentService;
    }

    @GetMapping
    public ResponseEntity<AdminPaymentPageResponse> searchPayments(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) PaymentStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(
                adminPaymentService.searchPayments(search, status, page, size));
    }

    @GetMapping("/summary")
    public ResponseEntity<AdminPaymentSummaryResponse> getSummary() {
        return ResponseEntity.ok(adminPaymentService.getSummary());
    }

    @GetMapping("/{paymentId}")
    public ResponseEntity<AdminPaymentResponse> getPaymentDetails(
            @PathVariable Long paymentId) {
        return ResponseEntity.ok(adminPaymentService.getPaymentDetails(paymentId));
    }
}
