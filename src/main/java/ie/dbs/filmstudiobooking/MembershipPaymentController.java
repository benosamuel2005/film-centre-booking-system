
package ie.dbs.filmstudiobooking;

import ie.dbs.filmstudiobooking.model.Customer;
import ie.dbs.filmstudiobooking.model.Subscription;
import ie.dbs.filmstudiobooking.model.Invoice;
import ie.dbs.filmstudiobooking.model.Payment;
import ie.dbs.filmstudiobooking.model.PaymentMethod;
import ie.dbs.filmstudiobooking.model.CancellationRequest;
import ie.dbs.filmstudiobooking.model.RefundRequest;

import ie.dbs.filmstudiobooking.service.CustomerAccountService;
import ie.dbs.filmstudiobooking.service.MembershipPaymentService;
import ie.dbs.filmstudiobooking.service.MembershipCancellationService;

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
import java.time.Duration;

import java.util.List;
import java.util.Optional;
import java.util.Objects;

@Controller
@RequestMapping("/memberships")
public class MembershipPaymentController {

    private static final BigDecimal ZERO =
            new BigDecimal("0.00");

    private final MembershipPaymentService
            paymentService;

    private final MembershipCancellationService
            cancellationService;

    private final CustomerAccountService
            customerAccountService;

    // ==========================================
    // CONSTRUCTOR
    // ==========================================

    public MembershipPaymentController(
            MembershipPaymentService paymentService,
            MembershipCancellationService cancellationService,
            CustomerAccountService customerAccountService) {

        this.paymentService =
                paymentService;

        this.cancellationService =
                cancellationService;

        this.customerAccountService =
                customerAccountService;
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
    // DISPLAY MEMBERSHIP PAYMENT PAGE
    // ==========================================

    @GetMapping("/payment/{subscriptionId}")
    @Transactional(readOnly = true)
    public String showPaymentPage(

            @PathVariable Long subscriptionId,

            Authentication authentication,

            Model model,

            RedirectAttributes redirectAttributes) {

        validateSubscriptionId(subscriptionId);

        Customer customer =
                getAuthenticatedCustomer(
                        authentication
                );

        Long customerId =
                customer.getCustomerId();

        // Verify customer ownership.

        Subscription subscription =
                paymentService
                        .getCustomerSubscription(
                                subscriptionId,
                                customerId
                        );

        // ==========================================
        // CHECK EXISTING INVOICE
        // ==========================================

        Optional<Invoice> existingInvoice =
                paymentService
                        .findMembershipInvoice(
                                subscriptionId,
                                customerId
                        );

        if (existingInvoice.isPresent()) {

            return "redirect:/memberships/invoice/"
                    + subscriptionId;
        }

        // ==========================================
        // CHECK PAYMENT AVAILABILITY
        // ==========================================

        if (!paymentService
                .isPaymentAvailable(subscription)) {

            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    "This membership is no longer "
                            + "available for payment."
            );

            return "redirect:/memberships/subscription/"
                    + subscriptionId;
        }

        // ==========================================
        // RETRIEVE AVAILABLE PAYMENT METHODS
        // ==========================================

        List<PaymentMethod> paymentMethods =
                paymentService
                        .getAvailablePaymentMethods();

        if (paymentMethods.isEmpty()) {

            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    "No payment methods are currently available."
            );

            return "redirect:/memberships/subscription/"
                    + subscriptionId;
        }

        // ==========================================
        // PAYMENT COUNTDOWN
        // ==========================================

        LocalDateTime currentTime =
                LocalDateTime.now();

        LocalDateTime expiryTime =
                subscription.getExpiryTime();

        long remainingSeconds = 0;

        if (expiryTime != null) {

            remainingSeconds = Math.max(
                    0,
                    Duration.between(
                            currentTime,
                            expiryTime
                    ).getSeconds()
            );
        }

        if (remainingSeconds <= 0) {

            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    "Your membership payment window has expired."
            );

