
package ie.dbs.filmstudiobooking;

import ie.dbs.filmstudiobooking.model.Customer;
import ie.dbs.filmstudiobooking.model.Subscription;
import ie.dbs.filmstudiobooking.model.PlatformMembershipPlan;
import ie.dbs.filmstudiobooking.model.VenueMembershipPlan;

import ie.dbs.filmstudiobooking.service.CustomerAccountService;
import ie.dbs.filmstudiobooking.service.MembershipService;
import ie.dbs.filmstudiobooking.service.MembershipPaymentService;
import ie.dbs.filmstudiobooking.service.MembershipCancellationService;

import ie.dbs.filmstudiobooking.repository.VenueRepository;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.LinkedHashMap;
import java.util.Locale;

@Controller
@RequestMapping("/memberships")
public class MembershipController {

    private final MembershipService membershipService;

    private final MembershipPaymentService
            membershipPaymentService;

    private final MembershipCancellationService
            membershipCancellationService;

    private final CustomerAccountService
            customerAccountService;

    private final VenueRepository venueRepository;

    // ==========================================
    // CONSTRUCTOR
    // ==========================================

    public MembershipController(
            MembershipService membershipService,
            MembershipPaymentService membershipPaymentService,
            MembershipCancellationService membershipCancellationService,
            CustomerAccountService customerAccountService,
            VenueRepository venueRepository) {

        this.membershipService =
                membershipService;

        this.membershipPaymentService =
                membershipPaymentService;

        this.membershipCancellationService =
                membershipCancellationService;

        this.customerAccountService =
                customerAccountService;

        this.venueRepository =
                venueRepository;
    }

    // ==========================================
    // AUTHENTICATED CUSTOMER VALIDATION
    // ==========================================

    private boolean isAuthenticatedCustomer(
            Authentication authentication) {

        if (authentication == null

                || !authentication.isAuthenticated()) {

            return false;
        }

        return authentication.getAuthorities()
                .stream()
                .anyMatch(authority ->
                        "ROLE_CUSTOMER".equals(
                                authority.getAuthority()
                        ));
    }

    // ==========================================
    // GET AUTHENTICATED CUSTOMER
    // ==========================================

