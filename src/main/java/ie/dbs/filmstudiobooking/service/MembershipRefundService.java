
package ie.dbs.filmstudiobooking.service;

import ie.dbs.filmstudiobooking.model.*;
import ie.dbs.filmstudiobooking.repository.*;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.LockModeType;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

@Service
public class MembershipRefundService {

    private final CustomerRepository customerRepository;

    private final SubscriptionRepository
            subscriptionRepository;

    private final InvoiceRepository invoiceRepository;

    private final PaymentRepository paymentRepository;

    private final CancellationRequestRepository
            cancellationRequestRepository;

    private final RefundRequestRepository
            refundRequestRepository;

    private final MembershipPaymentService
            membershipPaymentService;

    private final VenueManagementAccessService
            accessService;

    @PersistenceContext
    private EntityManager entityManager;

    private static final int REVIEW_NOTES_MAX_LENGTH = 1000;

    private static final int REFUND_WINDOW_HOURS = 24;

    // ==========================================
    // CONSTRUCTOR
    // ==========================================

    public MembershipRefundService(
            CustomerRepository customerRepository,
            SubscriptionRepository subscriptionRepository,
            InvoiceRepository invoiceRepository,
            PaymentRepository paymentRepository,
            CancellationRequestRepository cancellationRequestRepository,
            RefundRequestRepository refundRequestRepository,
            MembershipPaymentService membershipPaymentService,
            VenueManagementAccessService accessService) {

        this.customerRepository = customerRepository;

        this.subscriptionRepository =
                subscriptionRepository;

        this.invoiceRepository = invoiceRepository;

        this.paymentRepository = paymentRepository;

        this.cancellationRequestRepository =
                cancellationRequestRepository;

        this.refundRequestRepository =
                refundRequestRepository;

        this.membershipPaymentService =
                membershipPaymentService;

        this.accessService = accessService;
    }

    // ==========================================
    // REFUND REVIEW PREVIEW
    // ==========================================

    public record RefundReviewPreview(

            Long refundId,

            Long subscriptionId,

            String membershipName,

            String membershipType,

            String refundStatus,

            BigDecimal refundAmount,

            boolean paymentVerified,

            boolean benefitUsageVerified,

            boolean approvalAvailable,

            boolean rejectionAvailable,

            String message

    ) {
    }

    // ==========================================
    // ADMINISTRATOR AUTHENTICATION
    // ==========================================

