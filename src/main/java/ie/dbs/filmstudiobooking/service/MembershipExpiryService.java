
package ie.dbs.filmstudiobooking.service;

import ie.dbs.filmstudiobooking.model.Customer;
import ie.dbs.filmstudiobooking.model.Subscription;

import ie.dbs.filmstudiobooking.repository.CustomerRepository;
import ie.dbs.filmstudiobooking.repository.SubscriptionRepository;
import ie.dbs.filmstudiobooking.repository.InvoiceRepository;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

@Service
public class MembershipExpiryService {

    private static final Logger logger =
            LoggerFactory.getLogger(
                    MembershipExpiryService.class
            );

    private final CustomerRepository
            customerRepository;

    private final SubscriptionRepository
            subscriptionRepository;

    private final InvoiceRepository
            invoiceRepository;

    private final TransactionTemplate
            transactionTemplate;

    @PersistenceContext
    private EntityManager entityManager;

    // ==========================================
    // CONSTRUCTOR
    // ==========================================

    public MembershipExpiryService(
            CustomerRepository customerRepository,
            SubscriptionRepository subscriptionRepository,
            InvoiceRepository invoiceRepository,
            PlatformTransactionManager transactionManager) {

        this.customerRepository =
                customerRepository;

        this.subscriptionRepository =
                subscriptionRepository;

        this.invoiceRepository =
                invoiceRepository;

        this.transactionTemplate =
                new TransactionTemplate(
                        transactionManager
                );

        this.transactionTemplate
                .setPropagationBehavior(
                        TransactionDefinition
                                .PROPAGATION_REQUIRES_NEW
                );
    }

    // ==========================================
    // AUTOMATIC MEMBERSHIP EXPIRY
    // Runs every 60 seconds after completion.
    // ==========================================

    @Scheduled(
            fixedDelay = 60000,
            initialDelay = 30000
    )
    public void expireMemberships() {

        expirePendingSubscriptions();

        expireActiveSubscriptions();
    }

    // ==========================================
    // FIND EXPIRED PENDING SUBSCRIPTIONS
    // ==========================================

    private void expirePendingSubscriptions() {

        LocalDateTime currentTime =
                LocalDateTime.now();

        List<Long> subscriptionIds;

        try {

            subscriptionIds =
                    subscriptionRepository
                            .findExpiredPendingSubscriptionIds(
                                    currentTime
                            );

        } catch (RuntimeException exception) {

            logger.error(
                    "Unable to retrieve expired pending memberships.",
                    exception
            );

            return;
        }

        for (Long subscriptionId : subscriptionIds) {

            try {

                Boolean expired =
                        transactionTemplate.execute(
                                transactionStatus ->
                                        expirePendingSubscription(
                                                subscriptionId
                                        )
                        );

                if (Boolean.TRUE.equals(expired)) {

                    logger.info(
                            "Pending membership {} expired.",
                            subscriptionId
                    );
                }

            } catch (RuntimeException exception) {

                logger.error(
                        "Unable to expire pending membership {}.",
                        subscriptionId,
                        exception
                );
            }
        }
    }

    // ==========================================
    // FIND EXPIRED ACTIVE SUBSCRIPTIONS
    // ==========================================

    private void expireActiveSubscriptions() {

        LocalDate currentDate =
                LocalDate.now();

        List<Long> subscriptionIds;

        try {

            subscriptionIds =
                    subscriptionRepository
                            .findExpiredActiveSubscriptionIds(
                                    currentDate
                            );

        } catch (RuntimeException exception) {

            logger.error(
                    "Unable to retrieve expired active memberships.",
                    exception
            );

            return;
        }

        for (Long subscriptionId : subscriptionIds) {

            try {

                Boolean expired =
                        transactionTemplate.execute(
                                transactionStatus ->
                                        expireActiveSubscription(
                                                subscriptionId
                                        )
                        );

                if (Boolean.TRUE.equals(expired)) {

                    logger.info(
                            "Active membership {} expired.",
                            subscriptionId
                    );
                }

            } catch (RuntimeException exception) {

                logger.error(
                        "Unable to expire active membership {}.",
                        subscriptionId,
                        exception
                );
            }
        }
    }

    // ==========================================
    // LOCK CUSTOMER AND SUBSCRIPTION
    // Lock order must match membership payments.
    // Customer -> Subscription
    // ==========================================

