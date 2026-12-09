
package ie.dbs.filmstudiobooking.service;

import ie.dbs.filmstudiobooking.model.*;
import ie.dbs.filmstudiobooking.repository.*;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.LockModeType;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Objects;

@Service
@Transactional(readOnly = true)
public class MembershipManagementService {

    private static final BigDecimal ZERO =
            new BigDecimal("0.00");

    private static final BigDecimal MAX_PRICE =
            new BigDecimal("99999999.99");

    private static final BigDecimal MAX_DISCOUNT =
            new BigDecimal("99.99");

    private final PlatformMembershipPlanRepository
            platformPlanRepository;

    private final VenueMembershipPlanRepository
            venuePlanRepository;

    private final SubscriptionRepository
            subscriptionRepository;

    private final InvoiceRepository
            invoiceRepository;

    private final PaymentRepository
            paymentRepository;

    private final CancellationRequestRepository
            cancellationRepository;

    private final RefundRequestRepository
            refundRepository;

    private final VenueManagementAccessService
            accessService;

    private final MembershipPaymentService
            membershipPaymentService;

    @PersistenceContext
    private EntityManager entityManager;

    // ==========================================
    // CONSTRUCTOR
    // ==========================================

    public MembershipManagementService(
            PlatformMembershipPlanRepository platformPlanRepository,
            VenueMembershipPlanRepository venuePlanRepository,
            SubscriptionRepository subscriptionRepository,
            InvoiceRepository invoiceRepository,
            PaymentRepository paymentRepository,
            CancellationRequestRepository cancellationRepository,
            RefundRequestRepository refundRepository,
            VenueManagementAccessService accessService,
            MembershipPaymentService membershipPaymentService) {

        this.platformPlanRepository = platformPlanRepository;
        this.venuePlanRepository = venuePlanRepository;
        this.subscriptionRepository = subscriptionRepository;
        this.invoiceRepository = invoiceRepository;
        this.paymentRepository = paymentRepository;
        this.cancellationRepository = cancellationRepository;
        this.refundRepository = refundRepository;
        this.accessService = accessService;
        this.membershipPaymentService = membershipPaymentService;
    }

    // ==========================================
    // PLAN FORM DATA
    // ==========================================

    public record PlanDetails(
            String planName,
            String description,
            String benefits,
            BigDecimal monthlyPrice,
            BigDecimal annualPrice,
            BigDecimal discountPercentage,
            BigDecimal cinemaDiscountPercentage,
            BigDecimal studioDiscountPercentage,
            BigDecimal equipmentDiscountPercentage
    ) {
    }

    // ==========================================
    // DASHBOARD SUMMARY
    // ==========================================

    public record MembershipSummary(
            long totalPlans,
            long activePlans,
            long inactivePlans,
            long totalSubscriptions,
            long activeSubscriptions,
            long pendingSubscriptions,
            long expiredSubscriptions,
            long cancelledSubscriptions,
            long subscriptionsRequiringReview,
            long totalCancellations,
            long pendingRefundRequests,
            long completedRefundRequests,
            long rejectedRefundRequests,
            BigDecimal paidInvoiceAmount,
            BigDecimal completedPaymentAmount,
            BigDecimal completedRefundAmount,
            BigDecimal pendingRefundAmount
    ) {
    }

    // ==========================================
    // ADMINISTRATOR ACCESS
    // ==========================================

    public boolean isAdministrator() {

        return accessService.isAdministrator();
    }

