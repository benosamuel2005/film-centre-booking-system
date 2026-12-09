
package ie.dbs.filmstudiobooking.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "payout_adjustments")
public class PayoutAdjustment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "adjustment_id")
    private Long adjustmentId;

    @ManyToOne
    @JoinColumn(name = "payout_id", nullable = false)
    private OwnerPayout ownerPayout;

    @Column(name = "adjustment_type", nullable = false)
    private String adjustmentType;

    @Column(name = "adjustment_amount", nullable = false,
            precision = 12, scale = 2)
    private BigDecimal adjustmentAmount;

    @Column(name = "reason", nullable = false, length = 1000)
    private String reason;

    @Column(name = "adjustment_date", nullable = false)
    private LocalDateTime adjustmentDate;

    @Column(name = "adjustment_status", nullable = false)
    private String adjustmentStatus = "PENDING";

    @Column(name = "approved_by")
    private String approvedBy;

    @Column(name = "approved_at")
    private LocalDateTime approvedAt;

    public PayoutAdjustment() {
    }

    public PayoutAdjustment(
            OwnerPayout ownerPayout,
            String adjustmentType,
            BigDecimal adjustmentAmount,
            String reason) {

        this.ownerPayout = ownerPayout;
        this.adjustmentType = adjustmentType;
        this.adjustmentAmount = adjustmentAmount;
        this.reason = reason;
        this.adjustmentDate = LocalDateTime.now();
    }

    @PrePersist
    public void onCreate() {
        if (adjustmentDate == null) {
            adjustmentDate = LocalDateTime.now();
        }
    }

    public Long getAdjustmentId() {
        return adjustmentId;
    }

    public void setAdjustmentId(Long adjustmentId) {
        this.adjustmentId = adjustmentId;
    }

    public OwnerPayout getOwnerPayout() {
        return ownerPayout;
    }

    public void setOwnerPayout(OwnerPayout ownerPayout) {
        this.ownerPayout = ownerPayout;
    }

    public String getAdjustmentType() {
        return adjustmentType;
    }

    public void setAdjustmentType(String adjustmentType) {
        this.adjustmentType = adjustmentType;
    }

    public BigDecimal getAdjustmentAmount() {
        return adjustmentAmount;
    }

    public void setAdjustmentAmount(BigDecimal adjustmentAmount) {
        this.adjustmentAmount = adjustmentAmount;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }

    public LocalDateTime getAdjustmentDate() {
        return adjustmentDate;
    }

    public void setAdjustmentDate(
            LocalDateTime adjustmentDate) {
        this.adjustmentDate = adjustmentDate;
    }

    public String getAdjustmentStatus() {
        return adjustmentStatus;
    }

    public void setAdjustmentStatus(
            String adjustmentStatus) {
        this.adjustmentStatus = adjustmentStatus;
    }

    public String getApprovedBy() {
        return approvedBy;
    }

    public void setApprovedBy(String approvedBy) {
        this.approvedBy = approvedBy;
    }

    public LocalDateTime getApprovedAt() {
        return approvedAt;
    }

    public void setApprovedAt(LocalDateTime approvedAt) {
        this.approvedAt = approvedAt;
    }
}
