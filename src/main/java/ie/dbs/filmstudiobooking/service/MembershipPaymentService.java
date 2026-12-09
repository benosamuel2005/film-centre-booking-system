
package ie.dbs.filmstudiobooking.service;

import ie.dbs.filmstudiobooking.model.*;
import ie.dbs.filmstudiobooking.repository.*;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

@Service
public class MembershipPaymentService {

    private final MembershipService membershipService;

    private final SubscriptionRepository
            subscriptionRepository;

    private final InvoiceRepository invoiceRepository;

    private final PaymentRepository paymentRepository;

    private final PaymentMethodRepository
            paymentMethodRepository;

    // ==========================================
    // CONSTRUCTOR
    // ==========================================

    public MembershipPaymentService(
            MembershipService membershipService,
            SubscriptionRepository subscriptionRepository,
            InvoiceRepository invoiceRepository,
            PaymentRepository paymentRepository,
            PaymentMethodRepository paymentMethodRepository) {

        this.membershipService = membershipService;

        this.subscriptionRepository =
                subscriptionRepository;

        this.invoiceRepository = invoiceRepository;

        this.paymentRepository = paymentRepository;

        this.paymentMethodRepository =
                paymentMethodRepository;
    }

    // ==========================================
    // CUSTOMER SUBSCRIPTION OWNERSHIP
    // ==========================================

    @Transactional(readOnly = true)
    public Subscription getCustomerSubscription(
            Long subscriptionId,
            Long customerId) {

        return membershipService
                .getCustomerSubscription(
                        subscriptionId,
                        customerId
                );
    }

    // ==========================================
    // SUPPORTED MEMBERSHIP PAYMENT METHODS
    // ==========================================

    private boolean isSupportedPaymentMethod(
            PaymentMethod paymentMethod) {

        if (paymentMethod == null
                || paymentMethod.getName() == null) {

            return false;
        }

        String methodName =
                paymentMethod.getName().trim();

        return "Debit Card".equalsIgnoreCase(methodName)

                || "Credit Card".equalsIgnoreCase(methodName);
    }

    // ==========================================
    // AVAILABLE PAYMENT METHODS
    // ==========================================

    @Transactional(readOnly = true)
    public List<PaymentMethod>
    getAvailablePaymentMethods() {

        return paymentMethodRepository
                .findByActiveTrue()
                .stream()
                .filter(this::isSupportedPaymentMethod)
                .toList();
    }

    // ==========================================
    // VALIDATE PAYMENT METHOD
    // ==========================================

    private PaymentMethod validatePaymentMethod(
            Long paymentMethodId) {

        if (paymentMethodId == null
                || paymentMethodId <= 0) {

            throw new IllegalArgumentException(
                    "Please select a valid payment method."
            );
        }

        PaymentMethod paymentMethod =
                paymentMethodRepository
                        .findById(paymentMethodId)
                        .orElseThrow(() ->
                                new IllegalArgumentException(
                                        "Invalid payment method."
                                ));

        if (!Boolean.TRUE.equals(
                paymentMethod.getActive())) {

            throw new IllegalArgumentException(
                    "This payment method is unavailable."
            );
        }

        if (!isSupportedPaymentMethod(paymentMethod)) {

            throw new IllegalArgumentException(
                    "Membership purchases require "
                            + "a debit or credit card."
            );
        }

        return paymentMethod;
    }

    // ==========================================
    // VALIDATE MEMBERSHIP AMOUNT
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
    // PAYMENT AVAILABILITY
    // ==========================================

    @Transactional(readOnly = true)
    public boolean isPaymentAvailable(
            Subscription subscription) {

        if (subscription == null

                || subscription.getSubscriptionId() == null

                || !subscription.isPaymentWindowOpen()

                || !subscription.hasPurchaseSnapshot()

                || !isValidAmount(
                subscription.getSubscriptionPrice())) {

            return false;
        }

        return !invoiceRepository
                .existsBySubscription_SubscriptionId(
                        subscription.getSubscriptionId()
                );
    }

