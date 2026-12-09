
package ie.dbs.filmstudiobooking.service;

import ie.dbs.filmstudiobooking.model.Customer;
import ie.dbs.filmstudiobooking.model.PlatformMembershipPlan;
import ie.dbs.filmstudiobooking.model.VenueMembershipPlan;
import ie.dbs.filmstudiobooking.model.Subscription;

import ie.dbs.filmstudiobooking.repository.CustomerRepository;
import ie.dbs.filmstudiobooking.repository.PlatformMembershipPlanRepository;
import ie.dbs.filmstudiobooking.repository.VenueMembershipPlanRepository;
import ie.dbs.filmstudiobooking.repository.SubscriptionRepository;
import ie.dbs.filmstudiobooking.repository.InvoiceRepository;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Propagation;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

@Service
public class MembershipService {

    private final CustomerRepository customerRepository;

    private final PlatformMembershipPlanRepository
            platformMembershipPlanRepository;

    private final VenueMembershipPlanRepository
            venueMembershipPlanRepository;

    private final SubscriptionRepository
            subscriptionRepository;

    private final InvoiceRepository invoiceRepository;

    @PersistenceContext
    private EntityManager entityManager;

    // ==========================================
    // CONSTRUCTOR
    // ==========================================

    public MembershipService(
            CustomerRepository customerRepository,
            PlatformMembershipPlanRepository
                    platformMembershipPlanRepository,
            VenueMembershipPlanRepository
                    venueMembershipPlanRepository,
            SubscriptionRepository subscriptionRepository,
            InvoiceRepository invoiceRepository) {

        this.customerRepository = customerRepository;

        this.platformMembershipPlanRepository =
                platformMembershipPlanRepository;

        this.venueMembershipPlanRepository =
                venueMembershipPlanRepository;

        this.subscriptionRepository =
                subscriptionRepository;

        this.invoiceRepository = invoiceRepository;
    }

    // ==========================================
    // AVAILABLE PLATFORM MEMBERSHIPS
    // ==========================================

    @Transactional(readOnly = true)
    public List<PlatformMembershipPlan>
    getAvailablePlatformPlans() {

        return platformMembershipPlanRepository
                .findPurchasablePlans();
    }

    // ==========================================
    // AVAILABLE VENUE MEMBERSHIPS
    // ==========================================

    @Transactional(readOnly = true)
    public List<VenueMembershipPlan>
    getAvailableVenuePlans() {

        return venueMembershipPlanRepository
                .findPurchasablePlans();
    }

    // ==========================================
    // MEMBERSHIPS BY VENUE
    // ==========================================

    @Transactional(readOnly = true)
    public List<VenueMembershipPlan>
    getAvailableVenuePlansByVenue(Long venueId) {

        validateId(venueId, "Venue");

        return venueMembershipPlanRepository
                .findPurchasablePlansByVenue(venueId);
    }

    // ==========================================
    // PLATFORM PLAN DETAILS
    // ==========================================

    @Transactional(readOnly = true)
    public PlatformMembershipPlan
    getPlatformPlanById(Long planId) {

        validateId(planId, "Platform membership plan");

        PlatformMembershipPlan plan =
                platformMembershipPlanRepository
                        .findByPlanIdAndActiveTrue(planId)
                        .orElseThrow(() ->
                                new IllegalArgumentException(
                                        "Platform membership plan not found."
                                ));

        if (!plan.isPurchasable()) {

            throw new IllegalStateException(
                    "This membership plan is unavailable."
            );
        }

        return plan;
    }

    // ==========================================
    // VENUE PLAN DETAILS
    // ==========================================

    @Transactional(readOnly = true)
    public VenueMembershipPlan
    getVenuePlanById(Long venuePlanId) {

        validateId(venuePlanId, "Venue membership plan");

        VenueMembershipPlan plan =
                venueMembershipPlanRepository
                        .findByVenuePlanIdAndActiveTrue(
                                venuePlanId)
                        .orElseThrow(() ->
                                new IllegalArgumentException(
                                        "Venue membership plan not found."
                                ));

        if (!plan.isPurchasable()) {

            throw new IllegalStateException(
                    "This venue membership is unavailable."
            );
        }

        return plan;
    }

    // ==========================================
    // VALIDATE ID
    // ==========================================

