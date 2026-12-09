
package ie.dbs.filmstudiobooking;

import ie.dbs.filmstudiobooking.model.Customer;
import ie.dbs.filmstudiobooking.model.Subscription;
import ie.dbs.filmstudiobooking.model.Invoice;
import ie.dbs.filmstudiobooking.model.CancellationRequest;
import ie.dbs.filmstudiobooking.model.RefundRequest;

import ie.dbs.filmstudiobooking.service.CustomerAccountService;
import ie.dbs.filmstudiobooking.service.MembershipService;
import ie.dbs.filmstudiobooking.service.MembershipCancellationService;
import ie.dbs.filmstudiobooking.service.MembershipPaymentService;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;

import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

@Controller
@RequestMapping("/memberships/cancellation")
public class MembershipCancellationController {

    private static final BigDecimal ZERO =
            new BigDecimal("0.00");

    private final MembershipService membershipService;

    private final MembershipCancellationService
            cancellationService;

    private final MembershipPaymentService
            paymentService;

    private final CustomerAccountService
            customerAccountService;

    // ==========================================
    // CONSTRUCTOR
    // ==========================================

    public MembershipCancellationController(
            MembershipService membershipService,
            MembershipCancellationService cancellationService,
            MembershipPaymentService paymentService,
            CustomerAccountService customerAccountService) {

        this.membershipService = membershipService;
        this.cancellationService = cancellationService;
        this.paymentService = paymentService;
        this.customerAccountService = customerAccountService;
    }

    // ==========================================
    // AUTHENTICATED CUSTOMER
    // ==========================================