    // ==========================================
    // VALIDATE SUBSCRIPTION FOR PAYMENT
    // ==========================================

    private void validateSubscriptionForPayment(
            Subscription subscription) {

        if (subscription == null) {

            throw new IllegalArgumentException(
                    "Membership subscription not found."
            );
        }

        if ("CANCELLED".equals(
                subscription.getSubscriptionStatus())) {

            throw new IllegalStateException(
                    "This membership has been cancelled."
            );
        }

        if (subscription.isExpired()) {

            throw new IllegalStateException(
                    "Your membership purchase has expired. "
                            + "Please create a new purchase."
            );
        }

        if (!"PENDING".equals(
                subscription.getSubscriptionStatus())) {

            throw new IllegalStateException(
                    "This membership is not awaiting payment."
            );
        }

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

        if (!isValidAmount(
                subscription.getSubscriptionPrice())) {

            throw new IllegalStateException(
                    "Invalid membership purchase amount."
            );
        }

        if (!subscription.isPlatformMembership()
                && !subscription.isVenueMembership()) {

            throw new IllegalStateException(
                    "Invalid membership type."
            );
        }
    }

    // ==========================================
    // GENERATE UNIQUE TRANSACTION REFERENCE
    // ==========================================

    private String generateTransactionReference(
            Subscription subscription) {

        String prefix;

        if (subscription.isPlatformMembership()) {

            prefix = "SIM-PM-";

        } else if (subscription.isVenueMembership()) {

            prefix = "SIM-VM-";

        } else {

            throw new IllegalStateException(
                    "Invalid membership type."
            );
        }

        return prefix + UUID.randomUUID();
    }

    // ==========================================
    // FIND CUSTOMER MEMBERSHIP INVOICE
    // ==========================================

    @Transactional(readOnly = true)
    public Optional<Invoice> findMembershipInvoice(
            Long subscriptionId,
            Long customerId) {

        membershipService.getCustomerSubscription(
                subscriptionId,
                customerId
        );

        return invoiceRepository
                .findBySubscription_SubscriptionIdAndSubscription_Customer_CustomerId(
                        subscriptionId,
                        customerId
                );
    }

    // ==========================================
    // VALIDATE COMPLETED MEMBERSHIP PAYMENT
    // ==========================================

    private boolean isValidCompletedPayment(
            Subscription subscription,
            Invoice invoice) {

        if (subscription == null

                || subscription.getSubscriptionId() == null

                || !subscription.hasPurchaseSnapshot()

                || invoice == null

                || invoice.getInvoiceId() == null

                || !invoice.isMembershipSubscriptionInvoice()

                || invoice.getSubscription() == null

                || !Objects.equals(
                invoice.getSubscription()
                        .getSubscriptionId(),
                subscription.getSubscriptionId())) {

            return false;
        }

        if (!"PAID".equals(
                invoice.getPaymentStatus())) {

            return false;
        }

        BigDecimal subscriptionPrice =
                subscription.getSubscriptionPrice();

        BigDecimal invoiceAmount =
                invoice.getTotalAmount();

        if (!isValidAmount(subscriptionPrice)

                || !isValidAmount(invoiceAmount)

                || subscriptionPrice.compareTo(
                invoiceAmount) != 0) {

            return false;
        }

        List<Payment> payments =
                paymentRepository
                        .findByInvoice_InvoiceId(
                                invoice.getInvoiceId()
                        );

        // Memberships require exactly one
        // completed full payment.

        if (payments.size() != 1) {

            return false;
        }

        Payment payment = payments.getFirst();

        if (!"COMPLETED".equals(
                payment.getPaymentStatus())) {

            return false;
        }

        if (payment.getInvoice() == null

                || !Objects.equals(
                payment.getInvoice().getInvoiceId(),
                invoice.getInvoiceId())) {

            return false;
        }

        if (!isValidAmount(payment.getAmount())

                || payment.getAmount().compareTo(
                invoiceAmount) != 0) {

            return false;
        }

        if (!isSupportedPaymentMethod(
                payment.getPaymentMethod())) {

            return false;
        }

        if (payment.getPaymentDate() == null
                || invoice.getInvoiceDate() == null) {

            return false;
        }

        String transactionReference =
                payment.getTransactionReference();

        if (transactionReference == null
                || transactionReference.isBlank()) {

            return false;
        }

        String expectedPrefix =
                subscription.isPlatformMembership()
                        ? "SIM-PM-"
                        : "SIM-VM-";

        if (!transactionReference.startsWith(
                expectedPrefix)) {

            return false;
        }

        try {

            UUID.fromString(
                    transactionReference.substring(
                            expectedPrefix.length()
                    )
            );

        } catch (IllegalArgumentException exception) {

            return false;
        }

        return true;
    }