    private void requireAdministrator() {

        if (!accessService.isAdministrator()) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Administrator access is required."
            );
        }
    }

    // ==========================================
    // VALIDATE IDENTIFIER
    // ==========================================

    private void validateId(
            Long id,
            String fieldName) {

        if (id == null || id <= 0) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid " + fieldName + "."
            );
        }
    }

    // ==========================================
    // ACCESSIBLE VENUES
    // ==========================================

    public List<Venue> getAccessibleVenues() {

        return accessService.getAccessibleVenues();
    }

    public Venue getAccessibleVenue(Long venueId) {

        validateId(venueId, "venue");

        return accessService.verifyVenueAccess(
                venueId
        );
    }

    private List<Long> getAccessibleVenueIds() {

        return getAccessibleVenues()
                .stream()
                .map(Venue::getVenueId)
                .filter(Objects::nonNull)
                .toList();
    }

    // ==========================================
    // VALIDATE MEMBERSHIP NAME
    // ==========================================

    private String validatePlanName(String planName) {

        if (planName == null || planName.isBlank()) {

            throw new IllegalArgumentException(
                    "Membership plan name is required."
            );
        }

        String cleanedName = planName.trim();

        if (cleanedName.length() > 255) {

            throw new IllegalArgumentException(
                    "Membership plan name cannot "
                            + "exceed 255 characters."
            );
        }

        return cleanedName;
    }

    // ==========================================
    // VALIDATE OPTIONAL TEXT
    // ==========================================

    private String validateOptionalText(
            String value,
            int maximumLength,
            String fieldName) {

        if (value == null || value.isBlank()) {

            return null;
        }

        String cleanedValue = value.trim();

        if (cleanedValue.length() > maximumLength) {

            throw new IllegalArgumentException(
                    fieldName + " cannot exceed "
                            + maximumLength + " characters."
            );
        }

        return cleanedValue;
    }

    // ==========================================
    // VALIDATE MEMBERSHIP PRICE
    // ==========================================

    private BigDecimal validatePrice(
            BigDecimal price,
            String fieldName,
            boolean required) {

        if (price == null) {

            if (!required) {

                return null;
            }

            throw new IllegalArgumentException(
                    fieldName + " is required."
            );
        }

        if (price.signum() <= 0) {

            throw new IllegalArgumentException(
                    fieldName
                            + " must be greater than zero."
            );
        }

        if (price.compareTo(MAX_PRICE) > 0

                || price.stripTrailingZeros()
                .scale() > 2) {

            throw new IllegalArgumentException(
                    fieldName
                            + " exceeds the supported precision."
            );
        }

        return price.setScale(
                2,
                RoundingMode.UNNECESSARY
        );
    }

    // ==========================================
    // VALIDATE DISCOUNT
    // ==========================================

    private BigDecimal validateDiscount(
            BigDecimal discount,
            BigDecimal defaultValue,
            String fieldName) {

        BigDecimal value = discount == null
                ? defaultValue
                : discount;

        if (value == null) {

            value = ZERO;
        }

        if (value.signum() < 0

                || value.compareTo(MAX_DISCOUNT) > 0

                || value.stripTrailingZeros()
                .scale() > 2) {

            throw new IllegalArgumentException(
                    fieldName
                            + " must be between 0 and 99.99 "
                            + "percent with at most "
                            + "two decimal places."
            );
        }

        return value.setScale(
                2,
                RoundingMode.UNNECESSARY
        );
    }

    // ==========================================
    // VALIDATE COMPLETE PLAN FORM
    // ==========================================

    private PlanDetails validatePlanDetails(
            PlanDetails details) {

        if (details == null) {

            throw new IllegalArgumentException(
                    "Membership plan details are required."
            );
        }

        String planName =
                validatePlanName(details.planName());

        String description =
                validateOptionalText(
                        details.description(),
                        1000,
                        "Description"
                );

        String benefits =
                validateOptionalText(
                        details.benefits(),
                        2000,
                        "Membership benefits"
                );

        BigDecimal monthlyPrice =
                validatePrice(
                        details.monthlyPrice(),
                        "Monthly price",
                        true
                );

        BigDecimal annualPrice =
                validatePrice(
                        details.annualPrice(),
                        "Annual price",
                        false
                );

        BigDecimal generalDiscount =
                validateDiscount(
                        details.discountPercentage(),
                        ZERO,
                        "General discount"
                );

        BigDecimal cinemaDiscount =
                validateDiscount(
                        details.cinemaDiscountPercentage(),
                        generalDiscount,
                        "Cinema discount"
                );

        BigDecimal studioDiscount =
                validateDiscount(
                        details.studioDiscountPercentage(),
                        generalDiscount,
                        "Studio discount"
                );

        BigDecimal equipmentDiscount =
                validateDiscount(
                        details.equipmentDiscountPercentage(),
                        generalDiscount,
                        "Equipment discount"
                );

        return new PlanDetails(
                planName,
                description,
                benefits,
                monthlyPrice,
                annualPrice,
                generalDiscount,
                cinemaDiscount,
                studioDiscount,
                equipmentDiscount
        );
    }

    // ==========================================
    // PLATFORM MEMBERSHIP PLANS
    // ==========================================

    public List<PlatformMembershipPlan>
    getPlatformPlans() {

        requireAdministrator();

        return platformPlanRepository.findAll()
                .stream()
                .sorted((first, second) ->
                        String.CASE_INSENSITIVE_ORDER.compare(
                                first.getPlanName(),
                                second.getPlanName()
                        ))
                .toList();
    }

    public PlatformMembershipPlan getPlatformPlan(
            Long planId) {

        requireAdministrator();

        validateId(planId, "platform membership plan");

        return platformPlanRepository
                .findById(planId)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Platform membership plan "
                                        + "was not found."
                        ));
    }

    // ==========================================
    // VENUE MEMBERSHIP PLANS
    // ==========================================

    public List<VenueMembershipPlan> getVenuePlans() {

        boolean administrator =
                accessService.isAdministrator();

        List<Long> venueIds = administrator
                ? List.of()
                : getAccessibleVenueIds();

        return venuePlanRepository.findAll()
                .stream()
                .filter(plan ->
                        administrator
                                || isAccessibleVenuePlan(
                                plan,
                                venueIds
                        ))
                .sorted((first, second) ->
                        String.CASE_INSENSITIVE_ORDER.compare(
                                first.getPlanName(),
                                second.getPlanName()
                        ))
                .toList();
    }

    private boolean isAccessibleVenuePlan(
            VenueMembershipPlan plan,
            List<Long> venueIds) {

        return plan != null

                && plan.getVenue() != null

                && venueIds.contains(
                plan.getVenue().getVenueId()
        );
    }

    public List<VenueMembershipPlan> getVenuePlansByVenue(
            Long venueId) {

        getAccessibleVenue(venueId);

        return getVenuePlans()
                .stream()
                .filter(plan ->
                        plan.getVenue() != null

                                && Objects.equals(
                                plan.getVenue().getVenueId(),
                                venueId
                        ))
                .toList();
    }

    public VenueMembershipPlan getVenuePlan(
            Long venuePlanId) {

        accessService.isAdministrator();

        validateId(
                venuePlanId,
                "venue membership plan"
        );

        VenueMembershipPlan plan =
                venuePlanRepository
                        .findById(venuePlanId)
                        .orElseThrow(() ->
                                new ResponseStatusException(
                                        HttpStatus.NOT_FOUND,
                                        "Venue membership plan "
                                                + "was not found."
                                ));

        if (plan.getVenue() == null) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Membership venue requires review."
            );
        }

        getAccessibleVenue(
                plan.getVenue().getVenueId()
        );

        return plan;
    }

    // ==========================================
    // DUPLICATE PLATFORM PLAN VALIDATION
    // ==========================================

    private void validateUniquePlatformPlanName(
            String planName,
            Long excludedPlanId) {

        boolean duplicate =
                platformPlanRepository.findAll()
                        .stream()
                        .anyMatch(plan ->

                                !Objects.equals(
                                        plan.getPlanId(),
                                        excludedPlanId
                                )

                                        && plan.getPlanName()
                                        .equalsIgnoreCase(
                                                planName
                                        ));

        if (duplicate) {

            throw new IllegalArgumentException(
                    "A platform membership plan "
                            + "with this name already exists."
            );
        }
    }

    // ==========================================
    // DUPLICATE VENUE PLAN VALIDATION
    // ==========================================

    private void validateUniqueVenuePlanName(
            Long venueId,
            String planName,
            Long excludedPlanId) {

        boolean duplicate =
                venuePlanRepository.findAll()
                        .stream()
                        .anyMatch(plan ->

                                plan.getVenue() != null

                                        && Objects.equals(
                                        plan.getVenue().getVenueId(),
                                        venueId
                                )

                                        && !Objects.equals(
                                        plan.getVenuePlanId(),
                                        excludedPlanId
                                )

                                        && plan.getPlanName()
                                        .equalsIgnoreCase(
                                                planName
                                        ));

        if (duplicate) {

            throw new IllegalArgumentException(
                    "A membership plan with this name "
                            + "already exists for this venue."
            );
        }
    }

    // ==========================================
    // SERIALISE PLATFORM PLAN CHANGES
    // PostgreSQL transaction-level lock
    // ==========================================

    private void lockPlatformPlanManagement() {

        entityManager.createNativeQuery(
                "SELECT pg_advisory_xact_lock(210801, 1)"
        ).getSingleResult();
    }

    // ==========================================
    // LOCK VENUE FOR PLAN MANAGEMENT
    // ==========================================

    private Venue lockVenueForManagement(
            Long venueId) {

        Venue venue =
                getAccessibleVenue(venueId);

        entityManager.refresh(
                venue,
                LockModeType.PESSIMISTIC_WRITE
        );

        // Recheck ownership after locking.

        return getAccessibleVenue(venueId);
    }

    // ==========================================
    // LOCK PLATFORM MEMBERSHIP PLAN
    // ==========================================

    private PlatformMembershipPlan lockPlatformPlan(
            Long planId) {

        PlatformMembershipPlan plan =
                getPlatformPlan(planId);

        entityManager.refresh(
                plan,
                LockModeType.PESSIMISTIC_WRITE
        );

        requireAdministrator();

        return plan;
    }

    // ==========================================
    // LOCK VENUE MEMBERSHIP PLAN
    // ==========================================

    private VenueMembershipPlan lockVenuePlan(
            Long venuePlanId) {

        VenueMembershipPlan plan =
                getVenuePlan(venuePlanId);

        Long venueId =
                plan.getVenue().getVenueId();

        lockVenueForManagement(venueId);

        entityManager.refresh(
                plan,
                LockModeType.PESSIMISTIC_WRITE
        );

        if (plan.getVenue() == null

                || !Objects.equals(
                plan.getVenue().getVenueId(),
                venueId
        )) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "The membership venue has changed."
            );
        }

        getAccessibleVenue(venueId);

        return plan;
    }

    // ==========================================
    // APPLY PLATFORM PLAN DETAILS
    // ==========================================

    private void applyPlatformPlanDetails(
            PlatformMembershipPlan plan,
            PlanDetails details) {

        plan.setPlanName(details.planName());
        plan.setDescription(details.description());
        plan.setBenefits(details.benefits());

        plan.setMonthlyPrice(details.monthlyPrice());
        plan.setAnnualPrice(details.annualPrice());

        plan.setDurationMonths(1);

        plan.setDiscountPercentage(
                details.discountPercentage()
        );

        plan.setCinemaDiscountPercentage(
                details.cinemaDiscountPercentage()
        );

        plan.setStudioDiscountPercentage(
                details.studioDiscountPercentage()
        );

        plan.setEquipmentDiscountPercentage(
                details.equipmentDiscountPercentage()
        );
    }

    // ==========================================
    // APPLY VENUE PLAN DETAILS
    // ==========================================

    private void applyVenuePlanDetails(
            VenueMembershipPlan plan,
            PlanDetails details) {

        plan.setPlanName(details.planName());
        plan.setDescription(details.description());
        plan.setBenefits(details.benefits());

        plan.setMonthlyPrice(details.monthlyPrice());
        plan.setAnnualPrice(details.annualPrice());

        plan.setDurationMonths(1);

        plan.setDiscountPercentage(
                details.discountPercentage()
        );

        plan.setCinemaDiscountPercentage(
                details.cinemaDiscountPercentage()
        );

        plan.setStudioDiscountPercentage(
                details.studioDiscountPercentage()
        );

        plan.setEquipmentDiscountPercentage(
                details.equipmentDiscountPercentage()
        );
    }

    // ==========================================
    // CREATE PLATFORM MEMBERSHIP PLAN
    // ==========================================

    @Transactional
    public PlatformMembershipPlan createPlatformPlan(
            PlanDetails details) {

        requireAdministrator();

        PlanDetails validatedDetails =
                validatePlanDetails(details);

        lockPlatformPlanManagement();

        validateUniquePlatformPlanName(
                validatedDetails.planName(),
                null
        );

        PlatformMembershipPlan plan =
                new PlatformMembershipPlan();

        applyPlatformPlanDetails(
                plan,
                validatedDetails
        );

        // New plans are inactive until published.

        plan.setActive(false);

        return platformPlanRepository
                .saveAndFlush(plan);
    }

    // ==========================================
    // UPDATE PLATFORM MEMBERSHIP PLAN
    // ==========================================

    @Transactional
    public PlatformMembershipPlan updatePlatformPlan(
            Long planId,
            PlanDetails details) {

        requireAdministrator();

        PlanDetails validatedDetails =
                validatePlanDetails(details);

        lockPlatformPlanManagement();

        PlatformMembershipPlan plan =
                lockPlatformPlan(planId);

        validateUniquePlatformPlanName(
                validatedDetails.planName(),
                planId
        );

        applyPlatformPlanDetails(
                plan,
                validatedDetails
        );

        // Existing subscription snapshots
        // are not modified.

        return platformPlanRepository
                .saveAndFlush(plan);
    }

    // ==========================================
    // CREATE VENUE MEMBERSHIP PLAN
    // ==========================================

    @Transactional
    public VenueMembershipPlan createVenuePlan(
            Long venueId,
            PlanDetails details) {

        Venue venue =
                lockVenueForManagement(venueId);

        PlanDetails validatedDetails =
                validatePlanDetails(details);

        validateUniqueVenuePlanName(
                venueId,
                validatedDetails.planName(),
                null
        );

        VenueMembershipPlan plan =
                new VenueMembershipPlan();

        plan.setVenue(venue);

        applyVenuePlanDetails(
                plan,
                validatedDetails
        );

        plan.setActive(false);

        return venuePlanRepository
                .saveAndFlush(plan);
    }

    // ==========================================
    // UPDATE VENUE MEMBERSHIP PLAN
    // ==========================================

    @Transactional
    public VenueMembershipPlan updateVenuePlan(
            Long venuePlanId,
            PlanDetails details) {

        VenueMembershipPlan plan =
                lockVenuePlan(venuePlanId);

        PlanDetails validatedDetails =
                validatePlanDetails(details);

        Long venueId =
                plan.getVenue().getVenueId();

        validateUniqueVenuePlanName(
                venueId,
                validatedDetails.planName(),
                venuePlanId
        );

        applyVenuePlanDetails(
                plan,
                validatedDetails
        );

        // The associated venue cannot be changed.

        return venuePlanRepository
                .saveAndFlush(plan);
    }

    // ==========================================
    // PLATFORM PLAN FORM DETAILS
    // ==========================================

    public PlanDetails getPlatformPlanDetails(
            Long planId) {

        PlatformMembershipPlan plan =
                getPlatformPlan(planId);

        return new PlanDetails(
                plan.getPlanName(),
                plan.getDescription(),
                plan.getBenefits(),
                plan.getMonthlyPrice(),
                plan.getAnnualPrice(),
                plan.getDiscountPercentage(),
                plan.getCinemaDiscountPercentage(),
                plan.getStudioDiscountPercentage(),
                plan.getEquipmentDiscountPercentage()
        );
    }

    // ==========================================
    // VENUE PLAN FORM DETAILS
    // ==========================================

    public PlanDetails getVenuePlanDetails(
            Long venuePlanId) {

        VenueMembershipPlan plan =
                getVenuePlan(venuePlanId);

        return new PlanDetails(
                plan.getPlanName(),
                plan.getDescription(),
                plan.getBenefits(),
                plan.getMonthlyPrice(),
                plan.getAnnualPrice(),
                plan.getDiscountPercentage(),
                plan.getCinemaDiscountPercentage(),
                plan.getStudioDiscountPercentage(),
                plan.getEquipmentDiscountPercentage()
        );
    }

    // ==========================================
    // ACTIVATE OR DEACTIVATE PLATFORM PLAN
    // ==========================================

    @Transactional
    public PlatformMembershipPlan setPlatformPlanActive(
            Long planId,
            boolean active) {

        requireAdministrator();

        lockPlatformPlanManagement();

        PlatformMembershipPlan plan =
                lockPlatformPlan(planId);

        if (active) {

            validatePlanDetails(
                    getPlatformPlanDetails(planId)
            );

            validateUniquePlatformPlanName(
                    plan.getPlanName(),
                    planId
            );

            if (!Integer.valueOf(1).equals(
                    plan.getDurationMonths())) {

                throw new IllegalStateException(
                        "The plan must support "
                                + "monthly membership."
                );
            }
        }

        plan.setActive(active);

        if (active && !plan.isPurchasable()) {

            throw new IllegalStateException(
                    "The membership plan is not purchasable."
            );
        }

        return platformPlanRepository
                .saveAndFlush(plan);
    }

    // ==========================================
    // ACTIVATE OR DEACTIVATE VENUE PLAN
    // ==========================================

    @Transactional
    public VenueMembershipPlan setVenuePlanActive(
            Long venuePlanId,
            boolean active) {

        VenueMembershipPlan plan =
                lockVenuePlan(venuePlanId);

        if (active) {

            validatePlanDetails(
                    getVenuePlanDetails(venuePlanId)
            );

            validateUniqueVenuePlanName(
                    plan.getVenue().getVenueId(),
                    plan.getPlanName(),
                    venuePlanId
            );

            if (!Integer.valueOf(1).equals(
                    plan.getDurationMonths())) {

                throw new IllegalStateException(
                        "The plan must support "
                                + "monthly membership."
                );
            }
        }

        plan.setActive(active);

        if (active && !plan.isPurchasable()) {

            throw new IllegalStateException(
                    "The venue membership plan "
                            + "is not purchasable."
            );
        }

        return venuePlanRepository
                .saveAndFlush(plan);
    }

    // ==========================================
    // PLATFORM PLAN STATUS HELPERS
    // ==========================================

    @Transactional
    public PlatformMembershipPlan activatePlatformPlan(
            Long planId) {

        return setPlatformPlanActive(
                planId,
                true
        );
    }

    @Transactional
    public PlatformMembershipPlan deactivatePlatformPlan(
            Long planId) {

        return setPlatformPlanActive(
                planId,
                false
        );
    }

    // ==========================================
    // VENUE PLAN STATUS HELPERS
    // ==========================================

    @Transactional
    public VenueMembershipPlan activateVenuePlan(
            Long venuePlanId) {

        return setVenuePlanActive(
                venuePlanId,
                true
        );
    }

    @Transactional
    public VenueMembershipPlan deactivateVenuePlan(
            Long venuePlanId) {

        return setVenuePlanActive(
                venuePlanId,
                false
        );
    }

    // ==========================================
    // SUBSCRIPTION ACCESS VALIDATION
    // ==========================================

    private boolean isAccessibleSubscription(
            Subscription subscription,
            boolean administrator,
            List<Long> venueIds) {

        if (subscription == null) {

            return false;
        }

        if (administrator) {

            return true;
        }

        if (!subscription.isVenueMembership()) {

            return false;
        }

        Venue venue =
                subscription.getMembershipVenue();

        return venue != null

                && venueIds.contains(
                venue.getVenueId()
        );
    }

    // ==========================================
    // ALL ACCESSIBLE SUBSCRIPTIONS
    // ==========================================

    public List<Subscription> getSubscriptions() {

        boolean administrator =
                accessService.isAdministrator();

        List<Long> venueIds = administrator
                ? List.of()
                : getAccessibleVenueIds();

        return subscriptionRepository.findAll()
                .stream()
                .filter(subscription ->
                        isAccessibleSubscription(
                                subscription,
                                administrator,
                                venueIds
                        ))
                .sorted((first, second) ->
                        second.getSubscriptionId()
                                .compareTo(
                                        first.getSubscriptionId()
                                ))
                .toList();
    }

    // ==========================================
    // SINGLE SUBSCRIPTION
    // ==========================================

    public Subscription getSubscription(
            Long subscriptionId) {

        boolean administrator =
                accessService.isAdministrator();

        validateId(
                subscriptionId,
                "membership subscription"
        );

        Subscription subscription =
                subscriptionRepository
                        .findById(subscriptionId)
                        .orElseThrow(() ->
                                new ResponseStatusException(
                                        HttpStatus.NOT_FOUND,
                                        "Membership subscription "
                                                + "was not found."
                                ));

        if (!isAccessibleSubscription(
                subscription,
                administrator,
                administrator
                        ? List.of()
                        : getAccessibleVenueIds()
        )) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You cannot access this membership."
            );
        }

        return subscription;
    }

    // ==========================================
    // EFFECTIVE SUBSCRIPTION STATUS
    // ==========================================

    private String resolveSubscriptionStatus(
            Subscription subscription) {

        String status =
                subscription.getEffectiveStatus();

        if ("ACTIVE".equals(status)

                && !membershipPaymentService
                .isVerifiedActiveMembership(
                        subscription
                )) {

            return "REQUIRES_REVIEW";
        }

        return status == null
                ? "UNKNOWN"
                : status;
    }

    public String getSubscriptionStatus(
            Long subscriptionId) {

        return resolveSubscriptionStatus(
                getSubscription(subscriptionId)
        );
    }

    // ==========================================
    // SUBSCRIPTIONS BY STATUS
    // ==========================================

    public List<Subscription> getSubscriptionsByStatus(
            String status) {

        List<Subscription> subscriptions =
                getSubscriptions();

        if (status == null

                || status.isBlank()

                || "ALL".equalsIgnoreCase(status)) {

            return subscriptions;
        }

        String selectedStatus = status.trim();

        return subscriptions
                .stream()
                .filter(subscription ->
                        selectedStatus.equalsIgnoreCase(
                                resolveSubscriptionStatus(
                                        subscription
                                )
                        ))
                .toList();
    }

    // ==========================================
    // PLATFORM SUBSCRIPTIONS
    // ==========================================

    public List<Subscription>
    getPlatformSubscriptions() {

        requireAdministrator();

        return getSubscriptions()
                .stream()
                .filter(Subscription::isPlatformMembership)
                .toList();
    }

    public List<Subscription>
    getSubscriptionsByPlatformPlan(Long planId) {

        getPlatformPlan(planId);

        return getPlatformSubscriptions()
                .stream()
                .filter(subscription ->
                        Objects.equals(
                                subscription.getPlatformPlan()
                                        .getPlanId(),
                                planId
                        ))
                .toList();
    }

    // ==========================================
    // VENUE SUBSCRIPTIONS
    // ==========================================

    public List<Subscription> getVenueSubscriptions() {

        return getSubscriptions()
                .stream()
                .filter(Subscription::isVenueMembership)
                .toList();
    }

    public List<Subscription> getSubscriptionsByVenue(
            Long venueId) {

        getAccessibleVenue(venueId);

        return getVenueSubscriptions()
                .stream()
                .filter(subscription ->
                        subscription.getMembershipVenue()
                                != null

                                && Objects.equals(
                                subscription.getMembershipVenue()
                                        .getVenueId(),
                                venueId
                        ))
                .toList();
    }

    public List<Subscription>
    getSubscriptionsByVenuePlan(Long venuePlanId) {

        getVenuePlan(venuePlanId);

        return getVenueSubscriptions()
                .stream()
                .filter(subscription ->
                        Objects.equals(
                                subscription.getVenuePlan()
                                        .getVenuePlanId(),
                                venuePlanId
                        ))
                .toList();
    }

    // ==========================================
    // SUBSCRIPTION COUNTS
    // ==========================================

    public long getPlatformPlanSubscriberCount(
            Long planId) {

        return getSubscriptionsByPlatformPlan(
                planId
        ).size();
    }

    public long getVenuePlanSubscriberCount(
            Long venuePlanId) {

        return getSubscriptionsByVenuePlan(
                venuePlanId
        ).size();
    }

    public long getActivePlatformPlanSubscriberCount(
            Long planId) {

        return getSubscriptionsByPlatformPlan(planId)
                .stream()
                .filter(subscription ->
                        "ACTIVE".equals(
                                resolveSubscriptionStatus(
                                        subscription
                                )
                        ))
                .count();
    }

    public long getActiveVenuePlanSubscriberCount(
            Long venuePlanId) {

        return getSubscriptionsByVenuePlan(venuePlanId)
                .stream()
                .filter(subscription ->
                        "ACTIVE".equals(
                                resolveSubscriptionStatus(
                                        subscription
                                )
                        ))
                .count();
    }

    // ==========================================
    // ACCESSIBLE SUBSCRIPTION IDENTIFIERS
    // ==========================================

    private List<Long> getAccessibleSubscriptionIds() {

        return getSubscriptions()
                .stream()
                .map(Subscription::getSubscriptionId)
                .filter(Objects::nonNull)
                .toList();
    }

    // ==========================================
    // MEMBERSHIP INVOICES
    // ==========================================

    public List<Invoice> getMembershipInvoices() {

        List<Long> subscriptionIds =
                getAccessibleSubscriptionIds();

        return invoiceRepository.findAll()
                .stream()
                .filter(Invoice::isMembershipSubscriptionInvoice)
                .filter(invoice ->
                        subscriptionIds.contains(
                                invoice.getSubscription()
                                        .getSubscriptionId()
                        ))
                .toList();
    }

    public List<Invoice> getSubscriptionInvoices(
            Long subscriptionId) {

        getSubscription(subscriptionId);

        return getMembershipInvoices()
                .stream()
                .filter(invoice ->
                        Objects.equals(
                                invoice.getSubscription()
                                        .getSubscriptionId(),
                                subscriptionId
                        ))
                .toList();
    }

    // ==========================================
    // MEMBERSHIP PAYMENTS
    // ==========================================

    public List<Payment> getMembershipPayments() {

        List<Long> invoiceIds =
                getMembershipInvoices()
                        .stream()
                        .map(Invoice::getInvoiceId)
                        .toList();

        return paymentRepository.findAll()
                .stream()
                .filter(payment ->
                        payment.getInvoice() != null

                                && invoiceIds.contains(
                                payment.getInvoice()
                                        .getInvoiceId()
                        ))
                .toList();
    }

    public List<Payment> getSubscriptionPayments(
            Long subscriptionId) {

        getSubscription(subscriptionId);

        return getMembershipPayments()
                .stream()
                .filter(payment ->
                        Objects.equals(
                                payment.getInvoice()
                                        .getSubscription()
                                        .getSubscriptionId(),
                                subscriptionId
                        ))
                .toList();
    }

    // ==========================================
    // MEMBERSHIP CANCELLATIONS
    // ==========================================

    public List<CancellationRequest>
    getMembershipCancellations() {

        List<Long> subscriptionIds =
                getAccessibleSubscriptionIds();

        return cancellationRepository.findAll()
                .stream()
                .filter(
                        CancellationRequest
                                ::isMembershipSubscriptionCancellation
                )
                .filter(cancellation ->
                        subscriptionIds.contains(
                                cancellation.getSubscription()
                                        .getSubscriptionId()
                        ))
                .toList();
    }

    public List<CancellationRequest>
    getSubscriptionCancellations(Long subscriptionId) {

        getSubscription(subscriptionId);

        return getMembershipCancellations()
                .stream()
                .filter(cancellation ->
                        Objects.equals(
                                cancellation.getSubscription()
                                        .getSubscriptionId(),
                                subscriptionId
                        ))
                .toList();
    }

    // ==========================================
    // MEMBERSHIP REFUND RECORD VALIDATION
    // ==========================================

    private boolean isMatchingMembershipRefund(
            RefundRequest refund) {

        if (refund == null

                || refund.getCancellationRequest() == null

                || !refund.getCancellationRequest()
                .isMembershipSubscriptionCancellation()

                || refund.getPayment() == null

                || refund.getPayment().getInvoice() == null

                || !refund.getPayment().getInvoice()
                .isMembershipSubscriptionInvoice()) {

            return false;
        }

        Long cancelledSubscriptionId =
                refund.getCancellationRequest()
                        .getSubscription()
                        .getSubscriptionId();

        Long paidSubscriptionId =
                refund.getPayment()
                        .getInvoice()
                        .getSubscription()
                        .getSubscriptionId();

        return cancelledSubscriptionId != null

                && Objects.equals(
                cancelledSubscriptionId,
                paidSubscriptionId
        );
    }

    // ==========================================
    // MEMBERSHIP REFUNDS
    // ==========================================

    public List<RefundRequest> getMembershipRefunds() {

        List<Long> subscriptionIds =
                getAccessibleSubscriptionIds();

        return refundRepository.findAll()
                .stream()
                .filter(this::isMatchingMembershipRefund)
                .filter(refund ->
                        subscriptionIds.contains(
                                refund.getCancellationRequest()
                                        .getSubscription()
                                        .getSubscriptionId()
                        ))
                .toList();
    }

    public List<RefundRequest> getSubscriptionRefunds(
            Long subscriptionId) {

        getSubscription(subscriptionId);

        return getMembershipRefunds()
                .stream()
                .filter(refund ->
                        Objects.equals(
                                refund.getCancellationRequest()
                                        .getSubscription()
                                        .getSubscriptionId(),
                                subscriptionId
                        ))
                .toList();
    }

    // ==========================================
    // REFUNDS BY STATUS
    // ==========================================

    public List<RefundRequest> getRefundsByStatus(
            String status) {

        List<RefundRequest> refunds =
                getMembershipRefunds();

        if (status == null

                || status.isBlank()

                || "ALL".equalsIgnoreCase(status)) {

            return refunds;
        }

        return refunds
                .stream()
                .filter(refund ->
                        status.trim().equalsIgnoreCase(
                                refund.getRefundStatus()
                        ))
                .toList();
    }

    public List<RefundRequest> getPendingRefunds() {

        return getRefundsByStatus("PENDING");
    }

    public List<RefundRequest> getCompletedRefunds() {

        return getRefundsByStatus("COMPLETED");
    }

    public List<RefundRequest> getRejectedRefunds() {

        return getRefundsByStatus("REJECTED");
    }

    // ==========================================
    // SINGLE REFUND REQUEST
    // ==========================================

    public RefundRequest getRefundRequest(
            Long refundId) {

        accessService.isAdministrator();

        validateId(refundId, "refund request");

        RefundRequest refund =
                refundRepository.findById(refundId)
                        .orElseThrow(() ->
                                new ResponseStatusException(
                                        HttpStatus.NOT_FOUND,
                                        "Refund request was not found."
                                ));

        if (!isMatchingMembershipRefund(refund)) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Invalid membership refund record."
            );
        }

        getSubscription(
                refund.getCancellationRequest()
                        .getSubscription()
                        .getSubscriptionId()
        );

        return refund;
    }

    // ==========================================
    // FINANCIAL AMOUNT VALIDATION
    // ==========================================

    private boolean isPositiveAmount(
            BigDecimal amount) {

        return amount != null

                && amount.signum() > 0

                && amount.compareTo(MAX_PRICE) <= 0

                && amount.stripTrailingZeros()
                .scale() <= 2;
    }

    // ==========================================
    // PAID INVOICE TOTAL
    // ==========================================

    private BigDecimal calculatePaidInvoiceAmount(
            List<Invoice> invoices) {

        return invoices
                .stream()
                .filter(invoice ->
                        "PAID".equals(
                                invoice.getPaymentStatus()
                        ))
                .map(Invoice::getTotalAmount)
                .filter(this::isPositiveAmount)
                .reduce(ZERO, BigDecimal::add);
    }

    // ==========================================
    // COMPLETED PAYMENT TOTAL
    // ==========================================

    private BigDecimal calculateCompletedPaymentAmount(
            List<Payment> payments) {

        return payments
                .stream()
                .filter(payment ->
                        "COMPLETED".equals(
                                payment.getPaymentStatus()
                        ))
                .filter(payment ->
                        payment.getInvoice() != null

                                && "PAID".equals(
                                payment.getInvoice()
                                        .getPaymentStatus()
                        ))
                .map(Payment::getAmount)
                .filter(this::isPositiveAmount)
                .reduce(ZERO, BigDecimal::add);
    }

    // ==========================================
    // COMPLETED REFUND TOTAL
    // ==========================================

    private BigDecimal calculateCompletedRefundAmount(
            List<RefundRequest> refunds) {

        return refunds
                .stream()
                .filter(this::isMatchingMembershipRefund)
                .filter(refund ->
                        "COMPLETED".equals(
                                refund.getRefundStatus()
                        ))
                .filter(refund ->
                        refund.getProcessedDate() != null)
                .filter(refund ->
                        "APPROVED".equals(
                                refund.getCancellationRequest()
                                        .getStatus()
                        ))
                .filter(refund ->
                        "REFUNDED".equals(
                                refund.getPayment()
                                        .getPaymentStatus()
                        ))
                .filter(refund ->
                        "REFUNDED".equals(
                                refund.getPayment()
                                        .getInvoice()
                                        .getPaymentStatus()
                        ))
                .filter(refund ->
                        isPositiveAmount(
                                refund.getPayment().getAmount()
                        )

                                && isPositiveAmount(
                                refund.getRefundAmount()
                        )

                                && refund.getRefundAmount()
                                .compareTo(
                                        refund.getPayment()
                                                .getAmount()
                                ) == 0)
                .map(RefundRequest::getRefundAmount)
                .reduce(ZERO, BigDecimal::add);
    }

    // ==========================================
    // PENDING REFUND TOTAL
    // ==========================================

    private BigDecimal calculatePendingRefundAmount(
            List<RefundRequest> refunds) {

        return refunds
                .stream()
                .filter(this::isMatchingMembershipRefund)
                .filter(refund ->
                        "PENDING".equals(
                                refund.getRefundStatus()
                        ))
                .filter(refund ->
                        refund.getProcessedDate() == null)
                .filter(refund ->
                        "APPROVED".equals(
                                refund.getCancellationRequest()
                                        .getStatus()
                        ))
                .filter(refund ->
                        "COMPLETED".equals(
                                refund.getPayment()
                                        .getPaymentStatus()
                        ))
                .filter(refund ->
                        "PAID".equals(
                                refund.getPayment()
                                        .getInvoice()
                                        .getPaymentStatus()
                        ))
                .filter(refund ->
                        isPositiveAmount(
                                refund.getRefundAmount()
                        )

                                && isPositiveAmount(
                                refund.getPayment().getAmount()
                        )

                                && refund.getRefundAmount()
                                .compareTo(
                                        refund.getPayment()
                                                .getAmount()
                                ) == 0)
                .map(RefundRequest::getRefundAmount)
                .reduce(ZERO, BigDecimal::add);
    }

    // ==========================================
    // FINANCIAL SUMMARY METHODS
    // ==========================================

    public BigDecimal getPaidInvoiceAmount() {

        return calculatePaidInvoiceAmount(
                getMembershipInvoices()
        );
    }

    public BigDecimal getCompletedPaymentAmount() {

        return calculateCompletedPaymentAmount(
                getMembershipPayments()
        );
    }

    public BigDecimal getCompletedRefundAmount() {

        return calculateCompletedRefundAmount(
                getMembershipRefunds()
        );
    }

    public BigDecimal getPendingRefundAmount() {

        return calculatePendingRefundAmount(
                getMembershipRefunds()
        );
    }

    // ==========================================
    // VENUE FINANCIAL SUMMARY
    // ==========================================

    public BigDecimal getVenuePaidInvoiceAmount(
            Long venueId) {

        List<Long> subscriptionIds =
                getSubscriptionsByVenue(venueId)
                        .stream()
                        .map(Subscription::getSubscriptionId)
                        .toList();

        List<Invoice> invoices =
                getMembershipInvoices()
                        .stream()
                        .filter(invoice ->
                                subscriptionIds.contains(
                                        invoice.getSubscription()
                                                .getSubscriptionId()
                                ))
                        .toList();

        return calculatePaidInvoiceAmount(invoices);
    }

    // ==========================================
    // PLATFORM FINANCIAL SUMMARY
    // ==========================================

    public BigDecimal getPlatformPaidInvoiceAmount() {

        requireAdministrator();

        return calculatePaidInvoiceAmount(
                getMembershipInvoices()
                        .stream()
                        .filter(invoice ->
                                invoice.getSubscription()
                                        .isPlatformMembership()
                        )
                        .toList()
        );
    }

    // ==========================================
    // MANAGEMENT DASHBOARD SUMMARY
    // ==========================================

    public MembershipSummary getDashboardSummary() {

        boolean administrator =
                accessService.isAdministrator();

        List<PlatformMembershipPlan> platformPlans =
                administrator

                        ? getPlatformPlans()

                        : List.of();

        List<VenueMembershipPlan> venuePlans =
                getVenuePlans();

        List<Subscription> subscriptions =
                getSubscriptions();

        List<Invoice> invoices =
                getMembershipInvoices();

        List<Payment> payments =
                getMembershipPayments();

        List<CancellationRequest> cancellations =
                getMembershipCancellations();

        List<RefundRequest> refunds =
                getMembershipRefunds();

        // ======================================
        // MEMBERSHIP PLAN COUNTS
        // ======================================

        long totalPlans =
                platformPlans.size()
                        + venuePlans.size();

        long activePlatformPlans =
                platformPlans.stream()
                        .filter(plan ->
                                Boolean.TRUE.equals(
                                        plan.getActive()
                                ))
                        .count();

        long activeVenuePlans =
                venuePlans.stream()
                        .filter(plan ->
                                Boolean.TRUE.equals(
                                        plan.getActive()
                                ))
                        .count();

        long activePlans =
                activePlatformPlans
                        + activeVenuePlans;

        long inactivePlans =
                totalPlans - activePlans;

        // ======================================
        // SUBSCRIPTION STATUS COUNTS
        // ======================================

        long activeSubscriptions = 0;
        long pendingSubscriptions = 0;
        long expiredSubscriptions = 0;
        long cancelledSubscriptions = 0;
        long subscriptionsRequiringReview = 0;

        for (Subscription subscription
                : subscriptions) {

            String status =
                    resolveSubscriptionStatus(
                            subscription
                    );

            switch (status) {

                case "ACTIVE" ->
                        activeSubscriptions++;

                case "PENDING" ->
                        pendingSubscriptions++;

                case "EXPIRED" ->
                        expiredSubscriptions++;

                case "CANCELLED" ->
                        cancelledSubscriptions++;

                default ->
                        subscriptionsRequiringReview++;
            }
        }

        // ======================================
        // REFUND REQUEST COUNTS
        // ======================================

        long pendingRefundRequests =
                refunds.stream()
                        .filter(refund ->
                                "PENDING".equals(
                                        refund.getRefundStatus()
                                ))
                        .count();

        long completedRefundRequests =
                refunds.stream()
                        .filter(refund ->
                                "COMPLETED".equals(
                                        refund.getRefundStatus()
                                ))
                        .count();

        long rejectedRefundRequests =
                refunds.stream()
                        .filter(refund ->
                                "REJECTED".equals(
                                        refund.getRefundStatus()
                                ))
                        .count();

        // ======================================
        // RETURN DASHBOARD SUMMARY
        // ======================================

        return new MembershipSummary(
                totalPlans,
                activePlans,
                inactivePlans,
                subscriptions.size(),
                activeSubscriptions,
                pendingSubscriptions,
                expiredSubscriptions,
                cancelledSubscriptions,
                subscriptionsRequiringReview,
                cancellations.size(),
                pendingRefundRequests,
                completedRefundRequests,
                rejectedRefundRequests,
                calculatePaidInvoiceAmount(invoices),
                calculateCompletedPaymentAmount(payments),
                calculateCompletedRefundAmount(refunds),
                calculatePendingRefundAmount(refunds)
        );
    }
}