    private void validateId(
            Long id,
            String fieldName) {

        if (id == null || id <= 0) {

            throw new IllegalArgumentException(
                    fieldName + " ID is invalid."
            );
        }
    }

    // ==========================================
    // VALIDATE BILLING CYCLE
    // ==========================================

    public String normalizeBillingCycle(
            String billingCycle) {

        if (billingCycle == null
                || billingCycle.isBlank()) {

            throw new IllegalArgumentException(
                    "Please select a billing cycle."
            );
        }

        String normalized = billingCycle
                .trim()
                .toUpperCase(Locale.ROOT);

        if (!normalized.equals("MONTHLY")
                && !normalized.equals("ANNUAL")) {

            throw new IllegalArgumentException(
                    "Billing cycle must be MONTHLY or ANNUAL."
            );
        }

        return normalized;
    }

    // ==========================================
    // BILLING DURATION
    // ==========================================

    public int getBillingDurationMonths(
            String billingCycle) {

        String normalized =
                normalizeBillingCycle(billingCycle);

        return normalized.equals("ANNUAL") ? 12 : 1;
    }

    // ==========================================
    // VALIDATE PURCHASE PRICE
    // ==========================================

    private void validatePrice(BigDecimal price) {

        if (price == null
                || price.signum() <= 0) {

            throw new IllegalStateException(
                    "Membership price must be greater than zero."
            );
        }

        if (price.compareTo(
                new BigDecimal("99999999.99")) > 0

                || price.stripTrailingZeros().scale() > 2) {

            throw new IllegalStateException(
                    "Membership price is invalid."
            );
        }
    }

    // ==========================================
    // FIND ACTIVE CUSTOMER
    // ==========================================

