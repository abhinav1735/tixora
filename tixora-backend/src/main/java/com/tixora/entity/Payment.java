package com.tixora.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(
        name = "payments",
        indexes = {
                @Index(name = "idx_payment_booking", columnList = "booking_id"),
                @Index(name = "idx_payment_status", columnList = "status")
        },
        uniqueConstraints = {
                @UniqueConstraint(name = "uk_payment_razorpay_order",
                        columnNames = "razorpay_order_id"),
                @UniqueConstraint(name = "uk_payment_razorpay_payment",
                        columnNames = "razorpay_payment_id"),
                @UniqueConstraint(name = "uk_payment_receipt",
                        columnNames = "receipt"),
                @UniqueConstraint(name = "uk_payment_refund",
                        columnNames = "razorpay_refund_id")
        }
)
public class Payment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "booking_id", nullable = false)
    private Booking booking;

    @Column(name = "razorpay_order_id", length = 100)
    private String razorpayOrderId;

    @Column(name = "receipt", length = 40)
    private String receipt;

    @Column(name = "razorpay_payment_id", length = 100)
    private String razorpayPaymentId;

    @Column(name = "razorpay_refund_id", length = 100)
    private String razorpayRefundId;

    @NotNull
    @DecimalMin("0.01")
    @Digits(integer = 8, fraction = 2)
    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal amount;

    @DecimalMin("0.00")
    @Digits(integer = 8, fraction = 2)
    @Column(name = "refund_amount", precision = 10, scale = 2)
    private BigDecimal refundAmount;

    @Column(name = "refund_failure_reason", length = 500)
    private String refundFailureReason;

    // True once a captured payment has been processed by customer cancellation.
    // Prevents expiry/late-verification logic from issuing an unintended full refund.
    @Column(name = "cancellation_processed", nullable = false)
    private boolean cancellationProcessed = false;

    @Column(name = "refund_initiated_at")
    private LocalDateTime refundInitiatedAt;

    @Column(name = "refund_updated_at")
    private LocalDateTime refundUpdatedAt;

    @Column(nullable = false, length = 3)
    private String currency = "INR";

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private PaymentStatus status = PaymentStatus.CREATED;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        createdAt = now;
        updatedAt = now;
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    public Payment() {
    }

    public Long getId() { return id; }
    public Booking getBooking() { return booking; }
    public void setBooking(Booking booking) { this.booking = booking; }
    public String getRazorpayOrderId() { return razorpayOrderId; }
    public void setRazorpayOrderId(String value) { this.razorpayOrderId = value; }
    public String getReceipt() { return receipt; }
    public void setReceipt(String receipt) { this.receipt = receipt; }
    public String getRazorpayPaymentId() { return razorpayPaymentId; }
    public void setRazorpayPaymentId(String value) { this.razorpayPaymentId = value; }
    public String getRazorpayRefundId() { return razorpayRefundId; }
    public void setRazorpayRefundId(String value) { this.razorpayRefundId = value; }
    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal amount) { this.amount = amount; }
    public BigDecimal getRefundAmount() { return refundAmount; }
    public void setRefundAmount(BigDecimal refundAmount) { this.refundAmount = refundAmount; }
    public boolean isCancellationProcessed() { return cancellationProcessed; }
    public void setCancellationProcessed(boolean value) { this.cancellationProcessed = value; }
    public String getRefundFailureReason() { return refundFailureReason; }
    public void setRefundFailureReason(String value) { this.refundFailureReason = value; }
    public LocalDateTime getRefundInitiatedAt() { return refundInitiatedAt; }
    public void setRefundInitiatedAt(LocalDateTime value) { this.refundInitiatedAt = value; }
    public LocalDateTime getRefundUpdatedAt() { return refundUpdatedAt; }
    public void setRefundUpdatedAt(LocalDateTime value) { this.refundUpdatedAt = value; }
    public String getCurrency() { return currency; }
    public void setCurrency(String currency) { this.currency = currency; }
    public PaymentStatus getStatus() { return status; }
    public void setStatus(PaymentStatus status) { this.status = status; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
}
