
package ie.dbs.filmstudiobooking.model;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Set;

@Entity
@Table(name = "subscriptions")
public class Subscription {

    // ==========================================
    // PRIMARY KEY
    // ==========================================

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "subscription_id")
    private Long subscriptionId;

    // ==========================================
    // CUSTOMER RELATIONSHIP
    // ==========================================

    @ManyToOne
    @JoinColumn(name = "customer_id", nullable = false)
    private Customer customer;

    // ==========================================
    // PLATFORM MEMBERSHIP RELATIONSHIP
    // ==========================================

    @ManyToOne
    @JoinColumn(name = "platform_plan_id")
    private PlatformMembershipPlan platformPlan;

    // ==========================================
    // VENUE MEMBERSHIP RELATIONSHIP
    // ==========================================

    @ManyToOne
    @JoinColumn(name = "venue_plan_id")
    private VenueMembershipPlan venuePlan;

    // ==========================================
    // MEMBERSHIP PERIOD
    // End date is exclusive.
    // ==========================================

    @Column(name = "start_date", nullable = false)
    private LocalDate startDate;

    @Column(name = "end_date", nullable = false)
    private LocalDate endDate;

    // ==========================================
    // SUBSCRIPTION STATUS
    // ==========================================

    @Column(name = "subscription_status", nullable = false)
    private String subscriptionStatus = "PENDING";

    @Column(name = "auto_renew", nullable = false)
    private Boolean autoRenew = false;

    // ==========================================
    // BILLING INFORMATION
    // ==========================================

    @Column(name = "billing_cycle", length = 20)
    private String billingCycle;

    @Column(name = "subscription_price",
            precision = 10,
            scale = 2)
    private BigDecimal subscriptionPrice;

    // ==========================================
    // PURCHASED PLAN INFORMATION
    // Preserves the original membership details.
    // ==========================================

    @Column(name = "purchased_plan_name")
    private String purchasedPlanName;

    @Column(name = "purchased_benefits", length = 2000)
    private String purchasedBenefits;

    // ==========================================
    // PURCHASED DISCOUNT SNAPSHOTS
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
    // MEMBERSHIP TIMESTAMPS
    // ==========================================

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @Column(name = "expiry_time")
    private LocalDateTime expiryTime;

    @Column(name = "activated_at")
    private LocalDateTime activatedAt;

    @Column(name = "cancelled_at")
    private LocalDateTime cancelledAt;

    // ==========================================
    // CANCELLATION INFORMATION
    // ==========================================

    @Column(name = "cancellation_reason", length = 1000)
    private String cancellationReason;

    // ==========================================
    // DEFAULT CONSTRUCTOR
    // ==========================================

    public Subscription() {
    }

    // ==========================================
    // ORIGINAL CONSTRUCTOR
    // Preserved for compatibility.
    // ==========================================

    public Subscription(
            Customer customer,
            PlatformMembershipPlan platformPlan,
            VenueMembershipPlan venuePlan,
            LocalDate startDate,
            LocalDate endDate) {

        this.customer = customer;
        this.platformPlan = platformPlan;
        this.venuePlan = venuePlan;
        this.startDate = startDate;
        this.endDate = endDate;
        this.subscriptionStatus = "PENDING";
        this.autoRenew = false;
    }

    // ==========================================
    // EXTENDED CONSTRUCTOR
    // ==========================================

    public Subscription(
            Customer customer,
            PlatformMembershipPlan platformPlan,
            VenueMembershipPlan venuePlan,
            LocalDate startDate,
            LocalDate endDate,
            String billingCycle,
            BigDecimal subscriptionPrice,
            String purchasedPlanName,
            String purchasedBenefits,
            BigDecimal cinemaDiscountPercentage,
            BigDecimal studioDiscountPercentage,
            BigDecimal equipmentDiscountPercentage) {

        this.customer = customer;
        this.platformPlan = platformPlan;
        this.venuePlan = venuePlan;
        this.startDate = startDate;
        this.endDate = endDate;
        this.billingCycle = billingCycle;
        this.subscriptionPrice = subscriptionPrice;

        this.purchasedPlanName =
                purchasedPlanName;

        this.purchasedBenefits =
                purchasedBenefits;

        this.cinemaDiscountPercentage =
                cinemaDiscountPercentage;

        this.studioDiscountPercentage =
                studioDiscountPercentage;

        this.equipmentDiscountPercentage =
                equipmentDiscountPercentage;

        this.subscriptionStatus = "PENDING";
        this.autoRenew = false;
    }

    // ==========================================
    // GETTERS AND SETTERS
    // ==========================================

    public Long getSubscriptionId() {
        return subscriptionId;
    }

    public void setSubscriptionId(Long subscriptionId) {
        this.subscriptionId = subscriptionId;
    }

    public Customer getCustomer() {
        return customer;
    }

    public void setCustomer(Customer customer) {
        this.customer = customer;
    }

    public PlatformMembershipPlan getPlatformPlan() {
        return platformPlan;
    }

    public void setPlatformPlan(
            PlatformMembershipPlan platformPlan) {

        this.platformPlan = platformPlan;
    }

    public VenueMembershipPlan getVenuePlan() {
        return venuePlan;
    }

    public void setVenuePlan(
            VenueMembershipPlan venuePlan) {

        this.venuePlan = venuePlan;
    }

    public LocalDate getStartDate() {
        return startDate;
    }

    public void setStartDate(LocalDate startDate) {
        this.startDate = startDate;
    }

    public LocalDate getEndDate() {
        return endDate;
    }

    public void setEndDate(LocalDate endDate) {
        this.endDate = endDate;
    }

    public String getSubscriptionStatus() {
        return subscriptionStatus;
    }

    public void setSubscriptionStatus(
            String subscriptionStatus) {

        this.subscriptionStatus = subscriptionStatus;
    }

    public Boolean getAutoRenew() {
        return autoRenew;
    }

    public void setAutoRenew(Boolean autoRenew) {
        this.autoRenew = autoRenew;
    }

    public String getBillingCycle() {
        return billingCycle;
    }

    public void setBillingCycle(String billingCycle) {
        this.billingCycle = billingCycle;
    }

    public BigDecimal getSubscriptionPrice() {
        return subscriptionPrice;
    }

    public void setSubscriptionPrice(
            BigDecimal subscriptionPrice) {

        this.subscriptionPrice = subscriptionPrice;
    }

    public String getPurchasedPlanName() {
        return purchasedPlanName;
    }

    public void setPurchasedPlanName(
            String purchasedPlanName) {

        this.purchasedPlanName = purchasedPlanName;
    }

    public String getPurchasedBenefits() {
        return purchasedBenefits;
    }

    public void setPurchasedBenefits(
            String purchasedBenefits) {

        this.purchasedBenefits = purchasedBenefits;
    }

    public BigDecimal getCinemaDiscountPercentage() {
        return cinemaDiscountPercentage;
    }

    public void setCinemaDiscountPercentage(
            BigDecimal cinemaDiscountPercentage) {

        this.cinemaDiscountPercentage =
                cinemaDiscountPercentage;
    }

    public BigDecimal getStudioDiscountPercentage() {
        return studioDiscountPercentage;
    }

    public void setStudioDiscountPercentage(
            BigDecimal studioDiscountPercentage) {

        this.studioDiscountPercentage =
                studioDiscountPercentage;
    }

    public BigDecimal getEquipmentDiscountPercentage() {
        return equipmentDiscountPercentage;
    }

    public void setEquipmentDiscountPercentage(
            BigDecimal equipmentDiscountPercentage) {

        this.equipmentDiscountPercentage =
                equipmentDiscountPercentage;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }

    public LocalDateTime getExpiryTime() {
        return expiryTime;
    }

    public void setExpiryTime(LocalDateTime expiryTime) {
        this.expiryTime = expiryTime;
    }

    public LocalDateTime getActivatedAt() {
        return activatedAt;
    }

    public void setActivatedAt(LocalDateTime activatedAt) {
        this.activatedAt = activatedAt;
    }

    public LocalDateTime getCancelledAt() {
        return cancelledAt;
    }

    public void setCancelledAt(LocalDateTime cancelledAt) {
        this.cancelledAt = cancelledAt;
    }

    public String getCancellationReason() {
        return cancellationReason;
    }

    public void setCancellationReason(
            String cancellationReason) {

        this.cancellationReason = cancellationReason;
    }

    // ==========================================
    // MEMBERSHIP TYPE HELPERS
    // ==========================================

    @Transient
    public boolean isPlatformMembership() {

        return platformPlan != null
                && venuePlan == null;
    }

    @Transient
    public boolean isVenueMembership() {

        return venuePlan != null
                && platformPlan == null;
    }

    @Transient
    public String getMembershipType() {

        if (isPlatformMembership()) {
            return "PLATFORM";
        }

        if (isVenueMembership()) {
            return "VENUE";
        }

        return "UNKNOWN";
    }

    // ==========================================
    // MEMBERSHIP NAME
    // ==========================================

    @Transient
    public String getMembershipName() {

        if (purchasedPlanName != null
                && !purchasedPlanName.isBlank()) {

            return purchasedPlanName;
        }

        if (isPlatformMembership()) {
            return platformPlan.getPlanName();
        }

        if (isVenueMembership()) {
            return venuePlan.getPlanName();
        }

        return "Unknown Membership";
    }

    // ==========================================
    // ASSOCIATED VENUE
    // ==========================================

    @Transient
    public Venue getMembershipVenue() {

        return isVenueMembership()
                ? venuePlan.getVenue()
                : null;
    }

    // ==========================================
    // BILLING CYCLE HELPERS
    // ==========================================

    @Transient
    public boolean isMonthlyMembership() {

        return "MONTHLY".equals(billingCycle);
    }

    @Transient
    public boolean isAnnualMembership() {

        return "ANNUAL".equals(billingCycle);
    }

    @Transient
    public int getBillingDurationMonths() {

        if (isMonthlyMembership()) {
            return 1;
        }

        if (isAnnualMembership()) {
            return 12;
        }

        throw new IllegalStateException(
                "Invalid membership billing cycle.");
    }

    // ==========================================
    // PAYMENT WINDOW
    // ==========================================

    @Transient
    public boolean isPaymentWindowOpen() {

        return "PENDING".equals(subscriptionStatus)

                && activatedAt == null

                && cancelledAt == null

                && hasPurchaseSnapshot()

                && expiryTime != null

                && LocalDateTime.now()
                .isBefore(expiryTime);
    }

    // ==========================================
    // MEMBERSHIP EXPIRY
    // ==========================================

    @Transient
    public boolean isExpired() {

        if ("EXPIRED".equals(subscriptionStatus)) {
            return true;
        }

        if ("PENDING".equals(subscriptionStatus)) {

            return expiryTime != null

                    && !LocalDateTime.now()
                    .isBefore(expiryTime);
        }

        if ("ACTIVE".equals(subscriptionStatus)) {

            return endDate != null

                    && !LocalDate.now()
                    .isBefore(endDate);
        }

        return false;
    }

    // ==========================================
    // ACTIVE MEMBERSHIP CHECK
    // ==========================================

    @Transient
    public boolean isActive() {

        LocalDate today = LocalDate.now();

        return "ACTIVE".equals(subscriptionStatus)

                && activatedAt != null

                && cancelledAt == null

                && hasPurchaseSnapshot()

                && startDate != null

                && endDate != null

                && !today.isBefore(startDate)

                && today.isBefore(endDate);
    }

    // ==========================================
    // CANCELLATION STATUS
    // ==========================================

    @Transient
    public boolean isCancelled() {

        return "CANCELLED".equals(subscriptionStatus);
    }

    // ==========================================
    // EFFECTIVE MEMBERSHIP STATUS
    // ==========================================

    @Transient
    public String getEffectiveStatus() {

        if (subscriptionStatus == null) {
            return "UNKNOWN";
        }

        if (isExpired()) {
            return "EXPIRED";
        }

        if ("ACTIVE".equals(subscriptionStatus)) {

            if (activatedAt == null
                    || !hasPurchaseSnapshot()
                    || cancelledAt != null
                    || startDate == null
                    || endDate == null
                    || !endDate.isAfter(startDate)) {

                return "REQUIRES_REVIEW";
            }

            if (LocalDate.now().isBefore(startDate)) {
                return "SCHEDULED";
            }
        }

        if ("PENDING".equals(subscriptionStatus)
                && (expiryTime == null
                || !hasPurchaseSnapshot()
                || activatedAt != null
                || cancelledAt != null)) {

            return "REQUIRES_REVIEW";
        }

        return subscriptionStatus;
    }

    // ==========================================
    // PURCHASE SNAPSHOT VALIDATION
    // ==========================================

    @Transient
    public boolean hasPurchaseSnapshot() {

        return (isPlatformMembership()
                || isVenueMembership())

                && (isMonthlyMembership()
                || isAnnualMembership())

                && subscriptionPrice != null

                && subscriptionPrice.compareTo(
                BigDecimal.ZERO) > 0

                && purchasedPlanName != null

                && !purchasedPlanName.isBlank()

                && isValidDiscount(
                cinemaDiscountPercentage)

                && isValidDiscount(
                studioDiscountPercentage)

                && isValidDiscount(
                equipmentDiscountPercentage);
    }

    // ==========================================
    // VENUE ELIGIBILITY
    // ==========================================

    public boolean appliesToVenue(Long venueId) {

        if (venueId == null || !isActive()) {
            return false;
        }

        if (isPlatformMembership()) {

            // Platform membership covers all
            // participating platform venues.

            return true;
        }

        return isVenueMembership()

                && venuePlan.appliesToVenue(venueId);
    }

    // ==========================================
    // SERVICE-SPECIFIC MEMBERSHIP DISCOUNTS
    // ==========================================

    public BigDecimal getDiscountForService(
            String serviceType,
            Long venueId) {

        if (!appliesToVenue(venueId)
                || serviceType == null) {

            return BigDecimal.ZERO;
        }

        return switch (serviceType) {

            case "CINEMA" ->
                    cinemaDiscountPercentage;

            case "STUDIO" ->
                    studioDiscountPercentage;

            case "EQUIPMENT" ->
                    equipmentDiscountPercentage;

            default -> BigDecimal.ZERO;
        };
    }

    // ==========================================
    // MEMBERSHIP CREATION
    // ==========================================

    @PrePersist
    private void onCreate() {

        LocalDateTime currentTime =
                LocalDateTime.now();

        if (createdAt == null) {
            createdAt = currentTime;
        }

        updatedAt = currentTime;

        if (subscriptionStatus == null) {
            subscriptionStatus = "PENDING";
        }

        if (autoRenew == null) {
            autoRenew = false;
        }

        if ("PENDING".equals(subscriptionStatus)
                && expiryTime == null) {

            expiryTime =
                    currentTime.plusMinutes(15);
        }

        // All new subscriptions must begin pending.

        if (!"PENDING".equals(subscriptionStatus)) {

            throw new IllegalStateException(
                    "New subscriptions must begin "
                            + "with PENDING status.");
        }

        validateMembership();
    }

    // ==========================================
    // MEMBERSHIP UPDATE
    // ==========================================

    @PreUpdate
    private void onUpdate() {

        updatedAt = LocalDateTime.now();

        validateMembership();
    }

    // ==========================================
    // MEMBERSHIP VALIDATION
    // ==========================================

    private void validateMembership() {

        // Validate customer.

        if (customer == null) {

            throw new IllegalStateException(
                    "A customer is required "
                            + "for a membership subscription.");
        }

        // Exactly one membership type is required.

        if ((platformPlan == null)
                == (venuePlan == null)) {

            throw new IllegalStateException(
                    "Select exactly one membership plan: "
                            + "platform or venue.");
        }

        // Validate membership dates.

        if (startDate == null
                || endDate == null) {

            throw new IllegalStateException(
                    "Membership start and end dates "
                            + "are required.");
        }

        if (!endDate.isAfter(startDate)) {

            throw new IllegalStateException(
                    "Membership end date must be "
                            + "after the start date.");
        }

        // Validate subscription status.

        if (subscriptionStatus == null

                || !Set.of(
                "PENDING",
                "ACTIVE",
                "EXPIRED",
                "CANCELLED"
        ).contains(subscriptionStatus)) {

            throw new IllegalStateException(
                    "Invalid subscription status.");
        }

        // Automatic recurring payments are disabled.

        if (Boolean.TRUE.equals(autoRenew)) {

            throw new IllegalStateException(
                    "Automatic membership renewal "
                            + "is not currently supported.");
        }

        if (autoRenew == null) {
            autoRenew = false;
        }

        // Validate billing cycle.

        if (billingCycle != null

                && !"MONTHLY".equals(billingCycle)

                && !"ANNUAL".equals(billingCycle)) {

            throw new IllegalStateException(
                    "Invalid membership billing cycle.");
        }

        // Validate purchase information for
        // pending and active subscriptions.

        if ("PENDING".equals(subscriptionStatus)

                || "ACTIVE".equals(subscriptionStatus)) {

            if (!hasPurchaseSnapshot()) {

                throw new IllegalStateException(
                        "Complete membership purchase "
                                + "information is required.");
            }

            LocalDate expectedEndDate =
                    startDate.plusMonths(
                            getBillingDurationMonths());

            if (!expectedEndDate.equals(endDate)) {

                throw new IllegalStateException(
                        "Membership dates do not match "
                                + "the selected billing cycle.");
            }
        }

        // Validate purchase price.

        if (subscriptionPrice != null) {

            if (subscriptionPrice.compareTo(
                    BigDecimal.ZERO) <= 0

                    || subscriptionPrice.compareTo(
                    new BigDecimal("99999999.99")) > 0

                    || subscriptionPrice
                    .stripTrailingZeros().scale() > 2) {

                throw new IllegalStateException(
                        "Invalid membership purchase price.");
            }
        }

        // Validate purchased plan name.

        if (purchasedPlanName != null
                && purchasedPlanName.length() > 255) {

            throw new IllegalStateException(
                    "Purchased plan name is too long.");
        }

        // Validate purchased benefits.

        if (purchasedBenefits != null
                && purchasedBenefits.length() > 2000) {

            throw new IllegalStateException(
                    "Purchased benefits cannot "
                            + "exceed 2000 characters.");
        }

        // Validate discount snapshots.

        validateOptionalDiscount(
                cinemaDiscountPercentage,
                "Cinema discount");

        validateOptionalDiscount(
                studioDiscountPercentage,
                "Studio discount");

        validateOptionalDiscount(
                equipmentDiscountPercentage,
                "Equipment discount");

        // Validate pending membership.

        if ("PENDING".equals(subscriptionStatus)) {

            if (expiryTime == null) {

                throw new IllegalStateException(
                        "Pending subscriptions require "
                                + "a payment expiry time.");
            }

            if (activatedAt != null
                    || cancelledAt != null) {

                throw new IllegalStateException(
                        "Pending subscriptions cannot "
                                + "be activated or cancelled.");
            }
        }

        // Validate active membership.

        if ("ACTIVE".equals(subscriptionStatus)) {

            if (activatedAt == null) {

                throw new IllegalStateException(
                        "Active memberships require "
                                + "an activation timestamp.");
            }

            if (cancelledAt != null) {

                throw new IllegalStateException(
                        "Cancelled memberships "
                                + "cannot remain active.");
            }
        }

        // Validate cancellation information.

        if ("CANCELLED".equals(subscriptionStatus)) {

            if (cancelledAt == null) {

                throw new IllegalStateException(
                        "Cancelled memberships require "
                                + "a cancellation timestamp.");
            }

            if (cancellationReason == null
                    || cancellationReason.isBlank()) {

                throw new IllegalStateException(
                        "A membership cancellation "
                                + "reason is required.");
            }
        }

        if (cancellationReason != null
                && cancellationReason.length() > 1000) {

            throw new IllegalStateException(
                    "Cancellation reason cannot "
                            + "exceed 1000 characters.");
        }
    }

    // ==========================================
    // DISCOUNT VALIDATION HELPERS
    // ==========================================

    private boolean isValidDiscount(
            BigDecimal discount) {

        return discount != null

                && discount.compareTo(
                BigDecimal.ZERO) >= 0

                && discount.compareTo(
                BigDecimal.valueOf(100)) <= 0

                && discount.stripTrailingZeros()
                .scale() <= 2;
    }

    private void validateOptionalDiscount(
            BigDecimal discount,
            String fieldName) {

        if (discount != null
                && !isValidDiscount(discount)) {

            throw new IllegalStateException(
                    fieldName
                            + " must be between 0 and 100 percent "
                            + "with at most two decimal places.");
        }
    }
}
