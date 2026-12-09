
package ie.dbs.filmstudiobooking.service;

import ie.dbs.filmstudiobooking.model.EquipmentRental;
import ie.dbs.filmstudiobooking.repository.EquipmentRentalRepository;
import ie.dbs.filmstudiobooking.repository.InvoiceRepository;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
public class EquipmentRentalExpiryService {

    private static final Logger logger =
            LoggerFactory.getLogger(
                    EquipmentRentalExpiryService.class
            );

    private final EquipmentRentalRepository
            equipmentRentalRepository;

    private final InvoiceRepository invoiceRepository;

    private final TransactionTemplate transactionTemplate;

    @PersistenceContext
    private EntityManager entityManager;

    public EquipmentRentalExpiryService(
            EquipmentRentalRepository equipmentRentalRepository,
            InvoiceRepository invoiceRepository,
            PlatformTransactionManager transactionManager) {

        this.equipmentRentalRepository =
                equipmentRentalRepository;

        this.invoiceRepository = invoiceRepository;

        this.transactionTemplate =
                new TransactionTemplate(transactionManager);
    }

    // ==========================================
    // AUTOMATIC EQUIPMENT RENTAL EXPIRY
    // ==========================================

    @Scheduled(fixedDelay = 30000)
    public void expirePendingRentals() {

        LocalDateTime currentTime =
                LocalDateTime.now();

        List<Long> expiredRentalIds =
                equipmentRentalRepository
                        .findExpiredPendingRentalIds(
                                currentTime
                        );

        if (expiredRentalIds.isEmpty()) {

            return;
        }

        // Process reservations in a consistent order.

        expiredRentalIds = expiredRentalIds.stream()
                .sorted()
                .toList();

        int expiredCount = 0;

        for (Long rentalId : expiredRentalIds) {

            try {

                Boolean expired =
                        transactionTemplate.execute(
                                status -> expireRental(rentalId)
                        );

                if (Boolean.TRUE.equals(expired)) {

                    expiredCount++;

                    logger.info(
                            "Equipment rental ER-{} has expired.",
                            rentalId
                    );
                }

            } catch (RuntimeException exception) {

                logger.error(
                        "Unable to expire equipment rental ER-{}.",
                        rentalId,
                        exception
                );
            }
        }

        if (expiredCount > 0) {

            logger.info(
                    "Equipment rental expiry processed {} reservations.",
                    expiredCount
            );
        }
    }

    // ==========================================
    // EXPIRE INDIVIDUAL RESERVATION
    // ==========================================

    private boolean expireRental(Long rentalId) {

        Optional<EquipmentRental> rentalOptional =
                equipmentRentalRepository
                        .findByIdForUpdate(rentalId);

        if (rentalOptional.isEmpty()) {

            return false;
        }

        EquipmentRental rental =
                rentalOptional.get();

        // Refresh the reservation after acquiring
        // the database lock.

        entityManager.refresh(rental);

        // Only pending reservations can expire.

        if (!"PENDING".equals(
                rental.getRentalStatus())) {

            return false;
        }

        // Never expire equipment that has already
        // been collected or returned.

        if (rental.getCollectionDate() != null
                || rental.getReturnDate() != null) {

            logger.warn(
                    "Equipment rental ER-{} has inconsistent collection or return records.",
                    rentalId
            );

            return false;
        }

        LocalDateTime validationTime =
                LocalDateTime.now();

        // Check whether the payment window has ended.

        boolean paymentWindowExpired =
                rental.getExpiryTime() != null
                        && !rental.getExpiryTime()
                        .isAfter(validationTime);

        // Check whether the scheduled rental
        // start time has already been reached.

        boolean rentalAlreadyStarted =
                rental.getStartTime() != null
                        && !rental.getStartTime()
                        .isAfter(validationTime);

        if (!paymentWindowExpired
                && !rentalAlreadyStarted) {

            return false;
        }

        // Protect existing financial records.
        // A pending reservation with an invoice
        // requires manual review.

        if (invoiceRepository
                .findByEquipmentRental_EquipmentRentalId(
                        rentalId
                ).isPresent()) {

            logger.warn(
                    "Equipment rental ER-{} is pending with an existing invoice. Expiry skipped for financial review.",
                    rentalId
            );

            return false;
        }

        // Mark the temporary reservation as expired.

        rental.setRentalStatus("EXPIRED");

        equipmentRentalRepository.saveAndFlush(rental);

        return true;
    }
}