    private Customer getAuthenticatedCustomer(
            Authentication authentication) {

        if (!isAuthenticatedCustomer(authentication)) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "A registered customer account is required."
            );
        }

        Customer customer;

        try {

            customer = customerAccountService
                    .findCustomerByEmail(
                            authentication.getName()
                    );

        } catch (UsernameNotFoundException exception) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Customer account is unavailable."
            );
        }

        if (customer == null

                || customer.getCustomerId() == null

                || !customer.isRegistered()

                || !"CUSTOMER".equals(
                customer.getRole())) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Invalid customer account."
            );
        }

        return customer;
    }

    // ==========================================
    // COMMON MEMBERSHIP MODEL ATTRIBUTES
    // ==========================================

    private void addCommonAttributes(
            Model model,
            Authentication authentication) {

        model.addAttribute(
                "membershipPage",
                true
        );

        model.addAttribute(
                "membershipCustomer",
                isAuthenticatedCustomer(authentication)
        );

        model.addAttribute(
                "currentDate",
                LocalDate.now()
        );

        model.addAttribute(
                "currentTime",
                LocalDateTime.now()
        );
    }

    // ==========================================
    // VALIDATE MEMBERSHIP TYPE
    // ==========================================

    private String normalizeMembershipType(
            String membershipType) {

        if (membershipType == null
                || membershipType.isBlank()) {

            throw new IllegalArgumentException(
                    "Please select a membership type."
            );
        }

        String normalized =
                membershipType.trim()
                        .toUpperCase(Locale.ROOT);

        if (!"PLATFORM".equals(normalized)

                && !"VENUE".equals(normalized)) {

            throw new IllegalArgumentException(
                    "Invalid membership type."
            );
        }

        return normalized;
    }

    // ==========================================
    // VALIDATE BILLING CYCLE
    // ==========================================

    private String normalizeBillingCycle(
            String billingCycle) {

        if (billingCycle == null
                || billingCycle.isBlank()) {

            throw new IllegalArgumentException(
                    "Please select a billing cycle."
            );
        }

        String normalized =
                billingCycle.trim()
                        .toUpperCase(Locale.ROOT);

        if (!"MONTHLY".equals(normalized)

                && !"ANNUAL".equals(normalized)) {

            throw new IllegalArgumentException(
                    "Billing cycle must be monthly or annual."
            );
        }

        return normalized;
    }

    // ==========================================
    // VALIDATE PLAN ID
    // ==========================================

    private void validatePlanId(Long planId) {

        if (planId == null || planId <= 0) {

            throw new IllegalArgumentException(
                    "Invalid membership plan."
            );
        }
    }

    // ==========================================
    // MEMBERSHIP HOMEPAGE
    // ==========================================

    @GetMapping
    @Transactional(readOnly = true)
    public String showMemberships(
            Model model,
            Authentication authentication) {

        addCommonAttributes(
                model,
                authentication
        );

        List<PlatformMembershipPlan> platformPlans =
                membershipService
                        .getAvailablePlatformPlans();

        List<VenueMembershipPlan> venuePlans =
                membershipService
                        .getAvailableVenuePlans();

        model.addAttribute(
                "platformPlans",
                platformPlans
        );

        model.addAttribute(
                "venuePlans",
                venuePlans
        );

        model.addAttribute(
                "totalPlatformPlans",
                platformPlans.size()
        );

        model.addAttribute(
                "totalVenuePlans",
                venuePlans.size()
        );

        model.addAttribute(
                "venues",
                venueRepository.findAllByOrderByNameAsc()
        );

        model.addAttribute(
                "selectedMembershipType",
                "ALL"
        );

        model.addAttribute(
                "selectedVenueId",
                null
        );

        return "memberships";
    }

    // ==========================================
    // PLATFORM MEMBERSHIP PLANS
    // ==========================================

    @GetMapping("/platform")
    @Transactional(readOnly = true)
    public String showPlatformMemberships(
            Model model,
            Authentication authentication) {

        addCommonAttributes(
                model,
                authentication
        );

        List<PlatformMembershipPlan> platformPlans =
                membershipService
                        .getAvailablePlatformPlans();

        model.addAttribute(
                "platformPlans",
                platformPlans
        );

        model.addAttribute(
                "venuePlans",
                List.of()
        );

        model.addAttribute(
                "totalPlatformPlans",
                platformPlans.size()
        );

        model.addAttribute(
                "totalVenuePlans",
                0
        );

        model.addAttribute(
                "venues",
                venueRepository.findAllByOrderByNameAsc()
        );

        model.addAttribute(
                "selectedMembershipType",
                "PLATFORM"
        );

        model.addAttribute(
                "selectedVenueId",
                null
        );

        return "memberships";
    }

    // ==========================================
    // VENUE MEMBERSHIP PLANS
    // ==========================================

    @GetMapping("/venue")
    @Transactional(readOnly = true)
    public String showVenueMemberships(

            @RequestParam(required = false)
            Long venueId,

            Model model,

            Authentication authentication) {

        addCommonAttributes(
                model,
                authentication
        );

        List<VenueMembershipPlan> venuePlans;

        if (venueId != null && venueId > 0) {

            if (!venueRepository.existsById(venueId)) {

                throw new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Venue not found."
                );
            }

            venuePlans =
                    membershipService
                            .getAvailableVenuePlansByVenue(
                                    venueId
                            );

        } else {

            venuePlans =
                    membershipService
                            .getAvailableVenuePlans();
        }

        model.addAttribute(
                "platformPlans",
                List.of()
        );

        model.addAttribute(
                "venuePlans",
                venuePlans
        );

        model.addAttribute(
                "totalPlatformPlans",
                0
        );

        model.addAttribute(
                "totalVenuePlans",
                venuePlans.size()
        );

        model.addAttribute(
                "venues",
                venueRepository.findAllByOrderByNameAsc()
        );

        model.addAttribute(
                "selectedMembershipType",
                "VENUE"
        );

        model.addAttribute(
                "selectedVenueId",
                venueId
        );

        return "memberships";
    }

    // ==========================================
    // PLATFORM MEMBERSHIP DETAILS
    // ==========================================

    @GetMapping("/platform/{planId}")
    @Transactional(readOnly = true)
    public String showPlatformPlanDetails(

            @PathVariable Long planId,

            Model model,

            Authentication authentication) {

        validatePlanId(planId);

        PlatformMembershipPlan plan =
                membershipService
                        .getPlatformPlanById(planId);

        addCommonAttributes(
                model,
                authentication
        );

        model.addAttribute(
                "plan",
                plan
        );

        model.addAttribute(
                "planId",
                plan.getPlanId()
        );

        model.addAttribute(
                "membershipType",
                "PLATFORM"
        );

        model.addAttribute(
                "platformMembership",
                true
        );

        model.addAttribute(
                "venueMembership",
                false
        );

        model.addAttribute(
                "monthlyAvailable",
                Integer.valueOf(1)
                        .equals(plan.getDurationMonths())
        );

        model.addAttribute(
                "annualAvailable",
                plan.isAnnualMembershipAvailable()
        );

        model.addAttribute(
                "annualSavings",
                plan.getAnnualSavings()
        );

        return "membership-details";
    }

    // ==========================================
    // VENUE MEMBERSHIP DETAILS
    // ==========================================

    @GetMapping("/venue/{planId}")
    @Transactional(readOnly = true)
    public String showVenuePlanDetails(

            @PathVariable Long planId,

            Model model,

            Authentication authentication) {

        validatePlanId(planId);

        VenueMembershipPlan plan =
                membershipService
                        .getVenuePlanById(planId);

        addCommonAttributes(
                model,
                authentication
        );

        model.addAttribute(
                "plan",
                plan
        );

        model.addAttribute(
                "planId",
                plan.getVenuePlanId()
        );

        model.addAttribute(
                "venue",
                plan.getVenue()
        );

        model.addAttribute(
                "membershipType",
                "VENUE"
        );

        model.addAttribute(
                "platformMembership",
                false
        );

        model.addAttribute(
                "venueMembership",
                true
        );

        model.addAttribute(
                "monthlyAvailable",
                Integer.valueOf(1)
                        .equals(plan.getDurationMonths())
        );

        model.addAttribute(
                "annualAvailable",
                plan.isAnnualMembershipAvailable()
        );

        model.addAttribute(
                "annualSavings",
                plan.getAnnualSavings()
        );

        return "membership-details";
    }

    // ==========================================
    // MEMBERSHIP CHECKOUT
    // ==========================================

    @GetMapping("/checkout")
    @Transactional(readOnly = true)
    public String showMembershipCheckout(

            @RequestParam String membershipType,

            @RequestParam Long planId,

            @RequestParam String billingCycle,

            Authentication authentication,

            Model model,

            RedirectAttributes redirectAttributes) {

        Customer customer =
                getAuthenticatedCustomer(authentication);

        try {

            validatePlanId(planId);

            String type =
                    normalizeMembershipType(
                            membershipType
                    );

            String cycle =
                    normalizeBillingCycle(
                            billingCycle
                    );

            BigDecimal price;

            String planName;

            String benefits;

            if ("PLATFORM".equals(type)) {

                PlatformMembershipPlan plan =
                        membershipService
                                .getPlatformPlanById(
                                        planId
                                );

                price =
                        plan.getPriceForBillingCycle(
                                cycle
                        );

                planName =
                        plan.getPlanName();

                benefits =
                        plan.getBenefits();

                model.addAttribute(
                        "plan",
                        plan
                );

            } else {

                VenueMembershipPlan plan =
                        membershipService
                                .getVenuePlanById(
                                        planId
                                );

                price =
                        plan.getPriceForBillingCycle(
                                cycle
                        );

                planName =
                        plan.getPlanName();

                benefits =
                        plan.getBenefits();

                model.addAttribute(
                        "plan",
                        plan
                );

                model.addAttribute(
                        "venue",
                        plan.getVenue()
                );
            }

            if (price == null
                    || price.signum() <= 0) {

                throw new IllegalArgumentException(
                        "Invalid membership price."
                );
            }

            LocalDate startDate =
                    LocalDate.now();

            LocalDate endDate =
                    "MONTHLY".equals(cycle)

                            ? startDate.plusMonths(1)

                            : startDate.plusMonths(12);

            addCommonAttributes(
                    model,
                    authentication
            );

            model.addAttribute(
                    "customer",
                    customer
            );

            model.addAttribute(
                    "planId",
                    planId
            );

            model.addAttribute(
                    "membershipType",
                    type
            );

            model.addAttribute(
                    "billingCycle",
                    cycle
            );

            model.addAttribute(
                    "planName",
                    planName
            );

            model.addAttribute(
                    "benefits",
                    benefits
            );

            model.addAttribute(
                    "membershipPrice",
                    price
            );

            model.addAttribute(
                    "startDate",
                    startDate
            );

            model.addAttribute(
                    "endDate",
                    endDate
            );

            model.addAttribute(
                    "autoRenew",
                    false
            );

            model.addAttribute(
                    "paymentWindowMinutes",
                    15
            );

            return "membership-checkout";

        } catch (IllegalArgumentException
                 | IllegalStateException exception) {

            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    exception.getMessage()
            );

            return "redirect:/memberships";
        }
    }

    // ==========================================
    // CREATE MEMBERSHIP SUBSCRIPTION
    // ==========================================

    @PostMapping("/subscribe")
    public String subscribe(

            @RequestParam String membershipType,

            @RequestParam Long planId,

            @RequestParam String billingCycle,

            @RequestParam(defaultValue = "false")
            boolean acceptTerms,

            Authentication authentication,

            RedirectAttributes redirectAttributes) {

        Customer customer =
                getAuthenticatedCustomer(authentication);

        try {

            if (!acceptTerms) {

                throw new IllegalArgumentException(
                        "Please accept the membership terms."
                );
            }

            validatePlanId(planId);

            String type =
                    normalizeMembershipType(
                            membershipType
                    );

            String cycle =
                    normalizeBillingCycle(
                            billingCycle
                    );

            Subscription subscription;

            // Customer ID is retrieved from the
            // authenticated account, never the form.

            Long customerId =
                    customer.getCustomerId();

            if ("PLATFORM".equals(type)) {

                subscription =
                        membershipService
                                .createPlatformSubscription(
                                        customerId,
                                        planId,
                                        cycle
                                );

            } else {

                subscription =
                        membershipService
                                .createVenueSubscription(
                                        customerId,
                                        planId,
                                        cycle
                                );
            }

            redirectAttributes.addFlashAttribute(
                    "successMessage",
                    "Membership reservation created. "
                            + "Please complete your payment."
            );

            return "redirect:/memberships/payment/"
                    + subscription.getSubscriptionId();

        } catch (IllegalArgumentException
                 | IllegalStateException exception) {

            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    exception.getMessage()
            );

            return "redirect:/memberships";
        }
    }

    // ==========================================
    // CUSTOMER MEMBERSHIP DASHBOARD
    // ==========================================

    @GetMapping("/my-memberships")
    @Transactional(readOnly = true)
    public String showMyMemberships(

            @RequestParam(defaultValue = "ALL")
            String status,

            Authentication authentication,

            Model model) {

        Customer customer =
                getAuthenticatedCustomer(authentication);

        Long customerId =
                customer.getCustomerId();

        List<Subscription> subscriptions =
                membershipService
                        .getCustomerSubscriptions(
                                customerId
                        );

        List<Subscription> activeSubscriptions =
                new ArrayList<>();

        List<Subscription> pendingSubscriptions =
                new ArrayList<>();

        List<Subscription> expiredSubscriptions =
                new ArrayList<>();

        List<Subscription> cancelledSubscriptions =
                new ArrayList<>();

        List<Subscription> reviewSubscriptions =
                new ArrayList<>();

        List<Subscription> expiringSoonSubscriptions =
                new ArrayList<>();

        Map<Long, String> effectiveStatuses =
                new LinkedHashMap<>();

        Map<Long, Boolean> paymentAvailability =
                new LinkedHashMap<>();

        Map<Long, Boolean> cancellationAvailability =
                new LinkedHashMap<>();

        Map<Long, Boolean> invoiceAvailability =
                new LinkedHashMap<>();

        Map<Long, Boolean> refundReviewAvailability =
                new LinkedHashMap<>();

        BigDecimal totalVerifiedActiveValue =
                new BigDecimal("0.00");

        LocalDate reminderDate =
                LocalDate.now().plusDays(7);

        for (Subscription subscription : subscriptions) {

            Long subscriptionId =
                    subscription.getSubscriptionId();

            String effectiveStatus =
                    subscription.getEffectiveStatus();

            // Active memberships must have
            // verified completed payments.

            if ("ACTIVE".equals(effectiveStatus)

                    && !membershipPaymentService
                    .isVerifiedActiveMembership(
                            subscription
                    )) {

                effectiveStatus =
                        "REQUIRES_REVIEW";
            }

            effectiveStatuses.put(
                    subscriptionId,
                    effectiveStatus
            );

            switch (effectiveStatus) {

                case "ACTIVE" -> {

                    activeSubscriptions.add(
                            subscription
                    );

                    totalVerifiedActiveValue =
                            totalVerifiedActiveValue.add(
                                    subscription
                                            .getSubscriptionPrice()
                            );

                    if (subscription.getEndDate() != null

                            && !subscription.getEndDate()
                            .isAfter(reminderDate)) {

                        expiringSoonSubscriptions.add(
                                subscription
                        );
                    }
                }

                case "PENDING" ->
                        pendingSubscriptions.add(
                                subscription
                        );

                case "EXPIRED" ->
                        expiredSubscriptions.add(
                                subscription
                        );

                case "CANCELLED" ->
                        cancelledSubscriptions.add(
                                subscription
                        );

                default ->
                        reviewSubscriptions.add(
                                subscription
                        );
            }

            boolean canPay =
                    "PENDING".equals(effectiveStatus)

                            && membershipPaymentService
                            .isPaymentAvailable(
                                    subscription
                            );

            paymentAvailability.put(
                    subscriptionId,
                    canPay
            );

            boolean hasInvoice =
                    membershipCancellationService
                            .findMembershipInvoice(
                                    subscriptionId,
                                    customerId
                            )
                            .isPresent();

            invoiceAvailability.put(
                    subscriptionId,
                    hasInvoice
            );

            boolean canCancel =

                    ("ACTIVE".equals(effectiveStatus)

                            || "PENDING".equals(
                            effectiveStatus))

                            && membershipCancellationService
                            .isCancellationEligible(
                                    subscriptionId,
                                    customerId
                            );

            cancellationAvailability.put(
                    subscriptionId,
                    canCancel
            );

            boolean pendingRefundReview =
                    membershipCancellationService
                            .hasPendingRefundReview(
                                    subscriptionId,
                                    customerId
                            );

            refundReviewAvailability.put(
                    subscriptionId,
                    pendingRefundReview
            );
        }

        // ==========================================
        // FILTER MEMBERSHIP HISTORY
        // ==========================================

        String selectedStatus =
                status == null

                        ? "ALL"

                        : status.trim()
                        .toUpperCase(Locale.ROOT);

        List<Subscription> filteredSubscriptions;

        switch (selectedStatus) {

            case "ACTIVE" ->
                    filteredSubscriptions =
                            activeSubscriptions;

            case "PENDING" ->
                    filteredSubscriptions =
                            pendingSubscriptions;

            case "EXPIRED" ->
                    filteredSubscriptions =
                            expiredSubscriptions;

            case "CANCELLED" ->
                    filteredSubscriptions =
                            cancelledSubscriptions;

            case "EXPIRING_SOON" ->
                    filteredSubscriptions =
                            expiringSoonSubscriptions;

            case "REQUIRES_REVIEW" ->
                    filteredSubscriptions =
                            reviewSubscriptions;

            default -> {

                selectedStatus = "ALL";

                filteredSubscriptions =
                        subscriptions;
            }
        }

        long activePlatformMemberships =
                activeSubscriptions.stream()
                        .filter(
                                Subscription::isPlatformMembership
                        )
                        .count();

        long activeVenueMemberships =
                activeSubscriptions.stream()
                        .filter(
                                Subscription::isVenueMembership
                        )
                        .count();

        // ==========================================
        // DASHBOARD MODEL ATTRIBUTES
        // ==========================================

        addCommonAttributes(
                model,
                authentication
        );

        model.addAttribute(
                "customer",
                customer
        );

        model.addAttribute(
                "subscriptions",
                filteredSubscriptions
        );

        model.addAttribute(
                "allSubscriptions",
                subscriptions
        );

        model.addAttribute(
                "activeSubscriptions",
                activeSubscriptions
        );

        model.addAttribute(
                "pendingSubscriptions",
                pendingSubscriptions
        );

        model.addAttribute(
                "expiredSubscriptions",
                expiredSubscriptions
        );

        model.addAttribute(
                "cancelledSubscriptions",
                cancelledSubscriptions
        );

        model.addAttribute(
                "reviewSubscriptions",
                reviewSubscriptions
        );

        model.addAttribute(
                "expiringSoonSubscriptions",
                expiringSoonSubscriptions
        );

        model.addAttribute(
                "totalMemberships",
                subscriptions.size()
        );

        model.addAttribute(
                "totalActiveMemberships",
                activeSubscriptions.size()
        );

        model.addAttribute(
                "totalPendingMemberships",
                pendingSubscriptions.size()
        );

        model.addAttribute(
                "totalExpiredMemberships",
                expiredSubscriptions.size()
        );

        model.addAttribute(
                "totalCancelledMemberships",
                cancelledSubscriptions.size()
        );

        model.addAttribute(
                "totalReviewMemberships",
                reviewSubscriptions.size()
        );

        model.addAttribute(
                "totalExpiringSoonMemberships",
                expiringSoonSubscriptions.size()
        );

        model.addAttribute(
                "activePlatformMemberships",
                activePlatformMemberships
        );

        model.addAttribute(
                "activeVenueMemberships",
                activeVenueMemberships
        );

        model.addAttribute(
                "totalVerifiedActiveValue",
                totalVerifiedActiveValue
        );

        model.addAttribute(
                "effectiveStatuses",
                effectiveStatuses
        );

        model.addAttribute(
                "paymentAvailability",
                paymentAvailability
        );

        model.addAttribute(
                "cancellationAvailability",
                cancellationAvailability
        );

        model.addAttribute(
                "invoiceAvailability",
                invoiceAvailability
        );

        model.addAttribute(
                "refundReviewAvailability",
                refundReviewAvailability
        );

        model.addAttribute(
                "selectedStatus",
                selectedStatus
        );

        return "my-memberships";
    }

    // ==========================================
    // CUSTOMER MEMBERSHIP DETAILS
    // ==========================================

    @GetMapping("/subscription/{subscriptionId}")
    @Transactional(readOnly = true)
    public String showSubscriptionDetails(

            @PathVariable Long subscriptionId,

            Authentication authentication,

            Model model) {

        Customer customer =
                getAuthenticatedCustomer(authentication);

        Long customerId =
                customer.getCustomerId();

        Subscription subscription =
                membershipService
                        .getCustomerSubscription(
                                subscriptionId,
                                customerId
                        );

        boolean verifiedActive =
                membershipPaymentService
                        .isVerifiedActiveMembership(
                                subscription
                        );

        String effectiveStatus =
                subscription.getEffectiveStatus();

        if ("ACTIVE".equals(effectiveStatus)

                && !verifiedActive) {

            effectiveStatus =
                    "REQUIRES_REVIEW";
        }

        addCommonAttributes(
                model,
                authentication
        );

        model.addAttribute(
                "customer",
                customer
        );

        model.addAttribute(
                "subscription",
                subscription
        );

        model.addAttribute(
                "effectiveStatus",
                effectiveStatus
        );

        model.addAttribute(
                "verifiedActive",
                verifiedActive
        );

        model.addAttribute(
                "paymentAvailable",
                "PENDING".equals(effectiveStatus)

                        && membershipPaymentService
                        .isPaymentAvailable(subscription)
        );

        model.addAttribute(
                "cancellationAvailable",
                membershipCancellationService
                        .isCancellationEligible(
                                subscriptionId,
                                customerId
                        )
        );

        model.addAttribute(
                "invoiceAvailable",
                membershipCancellationService
                        .findMembershipInvoice(
                                subscriptionId,
                                customerId
                        )
                        .isPresent()
        );

        model.addAttribute(
                "pendingRefundReview",
                membershipCancellationService
                        .hasPendingRefundReview(
                                subscriptionId,
                                customerId
                        )
        );

        model.addAttribute(
                "platformMembership",
                subscription.isPlatformMembership()
        );

        model.addAttribute(
                "venueMembership",
                subscription.isVenueMembership()
        );

        return "membership-subscription-details";
    }
}