    // ==========================================
    // VERIFY EXISTING MEMBERSHIP PAYMENT
    // ==========================================

    @Transactional(readOnly = true)
    public boolean hasVerifiedCompletedPayment(
            Subscription subscription) {

        if (subscription == null
                || subscription.getSubscriptionId() == null) {

            return false;
        }

        Optional<Invoice> invoice =
                invoiceRepository
                        .findBySubscription_SubscriptionId(
                                subscription.getSubscriptionId()
                        );

        return invoice.isPresent()

                && isValidCompletedPayment(
                subscription,
                invoice.get()
        );
    }

    // ==========================================
    // VERIFY ACTIVE PAID MEMBERSHIP
    // Used later by MembershipDiscountService.
    // ==========================================

    @Transactional(readOnly = true)
    public boolean isVerifiedActiveMembership(
            Subscription subscription) {

        return subscription != null

                && subscription.isActive()

                && hasVerifiedCompletedPayment(subscription);
    }

    // ==========================================
    // PROCESS MEMBERSHIP PAYMENT
    // ==========================================

    @Transactional
    public Invoice processPayment(
            Long subscriptionId,
            Long customerId,
            Long paymentMethodId) {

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

            throw new IllegalStateException(
                    "This membership has been cancelled."
            );
        }

        // ==========================================
        // PREVENT DUPLICATE PAYMENTS
        // ==========================================

        Optional<Invoice> existingInvoice =
                invoiceRepository
                        .findMembershipInvoiceForUpdate(
                                subscriptionId
                        );

        if (existingInvoice.isPresent()) {

            Invoice invoice =
                    existingInvoice.get();

            String subscriptionStatus =
                    subscription.getSubscriptionStatus();

            boolean validSubscriptionStatus =
                    "ACTIVE".equals(subscriptionStatus)

                            || "EXPIRED".equals(
                            subscriptionStatus);

            if (!validSubscriptionStatus

                    || subscription.getActivatedAt() == null

                    || subscription.getCancelledAt() != null

                    || !isValidCompletedPayment(
                    subscription,
                    invoice)) {

                throw new IllegalStateException(
                        "The existing membership payment "
                                + "requires administrative review."
                );
            }

            // Return the existing successful invoice
            // instead of creating another payment.

            return invoice;
        }

        // ==========================================
        // VALIDATE PENDING MEMBERSHIP
        // ==========================================

        validateSubscriptionForPayment(subscription);

        // ==========================================
        // VALIDATE PAYMENT METHOD
        // ==========================================

        PaymentMethod paymentMethod =
                validatePaymentMethod(paymentMethodId);

        // ==========================================
        // REVALIDATE MEMBERSHIP AVAILABILITY
        // ==========================================

        subscription = membershipService
                .prepareSubscriptionForPayment(
                        subscriptionId,
                        customerId
                );

        validateSubscriptionForPayment(subscription);

        // ==========================================
        // FINAL PAYMENT DEADLINE CHECK
        // ==========================================

