
package ie.dbs.filmstudiobooking.service;

import ie.dbs.filmstudiobooking.model.Subscription;

import ie.dbs.filmstudiobooking.repository.SubscriptionRepository;
import ie.dbs.filmstudiobooking.repository.CustomerRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

@Service
public class MembershipDiscountService {

    private static final BigDecimal ZERO =
            new BigDecimal("0.00");

    private static final BigDecimal ONE_HUNDRED =
            new BigDecimal("100.00");

    private static final BigDecimal MAX_AMOUNT =
            new BigDecimal("99999999.99");

    private final SubscriptionRepository
            subscriptionRepository;

    private final CustomerRepository
            customerRepository;

    private final MembershipPaymentService
            membershipPaymentService;

    // ==========================================
    // CONSTRUCTOR
    // ==========================================

    public MembershipDiscountService(
            SubscriptionRepository subscriptionRepository,
            CustomerRepository customerRepository,
            MembershipPaymentService membershipPaymentService) {

        this.subscriptionRepository =
                subscriptionRepository;

        this.customerRepository =
                customerRepository;

        this.membershipPaymentService =
                membershipPaymentService;
    }

    // ==========================================
    // SUPPORTED SERVICE TYPES
    // ==========================================

    public enum ServiceType {

        CINEMA,
        STUDIO,
        EQUIPMENT
    }

    // ==========================================
    // MEMBERSHIP DISCOUNT RESULT
    // ==========================================

    public record DiscountResult(

            BigDecimal originalAmount,

            BigDecimal discountPercentage,

            BigDecimal discountAmount,

            BigDecimal finalAmount,

            Long subscriptionId,

            String membershipName,

            String membershipType,

            String serviceType

    ) {

        public boolean hasDiscount() {

            return discountAmount != null

                    && discountAmount.signum() > 0;
        }

        public boolean isPlatformMembership() {

            return "PLATFORM".equals(
                    membershipType
            );
        }

        public boolean isVenueMembership() {

            return "VENUE".equals(
                    membershipType
            );
        }
    }

    // ==========================================
    // VALIDATE SERVICE TYPE
    // ==========================================

    public ServiceType normalizeServiceType(
            String serviceType) {

        if (serviceType == null
                || serviceType.isBlank()) {

            throw new IllegalArgumentException(
                    "Service type is required."
            );
        }

        String normalized = serviceType
                .trim()
                .toUpperCase(Locale.ROOT);

        try {

            return ServiceType.valueOf(normalized);

        } catch (IllegalArgumentException exception) {

            throw new IllegalArgumentException(
                    "Service type must be CINEMA, "
                            + "STUDIO or EQUIPMENT."
            );
        }
    }

    // ==========================================
    // VALIDATE ORIGINAL AMOUNT
    // ==========================================

    private BigDecimal validateOriginalAmount(
            BigDecimal originalAmount) {

        if (originalAmount == null

                || originalAmount.signum() < 0

                || originalAmount.compareTo(
                MAX_AMOUNT) > 0

                || originalAmount.stripTrailingZeros()
                .scale() > 2) {

            throw new IllegalArgumentException(
                    "Invalid original booking amount."
            );
        }

        return originalAmount.setScale(
                2,
                RoundingMode.UNNECESSARY
        );
    }

    // ==========================================
    // VALIDATE DISCOUNT PERCENTAGE
    // ==========================================

    private boolean isValidDiscountPercentage(
            BigDecimal percentage) {

        return percentage != null

                && percentage.signum() >= 0

                && percentage.compareTo(
                ONE_HUNDRED) <= 0

                && percentage.stripTrailingZeros()
                .scale() <= 2;
    }

    // ==========================================
    // CHECK CUSTOMER ACCOUNT
    // ==========================================

    private boolean isActiveCustomer(
            Long customerId) {

        return customerId != null

                && customerId > 0

                && customerRepository
                .existsByCustomerIdAndActiveTrue(
                        customerId
                );
    }

    // ==========================================
    // VALIDATE VENUE ID
    // ==========================================

    private void validateVenueId(Long venueId) {

        if (venueId == null || venueId <= 0) {

            throw new IllegalArgumentException(
                    "A valid venue ID is required."
            );
        }
    }

    // ==========================================
    // CREATE RESULT WITHOUT MEMBERSHIP DISCOUNT
    // ==========================================