    private Customer getAuthenticatedCustomer(
            Authentication authentication) {

        if (authentication == null

                || !authentication.isAuthenticated()

                || authentication.getAuthorities()
                .stream()
                .noneMatch(authority ->
                        "ROLE_CUSTOMER".equals(
                                authority.getAuthority()
                        ))) {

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

                || !"CUSTOMER".equals(customer.getRole())) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Invalid customer account."
            );
        }

        return customer;
    }

    // ==========================================
    // VALIDATE SUBSCRIPTION ID
    // ==========================================

    private void validateSubscriptionId(
            Long subscriptionId) {

        if (subscriptionId == null
                || subscriptionId <= 0) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid membership subscription."
            );
        }
    }

    // ==========================================
    // VALIDATE CANCELLATION REASON
    // ==========================================

    private String validateReason(String reason) {

        if (reason == null || reason.isBlank()) {

            throw new IllegalArgumentException(
                    "Please provide a cancellation reason."
            );
        }

        String cleanedReason = reason.trim();

        if (cleanedReason.length() > 255) {

            throw new IllegalArgumentException(
                    "Cancellation reason must not "
                            + "exceed 255 characters."
            );
        }

        return cleanedReason;
    }

    // ==========================================
    // DISPLAY MEMBERSHIP CANCELLATION PAGE
    // ==========================================

    @GetMapping("/{subscriptionId}")
    @Transactional(readOnly = true)
    public String showCancellationPage(

            @PathVariable Long subscriptionId,

            Authentication authentication,

            Model model,

            RedirectAttributes redirectAttributes) {

        validateSubscriptionId(subscriptionId);

        Customer customer =
                getAuthenticatedCustomer(authentication);

        Long customerId =
                customer.getCustomerId();

        // Verify customer ownership.

        Subscription subscription =
                membershipService.getCustomerSubscription(
                        subscriptionId,
                        customerId
                );

        // Redirect already cancelled memberships.

        if ("CANCELLED".equals(
                subscription.getSubscriptionStatus())) {

            return confirmationRedirect(subscriptionId);
        }

        try {

            // ======================================
            // CANCELLATION ELIGIBILITY
            // ======================================

            boolean cancellationEligible =
                    cancellationService
                            .isCancellationEligible(
                                    subscriptionId,
                                    customerId
                            );

            if (!cancellationEligible) {

                redirectAttributes.addFlashAttribute(
                        "errorMessage",
                        "This membership is not eligible "
                                + "for cancellation."
                );

                return subscriptionRedirect(subscriptionId);
            }

            // ======================================
            // INVOICE INFORMATION
            // ======================================

            Invoice invoice =
                    cancellationService
                            .findMembershipInvoice(
                                    subscriptionId,
                                    customerId
                            )
                            .orElse(null);

            String paymentStatus =
                    invoice == null

                            ? "NOT_CREATED"

                            : invoice.getPaymentStatus();

            boolean isPaid =
                    "PAID".equals(paymentStatus);

            boolean isPending =
                    "PENDING".equals(
                            subscription.getEffectiveStatus()
                    );

            boolean isActive =
                    paymentService
                            .isVerifiedActiveMembership(
                                    subscription
                            );

            // Pending subscriptions must not
            // have an invoice.

            if (isPending && invoice != null) {

                redirectAttributes.addFlashAttribute(
                        "errorMessage",
                        "Membership payment records "
                                + "require manual review."
                );

                return subscriptionRedirect(subscriptionId);
            }

            // Active subscriptions must have
            // verified completed payments.

            if (!isPending && !isActive) {

                redirectAttributes.addFlashAttribute(
                        "errorMessage",
                        "Membership records require "
                                + "manual review."
                );

                return subscriptionRedirect(subscriptionId);
            }

            BigDecimal totalAmount =
                    subscription.getSubscriptionPrice();

            BigDecimal totalPaidAmount =
                    isActive && isPaid

                            ? invoice.getTotalAmount()

                            : ZERO;

            // ======================================
            // REFUND REVIEW ELIGIBILITY
            // ======================================

            LocalDateTime refundReviewDeadline =
                    cancellationService
                            .getRefundReviewDeadline(
                                    subscriptionId,
                                    customerId
                            );

            boolean refundReviewAvailable =
                    isActive

                            && isPaid

                            && cancellationService
                            .isRefundReviewAvailable(
                                    subscriptionId,
                                    customerId
                            );

            // This amount is only a potential
            // refund subject to manual approval.

            BigDecimal potentialRefundAmount =
                    refundReviewAvailable

                            ? totalPaidAmount

                            : ZERO;

            // ======================================
            // RECHECK CANCELLATION ELIGIBILITY
            // ======================================

            if (!cancellationService
                    .isCancellationEligible(
                            subscriptionId,
                            customerId
                    )) {

                redirectAttributes.addFlashAttribute(
                        "errorMessage",
                        "Cancellation is no longer available."
                );

                return subscriptionRedirect(subscriptionId);
            }

            // ======================================
            // MEMBERSHIP INFORMATION
            // ======================================

            addMembershipDetails(
                    subscription,
                    customer,
                    model
            );

            // ======================================
            // PAYMENT INFORMATION
            // ======================================

            model.addAttribute(
                    "invoice",
                    invoice
            );

            model.addAttribute(
                    "hasInvoice",
                    invoice != null
            );

            model.addAttribute(
                    "invoiceAvailable",
                    invoice != null
            );

            model.addAttribute(
                    "paymentStatus",
                    paymentStatus
            );

            model.addAttribute(
                    "totalAmount",
                    totalAmount
            );

            model.addAttribute(
                    "totalPaidAmount",
                    totalPaidAmount
            );

            model.addAttribute(
                    "outstandingBalance",
                    ZERO
            );

            model.addAttribute(
                    "isPaid",
                    isPaid
            );

            model.addAttribute(
                    "isPending",
                    isPending
            );

            model.addAttribute(
                    "isActive",
                    isActive
            );

            model.addAttribute(
                    "noPaymentRequired",
                    isPending && invoice == null
            );

            // ======================================
            // CANCELLATION INFORMATION
            // ======================================

            model.addAttribute(
                    "cancellationEligible",
                    true
            );

            model.addAttribute(
                    "canCancel",
                    true
            );

            model.addAttribute(
                    "cancellationFee",
                    ZERO
            );

            model.addAttribute(
                    "cancellationDeadline",

                    isPending

                            ? subscription.getExpiryTime()

                            : subscription.getEndDate()
                            .atStartOfDay()
            );

            model.addAttribute(
                    "benefitsEndImmediately",
                    isActive
            );

            model.addAttribute(
                    "reasonMaxLength",
                    255
            );

            // ======================================
            // REFUND INFORMATION
            // ======================================

            model.addAttribute(
                    "refundReviewAvailable",
                    refundReviewAvailable
            );

            model.addAttribute(
                    "refundReviewDeadline",
                    refundReviewDeadline
            );

            model.addAttribute(
                    "potentialRefundAmount",
                    potentialRefundAmount
            );

            model.addAttribute(
                    "refundAmount",
                    ZERO
            );

            model.addAttribute(
                    "automaticRefundAvailable",
                    false
            );

            model.addAttribute(
                    "refundGuaranteed",
                    false
            );

            model.addAttribute(
                    "refundReviewWindowHours",
                    24
            );

            return "membership-cancellation";

        } catch (ResponseStatusException exception) {

            if (isAccessError(exception)) {

                throw exception;
            }

            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    exception.getReason() != null

                            ? exception.getReason()

                            : "Unable to load cancellation details."
            );

            return subscriptionRedirect(subscriptionId);
        }
    }

    // ==========================================
    // PROCESS MEMBERSHIP CANCELLATION
    // ==========================================

    @PostMapping("/process")
    public String processCancellation(

            @RequestParam Long subscriptionId,

            @RequestParam(required = false)
            String reason,

            @RequestParam(defaultValue = "false")
            boolean confirmCancellation,

            Authentication authentication,

            RedirectAttributes redirectAttributes) {

        validateSubscriptionId(subscriptionId);

        Customer customer =
                getAuthenticatedCustomer(authentication);

        Long customerId =
                customer.getCustomerId();

        // Verify ownership before cancellation.

        Subscription subscription =
                membershipService
                        .getCustomerSubscription(
                                subscriptionId,
                                customerId
                        );

        // Handle repeated cancellation requests.

        if ("CANCELLED".equals(
                subscription.getSubscriptionStatus())) {

            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    "This membership is already cancelled."
            );

            return confirmationRedirect(subscriptionId);
        }

        try {

            if (!confirmCancellation) {

                throw new IllegalArgumentException(
                        "Please confirm that you want "
                                + "to cancel this membership."
                );
            }

            String cleanedReason =
                    validateReason(reason);

            // The service revalidates ownership,
            // payment records and cancellation eligibility.
            //
            // All database changes must occur
            // within the service transaction.

            cancellationService.cancelMembership(
                    subscriptionId,
                    customerId,
                    cleanedReason
            );

            boolean pendingRefundReview =
                    cancellationService
                            .hasPendingRefundReview(
                                    subscriptionId,
                                    customerId
                            );

            if (pendingRefundReview) {

                redirectAttributes.addFlashAttribute(
                        "successMessage",
                        "Your membership has been cancelled. "
                                + "Your refund request is "
                                + "pending manual review."
                );

            } else {

                redirectAttributes.addFlashAttribute(
                        "successMessage",
                        "Your membership has been "
                                + "successfully cancelled."
                );
            }

            return confirmationRedirect(subscriptionId);

        } catch (IllegalArgumentException
                 | IllegalStateException exception) {

            return handleCancellationError(
                    subscriptionId,
                    customerId,
                    exception.getMessage(),
                    redirectAttributes
            );

        } catch (ResponseStatusException exception) {

            if (isAccessError(exception)) {

                throw exception;
            }

            return handleCancellationError(
                    subscriptionId,
                    customerId,
                    exception.getReason(),
                    redirectAttributes
            );
        }
    }

    // ==========================================
    // CANCELLATION CONFIRMATION PAGE
    // ==========================================

    @GetMapping("/confirmation/{subscriptionId}")
    @Transactional(readOnly = true)
    public String showCancellationConfirmation(

            @PathVariable Long subscriptionId,

            Authentication authentication,

            Model model) {

        validateSubscriptionId(subscriptionId);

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

        if (!"CANCELLED".equals(
                subscription.getSubscriptionStatus())) {

            return subscriptionRedirect(subscriptionId);
        }

        // ==========================================
        // RETRIEVE CANCELLATION RECORD
        // ==========================================

        CancellationRequest cancellation =
                cancellationService
                        .getMembershipCancellation(
                                subscriptionId,
                                customerId
                        );

        if (cancellation == null

                || !"APPROVED".equals(
                cancellation.getStatus())

                || cancellation.getSubscription() == null

                || !Objects.equals(
                cancellation.getSubscription()
                        .getSubscriptionId(),
                subscriptionId)) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Membership cancellation records "
                            + "require manual review."
            );
        }

        // ==========================================
        // RETRIEVE REFUND RECORDS
        // ==========================================

        List<RefundRequest> refunds =
                cancellationService
                        .getMembershipRefunds(
                                subscriptionId,
                                customerId
                        );

        // ==========================================
        // RETRIEVE INVOICE
        // ==========================================

        Invoice invoice =
                cancellationService
                        .findMembershipInvoice(
                                subscriptionId,
                                customerId
                        )
                        .orElse(null);

        String paymentStatus =
                invoice == null

                        ? "NOT_CREATED"

                        : invoice.getPaymentStatus();

        boolean isPaid =
                "PAID".equals(paymentStatus);

        boolean isRefunded =
                "REFUNDED".equals(paymentStatus);

        BigDecimal totalAmount =
                subscription.getSubscriptionPrice();

        BigDecimal totalPaidAmount = ZERO;

        BigDecimal totalRefundAmount = ZERO;

        BigDecimal pendingRefundAmount = ZERO;

        boolean hasPendingRefund = false;

        boolean hasRejectedRefund = false;

        boolean refundRequiresReview = false;

        boolean paymentRequiresReview = false;

        // ==========================================
        // VALIDATE PAYMENT INFORMATION
        // ==========================================

        if (invoice == null) {

            if (subscription.getActivatedAt() != null) {

                paymentRequiresReview = true;
            }

        } else {

            if (!invoice.isMembershipSubscriptionInvoice()

                    || invoice.getSubscription() == null

                    || !Objects.equals(
                    invoice.getSubscription()
                            .getSubscriptionId(),
                    subscriptionId)

                    || invoice.getTotalAmount() == null

                    || invoice.getTotalAmount().signum() <= 0

                    || totalAmount == null

                    || invoice.getTotalAmount()
                    .compareTo(totalAmount) != 0

                    || subscription.getActivatedAt() == null

                    || (!isPaid && !isRefunded)) {

                paymentRequiresReview = true;

            } else if (isPaid) {

                if (paymentService
                        .hasVerifiedCompletedPayment(
                                subscription
                        )) {

                    totalPaidAmount =
                            invoice.getTotalAmount();

                } else {

                    paymentRequiresReview = true;
                }

            } else if (isRefunded) {

                // Verify the recorded refunded payment.

                var payments =
                        paymentService.getMembershipPayments(
                                subscriptionId,
                                customerId
                        );

                if (payments.size() != 1) {

                    paymentRequiresReview = true;

                } else {

                    var payment = payments.getFirst();

                    if (payment == null

                            || !"REFUNDED".equals(
                            payment.getPaymentStatus())

                            || payment.getAmount() == null

                            || payment.getAmount().compareTo(
                            invoice.getTotalAmount()) != 0

                            || payment.getInvoice() == null

                            || !Objects.equals(
                            payment.getInvoice().getInvoiceId(),
                            invoice.getInvoiceId())) {

                        paymentRequiresReview = true;

                    } else {

                        totalPaidAmount =
                                payment.getAmount();
                    }
                }
            }
        }

        // ==========================================
        // VALIDATE REFUND INFORMATION
        // ==========================================

        if (refunds.size() > 1) {

            refundRequiresReview = true;
        }

        for (RefundRequest refund : refunds) {

            if (refund == null

                    || refund.getRefundAmount() == null

                    || refund.getRefundAmount().signum() <= 0

                    || refund.getCancellationRequest() == null

                    || !Objects.equals(
                    refund.getCancellationRequest()
                            .getCancellationId(),
                    cancellation.getCancellationId())

                    || refund.getPayment() == null

                    || refund.getPayment().getInvoice() == null

                    || invoice == null

                    || !Objects.equals(
                    refund.getPayment()
                            .getInvoice().getInvoiceId(),
                    invoice.getInvoiceId())

                    || refund.getPayment().getAmount() == null

                    || refund.getRefundAmount().compareTo(
                    refund.getPayment().getAmount()) != 0) {

                refundRequiresReview = true;

                continue;
            }

            String refundStatus =
                    refund.getRefundStatus();

            if ("COMPLETED".equals(refundStatus)) {

                if (refund.getProcessedDate() == null

                        || !"REFUNDED".equals(
                        refund.getPayment()
                                .getPaymentStatus())) {

                    refundRequiresReview = true;

                } else {

                    totalRefundAmount =
                            totalRefundAmount.add(
                                    refund.getRefundAmount()
                            );
                }

            } else if ("PENDING".equals(refundStatus)) {

                hasPendingRefund = true;

                pendingRefundAmount =
                        pendingRefundAmount.add(
                                refund.getRefundAmount()
                        );

                if (refund.getProcessedDate() != null

                        || !"COMPLETED".equals(
                        refund.getPayment()
                                .getPaymentStatus())) {

                    refundRequiresReview = true;
                }

            } else if ("REJECTED".equals(refundStatus)) {

                hasRejectedRefund = true;

                if (!isPaid) {

                    refundRequiresReview = true;
                }

            } else {

                refundRequiresReview = true;
            }
        }

        boolean hasCompletedRefund =
                totalRefundAmount.signum() > 0;

        // ==========================================
        // REFUND CONSISTENCY CHECKS
        // ==========================================

        if (isRefunded

                && (!hasCompletedRefund

                || hasPendingRefund

                || hasRejectedRefund

                || totalRefundAmount.compareTo(
                totalPaidAmount) != 0)) {

            refundRequiresReview = true;
        }

        if (hasPendingRefund && !isPaid) {

            refundRequiresReview = true;
        }

        if (hasCompletedRefund && !isRefunded) {

            refundRequiresReview = true;
        }

        if (totalRefundAmount.compareTo(
                totalPaidAmount) > 0

                || pendingRefundAmount.compareTo(
                totalPaidAmount) > 0) {

            refundRequiresReview = true;
        }

        if (invoice == null && !refunds.isEmpty()) {

            refundRequiresReview = true;
        }

        // ==========================================
        // FINANCIAL BALANCE
        // ==========================================

        boolean balanceAvailable =

                !paymentRequiresReview

                        && !refundRequiresReview;

        BigDecimal netPaidAmount = null;

        BigDecimal outstandingBalance = null;

        if (balanceAvailable) {

            netPaidAmount =
                    totalPaidAmount.subtract(
                            totalRefundAmount
                    );

            outstandingBalance = ZERO;
        }

        // ==========================================
        // MEMBERSHIP REPURCHASE AVAILABILITY
        // ==========================================

        boolean planAvailable = false;

        if (subscription.isPlatformMembership()) {

            planAvailable =
                    subscription.getPlatformPlan()
                            .isPurchasable();

        } else if (subscription.isVenueMembership()) {

            planAvailable =
                    subscription.getVenuePlan()
                            .isPurchasable();
        }

        boolean canRenew =

                planAvailable

                        && balanceAvailable

                        && !hasPendingRefund;

        // ==========================================
        // COMMON MEMBERSHIP DETAILS
        // ==========================================

        addMembershipDetails(
                subscription,
                customer,
                model
        );

        // ==========================================
        // CANCELLATION DETAILS
        // ==========================================

        model.addAttribute(
                "cancellation",
                cancellation
        );

        model.addAttribute(
                "cancellationReason",
                cancellation.getReason()
        );

        model.addAttribute(
                "cancellationStatus",
                cancellation.getStatus()
        );

        model.addAttribute(
                "cancellationDate",

                cancellation.getReviewedDate() != null

                        ? cancellation.getReviewedDate()

                        : cancellation.getRequestDate()
        );

        model.addAttribute(
                "isCancelled",
                true
        );

        model.addAttribute(
                "cancellationEligible",
                false
        );

        model.addAttribute(
                "canCancel",
                false
        );

        model.addAttribute(
                "cancellationFee",
                ZERO
        );

        model.addAttribute(
                "benefitsActive",
                false
        );

        // ==========================================
        // INVOICE DETAILS
        // ==========================================

        model.addAttribute(
                "invoice",
                invoice
        );

        model.addAttribute(
                "hasInvoice",
                invoice != null
        );

        model.addAttribute(
                "invoiceAvailable",
                invoice != null
        );

        model.addAttribute(
                "paymentStatus",
                paymentStatus
        );

        model.addAttribute(
                "isPaid",
                isPaid
        );

        model.addAttribute(
                "isRefunded",
                isRefunded
        );

        model.addAttribute(
                "noPaymentRequired",
                invoice == null
                        && !paymentRequiresReview
        );

        // ==========================================
        // REFUND DETAILS
        // ==========================================

        model.addAttribute(
                "refunds",
                refunds
        );

        model.addAttribute(
                "hasRefund",
                !refunds.isEmpty()
        );

        model.addAttribute(
                "hasPendingRefund",
                hasPendingRefund
        );

        model.addAttribute(
                "pendingRefundReview",
                hasPendingRefund
        );

        model.addAttribute(
                "hasCompletedRefund",
                hasCompletedRefund
        );

        model.addAttribute(
                "hasRejectedRefund",
                hasRejectedRefund
        );

        model.addAttribute(
                "totalRefundAmount",
                totalRefundAmount
        );

        model.addAttribute(
                "refundAmount",
                totalRefundAmount
        );

        model.addAttribute(
                "pendingRefundAmount",
                pendingRefundAmount
        );

        model.addAttribute(
                "automaticRefundAvailable",
                false
        );

        model.addAttribute(
                "refundReviewAvailable",
                false
        );

        model.addAttribute(
                "refundGuaranteed",
                false
        );

        // ==========================================
        // FINANCIAL INFORMATION
        // ==========================================

        model.addAttribute(
                "totalAmount",
                totalAmount
        );

        model.addAttribute(
                "totalPaidAmount",
                totalPaidAmount
        );

        model.addAttribute(
                "netPaidAmount",
                netPaidAmount
        );

        model.addAttribute(
                "outstandingBalance",
                outstandingBalance
        );

        model.addAttribute(
                "balanceAvailable",
                balanceAvailable
        );

        model.addAttribute(
                "paymentRequiresReview",
                paymentRequiresReview
        );

        model.addAttribute(
                "refundRequiresReview",
                refundRequiresReview
        );

        // ==========================================
        // MEMBERSHIP ACTIONS
        // ==========================================

        model.addAttribute(
                "planAvailable",
                planAvailable
        );

        model.addAttribute(
                "canRenew",
                canRenew
        );

        model.addAttribute(
                "paymentAvailable",
                false
        );

        return "membership-cancellation-confirmation";
    }

    // ==========================================
    // COMMON MEMBERSHIP DETAILS
    // ==========================================

    private void addMembershipDetails(

            Subscription subscription,

            Customer customer,

            Model model) {

        model.addAttribute(
                "membershipPage",
                true
        );

        model.addAttribute(
                "membershipCustomer",
                true
        );

        model.addAttribute(
                "subscription",
                subscription
        );

        model.addAttribute(
                "subscriptionId",
                subscription.getSubscriptionId()
        );

        model.addAttribute(
                "customer",
                customer
        );

        model.addAttribute(
                "membershipName",
                subscription.getMembershipName()
        );

        model.addAttribute(
                "membershipType",
                subscription.getMembershipType()
        );

        model.addAttribute(
                "platformMembership",
                subscription.isPlatformMembership()
        );

        model.addAttribute(
                "venueMembership",
                subscription.isVenueMembership()
        );

        model.addAttribute(
                "platformPlan",
                subscription.getPlatformPlan()
        );

        model.addAttribute(
                "venuePlan",
                subscription.getVenuePlan()
        );

        model.addAttribute(
                "venue",
                subscription.getMembershipVenue()
        );

        Long planId = null;

        if (subscription.isPlatformMembership()) {

            planId =
                    subscription.getPlatformPlan()
                            .getPlanId();

        } else if (subscription.isVenueMembership()) {

            planId =
                    subscription.getVenuePlan()
                            .getVenuePlanId();
        }

        model.addAttribute(
                "planId",
                planId
        );

        model.addAttribute(
                "billingCycle",
                subscription.getBillingCycle()
        );

        model.addAttribute(
                "membershipPrice",
                subscription.getSubscriptionPrice()
        );

        model.addAttribute(
                "purchasedBenefits",
                subscription.getPurchasedBenefits()
        );

        model.addAttribute(
                "cinemaDiscountPercentage",
                subscription.getCinemaDiscountPercentage()
        );

        model.addAttribute(
                "studioDiscountPercentage",
                subscription.getStudioDiscountPercentage()
        );

        model.addAttribute(
                "equipmentDiscountPercentage",
                subscription.getEquipmentDiscountPercentage()
        );

        model.addAttribute(
                "startDate",
                subscription.getStartDate()
        );

        model.addAttribute(
                "endDate",
                subscription.getEndDate()
        );

        model.addAttribute(
                "activatedAt",
                subscription.getActivatedAt()
        );

        model.addAttribute(
                "cancelledAt",
                subscription.getCancelledAt()
        );

        model.addAttribute(
                "expiryTime",
                subscription.getExpiryTime()
        );

        model.addAttribute(
                "subscriptionStatus",
                subscription.getSubscriptionStatus()
        );

        String effectiveStatus =
                subscription.getEffectiveStatus();

        if ("ACTIVE".equals(effectiveStatus)

                && !paymentService
                .isVerifiedActiveMembership(subscription)) {

            effectiveStatus = "REQUIRES_REVIEW";
        }

        model.addAttribute(
                "effectiveStatus",
                effectiveStatus
        );

        model.addAttribute(
                "autoRenew",
                Boolean.TRUE.equals(
                        subscription.getAutoRenew()
                )
        );

        model.addAttribute(
                "simulatedPayment",
                true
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
    // HANDLE CANCELLATION ERRORS
    // ==========================================

    private String handleCancellationError(

            Long subscriptionId,

            Long customerId,

            String message,

            RedirectAttributes redirectAttributes) {

        Subscription subscription =
                membershipService
                        .getCustomerSubscription(
                                subscriptionId,
                                customerId
                        );

        redirectAttributes.addFlashAttribute(
                "errorMessage",

                message != null && !message.isBlank()

                        ? message

                        : "Unable to cancel this membership."
        );

        if ("CANCELLED".equals(
                subscription.getSubscriptionStatus())) {

            return confirmationRedirect(subscriptionId);
        }

        if (!cancellationService
                .isCancellationEligible(
                        subscriptionId,
                        customerId
                )) {

            return subscriptionRedirect(subscriptionId);
        }

        return "redirect:/memberships/cancellation/"
                + subscriptionId;
    }

    // ==========================================
    // REDIRECT HELPERS
    // ==========================================

    private String subscriptionRedirect(
            Long subscriptionId) {

        return "redirect:/memberships/subscription/"
                + subscriptionId;
    }

    private String confirmationRedirect(
            Long subscriptionId) {

        return "redirect:/memberships/cancellation/"
                + "confirmation/"
                + subscriptionId;
    }

    // ==========================================
    // SECURITY ERROR CHECK
    // ==========================================

    private boolean isAccessError(
            ResponseStatusException exception) {

        int status =
                exception.getStatusCode().value();

        return status == HttpStatus.UNAUTHORIZED.value()

                || status == HttpStatus.FORBIDDEN.value()

                || status == HttpStatus.NOT_FOUND.value();
    }
}