        LocalDateTime currentTime =
                LocalDateTime.now();

        LocalDate paymentDate =
                currentTime.toLocalDate();

        if (subscription.getExpiryTime() == null

                || !currentTime.isBefore(
                subscription.getExpiryTime())) {

            throw new IllegalStateException(
                    "Your membership payment window has expired."
            );
        }

        if (!paymentDate.equals(
                subscription.getStartDate())) {

            throw new IllegalStateException(
                    "The payment date changed during processing. "
                            + "Please try again."
            );
        }

        BigDecimal totalAmount =
                subscription.getSubscriptionPrice();

        if (!isValidAmount(totalAmount)) {

            throw new IllegalStateException(
                    "Invalid membership payment amount."
            );
        }

        // ==========================================
        // CREATE MEMBERSHIP INVOICE
        // ==========================================

        Invoice invoice = new Invoice(
                subscription,
                totalAmount
        );

        invoice.setInvoiceDate(currentTime);

        invoice.setPaymentStatus("PAID");

        Invoice savedInvoice =
                invoiceRepository
                        .saveAndFlush(invoice);

        // ==========================================
        // CREATE SIMULATED PAYMENT RECORD
        // ==========================================

        Payment payment = new Payment(
                savedInvoice,
                totalAmount,
                paymentMethod
        );

        payment.setPaymentDate(currentTime);

        payment.setTransactionReference(
                generateTransactionReference(subscription)
        );

        // Academic simulation only.
        // No real card details or money are processed.

        payment.setPaymentStatus("COMPLETED");

        paymentRepository.saveAndFlush(payment);

        // ==========================================
        // VERIFY PAYMENT BEFORE ACTIVATION
        // ==========================================

        if (!isValidCompletedPayment(
                subscription,
                savedInvoice)) {

            throw new IllegalStateException(
                    "Membership payment verification failed."
            );
        }

        // ==========================================
        // ACTIVATE MEMBERSHIP
        // ==========================================

        subscription.setSubscriptionStatus("ACTIVE");

        subscription.setActivatedAt(currentTime);

        subscription.setAutoRenew(false);

        subscriptionRepository
                .saveAndFlush(subscription);

        return savedInvoice;
    }

    // ==========================================
    // GET CUSTOMER MEMBERSHIP INVOICE
    // ==========================================

    @Transactional(readOnly = true)
    public Invoice getMembershipInvoice(
            Long subscriptionId,
            Long customerId) {

        return findMembershipInvoice(
                subscriptionId,
                customerId
        )
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Membership invoice was not found."
                        ));
    }

    // ==========================================
    // GET CUSTOMER MEMBERSHIP PAYMENTS
    // ==========================================

    @Transactional(readOnly = true)
    public List<Payment> getMembershipPayments(
            Long subscriptionId,
            Long customerId) {

        Invoice invoice = getMembershipInvoice(
                subscriptionId,
                customerId
        );

        return paymentRepository
                .findByInvoice_InvoiceIdOrderByPaymentDateDesc(
                        invoice.getInvoiceId()
                );
    }

    // ==========================================
    // CUSTOMER MEMBERSHIP PAYMENT HISTORY
    // ==========================================

    @Transactional(readOnly = true)
    public List<Payment> getCustomerPaymentHistory(
            Long customerId) {

        membershipService.getActiveCustomer(customerId);

        return paymentRepository
                .findByInvoice_Subscription_Customer_CustomerIdOrderByPaymentDateDesc(
                        customerId
                );
    }

    // ==========================================
    // CUSTOMER MEMBERSHIP INVOICE HISTORY
    // ==========================================

    @Transactional(readOnly = true)
    public List<Invoice> getCustomerInvoiceHistory(
            Long customerId) {

        membershipService.getActiveCustomer(customerId);

        return invoiceRepository
                .findBySubscription_Customer_CustomerIdOrderByInvoiceDateDesc(
                        customerId
                );
    }
}