            return "redirect:/memberships/subscription/"
                    + subscriptionId;
        }

        // ==========================================
        // PAYMENT PAGE INFORMATION
        // ==========================================

        addMembershipDetails(
                subscription,
                customer,
                model
        );

        model.addAttribute(
                "paymentMethods",
                paymentMethods
        );

        model.addAttribute(
                "totalAmount",
                subscription.getSubscriptionPrice()
        );

        model.addAttribute(
                "expiryTime",
                expiryTime
        );

        model.addAttribute(
                "remainingSeconds",
                remainingSeconds
        );

        model.addAttribute(
                "paymentWindowMinutes",
                15
        );

        model.addAttribute(
                "paymentAvailable",
                true
        );

        model.addAttribute(
                "simulatedPayment",
                true
        );

        model.addAttribute(
                "payAtVenueAvailable",
                false
        );

        model.addAttribute(
                "currentTime",
                currentTime
        );

        model.addAttribute(
                "cancellationEligible",
                cancellationService
                        .isCancellationEligible(
                                subscriptionId,
                                customerId
                        )
        );

        return "membership-payment";
    }

    // ==========================================
    // PROCESS MEMBERSHIP PAYMENT
    // ==========================================

    @PostMapping("/payment/process")
    public String processPayment(

            @RequestParam Long subscriptionId,

            @RequestParam(required = false)
            Long paymentMethodId,

            Authentication authentication,

            RedirectAttributes redirectAttributes) {

        validateSubscriptionId(subscriptionId);

        Customer customer =
                getAuthenticatedCustomer(
                        authentication
                );

        Long customerId =
                customer.getCustomerId();

        // Verify ownership before processing payment.

        paymentService.getCustomerSubscription(
                subscriptionId,
                customerId
        );

        try {

            if (paymentMethodId == null
                    || paymentMethodId <= 0) {

                throw new IllegalArgumentException(
                        "Please select a valid payment method."
                );
            }

            // All prices, payment methods and
            // subscription states are validated
            // again inside the payment service.

            Invoice invoice =
                    paymentService.processPayment(
                            subscriptionId,
                            customerId,
                            paymentMethodId
                    );

            String paymentStatus =
                    invoice.getPaymentStatus();

            // ======================================
            // SUCCESSFUL SIMULATED PAYMENT
            // ======================================

            if ("PAID".equals(paymentStatus)) {

                Subscription subscription =
                        paymentService
                                .getCustomerSubscription(
                                        subscriptionId,
                                        customerId
                                );

                if (paymentService
                        .isVerifiedActiveMembership(
                                subscription
                        )) {

                    redirectAttributes.addFlashAttribute(
                            "successMessage",
                            "Simulated payment completed successfully. "
                                    + "Your membership is active."
                    );

                } else {

                    redirectAttributes.addFlashAttribute(
                            "successMessage",
                            "Your completed payment record "
                                    + "is available below."
                    );
                }

            } else if ("REFUNDED".equals(
                    paymentStatus)) {

                redirectAttributes.addFlashAttribute(
                        "errorMessage",
                        "This membership payment "
                                + "has already been refunded."
                );

            } else if ("CANCELLED".equals(
                    paymentStatus)) {

                redirectAttributes.addFlashAttribute(
                        "errorMessage",
                        "This membership payment "
                                + "has been cancelled."
                );

            } else {

                redirectAttributes.addFlashAttribute(
                        "errorMessage",
                        "Please review the current "
                                + "membership payment status."
                );
            }

            return "redirect:/memberships/invoice/"
                    + subscriptionId;

        } catch (IllegalArgumentException
                 | IllegalStateException exception) {

            return handlePaymentError(
                    subscriptionId,
                    customerId,
                    exception.getMessage(),
                    redirectAttributes
            );

        } catch (ResponseStatusException exception) {

            if (!exception.getStatusCode()
                    .equals(HttpStatus.BAD_REQUEST)

                    && !exception.getStatusCode()
                    .equals(HttpStatus.CONFLICT)) {

                throw exception;
            }

            return handlePaymentError(
                    subscriptionId,
                    customerId,
                    exception.getReason(),
                    redirectAttributes
            );
        }
    }

    // ==========================================
    // DISPLAY MEMBERSHIP INVOICE
    // ==========================================

    @GetMapping("/invoice/{subscriptionId}")
    @Transactional(readOnly = true)
    public String showInvoice(

            @PathVariable Long subscriptionId,

            Authentication authentication,

            Model model) {

        validateSubscriptionId(subscriptionId);

        Customer customer =
                getAuthenticatedCustomer(
                        authentication
                );

        Long customerId =
                customer.getCustomerId();

        // ==========================================
        // VERIFY CUSTOMER OWNERSHIP
        // ==========================================

        Subscription subscription =
                paymentService
                        .getCustomerSubscription(
                                subscriptionId,
                                customerId
                        );

        Invoice invoice =
                paymentService
                        .getMembershipInvoice(
                                subscriptionId,
                                customerId
                        );

        List<Payment> payments =
                paymentService
                        .getMembershipPayments(
                                subscriptionId,
                                customerId
                        );

        LocalDateTime currentTime =
                LocalDateTime.now();

        BigDecimal totalAmount =
                invoice.getTotalAmount();

        // ==========================================
        // INVOICE PAYMENT STATUS
        // ==========================================

        String paymentStatus =
                invoice.getPaymentStatus() == null

                        ? "UNKNOWN"

                        : invoice.getPaymentStatus();

        boolean isPaid =
                "PAID".equals(paymentStatus);

        boolean isUnpaid =
                "UNPAID".equals(paymentStatus);

        boolean isRefunded =
                "REFUNDED".equals(paymentStatus);

        boolean isPaymentCancelled =
                "CANCELLED".equals(paymentStatus);

        // ==========================================
        // MEMBERSHIP STATUS
        // ==========================================

        String effectiveStatus =
                subscription.getEffectiveStatus();

        boolean verifiedActive =
                paymentService
                        .isVerifiedActiveMembership(
                                subscription
                        );

        if ("ACTIVE".equals(effectiveStatus)
                && !verifiedActive) {

            effectiveStatus =
                    "REQUIRES_REVIEW";
        }

        boolean isActive =
                "ACTIVE".equals(effectiveStatus);

        boolean isPending =
                "PENDING".equals(effectiveStatus);

        boolean isExpired =
                "EXPIRED".equals(effectiveStatus);

        boolean isCancelled =
                "CANCELLED".equals(effectiveStatus);

        // ==========================================
        // CANCELLATION ELIGIBILITY
        // ==========================================

        boolean cancellationEligible =

                (isPending || isActive)

                        && cancellationService
                        .isCancellationEligible(
                                subscriptionId,
                                customerId
                        );

        LocalDateTime refundReviewDeadline =
                cancellationService
                        .getRefundReviewDeadline(
                                subscriptionId,
                                customerId
                        );

        boolean refundReviewAvailable =

                cancellationEligible

                        && cancellationService
                        .isRefundReviewAvailable(
                                subscriptionId,
                                customerId
                        );

        // ==========================================
        // CANCELLATION RECORD
        // ==========================================

        CancellationRequest cancellation = null;

        boolean cancellationAvailable = false;

        String cancellationReason = null;

        String cancellationStatus = null;

        LocalDateTime cancellationDate = null;

        List<RefundRequest> refunds = List.of();

        if (isCancelled) {

            try {

                cancellation =
                        cancellationService
                                .getMembershipCancellation(
                                        subscriptionId,
                                        customerId
                                );

                cancellationAvailable =
                        cancellation != null;

            } catch (ResponseStatusException exception) {

                // Older cancelled subscriptions may
                // not contain an audit record.

                if (!exception.getStatusCode()
                        .equals(HttpStatus.NOT_FOUND)) {

                    throw exception;
                }
            }

            if (cancellationAvailable) {

                cancellationReason =
                        cancellation.getReason();

                cancellationStatus =
                        cancellation.getStatus();

                cancellationDate =
                        cancellation.getReviewedDate() != null

                                ? cancellation.getReviewedDate()

                                : cancellation.getRequestDate();

                refunds =
                        cancellationService
                                .getMembershipRefunds(
                                        subscriptionId,
                                        customerId
                                );
            }
        }

        // ==========================================
        // PAYMENT CONSISTENCY VALIDATION
        // ==========================================

        boolean paymentRequiresReview =

                totalAmount == null

                        || totalAmount.signum() <= 0

                        || !subscription.hasPurchaseSnapshot()

                        || subscription.getSubscriptionPrice()
                        == null

                        || !invoice.isMembershipSubscriptionInvoice()

                        || invoice.getSubscription() == null

                        || !Objects.equals(
                        invoice.getSubscription()
                                .getSubscriptionId(),
                        subscriptionId)

                        || payments.size() != 1

                        || (!isPaid && !isRefunded);

        if (totalAmount != null

                && subscription.getSubscriptionPrice()
                != null

                && totalAmount.compareTo(
                subscription.getSubscriptionPrice()) != 0) {

            paymentRequiresReview = true;
        }

        // Memberships do not support Pay at Venue
        // or unpaid invoices.

        if (isUnpaid || isPaymentCancelled) {

            paymentRequiresReview = true;
        }

        if (isPending) {

            paymentRequiresReview = true;
        }

        if (isCancelled && !cancellationAvailable) {

            paymentRequiresReview = true;
        }

        if (isRefunded && !isCancelled) {

            paymentRequiresReview = true;
        }

        if (subscription.getActivatedAt() == null) {

            paymentRequiresReview = true;
        }

        // ==========================================
        // VALIDATE INDIVIDUAL PAYMENT RECORDS
        // ==========================================

        BigDecimal totalPaidAmount = ZERO;

        BigDecimal recordedPaymentTotal = ZERO;

        for (Payment payment : payments) {

            if (payment == null

                    || payment.getPaymentId() == null

                    || payment.getAmount() == null

                    || payment.getAmount().signum() <= 0

                    || payment.getInvoice() == null

                    || !Objects.equals(
                    payment.getInvoice().getInvoiceId(),
                    invoice.getInvoiceId())) {

                paymentRequiresReview = true;

                continue;
            }

            recordedPaymentTotal =
                    recordedPaymentTotal.add(
                            payment.getAmount()
                    );

            String recordedStatus =
                    payment.getPaymentStatus();

            if ("COMPLETED".equals(recordedStatus)

                    || "REFUNDED".equals(recordedStatus)) {

                totalPaidAmount =
                        totalPaidAmount.add(
                                payment.getAmount()
                        );
            }

            if (isPaid

                    && !"COMPLETED".equals(
                    recordedStatus)) {

                paymentRequiresReview = true;
            }

            if (isRefunded

                    && !"REFUNDED".equals(
                    recordedStatus)) {

                paymentRequiresReview = true;
            }

            if (payment.getPaymentDate() == null

                    || payment.getPaymentMethod() == null

                    || payment.getPaymentMethod()
                    .getName() == null

                    || payment.getTransactionReference()
                    == null

                    || payment.getTransactionReference()
                    .isBlank()) {

                paymentRequiresReview = true;

                continue;
            }

            String methodName =
                    payment.getPaymentMethod()
                            .getName()
                            .trim();

            if (!"Debit Card".equalsIgnoreCase(methodName)

                    && !"Credit Card".equalsIgnoreCase(
                    methodName)) {

                paymentRequiresReview = true;
            }

            String expectedPrefix =
                    subscription.isPlatformMembership()

                            ? "SIM-PM-"

                            : "SIM-VM-";

            String reference =
                    payment.getTransactionReference();

            if (!reference.startsWith(expectedPrefix)) {

                paymentRequiresReview = true;

            } else {

                try {

                    java.util.UUID.fromString(
                            reference.substring(
                                    expectedPrefix.length()
                            )
                    );

                } catch (IllegalArgumentException exception) {

                    paymentRequiresReview = true;
                }
            }
        }

        if (totalAmount != null

                && recordedPaymentTotal.compareTo(
                totalAmount) != 0) {

            paymentRequiresReview = true;
        }

        if (isPaid

                && !paymentService
                .hasVerifiedCompletedPayment(
                        subscription
                )) {

            paymentRequiresReview = true;
        }

        // ==========================================
        // REFUND CONSISTENCY VALIDATION
        // ==========================================

        BigDecimal totalRefundAmount = ZERO;

        BigDecimal pendingRefundAmount = ZERO;

        boolean refundRequiresReview = false;

        boolean hasPendingRefund = false;

        boolean hasRejectedRefund = false;

        // A membership payment may have only
        // one refund request in the current design.

        if (refunds.size() > 1) {

            refundRequiresReview = true;
        }

        for (RefundRequest refund : refunds) {

            if (refund == null

                    || refund.getRefundAmount() == null

                    || refund.getRefundAmount().signum() <= 0

                    || refund.getCancellationRequest() == null

                    || cancellation == null

                    || !Objects.equals(
                    refund.getCancellationRequest()
                            .getCancellationId(),
                    cancellation.getCancellationId())

                    || refund.getPayment() == null

                    || refund.getPayment().getPaymentId()
                    == null

                    || refund.getPayment().getInvoice()
                    == null

                    || !Objects.equals(
                    refund.getPayment().getInvoice()
                            .getInvoiceId(),
                    invoice.getInvoiceId())) {

                refundRequiresReview = true;

                continue;
            }

            boolean matchingPayment =
                    payments.stream()
                            .filter(Objects::nonNull)
                            .anyMatch(payment ->
                                    Objects.equals(
                                            payment.getPaymentId(),
                                            refund.getPayment()
                                                    .getPaymentId()
                                    ));

            if (!matchingPayment

                    || refund.getPayment().getAmount()
                    == null

                    || refund.getRefundAmount().compareTo(
                    refund.getPayment().getAmount()) != 0) {

                refundRequiresReview = true;

                continue;
            }

            String refundStatus =
                    refund.getRefundStatus();

            if ("COMPLETED".equals(refundStatus)) {

                if (refund.getProcessedDate() == null) {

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

                if (refund.getProcessedDate() != null) {

                    refundRequiresReview = true;
                }

            } else if ("REJECTED".equals(refundStatus)) {

                hasRejectedRefund = true;

            } else {

                refundRequiresReview = true;
            }
        }

        boolean hasRefund =
                !refunds.isEmpty();

        boolean hasCompletedRefund =
                totalRefundAmount.signum() > 0;

        // ==========================================
        // VALIDATE REFUNDED INVOICE
        // ==========================================

        if (isRefunded) {

            if (!isCancelled

                    || !cancellationAvailable

                    || !hasCompletedRefund

                    || hasPendingRefund

                    || hasRejectedRefund

                    || totalAmount == null

                    || totalRefundAmount.compareTo(
                    totalAmount) != 0

                    || totalPaidAmount.compareTo(
                    totalRefundAmount) != 0) {

                refundRequiresReview = true;
            }
        }

        // A pending refund is valid while the
        // invoice remains PAID and payment COMPLETED.

        if (hasPendingRefund

                && (!isPaid

                || !isCancelled

                || !cancellationAvailable

                || hasCompletedRefund)) {

            refundRequiresReview = true;
        }

        if (hasCompletedRefund && !isRefunded) {

            refundRequiresReview = true;
        }

        if (hasRefund && !isCancelled) {

            refundRequiresReview = true;
        }

        if (totalRefundAmount.compareTo(
                totalPaidAmount) > 0) {

            refundRequiresReview = true;
        }

        if (pendingRefundAmount.compareTo(
                totalPaidAmount) > 0) {

            refundRequiresReview = true;
        }

        // ==========================================
        // FINANCIAL BALANCE
        // ==========================================

        boolean balanceAvailable =

                !paymentRequiresReview

                        && !refundRequiresReview;

        BigDecimal outstandingBalance = null;

        BigDecimal netPaidAmount = null;

        if (balanceAvailable) {

            outstandingBalance = ZERO;

            netPaidAmount =
                    totalPaidAmount.subtract(
                            totalRefundAmount
                    );
        }

        // ==========================================
        // MANUAL RENEWAL AVAILABILITY
        // ==========================================

        boolean planAvailable = false;

        if (subscription.isPlatformMembership()

                && subscription.getPlatformPlan()
                != null) {

            planAvailable =
                    subscription.getPlatformPlan()
                            .isPurchasable();

        } else if (subscription.isVenueMembership()

                && subscription.getVenuePlan()
                != null) {

            planAvailable =
                    subscription.getVenuePlan()
                            .isPurchasable();
        }

        boolean canRenew =

                planAvailable

                        && (isExpired || isCancelled)

                        && balanceAvailable

                        && !hasPendingRefund;

        // ==========================================
        // COMMON MEMBERSHIP INFORMATION
        // ==========================================

        addMembershipDetails(
                subscription,
                customer,
                model
        );

        model.addAttribute(
                "invoice",
                invoice
        );

        model.addAttribute(
                "payments",
                payments
        );

        model.addAttribute(
                "totalAmount",
                totalAmount
        );

        model.addAttribute(
                "hasInvoice",
                true
        );

        model.addAttribute(
                "invoiceAvailable",
                true
        );

        // ==========================================
        // PAYMENT STATUS ATTRIBUTES
        // ==========================================

        model.addAttribute(
                "paymentStatus",
                paymentStatus
        );

        model.addAttribute(
                "isPaid",
                isPaid
        );

        model.addAttribute(
                "isUnpaid",
                isUnpaid
        );

        model.addAttribute(
                "isRefunded",
                isRefunded
        );

        model.addAttribute(
                "isPaymentCancelled",
                isPaymentCancelled
        );

        // ==========================================
        // MEMBERSHIP STATUS ATTRIBUTES
        // ==========================================

        model.addAttribute(
                "effectiveStatus",
                effectiveStatus
        );

        model.addAttribute(
                "verifiedActive",
                verifiedActive
        );

        model.addAttribute(
                "isActive",
                isActive
        );

        model.addAttribute(
                "isPending",
                isPending
        );

        model.addAttribute(
                "isExpired",
                isExpired
        );

        model.addAttribute(
                "isCancelled",
                isCancelled
        );

        model.addAttribute(
                "activatedAt",
                subscription.getActivatedAt()
        );

        model.addAttribute(
                "cancelledAt",
                subscription.getCancelledAt()
        );

        // ==========================================
        // CANCELLATION INFORMATION
        // ==========================================

        model.addAttribute(
                "cancellationEligible",
                cancellationEligible
        );

        model.addAttribute(
                "canCancel",
                cancellationEligible
        );

        model.addAttribute(
                "cancellationAvailable",
                cancellationAvailable
        );

        model.addAttribute(
                "cancellation",
                cancellation
        );

        model.addAttribute(
                "cancellationReason",
                cancellationReason
        );

        model.addAttribute(
                "cancellationStatus",
                cancellationStatus
        );

        model.addAttribute(
                "cancellationDate",
                cancellationDate
        );

        model.addAttribute(
                "cancellationFee",
                ZERO
        );

        // ==========================================
        // REFUND INFORMATION
        // ==========================================

        model.addAttribute(
                "refunds",
                refunds
        );

        model.addAttribute(
                "hasRefund",
                hasRefund
        );

        model.addAttribute(
                "hasCompletedRefund",
                hasCompletedRefund
        );

        model.addAttribute(
                "hasPendingRefund",
                hasPendingRefund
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
                "refundReviewDeadline",
                refundReviewDeadline
        );

        model.addAttribute(
                "refundReviewAvailable",
                refundReviewAvailable
        );

        model.addAttribute(
                "automaticRefundAvailable",
                false
        );

        // ==========================================
        // FINANCIAL INFORMATION
        // ==========================================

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

        model.addAttribute(
                "simulatedPayment",
                true
        );

        model.addAttribute(
                "currentTime",
                currentTime
        );

        return "membership-invoice";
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
                "subscriptionStatus",
                subscription.getSubscriptionStatus()
        );

        model.addAttribute(
                "expiryTime",
                subscription.getExpiryTime()
        );

        model.addAttribute(
                "autoRenew",
                Boolean.TRUE.equals(
                        subscription.getAutoRenew()
                )
        );

        model.addAttribute(
                "currentDate",
                LocalDate.now()
        );
    }

    // ==========================================
    // HANDLE PAYMENT ERRORS
    // ==========================================

    private String handlePaymentError(

            Long subscriptionId,

            Long customerId,

            String message,

            RedirectAttributes redirectAttributes) {

        // Recheck customer ownership.

        Subscription subscription =
                paymentService
                        .getCustomerSubscription(
                                subscriptionId,
                                customerId
                        );

        redirectAttributes.addFlashAttribute(
                "errorMessage",

                message != null && !message.isBlank()

                        ? message

                        : "Unable to process membership payment."
        );

        // Redirect to an existing invoice.

        if (paymentService
                .findMembershipInvoice(
                        subscriptionId,
                        customerId
                ).isPresent()) {

            return "redirect:/memberships/invoice/"
                    + subscriptionId;
        }

        // Return to subscription details if
        // the payment window is no longer open.

        if (!paymentService
                .isPaymentAvailable(subscription)) {

            return "redirect:/memberships/subscription/"
                    + subscriptionId;
        }

        // Otherwise allow the customer to try again.

        return "redirect:/memberships/payment/"
                + subscriptionId;
    }
}
