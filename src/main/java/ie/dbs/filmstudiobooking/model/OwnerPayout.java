
package ie.dbs.filmstudiobooking.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "owner_payouts")
public class OwnerPayout {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "payout_id")
    private Long payoutId;

    @ManyToOne
    @JoinColumn(name = "owner_id", nullable = false)
    private VenueOwner venueOwner;

    @ManyToOne
    @JoinColumn(name = "venue_id", nullable = false)
    private Venue venue;

    @Column(name = "period_start", nullable = false)
    private LocalDate periodStart;

    @Column(name = "period_end", nullable = false)
    private LocalDate periodEnd;

    @Column(name = "gross_amount", nullable = false,
            precision = 12, scale = 2)
    private BigDecimal grossAmount;

    @Column(name = "commission_amount", nullable = false,
            precision = 12, scale = 2)
    private BigDecimal commissionAmount;

    @Column(name = "net_payout_amount", nullable = false,
            precision = 12, scale = 2)
    private BigDecimal netPayoutAmount;

    @Column(name = "payout_status", nullable = false)
    private String payoutStatus = "PENDING";

    @Column(name = "scheduled_date")
    private LocalDate scheduledDate;

    @Column(name = "paid_at")
    private LocalDateTime paidAt;

    @Column(name = "transaction_reference", unique = true)
    private String transactionReference;

    public OwnerPayout() {
    }

    public OwnerPayout(
            VenueOwner venueOwner,
            Venue venue,
            LocalDate periodStart,
            LocalDate periodEnd,
            BigDecimal grossAmount,
            BigDecimal commissionAmount) {

        this.venueOwner = venueOwner;
        this.venue = venue;
        this.periodStart = periodStart;
        this.periodEnd = periodEnd;
        this.grossAmount = grossAmount;
        this.commissionAmount = commissionAmount;

        if (grossAmount != null && commissionAmount != null) {
            this.netPayoutAmount =
                    grossAmount.subtract(commissionAmount);
        }
    }

    public Long getPayoutId() {
        return payoutId;
    }

    public void setPayoutId(Long payoutId) {
        this.payoutId = payoutId;
    }

    public VenueOwner getVenueOwner() {
        return venueOwner;
    }

    public void setVenueOwner(VenueOwner venueOwner) {
        this.venueOwner = venueOwner;
    }

    public Venue getVenue() {
        return venue;
    }

    public void setVenue(Venue venue) {
        this.venue = venue;
    }

    public LocalDate getPeriodStart() {
        return periodStart;
    }

    public void setPeriodStart(LocalDate periodStart) {
        this.periodStart = periodStart;
    }

    public LocalDate getPeriodEnd() {
        return periodEnd;
    }

    public void setPeriodEnd(LocalDate periodEnd) {
        this.periodEnd = periodEnd;
    }

    public BigDecimal getGrossAmount() {
        return grossAmount;
    }

    public void setGrossAmount(BigDecimal grossAmount) {
        this.grossAmount = grossAmount;
    }

    public BigDecimal getCommissionAmount() {
        return commissionAmount;
    }

    public void setCommissionAmount(BigDecimal commissionAmount) {
        this.commissionAmount = commissionAmount;
    }

    public BigDecimal getNetPayoutAmount() {
        return netPayoutAmount;
    }

    public void setNetPayoutAmount(BigDecimal netPayoutAmount) {
        this.netPayoutAmount = netPayoutAmount;
    }

    public String getPayoutStatus() {
        return payoutStatus;
    }

    public void setPayoutStatus(String payoutStatus) {
        this.payoutStatus = payoutStatus;
    }

    public LocalDate getScheduledDate() {
        return scheduledDate;
    }

    public void setScheduledDate(LocalDate scheduledDate) {
        this.scheduledDate = scheduledDate;
    }

    public LocalDateTime getPaidAt() {
        return paidAt;
    }

    public void setPaidAt(LocalDateTime paidAt) {
        this.paidAt = paidAt;
    }

    public String getTransactionReference() {
        return transactionReference;
    }

    public void setTransactionReference(String transactionReference) {
        this.transactionReference = transactionReference;
    }
}

