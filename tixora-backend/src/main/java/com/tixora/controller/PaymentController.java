
package com.tixora.controller;

import com.tixora.dto.payment.CreatePaymentRequest;
import com.tixora.dto.payment.CreatePaymentResponse;
import com.tixora.dto.payment.VerifyPaymentRequest;
import com.tixora.dto.payment.VerifyPaymentResponse;
import com.tixora.service.PaymentService;
import com.tixora.dto.payment.FailedPaymentRequest;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/payments")
public class PaymentController {

    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @PostMapping("/create-order")
    public ResponseEntity<CreatePaymentResponse> createPaymentOrder(
            @Valid @RequestBody CreatePaymentRequest request,
            Authentication authentication
    ) {
        CreatePaymentResponse response =
                paymentService.createPaymentOrder(
                        request.bookingReference(),
                        authentication.getName()
                );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    @PostMapping("/verify")
    public ResponseEntity<VerifyPaymentResponse> verifyPayment(
            @Valid @RequestBody VerifyPaymentRequest request,
            Authentication authentication
    ) {
        VerifyPaymentResponse response =
                paymentService.verifyPayment(
                        request,
                        authentication.getName()
                );

        return ResponseEntity.ok(response);
    }

    @PostMapping("/failure")
    public ResponseEntity<VerifyPaymentResponse> handleFailedPayment(
            @Valid @RequestBody FailedPaymentRequest request,
            Authentication authentication) {

        VerifyPaymentResponse response =
                paymentService.handleFailedPayment(
                        request,
                        authentication.getName()
                );

        return ResponseEntity.ok(response);
    }
}