    private Optional<Subscription>
    lockSubscription(Long subscriptionId) {

        if (subscriptionId == null
                || subscriptionId <= 0) {

            return Optional.empty();
        }

        Optional<Subscription> existingSubscription =
                subscriptionRepository
                        .findById(subscriptionId);

        if (existingSubscription.isEmpty()) {

            return Optional.empty();
        }

        Subscription initialSubscription =
                existingSubscription.get();

        if (initialSubscription.getCustomer() == null

                || initialSubscription
                .getCustomer()
                .getCustomerId() == null) {

            logger.warn(
                    "Membership {} has no valid customer.",
                    subscriptionId
            );

            return Optional.empty();
        }

        Long customerId =
                initialSubscription
                        .getCustomer()
                        .getCustomerId();

        // Lock the customer first.

        Optional<Customer> lockedCustomer =
                customerRepository
                        .findByIdForUpdate(
                                customerId
                        );

        if (lockedCustomer.isEmpty()) {

            logger.warn(
                    "Customer {} for membership {} was not found.",
                    customerId,
                    subscriptionId
            );

            return Optional.empty();
        }

        // Lock the subscription second.

        Optional<Subscription> lockedSubscription =
                subscriptionRepository
                        .findByIdForUpdate(
                                subscriptionId
                        );

        if (lockedSubscription.isEmpty()) {

            return Optional.empty();
        }

        Subscription subscription =
                lockedSubscription.get();

        // Refresh after acquiring locks to avoid
        // using outdated persistence-context data.

        entityManager.refresh(subscription);

        if (subscription.getCustomer() == null

                || !Objects.equals(
                subscription.getCustomer()
                        .getCustomerId(),
                customerId
        )) {

            logger.warn(
                    "Customer relationship changed for membership {}.",
                    subscriptionId
            );

            return Optional.empty();
        }

        return Optional.of(subscription);
    }

    // ==========================================
    // EXPIRE UNPAID PENDING MEMBERSHIP
    // ==========================================

    private boolean expirePendingSubscription(
            Long subscriptionId) {

        Optional<Subscription> lockedSubscription =
                lockSubscription(subscriptionId);

        if (lockedSubscription.isEmpty()) {

            return false;
        }

        Subscription subscription =
                lockedSubscription.get();

        // Recheck the status after acquiring locks.

        if (!"PENDING".equals(
                subscription.getSubscriptionStatus())) {

            return false;
        }

        if (subscription.getActivatedAt() != null

                || subscription.getCancelledAt() != null) {

            logger.warn(
                    "Pending membership {} has inconsistent timestamps.",
                    subscriptionId
            );

            return false;
        }

        LocalDateTime currentTime =
                LocalDateTime.now();

        LocalDateTime expiryTime =
                subscription.getExpiryTime();

        if (expiryTime == null) {

            logger.warn(
                    "Pending membership {} has no expiry deadline.",
                    subscriptionId
            );

            return false;
        }

        // The payment window is still open.

        if (currentTime.isBefore(expiryTime)) {

            return false;
        }

        // A pending subscription should not have
        // an invoice under our payment architecture.

        if (invoiceRepository
                .existsBySubscription_SubscriptionId(
                        subscriptionId
                )) {

            logger.warn(
                    "Pending membership {} has an invoice "
                            + "and requires administrative review.",
                    subscriptionId
            );

            return false;
        }

        // Expire the unpaid membership purchase.

        subscription.setSubscriptionStatus(
                "EXPIRED"
        );

        subscription.setAutoRenew(false);

        subscriptionRepository
                .saveAndFlush(subscription);

        return true;
    }

    // ==========================================
    // EXPIRE COMPLETED MEMBERSHIP PERIOD
    // ==========================================

    private boolean expireActiveSubscription(
            Long subscriptionId) {

        Optional<Subscription> lockedSubscription =
                lockSubscription(subscriptionId);

        if (lockedSubscription.isEmpty()) {

            return false;
        }

        Subscription subscription =
                lockedSubscription.get();

        // Recheck the status after acquiring locks.

        if (!"ACTIVE".equals(
                subscription.getSubscriptionStatus())) {

            return false;
        }

        LocalDate currentDate =
                LocalDate.now();

        LocalDate endDate =
                subscription.getEndDate();

        if (endDate == null) {

            logger.warn(
                    "Active membership {} has no end date.",
                    subscriptionId
            );

            return false;
        }

        // Membership end date is exclusive.

        if (currentDate.isBefore(endDate)) {

            return false;
        }

        // Log inconsistent historical records.

        if (subscription.getActivatedAt() == null

                || subscription.getCancelledAt() != null

                || !subscription.hasPurchaseSnapshot()) {

            logger.warn(
                    "Expired active membership {} contains "
                            + "incomplete or inconsistent purchase data.",
                    subscriptionId
            );
        }

        // Expire membership without deleting
        // invoices, payments or purchased benefits.

        subscription.setSubscriptionStatus(
                "EXPIRED"
        );

        subscription.setAutoRenew(false);

        subscriptionRepository
                .saveAndFlush(subscription);

        return true;
    }
}
