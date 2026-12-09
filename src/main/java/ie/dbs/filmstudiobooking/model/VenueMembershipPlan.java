
package ie.dbs.filmstudiobooking.model;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(
        name = "venue_membership_plans",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_venue_membership_plan_name",
                        columnNames = {
                                "venue_id",
                                "plan_name"
                        }
                )
        }
)
public class VenueMembershipPlan {

    // ==========================================
    // PRIMARY KEY
    // ==========================================

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "venue_plan_id")
    private Long venuePlanId;

    // ==========================================
    // VENUE RELATIONSHIP
    // ==========================================

    @ManyToOne
    @JoinColumn(name = "venue_id", nullable = false)
    private Venue venue;

    // ==========================================
    // BASIC PLAN INFORMATION
    // ==========================================

    @Column(name = "plan_name", nullable = false)
    private String planName;

    @Column(name = "description", length = 1000)
    private String description;

    @Column(name = "benefits", length = 2000)
    private String benefits;

    // ==========================================
    // MEMBERSHIP PRICING
    // ==========================================

    @Column(name = "monthly_price",
            nullable = false,
            precision = 10,
            scale = 2)
    private BigDecimal monthlyPrice;

    @Column(name = "annual_price",
            precision = 10,
            scale = 2)
    private BigDecimal annualPrice;

    @Column(name = "duration_months",
            nullable = false)
    private Integer durationMonths = 1;

    // ==========================================
    // GENERAL DISCOUNT
    // Preserved for existing compatibility.
    // ==========================================

    @Column(name = "discount_percentage",
            nullable = false,
            precision = 5,
            scale = 2)
    private BigDecimal discountPercentage =
            BigDecimal.ZERO;

    // ==========================================
    // SERVICE-SPECIFIC DISCOUNTS
    // ==========================================

    @Column(name = "cinema_discount_percentage",
            precision = 5,
            scale = 2)
    private BigDecimal cinemaDiscountPercentage;

    @Column(name = "studio_discount_percentage",
            precision = 5,
            scale = 2)
    private BigDecimal studioDiscountPercentage;

    @Column(name = "equipment_discount_percentage",
            precision = 5,
            scale = 2)
    private BigDecimal equipmentDiscountPercentage;

    // ==========================================
    // MEMBERSHIP STATUS
    // ==========================================

    @Column(name = "is_active", nullable = false)
    private Boolean active = true;

    // ==========================================
    // AUDIT INFORMATION
    // ==========================================

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    // ==========================================
    // DEFAULT CONSTRUCTOR
    // ==========================================

    public VenueMembershipPlan() {
    }

    // ==========================================
    // ORIGINAL CONSTRUCTOR
    // Preserved for compatibility.
    // ==========================================

    public VenueMembershipPlan(
            Venue venue,
            String planName,
            String description,
            BigDecimal monthlyPrice,
            Integer durationMonths,
            BigDecimal discountPercentage) {

        this.venue = venue;
        this.planName = planName;
        this.description = description;
        this.monthlyPrice = monthlyPrice;
        this.durationMonths = durationMonths;
        this.discountPercentage = discountPercentage;
    }

    // ==========================================
    // EXTENDED CONSTRUCTOR
    // ==========================================

    public VenueMembershipPlan(
            Venue venue,
            String planName,
            String description,
            BigDecimal monthlyPrice,
            BigDecimal annualPrice,
            Integer durationMonths,
            BigDecimal discountPercentage,
            BigDecimal cinemaDiscountPercentage,
            BigDecimal studioDiscountPercentage,
            BigDecimal equipmentDiscountPercentage,
            String benefits) {

        this.venue = venue;
        this.planName = planName;
        this.description = description;
        this.monthlyPrice = monthlyPrice;
        this.annualPrice = annualPrice;
        this.durationMonths = durationMonths;

        this.discountPercentage =
                discountPercentage;

        this.cinemaDiscountPercentage =
                cinemaDiscountPercentage;

        this.studioDiscountPercentage =
                studioDiscountPercentage;

        this.equipmentDiscountPercentage =
                equipmentDiscountPercentage;

        this.benefits = benefits;
    }

    // ==========================================
    // GETTERS AND SETTERS
    // ==========================================

    public Long getVenuePlanId() {
        return venuePlanId;
    }

    public void setVenuePlanId(Long venuePlanId) {
        this.venuePlanId = venuePlanId;
    }

    public Venue getVenue() {
        return venue;
    }

    public void setVenue(Venue venue) {
        this.venue = venue;
    }

    public String getPlanName() {
        return planName;
    }

    public void setPlanName(String planName) {
        this.planName = planName;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getBenefits() {
        return benefits;
    }

    public void setBenefits(String benefits) {
        this.benefits = benefits;
    }

    public BigDecimal getMonthlyPrice() {
        return monthlyPrice;
    }

    public void setMonthlyPrice(
            BigDecimal monthlyPrice) {

        this.monthlyPrice = monthlyPrice;
    }

    public BigDecimal getAnnualPrice() {
        return annualPrice;
    }

    public void setAnnualPrice(
            BigDecimal annualPrice) {

        this.annualPrice = annualPrice;
    }

    public Integer getDurationMonths() {
        return durationMonths;
    }

    public void setDurationMonths(
            Integer durationMonths) {

        this.durationMonths = durationMonths;
    }

    public BigDecimal getDiscountPercentage() {
        return discountPercentage;
    }

    public void setDiscountPercentage(
            BigDecimal discountPercentage) {

        this.discountPercentage =
                discountPercentage;
    }

    public BigDecimal getCinemaDiscountPercentage() {

        return cinemaDiscountPercentage != null
                ? cinemaDiscountPercentage
                : getDefaultDiscount();
    }

    public void setCinemaDiscountPercentage(
            BigDecimal cinemaDiscountPercentage) {

        this.cinemaDiscountPercentage =
                cinemaDiscountPercentage;
    }

    public BigDecimal getStudioDiscountPercentage() {

        return studioDiscountPercentage != null
                ? studioDiscountPercentage
                : getDefaultDiscount();
    }

    public void setStudioDiscountPercentage(
            BigDecimal studioDiscountPercentage) {

        this.studioDiscountPercentage =
                studioDiscountPercentage;
    }

    public BigDecimal getEquipmentDiscountPercentage() {

        return equipmentDiscountPercentage != null
                ? equipmentDiscountPercentage
                : getDefaultDiscount();
    }

    public void setEquipmentDiscountPercentage(
            BigDecimal equipmentDiscountPercentage) {

        this.equipmentDiscountPercentage =
                equipmentDiscountPercentage;
    }

    public Boolean getActive() {
        return active;
    }

    public void setActive(Boolean active) {
        this.active = active;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(
            LocalDateTime createdAt) {

        this.createdAt = createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(
            LocalDateTime updatedAt) {

        this.updatedAt = updatedAt;
    }

    // ==========================================
    // DEFAULT DISCOUNT HELPER
    // ==========================================

    private BigDecimal getDefaultDiscount() {

        return discountPercentage != null
                ? discountPercentage
                : BigDecimal.ZERO;
    }

    // ==========================================
    // MEMBERSHIP AVAILABILITY
    // ==========================================

    @Transient
    public boolean isPurchasable() {

        return Boolean.TRUE.equals(active)

                && venue != null

                && venue.getVenueId() != null

                && monthlyPrice != null

                && monthlyPrice.compareTo(
                BigDecimal.ZERO) > 0

                && durationMonths != null

                && durationMonths > 0;
    }

    // ==========================================
    // ANNUAL MEMBERSHIP AVAILABILITY
    // ==========================================

    @Transient
    public boolean isAnnualMembershipAvailable() {

        return isPurchasable()

                && annualPrice != null

                && annualPrice.compareTo(
                BigDecimal.ZERO) > 0;
    }

    // ==========================================
    // VENUE ELIGIBILITY
    // ==========================================

    public boolean appliesToVenue(Long venueId) {

        return venueId != null

                && venue != null

                && venueId.equals(
                venue.getVenueId());
    }

    // ==========================================
    // BILLING CYCLE PRICE
    // ==========================================

    public BigDecimal getPriceForBillingCycle(
            String billingCycle) {

        if (!isPurchasable()) {

            throw new IllegalStateException(
                    "This venue membership plan "
                            + "is not available.");
        }

        if ("MONTHLY".equalsIgnoreCase(billingCycle)) {

            if (durationMonths != 1) {

                throw new IllegalStateException(
                        "This plan does not have "
                                + "a one-month duration.");
            }

            return monthlyPrice;
        }

        if ("ANNUAL".equalsIgnoreCase(billingCycle)) {

            if (!isAnnualMembershipAvailable()) {

                throw new IllegalArgumentException(
                        "Annual membership is not available "
                                + "for this venue plan.");
            }

            return annualPrice;
        }

        throw new IllegalArgumentException(
                "Invalid membership billing cycle.");
    }

    // ==========================================
    // BILLING CYCLE DURATION
    // ==========================================

    public int getDurationForBillingCycle(
            String billingCycle) {

        // Validate that the selected cycle is available.

        getPriceForBillingCycle(billingCycle);

        if ("MONTHLY".equalsIgnoreCase(billingCycle)) {
            return 1;
        }

        return 12;
    }

    // ==========================================
    // ANNUAL MEMBERSHIP SAVINGS
    // ==========================================

    @Transient
    public BigDecimal getAnnualSavings() {

        if (!isAnnualMembershipAvailable()
                || durationMonths != 1) {

            return BigDecimal.ZERO;
        }

        BigDecimal regularAnnualPrice =
                monthlyPrice.multiply(
                        BigDecimal.valueOf(12));

        return regularAnnualPrice
                .subtract(annualPrice)
                .max(BigDecimal.ZERO);
    }

    // ==========================================
    // ENTITY CREATION
    // ==========================================

    @PrePersist
    private void onCreate() {

        LocalDateTime currentTime =
                LocalDateTime.now();

        if (createdAt == null) {
            createdAt = currentTime;
        }

        updatedAt = currentTime;

        validatePlan();
    }

    // ==========================================
    // ENTITY UPDATE
    // ==========================================

    @PreUpdate
    private void onUpdate() {

        updatedAt = LocalDateTime.now();

        validatePlan();
    }

    // ==========================================
    // MEMBERSHIP VALIDATION
    // ==========================================

    private void validatePlan() {

        // Validate associated venue.

        if (venue == null
                || venue.getVenueId() == null) {

            throw new IllegalStateException(
                    "A valid venue is required "
                            + "for a venue membership plan.");
        }

        // Validate membership name.

        if (planName == null
                || planName.isBlank()) {

            throw new IllegalStateException(
                    "Membership plan name is required.");
        }

        planName = planName.trim();

        if (planName.length() > 255) {

            throw new IllegalStateException(
                    "Membership plan name is too long.");
        }

        // Validate description.

        if (description != null
                && description.length() > 1000) {

            throw new IllegalStateException(
                    "Membership description cannot "
                            + "exceed 1000 characters.");
        }

        // Validate additional benefits.

        if (benefits != null
                && benefits.length() > 2000) {

            throw new IllegalStateException(
                    "Membership benefits cannot "
                            + "exceed 2000 characters.");
        }

        // Validate monthly membership price.

        validatePrice(
                monthlyPrice,
                "Monthly membership price");

        // Validate optional annual membership price.

        if (annualPrice != null) {

            validatePrice(
                    annualPrice,
                    "Annual membership price");
        }

        // Validate membership duration.

        if (durationMonths == null
                || durationMonths <= 0) {

            throw new IllegalStateException(
                    "Membership duration must be "
                            + "greater than zero.");
        }

        // Set default general discount.

        if (discountPercentage == null) {

            discountPercentage =
                    BigDecimal.ZERO;
        }

        // Validate general discount.

        validateDiscount(
                discountPercentage,
                "General discount");

        // Validate service-specific discounts.

        validateDiscount(
                getCinemaDiscountPercentage(),
                "Cinema discount");

        validateDiscount(
                getStudioDiscountPercentage(),
                "Studio discount");

        validateDiscount(
                getEquipmentDiscountPercentage(),
                "Equipment discount");

        // Default inactive if status is missing.

        if (active == null) {
            active = false;
        }
    }

    // ==========================================
    // PRICE VALIDATION HELPER
    // ==========================================

    private void validatePrice(
            BigDecimal price,
            String fieldName) {

        if (price == null
                || price.compareTo(BigDecimal.ZERO) <= 0) {

            throw new IllegalStateException(
                    fieldName
                            + " must be greater than zero.");
        }

        if (price.compareTo(
                new BigDecimal("99999999.99")) > 0

                || price.stripTrailingZeros().scale() > 2) {

            throw new IllegalStateException(
                    fieldName
                            + " exceeds the supported "
                            + "price precision.");
        }
    }

    // ==========================================
    // DISCOUNT VALIDATION HELPER
    // ==========================================

    private void validateDiscount(
            BigDecimal discount,
            String fieldName) {

        if (discount == null

                || discount.compareTo(
                BigDecimal.ZERO) < 0

                || discount.compareTo(
                BigDecimal.valueOf(100)) > 0

                || discount.stripTrailingZeros().scale() > 2) {

            throw new IllegalStateException(
                    fieldName
                            + " must be between 0 and 100 percent "
                            + "with at most two decimal places.");
        }
    }
}
