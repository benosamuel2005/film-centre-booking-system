
package ie.dbs.filmstudiobooking.service;

import ie.dbs.filmstudiobooking.model.CancellationRequest;
import ie.dbs.filmstudiobooking.model.Subscription;
import ie.dbs.filmstudiobooking.model.Invoice;
import ie.dbs.filmstudiobooking.model.Payment;
import ie.dbs.filmstudiobooking.model.RefundRequest;

import ie.dbs.filmstudiobooking.repository.CancellationRequestRepository;
import ie.dbs.filmstudiobooking.repository.SubscriptionRepository;
import ie.dbs.filmstudiobooking.repository.InvoiceRepository;
import ie.dbs.filmstudiobooking.repository.PaymentRepository;
import ie.dbs.filmstudiobooking.repository.RefundRequestRepository;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Objects;

@Service
public class MembershipCancellationService {

    private static final BigDecimal ZERO =
            new BigDecimal("0.00");

    private static final long REFUND_WINDOW_HOURS = 24;

    private final MembershipService membershipService;

    private final MembershipPaymentService
            membershipPaymentService;

    private final SubscriptionRepository
            subscriptionRepository;

    private final CancellationRequestRepository
            cancellationRequestRepository;

    private final RefundRequestRepository
            refundRequestRepository;

    private final InvoiceRepository
            invoiceRepository;

    private final PaymentRepository
            paymentRepository;

    @PersistenceContext
    private EntityManager entityManager;

    // ==========================================
    // CONSTRUCTOR
    // ==========================================

    public MembershipCancellationService(
            MembershipService membershipService,
            MembershipPaymentService membershipPaymentService,
            SubscriptionRepository subscriptionRepository,
            CancellationRequestRepository cancellationRequestRepository,
            RefundRequestRepository refundRequestRepository,
            InvoiceRepository invoiceRepository,
            PaymentRepository paymentRepository) {

        this.membersServiceValidation(membershipService);

        this.membershipService =
                membershipService;

        this.membershipPaymentService =
                membershipPaymentService;

        this.subscriptionRepository =
                subscriptionRepository;

        this.cancellationRequestRepository =
                cancellationRequestRepository;

        this.refundRequestRepository =
                refundRequestRepository;

        this.invoiceRepository =
                invoiceRepository;

        this.paymentRepository =
                paymentRepository;
    }

    private void membersServiceValidation(
            MembershipService service) {

        Objects.requireNonNull(service);
    }

    // ==========================================
    // MEMBERSHIP CANCELLATION PREVIEW
    // ==========================================

    public record CancellationPreview(

            Long subscriptionId,

            String membershipName,

            String membershipType,

            String subscriptionStatus,

            boolean cancellationEligible,

            boolean refundReviewAvailable,

            BigDecimal paidAmount,

            BigDecimal potentialRefundAmount,

            LocalDateTime refundReviewDeadline,

            String message

    ) {
    }

    // ==========================================
    // GET CUSTOMER MEMBERSHIP
    // ==========================================