    private DiscountResult createNoDiscountResult(
            BigDecimal originalAmount,
            ServiceType serviceType) {

        return new DiscountResult(

                originalAmount,

                ZERO,

                ZERO,

                originalAmount,

                null,

                null,

                "NONE",

                serviceType.name()
        );
    }

    // ==========================================
    // FIND VERIFIED ACTIVE MEMBERSHIPS
    // ==========================================

    @Transactional(readOnly = true)
    public List<Subscription>
    getEligibleMemberships(
            Long customerId,
            Long venueId) {

        validateVenueId(venueId);

        if (!isActiveCustomer(customerId)) {

            return List.of();
        }

        List<Subscription> candidates =
                subscriptionRepository
                        .findEligibleMembershipCandidates(
                                customerId,
                                venueId,
                                LocalDate.now()
                        );

        List<Subscription> eligible =
                new ArrayList<>();

        for (Subscription subscription : candidates) {

            if (subscription == null

                    || subscription.getCustomer() == null

                    || !Objects.equals(
                    subscription.getCustomer()
                            .getCustomerId(),
                    customerId)) {

                continue;
            }

            // Membership must be active and
            // within its valid subscription period.

            if (!subscription.isActive()) {

                continue;
            }

            // Platform membership applies across venues.
            // Venue membership applies to its own venue.

            if (!subscription.appliesToVenue(
                    venueId)) {

                continue;
            }

            // Purchased price and benefits must exist.

            if (!subscription.hasPurchaseSnapshot()) {

                continue;
            }

            // Verify paid invoice and completed payment.

            if (!membershipPaymentService
                    .isVerifiedActiveMembership(
                            subscription
                    )) {

                continue;
            }

            eligible.add(subscription);
        }

        return List.copyOf(eligible);
    }

    // ==========================================
    // GET PURCHASED SERVICE DISCOUNT
    // CORRECTED METHOD
    // ==========================================

    private BigDecimal getServiceDiscount(
            Subscription subscription,
            ServiceType serviceType) {

        if (subscription == null
                || serviceType == null) {

            return ZERO;
        }

        // Retrieve the purchased discount directly
        // from the subscription snapshot.

        BigDecimal percentage = switch (serviceType) {

            case CINEMA ->
                    subscription
                            .getCinemaDiscountPercentage();

            case STUDIO ->
                    subscription
                            .getStudioDiscountPercentage();

            case EQUIPMENT ->
                    subscription
                            .getEquipmentDiscountPercentage();
        };

        if (!isValidDiscountPercentage(
                percentage)) {

            return ZERO;
        }

        return percentage.setScale(
                2,
                RoundingMode.UNNECESSARY
        );
    }

    // ==========================================
    // SELECT BEST MEMBERSHIP
    // ==========================================

    private Subscription selectBestMembership(
            List<Subscription> memberships,
            ServiceType serviceType) {

        Subscription bestMembership = null;

        BigDecimal bestPercentage = ZERO;

        for (Subscription membership : memberships) {

            BigDecimal percentage =
                    getServiceDiscount(
                            membership,
                            serviceType
                    );

            if (percentage.signum() <= 0) {

                continue;
            }

            int comparison =
                    percentage.compareTo(
                            bestPercentage
                    );

            if (comparison > 0) {

                bestMembership = membership;

                bestPercentage = percentage;

            } else if (comparison == 0

                    && bestMembership != null) {

                // If discounts are equal,
                // prefer platform membership.

                if (membership.isPlatformMembership()

                        && !bestMembership
                        .isPlatformMembership()) {

                    bestMembership = membership;

                } else if (
                        membership.isPlatformMembership()
                                == bestMembership
                                .isPlatformMembership()) {

                    // Deterministic tie-breaker.

                    Long currentId =
                            membership.getSubscriptionId();

                    Long bestId =
                            bestMembership.getSubscriptionId();

                    if (currentId != null

                            && bestId != null

                            && currentId < bestId) {

                        bestMembership = membership;
                    }
                }
            }
        }

        return bestMembership;
    }

    // ==========================================
    // CALCULATE BEST MEMBERSHIP DISCOUNT
    // ==========================================

