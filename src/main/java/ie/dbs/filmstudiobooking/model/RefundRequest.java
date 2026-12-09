
package ie.dbs.filmstudiobooking.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "refund_requests")
public class RefundRequest {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "refund_id")
    private Long refundId;

    // ==========================================
    // CANCELLATION RELATIONSHIP
    // ==========================================

    @ManyToOne
    @JoinColumn(name = "cancellation_id", nullable = false)
    private CancellationRequest cancellationRequest;

    // ==========================================
    // ORIGINAL PAYMENT RELATIONSHIP
    // ==========================================

    @ManyToOne
    @JoinColumn(name = "payment_id", nullable = false)
    private Payment payment;

    // ==========================================
    // REFUND INFORMATION
    // ==========================================

    @Column(name = "refund_amount", nullable = false)
    private BigDecimal refundAmount;

    @Column(name = "refund_status", nullable = false)
    private String refundStatus = "PENDING";

    @Column(name = "reason")
    private String reason;

    @Column(name = "request_date", nullable = false)
    private LocalDateTime requestDate =
            LocalDateTime.now();

    @Column(name = "processed_date")
    private LocalDateTime processedDate;

    // ==========================================
    // ADMINISTRATIVE REFUND REVIEW
    // ==========================================

    @Column(name = "review_notes", length = 1000)
    private String reviewNotes;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "reviewed_by", nullable = true)
    private Customer reviewedBy;

    @Column(name = "reviewed_date")
    private LocalDateTime reviewedDate;

    // ==========================================
    // DEFAULT CONSTRUCTOR
    // ==========================================

    public RefundRequest() {
    }

    // ==========================================
    // PARAMETERISED CONSTRUCTOR
    // ==========================================

    public RefundRequest(
            CancellationRequest cancellationRequest,
            Payment payment,
            BigDecimal refundAmount,
            String reason) {

        this.cancellationRequest = cancellationRequest;
        this.payment = payment;
        this.refundAmount = refundAmount;
        this.reason = reason;
        this.refundStatus = "PENDING";
        this.requestDate = LocalDateTime.now();
    }

    // ==========================================
    // REFUND TYPE HELPERS
    // ==========================================

    @Transient
    public String getRefundType() {

        if (cancellationRequest == null) {

            return "UNKNOWN";
        }

        return cancellationRequest.getCancellationType();
    }

    @Transient
    public boolean isCinemaBookingRefund() {

        return cancellationRequest != null

                && cancellationRequest
                .isCinemaBookingCancellation();
    }

    @Transient
    public boolean isStudioRentalRefund() {

        return cancellationRequest != null

                && cancellationRequest
                .isStudioRentalCancellation();
    }

    @Transient
    public boolean isEquipmentRentalRefund() {

        return cancellationRequest != null

                && cancellationRequest
                .isEquipmentRentalCancellation();
    }

    @Transient
    public boolean isMembershipRefund() {

        return cancellationRequest != null

                && cancellationRequest
                .isMembershipSubscriptionCancellation();
    }

    @Transient
    public boolean isPlatformMembershipRefund() {

        return cancellationRequest != null

                && cancellationRequest
                .isPlatformMembershipCancellation();
    }

    @Transient
    public boolean isVenueMembershipRefund() {

        return cancellationRequest != null

                && cancellationRequest
                .isVenueMembershipCancellation();
    }

    // ==========================================
    // REFUND STATUS HELPERS
    // ==========================================

    @Transient
    public boolean isPending() {

        return "PENDING".equals(refundStatus);
    }

    @Transient
    public boolean isCompleted() {

        return "COMPLETED".equals(refundStatus);
    }

    @Transient
    public boolean isRejected() {

        return "REJECTED".equals(refundStatus);
    }

    // ==========================================
    // ADMINISTRATIVE REVIEW HELPER
    // ==========================================

    @Transient
    public boolean hasAdministrativeReview() {

        return reviewedBy != null

                && reviewedDate != null

                && reviewNotes != null

                && !reviewNotes.isBlank();
    }

    // ==========================================
    // GETTERS AND SETTERS
    // ==========================================

    public Long getRefundId() {

        return refundId;
    }

    public void setRefundId(Long refundId) {

        this.refundId = refundId;
    }

    // ==========================================
    // CANCELLATION REQUEST
    // ==========================================

    public CancellationRequest getCancellationRequest() {

        return cancellationRequest;
    }

    public void setCancellationRequest(
            CancellationRequest cancellationRequest) {

        this.cancellationRequest = cancellationRequest;
    }

    // ==========================================
    // PAYMENT
    // ==========================================

    public Payment getPayment() {

        return payment;
    }

    public void setPayment(Payment payment) {

        this.payment = payment;
    }

    // ==========================================
    // REFUND AMOUNT
    // ==========================================

    public BigDecimal getRefundAmount() {

        return refundAmount;
    }

    public void setRefundAmount(
            BigDecimal refundAmount) {

        this.refundAmount = refundAmount;
    }

    // ==========================================
    // REFUND STATUS
    // ==========================================

    public String getRefundStatus() {

        return refundStatus;
    }

    public void setRefundStatus(
            String refundStatus) {

        this.refundStatus = refundStatus;
    }

    // ==========================================
    // ORIGINAL REFUND REASON
    // ==========================================

    public String getReason() {

        return reason;
    }

    public void setReason(String reason) {

        this.reason = reason;
    }

    // ==========================================
    // REQUEST DATE
    // ==========================================

    public LocalDateTime getRequestDate() {

        return requestDate;
    }

    public void setRequestDate(
            LocalDateTime requestDate) {

        this.requestDate = requestDate;
    }

    // ==========================================
    // PROCESSED DATE
    // ==========================================

    public LocalDateTime getProcessedDate() {

        return processedDate;
    }

    public void setProcessedDate(
            LocalDateTime processedDate) {

        this.processedDate = processedDate;
    }

    // ==========================================
    // ADMINISTRATIVE REVIEW NOTES
    // ==========================================

    public String getReviewNotes() {

        return reviewNotes;
    }

    public void setReviewNotes(
            String reviewNotes) {

        this.reviewNotes = reviewNotes;
    }

    // ==========================================
    // REVIEWED BY
    // ==========================================

    public Customer getReviewedBy() {

        return reviewedBy;
    }

    public void setReviewedBy(
            Customer reviewedBy) {

        this.reviewedBy = reviewedBy;
    }

    // ==========================================
    // REVIEWED DATE
    // ==========================================

    public LocalDateTime getReviewedDate() {

        return reviewedDate;
    }

    public void setReviewedDate(
            LocalDateTime reviewedDate) {

        this.reviewedDate = reviewedDate;
    }
}