    private Customer getAuthenticatedAdministrator() {

        if (!accessService.isAdministrator()) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Administrator access is required."
            );
        }

        Authentication authentication =
                SecurityContextHolder.getContext()
                        .getAuthentication();

        if (authentication == null
                || !authentication.isAuthenticated()) {

            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Please log in to continue."
            );
        }

        Customer administrator =
                customerRepository
                        .findByEmailIgnoreCaseAndActiveTrue(
                                authentication.getName()
                        )
                        .orElseThrow(() ->
                                new ResponseStatusException(
                                        HttpStatus.FORBIDDEN,
                                        "Administrator account is unavailable."
                                ));

        if (administrator.getCustomerId() == null

                || !administrator.isRegistered()

                || !"ADMIN".equals(
                administrator.getRole())) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Invalid administrator account."
            );
        }

        return administrator;
    }

    // ==========================================
    // VALIDATE REFUND ID
    // ==========================================

    private void validateRefundId(Long refundId) {

        if (refundId == null || refundId <= 0) {

            throw new IllegalArgumentException(
                    "A valid refund ID is required."
            );
        }
    }

    // ==========================================
    // VALIDATE ADMINISTRATOR REVIEW NOTES
    // ==========================================

    private String validateReviewNotes(
            String reviewNotes) {

        if (reviewNotes == null
                || reviewNotes.isBlank()) {

            throw new IllegalArgumentException(
                    "Please provide a reason for the refund decision."
            );
        }

        String notes = reviewNotes.trim();

        if (notes.length() > REVIEW_NOTES_MAX_LENGTH) {

            throw new IllegalArgumentException(
                    "Review notes cannot exceed "
                            + REVIEW_NOTES_MAX_LENGTH
                            + " characters."
            );
        }

        return notes;
    }

    // ==========================================
    // VALIDATE FINANCIAL AMOUNT
    // ==========================================

    private boolean isValidAmount(
            BigDecimal amount) {

        return amount != null

                && amount.signum() > 0

                && amount.compareTo(
                new BigDecimal("99999999.99")) <= 0

                && amount.stripTrailingZeros()
                .scale() <= 2;
    }

    // ==========================================
    // FIND MEMBERSHIP REFUND
    // ==========================================

    private RefundRequest findMembershipRefund(
            Long refundId) {

        validateRefundId(refundId);

        RefundRequest refund =
                refundRequestRepository
                        .findById(refundId)
                        .orElseThrow(() ->
                                new ResponseStatusException(
                                        HttpStatus.NOT_FOUND,
                                        "Refund request was not found."
                                ));

        if (!refund.isMembershipRefund()) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "This is not a membership refund request."
            );
        }

        return refund;
    }

    // ==========================================
    // GET MEMBERSHIP REFUND
    // ==========================================

    @Transactional(readOnly = true)
    public RefundRequest getRefundRequest(
            Long refundId) {

        getAuthenticatedAdministrator();

        return findMembershipRefund(refundId);
    }

    // ==========================================
    // GET ALL MEMBERSHIP REFUNDS
    // ==========================================

    @Transactional(readOnly = true)
    public List<RefundRequest> getMembershipRefunds() {

        getAuthenticatedAdministrator();

        return refundRequestRepository.findAll()
                .stream()
                .filter(RefundRequest::isMembershipRefund)
                .toList();
    }

    // ==========================================
    // GET PENDING MEMBERSHIP REFUNDS
    // ==========================================

    @Transactional(readOnly = true)
    public List<RefundRequest> getPendingRefunds() {

        return getMembershipRefunds()
                .stream()
                .filter(RefundRequest::isPending)
                .toList();
    }

    // ==========================================
    // VALIDATE REFUND RELATIONSHIPS
    // ==========================================

    private Subscription validateRelationships(
            RefundRequest refund) {

        if (refund == null
                || !refund.isMembershipRefund()) {

            throw new IllegalStateException(
                    "Invalid membership refund."
            );
        }

        CancellationRequest cancellation =
                refund.getCancellationRequest();

        Subscription subscription =
                cancellation.getSubscription();

        Payment payment = refund.getPayment();

        if (subscription == null

                || subscription.getSubscriptionId() == null

                || subscription.getCustomer() == null

                || subscription.getCustomer()
                .getCustomerId() == null

                || !subscription.hasPurchaseSnapshot()

                || payment == null

                || payment.getPaymentId() == null

                || payment.getInvoice() == null) {

            throw new IllegalStateException(
                    "Membership refund relationships are incomplete."
            );
        }

        Invoice invoice = payment.getInvoice();

        if (invoice.getInvoiceId() == null

                || !invoice.isMembershipSubscriptionInvoice()

                || invoice.getSubscription() == null

                || !Objects.equals(
                subscription.getSubscriptionId(),
                invoice.getSubscription()
                        .getSubscriptionId())) {

            throw new IllegalStateException(
                    "Refund payment does not belong "
                            + "to this membership."
            );
        }

        return subscription;
    }

    // ==========================================
    // VALIDATE CANCELLATION AND REVIEW WINDOW
    // ==========================================

    private void validateCancellation(
            RefundRequest refund,
            Subscription subscription) {

        CancellationRequest cancellation =
                refund.getCancellationRequest();

        if (!"CANCELLED".equals(
                subscription.getSubscriptionStatus())) {

            throw new IllegalStateException(
                    "The membership must be cancelled first."
            );
        }

        if (!"APPROVED".equals(
                cancellation.getStatus())) {

            throw new IllegalStateException(
                    "The membership cancellation is not approved."
            );
        }

        LocalDateTime activatedAt =
                subscription.getActivatedAt();

        LocalDateTime cancelledAt =
                subscription.getCancelledAt();

        LocalDateTime requestDate =
                refund.getRequestDate();

        LocalDateTime cancellationDate =
                cancellation.getRequestDate();

        if (activatedAt == null

                || cancelledAt == null

                || requestDate == null

                || cancellationDate == null) {

            throw new IllegalStateException(
                    "Membership cancellation dates are incomplete."
            );
        }

        LocalDateTime deadline =
                activatedAt.plusHours(
                        REFUND_WINDOW_HOURS
                );

        if (cancelledAt.isBefore(activatedAt)

                || cancellationDate.isBefore(activatedAt)

                || requestDate.isBefore(cancellationDate)

                || cancelledAt.isAfter(deadline)

                || requestDate.isAfter(deadline)

                || cancelledAt.isAfter(LocalDateTime.now())

                || requestDate.isAfter(LocalDateTime.now())) {

            throw new IllegalStateException(
                    "The refund request does not satisfy "
                            + "the membership refund review window."
            );
        }

        List<CancellationRequest> cancellations =
                cancellationRequestRepository
                        .findBySubscription_SubscriptionId(
                                subscription.getSubscriptionId()
                        );

        long approvedCancellations =
                cancellations.stream()
                        .filter(item ->
                                "APPROVED".equals(
                                        item.getStatus()
                                ))
                        .count();

        if (approvedCancellations != 1) {

            throw new IllegalStateException(
                    "Membership cancellation records "
                            + "require administrative investigation."
            );
        }
    }

    // ==========================================
    // VALIDATE ORIGINAL PAYMENT
    // ==========================================

    private void validateOriginalPayment(
            RefundRequest refund,
            Subscription subscription) {

        Payment payment = refund.getPayment();

        Invoice invoice = payment.getInvoice();

        if (!"PAID".equals(
                invoice.getPaymentStatus())) {

            throw new IllegalStateException(
                    "The original membership invoice is not paid."
            );
        }

        if (!"COMPLETED".equals(
                payment.getPaymentStatus())) {

            throw new IllegalStateException(
                    "The original payment is not completed."
            );
        }

        if (!membershipPaymentService
                .hasVerifiedCompletedPayment(subscription)) {

            throw new IllegalStateException(
                    "Original membership payment verification failed."
            );
        }

        BigDecimal refundAmount =
                refund.getRefundAmount();

        BigDecimal paymentAmount =
                payment.getAmount();

        BigDecimal invoiceAmount =
                invoice.getTotalAmount();

        BigDecimal subscriptionPrice =
                subscription.getSubscriptionPrice();

        if (!isValidAmount(refundAmount)

                || !isValidAmount(paymentAmount)

                || !isValidAmount(invoiceAmount)

                || !isValidAmount(subscriptionPrice)) {

            throw new IllegalStateException(
                    "Invalid membership financial amounts."
            );
        }

        if (refundAmount.compareTo(paymentAmount) != 0

                || refundAmount.compareTo(invoiceAmount) != 0

                || refundAmount.compareTo(subscriptionPrice) != 0) {

            throw new IllegalStateException(
                    "The refund amount does not match "
                            + "the original membership payment."
            );
        }
    }

    // ==========================================
    // PREVENT DUPLICATE REFUNDS
    // ==========================================

    private void validateDuplicateRefunds(
            RefundRequest refund,
            Subscription subscription) {

        List<RefundRequest> paymentRefunds =
                refundRequestRepository
                        .findByPayment_PaymentId(
                                refund.getPayment()
                                        .getPaymentId()
                        );

        List<RefundRequest> membershipRefunds =
                refundRequestRepository
                        .findByCancellationRequest_Subscription_SubscriptionId(
                                subscription.getSubscriptionId()
                        );

        List<RefundRequest> invoiceRefunds =
                refundRequestRepository
                        .findByPayment_Invoice_Subscription_SubscriptionId(
                                subscription.getSubscriptionId()
                        );

        if (paymentRefunds.size() != 1

                || membershipRefunds.size() != 1

                || invoiceRefunds.size() != 1) {

            throw new IllegalStateException(
                    "Duplicate or inconsistent refund records detected."
            );
        }

        if (!Objects.equals(
                paymentRefunds.getFirst().getRefundId(),
                refund.getRefundId())

                || !Objects.equals(
                membershipRefunds.getFirst().getRefundId(),
                refund.getRefundId())

                || !Objects.equals(
                invoiceRefunds.getFirst().getRefundId(),
                refund.getRefundId())) {

            throw new IllegalStateException(
                    "Refund records do not match."
            );
        }
    }

    // ==========================================
    // VALIDATE PENDING REFUND
    // ==========================================

    private Subscription validatePendingRefund(
            RefundRequest refund) {

        if (!refund.isPending()) {

            throw new IllegalStateException(
                    "This refund request has already been processed."
            );
        }

        if (refund.getProcessedDate() != null

                || refund.getReviewedDate() != null

                || refund.getReviewedBy() != null

                || refund.getReviewNotes() != null) {

            throw new IllegalStateException(
                    "The pending refund contains "
                            + "inconsistent review information."
            );
        }

        Subscription subscription =
                validateRelationships(refund);

        validateCancellation(
                refund,
                subscription
        );

        validateOriginalPayment(
                refund,
                subscription
        );

        validateDuplicateRefunds(
                refund,
                subscription
        );

        return subscription;
    }

    // ==========================================
    // MEMBERSHIP BENEFIT USAGE VERIFICATION
    // ==========================================

    private boolean isBenefitUsageVerified(
            Subscription subscription) {

        // IMPORTANT:
        // Membership benefit usage tracking has
        // not yet been implemented.
        //
        // Returning false prevents refund approval
        // until actual usage can be verified.
        //
        // Do not change this to true manually.

        return false;
    }

    // ==========================================
    // REFUND REVIEW PREVIEW
    // ==========================================

    @Transactional(readOnly = true)
    public RefundReviewPreview getRefundReviewPreview(
            Long refundId) {

        getAuthenticatedAdministrator();

        RefundRequest refund =
                findMembershipRefund(refundId);

        Subscription subscription =
                validateRelationships(refund);

        boolean paymentVerified =
                membershipPaymentService
                        .hasVerifiedCompletedPayment(
                                subscription
                        );

        boolean benefitUsageVerified = false;

        boolean approvalAvailable = false;

        boolean rejectionAvailable = false;

        String message;

        if (!refund.isPending()) {

            message =
                    "This refund request has already been processed.";

        } else {

            try {

                validatePendingRefund(refund);

                benefitUsageVerified =
                        isBenefitUsageVerified(subscription);

                approvalAvailable =
                        benefitUsageVerified;

                rejectionAvailable = true;

                message = benefitUsageVerified

                        ? "Refund is available for administrative review."

                        : "Refund approval is unavailable until "
                        + "membership benefit usage can be verified.";

            } catch (IllegalStateException exception) {

                message = exception.getMessage();
            }
        }

        return new RefundReviewPreview(

                refund.getRefundId(),

                subscription.getSubscriptionId(),

                subscription.getMembershipName(),

                subscription.getMembershipType(),

                refund.getRefundStatus(),

                refund.getRefundAmount(),

                paymentVerified,

                benefitUsageVerified,

                approvalAvailable,

                rejectionAvailable,

                message
        );
    }

    // ==========================================
    // LOCK MEMBERSHIP REFUND RECORDS
    // ==========================================

    private RefundRequest lockRefundRecords(
            Long refundId) {

        RefundRequest initialRefund =
                findMembershipRefund(refundId);

        Subscription initialSubscription =
                validateRelationships(initialRefund);

        Long subscriptionId =
                initialSubscription.getSubscriptionId();

        Long customerId =
                initialSubscription.getCustomer()
                        .getCustomerId();

        Long cancellationId =
                initialRefund.getCancellationRequest()
                        .getCancellationId();

        Long paymentId =
                initialRefund.getPayment()
                        .getPaymentId();

        Long invoiceId =
                initialRefund.getPayment()
                        .getInvoice()
                        .getInvoiceId();

        // ======================================
        // LOCK MEMBERSHIP CUSTOMER
        // ======================================

        Customer customer =
                customerRepository
                        .findByIdForUpdate(customerId)
                        .orElseThrow(() ->
                                new IllegalStateException(
                                        "Membership customer was not found."
                                ));

        entityManager.refresh(customer);

        // ======================================
        // LOCK SUBSCRIPTION
        // ======================================

        Subscription subscription =
                subscriptionRepository
                        .findByIdForUpdate(subscriptionId)
                        .orElseThrow(() ->
                                new IllegalStateException(
                                        "Membership subscription was not found."
                                ));

        entityManager.refresh(subscription);

        if (subscription.getCustomer() == null

                || !Objects.equals(
                subscription.getCustomer().getCustomerId(),
                customerId)) {

            throw new IllegalStateException(
                    "Membership customer relationship changed."
            );
        }

        // ======================================
        // LOCK INVOICE
        // ======================================

        Invoice invoice =
                invoiceRepository
                        .findMembershipInvoiceForUpdate(
                                subscriptionId
                        )
                        .orElseThrow(() ->
                                new IllegalStateException(
                                        "Membership invoice was not found."
                                ));

        entityManager.refresh(invoice);

        if (!Objects.equals(
                invoice.getInvoiceId(),
                invoiceId)) {

            throw new IllegalStateException(
                    "Membership invoice relationship changed."
            );
        }

        // ======================================
        // LOCK ORIGINAL PAYMENT
        // ======================================

        Payment payment =
                paymentRepository
                        .findByIdForUpdate(paymentId)
                        .orElseThrow(() ->
                                new IllegalStateException(
                                        "Membership payment was not found."
                                ));

        entityManager.refresh(payment);

        // ======================================
        // LOCK CANCELLATION
        // ======================================

        CancellationRequest cancellation =
                entityManager.find(
                        CancellationRequest.class,
                        cancellationId,
                        LockModeType.PESSIMISTIC_WRITE
                );

        if (cancellation == null) {

            throw new IllegalStateException(
                    "Membership cancellation was not found."
            );
        }

        entityManager.refresh(
                cancellation,
                LockModeType.PESSIMISTIC_WRITE
        );

        // ======================================
        // LOCK REFUND REQUEST
        // ======================================

        RefundRequest refund =
                entityManager.find(
                        RefundRequest.class,
                        refundId,
                        LockModeType.PESSIMISTIC_WRITE
                );

        if (refund == null) {

            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Refund request was not found."
            );
        }

        entityManager.refresh(
                refund,
                LockModeType.PESSIMISTIC_WRITE
        );

        Subscription verifiedSubscription =
                validateRelationships(refund);

        if (!Objects.equals(
                verifiedSubscription.getSubscriptionId(),
                subscriptionId)

                || !Objects.equals(
                refund.getCancellationRequest()
                        .getCancellationId(),
                cancellationId)

                || !Objects.equals(
                refund.getPayment().getPaymentId(),
                paymentId)

                || !Objects.equals(
                refund.getPayment().getInvoice()
                        .getInvoiceId(),
                invoiceId)) {

            throw new IllegalStateException(
                    "Refund relationships changed during processing."
            );
        }

        return refund;
    }

    // ==========================================
    // APPROVE MEMBERSHIP REFUND
    // ==========================================

    @Transactional
    public RefundRequest approveRefund(
            Long refundId,
            String reviewNotes) {

        getAuthenticatedAdministrator();

        String notes =
                validateReviewNotes(reviewNotes);

        RefundRequest refund =
                lockRefundRecords(refundId);

        Subscription subscription =
                validatePendingRefund(refund);

        // ======================================
        // MANDATORY BENEFIT USAGE SAFEGUARD
        // ======================================

        if (!isBenefitUsageVerified(subscription)) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Refund approval is disabled until "
                            + "membership benefit usage "
                            + "can be verified."
            );
        }

        Customer administrator =
                getAuthenticatedAdministrator();

        Payment payment = refund.getPayment();

        Invoice invoice = payment.getInvoice();

        LocalDateTime currentTime =
                LocalDateTime.now();

        // ======================================
        // SIMULATED REFUND ONLY
        // ======================================

        payment.setPaymentStatus("REFUNDED");

        invoice.setPaymentStatus("REFUNDED");

        refund.setRefundStatus("COMPLETED");

        refund.setReviewNotes(notes);

        refund.setReviewedBy(administrator);

        refund.setReviewedDate(currentTime);

        refund.setProcessedDate(currentTime);

        paymentRepository.saveAndFlush(payment);

        invoiceRepository.saveAndFlush(invoice);

        return refundRequestRepository
                .saveAndFlush(refund);
    }

    // ==========================================
    // REJECT MEMBERSHIP REFUND
    // ==========================================

    @Transactional
    public RefundRequest rejectRefund(
            Long refundId,
            String reviewNotes) {

        getAuthenticatedAdministrator();

        String notes =
                validateReviewNotes(reviewNotes);

        RefundRequest refund =
                lockRefundRecords(refundId);

        validatePendingRefund(refund);

        // ======================================
        // KEEP DECISIONS PENDING UNTIL BENEFIT
        // USAGE REVIEW POLICY IS IMPLEMENTED
        // ======================================

        throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Refund rejection is disabled until "
                        + "the refund review policy and "
                        + "benefit usage verification "
                        + "are implemented."
        );
    }

    // ==========================================
    // REFUND APPROVAL AVAILABILITY
    // ==========================================

    @Transactional(readOnly = true)
    public boolean isRefundApprovalAvailable(
            Long refundId) {

        return getRefundReviewPreview(refundId)
                .approvalAvailable();
    }

    // ==========================================
    // REFUND REJECTION AVAILABILITY
    // ==========================================

    @Transactional(readOnly = true)
    public boolean isRefundRejectionAvailable(
            Long refundId) {

        getAuthenticatedAdministrator();

        findMembershipRefund(refundId);

        // Rejection remains disabled until
        // the complete review policy is ready.

        return false;
    }

    // ==========================================
    // TOTAL PENDING MEMBERSHIP REFUND AMOUNT
    // ==========================================

    @Transactional(readOnly = true)
    public BigDecimal getTotalPendingRefundAmount() {

        return getPendingRefunds()
                .stream()
                .map(RefundRequest::getRefundAmount)
                .filter(this::isValidAmount)
                .reduce(
                        new BigDecimal("0.00"),
                        BigDecimal::add
                );
    }

    // ==========================================
    // TOTAL RECORDED COMPLETED REFUNDS
    // ==========================================

    @Transactional(readOnly = true)
    public BigDecimal getTotalCompletedRefundAmount() {

        return getMembershipRefunds()
                .stream()
                .filter(RefundRequest::isCompleted)
                .filter(refund ->
                        refund.getProcessedDate() != null)
                .map(RefundRequest::getRefundAmount)
                .filter(this::isValidAmount)
                .reduce(
                        new BigDecimal("0.00"),
                        BigDecimal::add
                );
    }
}