    @Transactional(readOnly = true)
    public Subscription getCustomerSubscription(
            Long subscriptionId,
            Long customerId) {

        if (subscriptionId == null
                || subscriptionId <= 0
                || customerId == null
                || customerId <= 0) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid membership or customer ID."
            );
        }

        return membershipService
                .getCustomerSubscription(
                        subscriptionId,
                        customerId
                );
    }

    // ==========================================
    // VALIDATE CANCELLATION REASON
    // ==========================================

    private String validateReason(String reason) {

        if (reason == null || reason.isBlank()) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Please provide a cancellation reason."
            );
        }

        String normalizedReason = reason.trim();

        if (normalizedReason.length() > 255) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Cancellation reason cannot exceed "
                            + "255 characters."
            );
        }

        return normalizedReason;
    }

    // ==========================================
    // CHECK EXISTING CANCELLATION
    // ==========================================

    private boolean hasExistingCancellation(
            Long subscriptionId) {

        return cancellationRequestRepository
                .existsBySubscription_SubscriptionIdAndStatusIn(
                        subscriptionId,
                        List.of("PENDING", "APPROVED")
                );
    }

    // ==========================================
    // CHECK EXISTING REFUND RECORDS
    // ==========================================

    private boolean hasExistingRefund(
            Long subscriptionId) {

        return refundRequestRepository
                .existsByCancellationRequest_Subscription_SubscriptionId(
                        subscriptionId
                )

                || !refundRequestRepository
                .findByPayment_Invoice_Subscription_SubscriptionId(
                        subscriptionId
                ).isEmpty();
    }

    // ==========================================
    // VALIDATE MEMBERSHIP TYPE
    // ==========================================

    private boolean hasValidMembershipType(
            Subscription subscription) {

        return subscription != null

                && (subscription.isPlatformMembership()
                || subscription.isVenueMembership());
    }

    // ==========================================
    // VALIDATE PENDING MEMBERSHIP
    // ==========================================

    private boolean isPendingCancellationEligible(
            Subscription subscription,
            Optional<Invoice> invoice,
            LocalDateTime currentTime) {

        return "PENDING".equals(
                subscription.getSubscriptionStatus())

                && subscription.getActivatedAt() == null

                && subscription.getCancelledAt() == null

                && subscription.getExpiryTime() != null

                && subscription.getExpiryTime()
                .isAfter(currentTime)

                && subscription.hasPurchaseSnapshot()

                && invoice.isEmpty();
    }

    // ==========================================
    // VALIDATE ACTIVE MEMBERSHIP
    // ==========================================

    private boolean isActiveCancellationEligible(
            Subscription subscription,
            Optional<Invoice> invoice) {

        if (!subscription.isActive()

                || subscription.getActivatedAt() == null

                || subscription.getCancelledAt() != null

                || invoice.isEmpty()) {

            return false;
        }

        if (!"PAID".equals(
                invoice.get().getPaymentStatus())) {

            return false;
        }

        return membershipPaymentService
                .isVerifiedActiveMembership(
                        subscription
                );
    }

    // ==========================================
    // INTERNAL CANCELLATION ELIGIBILITY
    // ==========================================

    private boolean isEligible(
            Subscription subscription,
            Optional<Invoice> invoice,
            LocalDateTime currentTime) {

        if (!hasValidMembershipType(subscription)) {

            return false;
        }

        if (subscription.getSubscriptionId() == null) {

            return false;
        }

        if (subscription.getCancelledAt() != null) {

            return false;
        }

        if (hasExistingCancellation(
                subscription.getSubscriptionId())) {

            return false;
        }

        if (hasExistingRefund(
                subscription.getSubscriptionId())) {

            return false;
        }

        if ("PENDING".equals(
                subscription.getSubscriptionStatus())) {

            return isPendingCancellationEligible(
                    subscription,
                    invoice,
                    currentTime
            );
        }

        if ("ACTIVE".equals(
                subscription.getSubscriptionStatus())) {

            return isActiveCancellationEligible(
                    subscription,
                    invoice
            );
        }

        return false;
    }

    // ==========================================
    // PUBLIC CANCELLATION ELIGIBILITY
    // ==========================================

    @Transactional(readOnly = true)
    public boolean isCancellationEligible(
            Long subscriptionId,
            Long customerId) {

        Subscription subscription =
                getCustomerSubscription(
                        subscriptionId,
                        customerId
                );

        Optional<Invoice> invoice =
                invoiceRepository
                        .findBySubscription_SubscriptionId(
                                subscriptionId
                        );

        return isEligible(
                subscription,
                invoice,
                LocalDateTime.now()
        );
    }

    // ==========================================
    // GET MEMBERSHIP INVOICE
    // ==========================================

    @Transactional(readOnly = true)
    public Optional<Invoice> findMembershipInvoice(
            Long subscriptionId,
            Long customerId) {

        getCustomerSubscription(
                subscriptionId,
                customerId
        );

        return invoiceRepository
                .findBySubscription_SubscriptionId(
                        subscriptionId
                );
    }

    // ==========================================
    // GET REFUND REVIEW DEADLINE
    // ==========================================

    private LocalDateTime getReviewDeadline(
            Subscription subscription) {

        if (subscription.getActivatedAt() == null) {

            return null;
        }

        return subscription.getActivatedAt()
                .plusHours(REFUND_WINDOW_HOURS);
    }

    @Transactional(readOnly = true)
    public LocalDateTime getRefundReviewDeadline(
            Long subscriptionId,
            Long customerId) {

        Subscription subscription =
                getCustomerSubscription(
                        subscriptionId,
                        customerId
                );

        return getReviewDeadline(subscription);
    }

    // ==========================================
    // CHECK REFUND REVIEW WINDOW
    // ==========================================

    private boolean isWithinRefundReviewWindow(
            Subscription subscription,
            LocalDateTime currentTime) {

        if (!"ACTIVE".equals(
                subscription.getSubscriptionStatus())) {

            return false;
        }

        LocalDateTime activatedAt =
                subscription.getActivatedAt();

        LocalDateTime deadline =
                getReviewDeadline(subscription);

        return activatedAt != null

                && deadline != null

                && !currentTime.isBefore(activatedAt)

                && !currentTime.isAfter(deadline);
    }

    // ==========================================
    // VALIDATE INVOICE RELATIONSHIP
    // ==========================================

    private void validateMembershipInvoice(
            Subscription subscription,
            Invoice invoice) {

        if (invoice == null

                || !invoice.isMembershipSubscriptionInvoice()

                || invoice.getSubscription() == null

                || !Objects.equals(
                invoice.getSubscription()
                        .getSubscriptionId(),
                subscription.getSubscriptionId())) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Invalid membership invoice relationship."
            );
        }

        if (subscription.getSubscriptionPrice() == null

                || subscription.getSubscriptionPrice()
                .signum() <= 0

                || invoice.getTotalAmount() == null

                || invoice.getTotalAmount()
                .signum() <= 0) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Invalid membership invoice amount."
            );
        }

        if (subscription.getSubscriptionPrice()
                .compareTo(invoice.getTotalAmount()) != 0) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Invoice amount does not match "
                            + "the membership price."
            );
        }

        if (!"PAID".equals(
                invoice.getPaymentStatus())) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Membership invoice is not paid."
            );
        }
    }

    // ==========================================
    // VALIDATE MEMBERSHIP PAYMENT
    // ==========================================

    private void validateMembershipPayment(
            Subscription subscription,
            Invoice invoice,
            Payment payment) {

        validateMembershipInvoice(
                subscription,
                invoice
        );

        if (payment == null

                || payment.getPaymentId() == null

                || payment.getInvoice() == null

                || !Objects.equals(
                payment.getInvoice().getInvoiceId(),
                invoice.getInvoiceId())) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Invalid membership payment relationship."
            );
        }

        if (!"COMPLETED".equals(
                payment.getPaymentStatus())) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Membership payment requires review."
            );
        }

        if (payment.getAmount() == null

                || payment.getAmount().signum() <= 0

                || payment.getAmount()
                .compareTo(invoice.getTotalAmount()) != 0) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Payment amount does not match "
                            + "the membership invoice."
            );
        }

        if (payment.getPaymentMethod() == null

                || payment.getPaymentMethod()
                .getName() == null) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Invalid membership payment method."
            );
        }

        String methodName =
                payment.getPaymentMethod()
                        .getName()
                        .trim();

        boolean validCardPayment =

                "Debit Card".equalsIgnoreCase(methodName)

                        || "Credit Card".equalsIgnoreCase(
                        methodName
                );

        if (!validCardPayment) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Payment method requires manual review."
            );
        }

        if (refundRequestRepository
                .existsByPayment_PaymentId(
                        payment.getPaymentId())) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "A refund record already exists "
                            + "for this payment."
            );
        }

        if (!membershipPaymentService
                .hasVerifiedCompletedPayment(
                        subscription
                )) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Membership payment verification failed."
            );
        }
    }

    // ==========================================
    // LOCK MEMBERSHIP PAYMENT
    // ==========================================

    private Payment lockMembershipPayment(
            Subscription subscription,
            Invoice invoice) {

        List<Payment> payments =
                paymentRepository
                        .findByInvoice_InvoiceId(
                                invoice.getInvoiceId()
                        );

        // Membership subscriptions must have
        // exactly one completed payment.

        if (payments.size() != 1) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Membership payment records "
                            + "require manual review."
            );
        }

        Long paymentId =
                payments.getFirst().getPaymentId();

        Payment payment =
                paymentRepository
                        .findByIdForUpdate(paymentId)
                        .orElseThrow(() ->
                                new ResponseStatusException(
                                        HttpStatus.CONFLICT,
                                        "Membership payment not found."
                                ));

        entityManager.refresh(payment);

        validateMembershipPayment(
                subscription,
                invoice,
                payment
        );

        return payment;
    }

    // ==========================================
    // CHECK REFUND REVIEW AVAILABILITY
    // ==========================================

    @Transactional(readOnly = true)
    public boolean isRefundReviewAvailable(
            Long subscriptionId,
            Long customerId) {

        return getCancellationPreview(
                subscriptionId,
                customerId
        ).refundReviewAvailable();
    }

    // ==========================================
    // GET CANCELLATION PREVIEW
    // ==========================================

    @Transactional(readOnly = true)
    public CancellationPreview getCancellationPreview(
            Long subscriptionId,
            Long customerId) {

        Subscription subscription =
                getCustomerSubscription(
                        subscriptionId,
                        customerId
                );

        Optional<Invoice> invoice =
                invoiceRepository
                        .findBySubscription_SubscriptionId(
                                subscriptionId
                        );

        LocalDateTime currentTime =
                LocalDateTime.now();

        boolean eligible =
                isEligible(
                        subscription,
                        invoice,
                        currentTime
                );

        boolean verifiedPayment =

                invoice.isPresent()

                        && membershipPaymentService
                        .hasVerifiedCompletedPayment(
                                subscription
                        );

        BigDecimal paidAmount =
                verifiedPayment

                        ? invoice.get().getTotalAmount()

                        : ZERO;

        boolean refundReviewAvailable =

                eligible

                        && verifiedPayment

                        && isWithinRefundReviewWindow(
                        subscription,
                        currentTime
                );

        BigDecimal potentialRefundAmount =

                refundReviewAvailable

                        ? paidAmount

                        : ZERO;

        String message;

        if (!eligible) {

            message = "This membership is not "
                    + "eligible for cancellation.";

        } else if ("PENDING".equals(
                subscription.getSubscriptionStatus())) {

            message = "Your unpaid membership "
                    + "can be cancelled without a refund.";

        } else if (refundReviewAvailable) {

            message = "Your membership can be cancelled. "
                    + "A refund request will be submitted "
                    + "for manual review. A refund is not "
                    + "guaranteed.";

        } else {

            message = "Your membership can be cancelled "
                    + "without an automatic refund.";
        }

        return new CancellationPreview(

                subscription.getSubscriptionId(),

                subscription.getMembershipName(),

                subscription.getMembershipType(),

                subscription.getSubscriptionStatus(),

                eligible,

                refundReviewAvailable,

                paidAmount,

                potentialRefundAmount,

                getReviewDeadline(subscription),

                message
        );
    }

    // ==========================================
    // CALCULATE POTENTIAL REFUND AMOUNT
    // ==========================================

    @Transactional(readOnly = true)
    public BigDecimal calculatePotentialRefundAmount(
            Long subscriptionId,
            Long customerId) {

        return getCancellationPreview(
                subscriptionId,
                customerId
        ).potentialRefundAmount();
    }

    // ==========================================
    // CALCULATE AUTOMATIC REFUND AMOUNT
    // ==========================================

    @Transactional(readOnly = true)
    public BigDecimal calculateRefundAmount(
            Long subscriptionId,
            Long customerId) {

        getCustomerSubscription(
                subscriptionId,
                customerId
        );

        // Automatic paid refunds are disabled
        // until benefit usage can be verified.

        return ZERO;
    }

    // ==========================================
    // CREATE APPROVED CANCELLATION RECORD
    // ==========================================

    private CancellationRequest createCancellation(
            Subscription subscription,
            String reason,
            LocalDateTime currentTime,
            String adminNotes) {

        CancellationRequest cancellation =
                new CancellationRequest(
                        subscription,
                        reason
                );

        cancellation.setRequestDate(currentTime);

        cancellation.setReviewedDate(currentTime);

        cancellation.setStatus("APPROVED");

        cancellation.setAdminNotes(adminNotes);

        return cancellationRequestRepository
                .saveAndFlush(cancellation);
    }

    // ==========================================
    // CREATE PENDING REFUND REVIEW
    // ==========================================

    private RefundRequest createRefundReview(
            CancellationRequest cancellation,
            Payment payment,
            String reason,
            LocalDateTime currentTime) {

        if (refundRequestRepository
                .existsByPayment_PaymentId(
                        payment.getPaymentId())) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "A refund request already exists."
            );
        }

        RefundRequest refund =
                new RefundRequest(
                        cancellation,
                        payment,
                        payment.getAmount(),
                        reason
                );

        refund.setRefundStatus("PENDING");

        refund.setRequestDate(currentTime);

        refund.setProcessedDate(null);

        // Do not mark the payment or invoice
        // as refunded until a refund is approved
        // and successfully processed.

        return refundRequestRepository
                .saveAndFlush(refund);
    }

    // ==========================================
    // PROCESS MEMBERSHIP CANCELLATION
    // ==========================================

    @Transactional
    public CancellationRequest cancelMembership(
            Long subscriptionId,
            Long customerId,
            String reason) {

        String validatedReason =
                validateReason(reason);

        // Verify customer ownership.

        getCustomerSubscription(
                subscriptionId,
                customerId
        );

        // ==========================================
        // LOCK CUSTOMER AND SUBSCRIPTION
        // ==========================================

        Subscription subscription =
                membershipService
                        .lockCustomerSubscriptionForPayment(
                                subscriptionId,
                                customerId
                        );

        if ("CANCELLED".equals(
                subscription.getSubscriptionStatus())) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "This membership is already cancelled."
            );
        }

        if (hasExistingCancellation(subscriptionId)) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "A cancellation request already exists."
            );
        }

        // ==========================================
        // LOCK EXISTING MEMBERSHIP INVOICE
        // ==========================================

        Optional<Invoice> invoiceOptional =
                invoiceRepository
                        .findMembershipInvoiceForUpdate(
                                subscriptionId
                        );

        if (invoiceOptional.isPresent()) {

            entityManager.refresh(
                    invoiceOptional.get()
            );
        }

        LocalDateTime currentTime =
                LocalDateTime.now();

        if (!isEligible(
                subscription,
                invoiceOptional,
                currentTime)) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "This membership is not eligible "
                            + "for cancellation."
            );
        }

        // ==========================================
        // CANCEL PENDING UNPAID MEMBERSHIP
        // ==========================================

        if ("PENDING".equals(
                subscription.getSubscriptionStatus())) {

            membershipService
                    .cancelPendingSubscription(
                            subscriptionId,
                            customerId,
                            validatedReason
                    );

            return createCancellation(
                    subscription,
                    validatedReason,
                    LocalDateTime.now(),
                    "Unpaid membership cancelled. "
                            + "No refund required."
            );
        }

        // ==========================================
        // VALIDATE ACTIVE PAID MEMBERSHIP
        // ==========================================

        if (!"ACTIVE".equals(
                subscription.getSubscriptionStatus())) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Invalid membership cancellation status."
            );
        }

        Invoice invoice =
                invoiceOptional.orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.CONFLICT,
                                "Membership invoice not found."
                        ));

        validateMembershipInvoice(
                subscription,
                invoice
        );

        // ==========================================
        // LOCK AND VERIFY PAYMENT
        // ==========================================

        Payment payment =
                lockMembershipPayment(
                        subscription,
                        invoice
                );

        // Recheck eligibility after obtaining
        // all required transaction locks.

        currentTime = LocalDateTime.now();

        if (!isEligible(
                subscription,
                invoiceOptional,
                currentTime)) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Membership cancellation eligibility "
                            + "has changed."
            );
        }

        boolean refundReviewAvailable =
                isWithinRefundReviewWindow(
                        subscription,
                        currentTime
                );

        // ==========================================
        // CREATE CANCELLATION RECORD
        // ==========================================

        String adminNotes;

        if (refundReviewAvailable) {

            adminNotes =
                    "Membership cancelled. Refund pending "
                            + "manual benefit usage review.";

        } else {

            adminNotes =
                    "Membership cancelled outside the "
                            + "24-hour refund review window.";
        }

        CancellationRequest cancellation =
                createCancellation(
                        subscription,
                        validatedReason,
                        currentTime,
                        adminNotes
                );

        // ==========================================
        // CREATE REFUND REVIEW IF AVAILABLE
        // ==========================================

        if (refundReviewAvailable) {

            createRefundReview(
                    cancellation,
                    payment,
                    validatedReason,
                    currentTime
            );
        }

        // ==========================================
        // CANCEL MEMBERSHIP SUBSCRIPTION
        // ==========================================

        subscription.setSubscriptionStatus(
                "CANCELLED"
        );

        subscription.setCancelledAt(
                currentTime
        );

        subscription.setCancellationReason(
                validatedReason
        );

        subscription.setAutoRenew(false);

        subscriptionRepository
                .saveAndFlush(subscription);

        // The invoice remains PAID.
        // The payment remains COMPLETED.
        //
        // A pending refund request does not
        // represent a completed refund.
        //
        // Membership benefits are disabled
        // immediately through CANCELLED status.

        return cancellation;
    }

    // ==========================================
    // GET APPROVED MEMBERSHIP CANCELLATION
    // ==========================================

    @Transactional(readOnly = true)
    public CancellationRequest getMembershipCancellation(
            Long subscriptionId,
            Long customerId) {

        Subscription subscription =
                getCustomerSubscription(
                        subscriptionId,
                        customerId
                );

        if (!"CANCELLED".equals(
                subscription.getSubscriptionStatus())) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "This membership has not been cancelled."
            );
        }

        CancellationRequest cancellation =
                cancellationRequestRepository
                        .findFirstBySubscription_SubscriptionIdAndStatusOrderByRequestDateDescCancellationIdDesc(
                                subscriptionId,
                                "APPROVED"
                        )
                        .orElseThrow(() ->
                                new ResponseStatusException(
                                        HttpStatus.NOT_FOUND,
                                        "Membership cancellation "
                                                + "record not found."
                                ));

        if (!cancellation
                .isMembershipSubscriptionCancellation()) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Invalid membership cancellation record."
            );
        }

        return cancellation;
    }

    // ==========================================
    // GET CUSTOMER CANCELLATION HISTORY
    // ==========================================

    @Transactional(readOnly = true)
    public List<CancellationRequest>
    getCustomerCancellationHistory(
            Long customerId) {

        membershipService.getActiveCustomer(
                customerId
        );

        return cancellationRequestRepository
                .findBySubscription_Customer_CustomerIdOrderByRequestDateDesc(
                        customerId
                );
    }

    // ==========================================
    // GET MEMBERSHIP REFUND RECORDS
    // ==========================================

    @Transactional(readOnly = true)
    public List<RefundRequest> getMembershipRefunds(
            Long subscriptionId,
            Long customerId) {

        CancellationRequest cancellation =
                getMembershipCancellation(
                        subscriptionId,
                        customerId
                );

        return refundRequestRepository
                .findByCancellationRequest_CancellationId(
                        cancellation.getCancellationId()
                );
    }

    // ==========================================
    // GET CUSTOMER REFUND HISTORY
    // ==========================================

    @Transactional(readOnly = true)
    public List<RefundRequest>
    getCustomerRefundHistory(
            Long customerId) {

        membershipService.getActiveCustomer(
                customerId
        );

        return refundRequestRepository
                .findByCancellationRequest_Subscription_Customer_CustomerIdOrderByRequestDateDesc(
                        customerId
                );
    }

    // ==========================================
    // GET TOTAL COMPLETED REFUND
    // ==========================================

    @Transactional(readOnly = true)
    public BigDecimal getTotalRefundAmount(
            Long subscriptionId,
            Long customerId) {

        return getMembershipRefunds(
                subscriptionId,
                customerId
        )
                .stream()

                .filter(refund ->
                        "COMPLETED".equals(
                                refund.getRefundStatus()
                        ))

                .filter(refund ->
                        refund.getProcessedDate() != null)

                .map(RefundRequest::getRefundAmount)

                .filter(Objects::nonNull)

                .reduce(
                        ZERO,
                        BigDecimal::add
                );
    }

    // ==========================================
    // GET TOTAL PENDING REFUND
    // ==========================================

    @Transactional(readOnly = true)
    public BigDecimal getPendingRefundAmount(
            Long subscriptionId,
            Long customerId) {

        return getMembershipRefunds(
                subscriptionId,
                customerId
        )
                .stream()

                .filter(refund ->
                        "PENDING".equals(
                                refund.getRefundStatus()
                        ))

                .map(RefundRequest::getRefundAmount)

                .filter(Objects::nonNull)

                .reduce(
                        ZERO,
                        BigDecimal::add
                );
    }

    // ==========================================
    // CHECK PENDING REFUND REVIEW
    // ==========================================

    @Transactional(readOnly = true)
    public boolean hasPendingRefundReview(
            Long subscriptionId,
            Long customerId) {

        getCustomerSubscription(
                subscriptionId,
                customerId
        );

        return refundRequestRepository
                .existsByCancellationRequest_Subscription_SubscriptionIdAndRefundStatus(
                        subscriptionId,
                        "PENDING"
                );
    }
}