    @Transactional(readOnly = true)
    public DiscountResult calculateDiscount(
            Long customerId,
            Long venueId,
            String serviceType,
            BigDecimal originalAmount) {

        ServiceType normalizedServiceType =
                normalizeServiceType(serviceType);

        BigDecimal validatedAmount =
                validateOriginalAmount(originalAmount);

        validateVenueId(venueId);

        // Guest customers receive no
        // membership discount.

        if (customerId == null

                || validatedAmount.signum() == 0) {

            return createNoDiscountResult(
                    validatedAmount,
                    normalizedServiceType
            );
        }

        List<Subscription> eligibleMemberships =
                getEligibleMemberships(
                        customerId,
                        venueId
                );

        if (eligibleMemberships.isEmpty()) {

            return createNoDiscountResult(
                    validatedAmount,
                    normalizedServiceType
            );
        }

        Subscription bestMembership =
                selectBestMembership(
                        eligibleMemberships,
                        normalizedServiceType
                );

        if (bestMembership == null) {

            return createNoDiscountResult(
                    validatedAmount,
                    normalizedServiceType
            );
        }

        BigDecimal discountPercentage =
                getServiceDiscount(
                        bestMembership,
                        normalizedServiceType
                );

        BigDecimal discountAmount =
                validatedAmount
                        .multiply(discountPercentage)
                        .divide(
                                ONE_HUNDRED,
                                2,
                                RoundingMode.HALF_UP
                        );

        // Ensure the discount cannot exceed
        // the original booking amount.

        if (discountAmount.compareTo(
                validatedAmount) > 0) {

            discountAmount = validatedAmount;
        }

        if (discountAmount.signum() == 0) {

            return createNoDiscountResult(
                    validatedAmount,
                    normalizedServiceType
            );
        }

        BigDecimal finalAmount =
                validatedAmount
                        .subtract(discountAmount)
                        .setScale(
                                2,
                                RoundingMode.UNNECESSARY
                        );

        return new DiscountResult(

                validatedAmount,

                discountPercentage,

                discountAmount,

                finalAmount,

                bestMembership.getSubscriptionId(),

                bestMembership.getMembershipName(),

                bestMembership.getMembershipType(),

                normalizedServiceType.name()
        );
    }

    // ==========================================
    // CINEMA BOOKING DISCOUNT
    // ==========================================

    @Transactional(readOnly = true)
    public DiscountResult calculateCinemaDiscount(
            Long customerId,
            Long venueId,
            BigDecimal originalAmount) {

        return calculateDiscount(

                customerId,

                venueId,

                "CINEMA",

                originalAmount
        );
    }

    // ==========================================
    // STUDIO RENTAL DISCOUNT
    // ==========================================

    @Transactional(readOnly = true)
    public DiscountResult calculateStudioDiscount(
            Long customerId,
            Long venueId,
            BigDecimal originalAmount) {

        return calculateDiscount(

                customerId,

                venueId,

                "STUDIO",

                originalAmount
        );
    }

    // ==========================================
    // EQUIPMENT RENTAL DISCOUNT
    // ==========================================

    @Transactional(readOnly = true)
    public DiscountResult calculateEquipmentDiscount(
            Long customerId,
            Long venueId,
            BigDecimal originalAmount) {

        return calculateDiscount(

                customerId,

                venueId,

                "EQUIPMENT",

                originalAmount
        );
    }

    // ==========================================
    // GET BEST DISCOUNT PERCENTAGE
    // ==========================================

    @Transactional(readOnly = true)
    public BigDecimal getBestDiscountPercentage(
            Long customerId,
            Long venueId,
            String serviceType) {

        ServiceType normalizedServiceType =
                normalizeServiceType(serviceType);

        List<Subscription> memberships =
                getEligibleMemberships(
                        customerId,
                        venueId
                );

        Subscription bestMembership =
                selectBestMembership(
                        memberships,
                        normalizedServiceType
                );

        return bestMembership == null

                ? ZERO

                : getServiceDiscount(
                bestMembership,
                normalizedServiceType
        );
    }

    // ==========================================
    // CHECK WHETHER MEMBERSHIP DISCOUNT EXISTS
    // ==========================================

    @Transactional(readOnly = true)
    public boolean hasEligibleDiscount(
            Long customerId,
            Long venueId,
            String serviceType) {

        return getBestDiscountPercentage(
                customerId,
                venueId,
                serviceType
        ).signum() > 0;
    }
}
