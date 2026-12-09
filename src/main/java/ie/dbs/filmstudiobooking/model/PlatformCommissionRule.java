
package ie.dbs.filmstudiobooking.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "platform_commission_rules")
public class PlatformCommissionRule {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "commission_rule_id")
    private Long commissionRuleId;

    @Column(name = "rule_name", nullable = false)
    private String ruleName;

    @Column(name = "description", length = 1000)
    private String description;

    // Null means the rule applies platform-wide
    @ManyToOne
    @JoinColumn(name = "venue_id")
    private Venue venue;

    @Column(name = "booking_type", nullable = false)
    private String bookingType;

    @Column(name = "commission_percentage",
            nullable = false, precision = 5, scale = 2)
    private BigDecimal commissionPercentage;

    @Column(name = "minimum_commission",
            precision = 10, scale = 2)
    private BigDecimal minimumCommission;

    @Column(name = "maximum_commission",
            precision = 10, scale = 2)
    private BigDecimal maximumCommission;

    @Column(name = "effective_from", nullable = false)
    private LocalDate effectiveFrom;

    @Column(name = "effective_until")
    private LocalDate effectiveUntil;

    @Column(name = "is_active", nullable = false)
    private Boolean active = true;

    public PlatformCommissionRule() {
    }

    public PlatformCommissionRule(
            String ruleName,
            String description,
            Venue venue,
            String bookingType,
            BigDecimal commissionPercentage,
            BigDecimal minimumCommission,
            BigDecimal maximumCommission,
            LocalDate effectiveFrom,
            LocalDate effectiveUntil) {

        this.ruleName = ruleName;
        this.description = description;
        this.venue = venue;
        this.bookingType = bookingType;
        this.commissionPercentage = commissionPercentage;
        this.minimumCommission = minimumCommission;
        this.maximumCommission = maximumCommission;
        this.effectiveFrom = effectiveFrom;
        this.effectiveUntil = effectiveUntil;
    }

    public Long getCommissionRuleId() {
        return commissionRuleId;
    }

    public void setCommissionRuleId(Long commissionRuleId) {
        this.commissionRuleId = commissionRuleId;
    }

    public String getRuleName() {
        return ruleName;
    }

    public void setRuleName(String ruleName) {
        this.ruleName = ruleName;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public Venue getVenue() {
        return venue;
    }

    public void setVenue(Venue venue) {
        this.venue = venue;
    }

    public String getBookingType() {
        return bookingType;
    }

    public void setBookingType(String bookingType) {
        this.bookingType = bookingType;
    }

    public BigDecimal getCommissionPercentage() {
        return commissionPercentage;
    }

    public void setCommissionPercentage(
            BigDecimal commissionPercentage) {
        this.commissionPercentage = commissionPercentage;
    }

    public BigDecimal getMinimumCommission() {
        return minimumCommission;
    }

    public void setMinimumCommission(
            BigDecimal minimumCommission) {
        this.minimumCommission = minimumCommission;
    }

    public BigDecimal getMaximumCommission() {
        return maximumCommission;
    }

    public void setMaximumCommission(
            BigDecimal maximumCommission) {
        this.maximumCommission = maximumCommission;
    }

    public LocalDate getEffectiveFrom() {
        return effectiveFrom;
    }

    public void setEffectiveFrom(LocalDate effectiveFrom) {
        this.effectiveFrom = effectiveFrom;
    }

    public LocalDate getEffectiveUntil() {
        return effectiveUntil;
    }

    public void setEffectiveUntil(LocalDate effectiveUntil) {
        this.effectiveUntil = effectiveUntil;
    }

    public Boolean getActive() {
        return active;
    }

    public void setActive(Boolean active) {
        this.active = active;
    }
}