    @Transactional(readOnly = true)
    public Customer getActiveCustomer(
            Long customerId) {

        validateId(customerId, "Customer");

        return customerRepository
                .findByCustomerIdAndActiveTrue(customerId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Active customer account not found."
                        ));
    }

    // ==========================================
    // LOCK CUSTOMER FOR MEMBERSHIP TRANSACTION
    // ==========================================

    @Transactional(propagation = Propagation.MANDATORY)
    public Customer lockCustomerForMembership(
            Long customerId) {

        validateId(customerId, "Customer");

        Customer customer = customerRepository
                .findByIdForUpdate(customerId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Customer not found."
                        ));

        entityManager.refresh(customer);

        if (!Boolean.TRUE.equals(customer.getActive())) {

            throw new IllegalStateException(
                    "Customer account is inactive."
            );
        }

        return customer;
    }

    // ==========================================
    // VALIDATE PLATFORM MEMBERSHIP OVERLAP
    // ==========================================

    private void validatePlatformOverlap(
            Long customerId,
            LocalDate startDate,
            LocalDate endDate,
            LocalDateTime currentTime,
            Long excludedSubscriptionId) {

        List<Subscription> overlapping =
                subscriptionRepository
                        .findOverlappingPlatformSubscriptions(
                                customerId,
                                startDate,
                                endDate,
                                currentTime
                        );

        boolean conflict = overlapping.stream()
                .anyMatch(subscription ->
                        excludedSubscriptionId == null

                                || !Objects.equals(
                                subscription.getSubscriptionId(),
                                excludedSubscriptionId
                        ));

        if (conflict) {

            throw new IllegalStateException(
                    "You already have an active or pending "
                            + "platform membership overlapping "
                            + "this membership period."
            );
        }
    }

    // ==========================================
    // VALIDATE VENUE MEMBERSHIP OVERLAP
    // ==========================================

    private void validateVenueOverlap(
            Long customerId,
            Long venueId,
            LocalDate startDate,
            LocalDate endDate,
            LocalDateTime currentTime,
            Long excludedSubscriptionId) {

        List<Subscription> overlapping =
                subscriptionRepository
                        .findOverlappingVenueSubscriptions(
                                customerId,
                                venueId,
                                startDate,
                                endDate,
                                currentTime
                        );

        boolean conflict = overlapping.stream()
                .anyMatch(subscription ->
                        excludedSubscriptionId == null

                                || !Objects.equals(
                                subscription.getSubscriptionId(),
                                excludedSubscriptionId
                        ));

        if (conflict) {

            throw new IllegalStateException(
                    "You already have an active or pending "
                            + "membership at this venue overlapping "
                            + "the selected membership period."
            );
        }
    }

    // ==========================================
    // CREATE PLATFORM MEMBERSHIP SUBSCRIPTION
    // ==========================================

    @Transactional
    public Subscription createPlatformSubscription(
            Long customerId,
            Long planId,
            String billingCycle) {

        validateId(planId, "Platform membership plan");

        Customer customer =
                lockCustomerForMembership(customerId);

        String normalizedCycle =
                normalizeBillingCycle(billingCycle);

        PlatformMembershipPlan plan =
                platformMembershipPlanRepository
                        .findByIdForUpdate(planId)
                        .orElseThrow(() ->
                                new IllegalArgumentException(
                                        "Platform membership plan not found."
                                ));

        entityManager.refresh(plan);

        if (!plan.isPurchasable()) {

            throw new IllegalStateException(
                    "This platform membership is unavailable."
            );
        }

        BigDecimal price =
                plan.getPriceForBillingCycle(normalizedCycle);

        validatePrice(price);

        LocalDateTime currentTime =
                LocalDateTime.now();

        LocalDate startDate =
                currentTime.toLocalDate();

        LocalDate endDate = startDate.plusMonths(
                getBillingDurationMonths(normalizedCycle)
        );

        validatePlatformOverlap(
                customerId,
                startDate,
                endDate,
                currentTime,
                null
        );

        Subscription subscription = new Subscription(
                customer,
                plan,
                null,
                startDate,
                endDate,
                normalizedCycle,
                price,
                plan.getPlanName(),
                plan.getBenefits(),
                plan.getCinemaDiscountPercentage(),
                plan.getStudioDiscountPercentage(),
                plan.getEquipmentDiscountPercentage()
        );

        subscription.setSubscriptionStatus("PENDING");

        subscription.setAutoRenew(false);

        subscription.setExpiryTime(
                currentTime.plusMinutes(15)
        );

        return subscriptionRepository
                .saveAndFlush(subscription);
    }

    // ==========================================
    // CREATE VENUE MEMBERSHIP SUBSCRIPTION
    // ==========================================

    @Transactional
    public Subscription createVenueSubscription(
            Long customerId,
            Long venuePlanId,
            String billingCycle) {

        validateId(venuePlanId, "Venue membership plan");

        Customer customer =
                lockCustomerForMembership(customerId);

        String normalizedCycle =
                normalizeBillingCycle(billingCycle);

        VenueMembershipPlan plan =
                venueMembershipPlanRepository
                        .findByIdForUpdate(venuePlanId)
                        .orElseThrow(() ->
                                new IllegalArgumentException(
                                        "Venue membership plan not found."
                                ));

        entityManager.refresh(plan);

        if (!plan.isPurchasable()) {

            throw new IllegalStateException(
                    "This venue membership is unavailable."
            );
        }

        if (plan.getVenue() == null
                || plan.getVenue().getVenueId() == null) {

            throw new IllegalStateException(
                    "Membership venue information is missing."
            );
        }

        Long venueId = plan.getVenue().getVenueId();

        BigDecimal price =
                plan.getPriceForBillingCycle(normalizedCycle);

        validatePrice(price);

        LocalDateTime currentTime =
                LocalDateTime.now();

        LocalDate startDate =
                currentTime.toLocalDate();

        LocalDate endDate = startDate.plusMonths(
                getBillingDurationMonths(normalizedCycle)
        );

        validateVenueOverlap(
                customerId,
                venueId,
                startDate,
                endDate,
                currentTime,
                null
        );

        Subscription subscription = new Subscription(
                customer,
                null,
                plan,
                startDate,
                endDate,
                normalizedCycle,
                price,
                plan.getPlanName(),
                plan.getBenefits(),
                plan.getCinemaDiscountPercentage(),
                plan.getStudioDiscountPercentage(),
                plan.getEquipmentDiscountPercentage()
        );

        subscription.setSubscriptionStatus("PENDING");

        subscription.setAutoRenew(false);

        subscription.setExpiryTime(
                currentTime.plusMinutes(15)
        );

        return subscriptionRepository
                .saveAndFlush(subscription);
    }

    // ==========================================
    // CUSTOMER MEMBERSHIP HISTORY
    // ==========================================

    @Transactional(readOnly = true)
    public List<Subscription>
    getCustomerSubscriptions(Long customerId) {

        validateId(customerId, "Customer");

        return subscriptionRepository
                .findByCustomer_CustomerIdOrderByCreatedAtDesc(
                        customerId
                );
    }

    // ==========================================
    // CUSTOMER SUBSCRIPTION OWNERSHIP
    // ==========================================

    @Transactional(readOnly = true)
    public Subscription getCustomerSubscription(
            Long subscriptionId,
            Long customerId) {

        validateId(subscriptionId, "Subscription");

        validateId(customerId, "Customer");

        return subscriptionRepository
                .findBySubscriptionIdAndCustomer_CustomerId(
                        subscriptionId,
                        customerId
                )
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Membership subscription not found."
                        ));
    }

    // ==========================================
    // CUSTOMER ACTIVE MEMBERSHIP CANDIDATES
    // Payment verification is performed separately.
    // ==========================================

    @Transactional(readOnly = true)
    public List<Subscription>
    getActiveCustomerSubscriptionCandidates(
            Long customerId) {

        validateId(customerId, "Customer");

        return subscriptionRepository
                .findActiveCustomerSubscriptions(
                        customerId,
                        LocalDate.now()
                )
                .stream()
                .filter(Subscription::isActive)
                .toList();
    }

    // ==========================================
    // CUSTOMER PENDING MEMBERSHIPS
    // ==========================================

    @Transactional(readOnly = true)
    public List<Subscription>
    getPendingCustomerSubscriptions(
            Long customerId) {

        validateId(customerId, "Customer");

        return subscriptionRepository
                .findPendingCustomerSubscriptions(
                        customerId,
                        LocalDateTime.now()
                )
                .stream()
                .filter(Subscription::isPaymentWindowOpen)
                .toList();
    }

    // ==========================================
    // CUSTOMER MEMBERSHIP EXPIRY REMINDERS
    // ==========================================

    @Transactional(readOnly = true)
    public List<Subscription>
    getCustomerSubscriptionsExpiringSoon(
            Long customerId,
            int numberOfDays) {

        validateId(customerId, "Customer");

        if (numberOfDays < 1 || numberOfDays > 365) {

            throw new IllegalArgumentException(
                    "Reminder period must be between "
                            + "1 and 365 days."
            );
        }

        LocalDate currentDate = LocalDate.now();

        return subscriptionRepository
                .findCustomerSubscriptionsExpiringSoon(
                        customerId,
                        currentDate,
                        currentDate.plusDays(numberOfDays)
                )
                .stream()
                .filter(Subscription::isActive)
                .toList();
    }

    // ==========================================
    // LOCK CUSTOMER SUBSCRIPTION FOR PAYMENT
    // Lock order: customer, then subscription.
    // ==========================================

    @Transactional(propagation = Propagation.MANDATORY)
    public Subscription lockCustomerSubscriptionForPayment(
            Long subscriptionId,
            Long customerId) {

        validateId(subscriptionId, "Subscription");

        lockCustomerForMembership(customerId);

        getCustomerSubscription(
                subscriptionId,
                customerId
        );

        Subscription subscription =
                subscriptionRepository
                        .findByIdForUpdate(subscriptionId)
                        .orElseThrow(() ->
                                new IllegalArgumentException(
                                        "Membership subscription not found."
                                ));

        entityManager.refresh(subscription);

        if (subscription.getCustomer() == null

                || !Objects.equals(
                subscription.getCustomer().getCustomerId(),
                customerId
        )) {

            throw new IllegalArgumentException(
                    "Membership subscription not found."
            );
        }

        return subscription;
    }

    // ==========================================
    // PREPARE SUBSCRIPTION FOR PAYMENT
    // Does not activate the membership.
    // ==========================================

    @Transactional(propagation = Propagation.MANDATORY)
    public Subscription prepareSubscriptionForPayment(
            Long subscriptionId,
            Long customerId) {

        Subscription subscription =
                lockCustomerSubscriptionForPayment(
                        subscriptionId,
                        customerId
                );

        if (!subscription.isPaymentWindowOpen()) {

            throw new IllegalStateException(
                    "The membership payment window is closed."
            );
        }

        if (!subscription.hasPurchaseSnapshot()) {

            throw new IllegalStateException(
                    "Membership purchase information is incomplete."
            );
        }

        if (invoiceRepository
                .existsBySubscription_SubscriptionId(
                        subscriptionId)) {

            throw new IllegalStateException(
                    "An invoice already exists for this membership."
            );
        }

        validatePrice(
                subscription.getSubscriptionPrice()
        );

        String billingCycle =
                normalizeBillingCycle(
                        subscription.getBillingCycle()
                );

        LocalDateTime currentTime =
                LocalDateTime.now();

        LocalDate startDate =
                currentTime.toLocalDate();

        LocalDate endDate = startDate.plusMonths(
                getBillingDurationMonths(billingCycle)
        );

        if (subscription.isPlatformMembership()) {

            Long planId = subscription
                    .getPlatformPlan()
                    .getPlanId();

            PlatformMembershipPlan plan =
                    platformMembershipPlanRepository
                            .findByIdForUpdate(planId)
                            .orElseThrow(() ->
                                    new IllegalStateException(
                                            "Membership plan no longer exists."
                                    ));

            entityManager.refresh(plan);

            if (!plan.isPurchasable()) {

                throw new IllegalStateException(
                        "This platform membership is unavailable."
                );
            }

            // Validate that the billing option is still offered.
            // Keep the original purchased price.

            plan.getPriceForBillingCycle(billingCycle);

            validatePlatformOverlap(
                    customerId,
                    startDate,
                    endDate,
                    currentTime,
                    subscriptionId
            );

        } else if (subscription.isVenueMembership()) {

            Long venuePlanId = subscription
                    .getVenuePlan()
                    .getVenuePlanId();

            VenueMembershipPlan plan =
                    venueMembershipPlanRepository
                            .findByIdForUpdate(venuePlanId)
                            .orElseThrow(() ->
                                    new IllegalStateException(
                                            "Venue membership plan no longer exists."
                                    ));

            entityManager.refresh(plan);

            if (!plan.isPurchasable()) {

                throw new IllegalStateException(
                        "This venue membership is unavailable."
                );
            }

            plan.getPriceForBillingCycle(billingCycle);

            if (plan.getVenue() == null
                    || plan.getVenue().getVenueId() == null) {

                throw new IllegalStateException(
                        "Membership venue information is missing."
                );
            }

            validateVenueOverlap(
                    customerId,
                    plan.getVenue().getVenueId(),
                    startDate,
                    endDate,
                    currentTime,
                    subscriptionId
            );

        } else {

            throw new IllegalStateException(
                    "Invalid membership type."
            );
        }

        // Recheck expiry after acquiring database locks.

        if (!subscription.isPaymentWindowOpen()) {

            throw new IllegalStateException(
                    "The membership payment window has expired."
            );
        }

        // Membership period starts on the payment date.

        LocalDate paymentDate = LocalDate.now();

        if (!paymentDate.equals(startDate)) {

            throw new IllegalStateException(
                    "The payment date changed during processing. "
                            + "Please try again."
            );
        }

        subscription.setStartDate(startDate);

        subscription.setEndDate(endDate);

        return subscriptionRepository
                .saveAndFlush(subscription);
    }

    // ==========================================
    // CANCEL UNPAID MEMBERSHIP PURCHASE
    // Paid membership cancellation is handled
    // by a separate service.
    // ==========================================

    @Transactional
    public Subscription cancelPendingSubscription(
            Long subscriptionId,
            Long customerId,
            String reason) {

        Subscription subscription =
                lockCustomerSubscriptionForPayment(
                        subscriptionId,
                        customerId
                );

        if (!subscription.isPaymentWindowOpen()) {

            throw new IllegalStateException(
                    "Only valid pending membership purchases "
                            + "can be cancelled here."
            );
        }

        if (invoiceRepository
                .existsBySubscription_SubscriptionId(
                        subscriptionId)) {

            throw new IllegalStateException(
                    "This membership has an invoice "
                            + "and requires payment review."
            );
        }

        String cancellationReason =
                reason == null ? "" : reason.trim();

        if (cancellationReason.isBlank()) {

            cancellationReason =
                    "Cancelled by customer before payment.";
        }

        if (cancellationReason.length() > 1000) {

            throw new IllegalArgumentException(
                    "Cancellation reason is too long."
            );
        }

        subscription.setSubscriptionStatus("CANCELLED");

        subscription.setCancelledAt(
                LocalDateTime.now()
        );

        subscription.setCancellationReason(
                cancellationReason
        );

        subscription.setAutoRenew(false);

        return subscriptionRepository
                .saveAndFlush(subscription);
    }
}
