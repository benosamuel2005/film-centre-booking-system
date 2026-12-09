package ie.dbs.filmstudiobooking.service;

import ie.dbs.filmstudiobooking.model.RoomRental;
import ie.dbs.filmstudiobooking.repository.RoomRentalRepository;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.persistence.PersistenceContext;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
public class StudioRentalExpiryService {

    private static final Logger logger =
            LoggerFactory.getLogger(
                    StudioRentalExpiryService.class
            );

    private final RoomRentalRepository roomRentalRepository;

    @PersistenceContext
    private EntityManager entityManager;

    public StudioRentalExpiryService(
            RoomRentalRepository roomRentalRepository) {

        this.roomRentalRepository = roomRentalRepository;
    }

    // ==========================================
    // AUTOMATIC STUDIO RENTAL EXPIRY
    // ==========================================

    @Scheduled(fixedDelay = 30000)
    @Transactional
    public void expirePendingRentals() {

        LocalDateTime currentTime =
                LocalDateTime.now();

        List<Long> expiredRentalIds =
                roomRentalRepository
                        .findExpiredPendingRentalIds(
                                currentTime
                        );

        if (expiredRentalIds.isEmpty()) {

            return;
        }

        // Process rentals in a consistent order.

        expiredRentalIds = expiredRentalIds.stream()
                .sorted()
                .toList();

        int expiredCount = 0;

        for (Long rentalId : expiredRentalIds) {

            Optional<RoomRental> rentalOptional =
                    roomRentalRepository
                            .findByIdForUpdate(rentalId);

            if (rentalOptional.isEmpty()) {

                continue;
            }

            RoomRental rental =
                    rentalOptional.get();

            // Refresh the rental after acquiring the lock.

            entityManager.refresh(
                    rental,
                    LockModeType.PESSIMISTIC_WRITE
            );

            // Never expire a confirmed or cancelled rental.

            if (!"PENDING".equals(rental.getStatus())) {

                continue;
            }

            LocalDateTime validationTime =
                    LocalDateTime.now();

            boolean paymentWindowExpired =
                    rental.getExpiryTime() != null
                            && !rental.getExpiryTime()
                            .isAfter(validationTime);

            boolean rentalAlreadyStarted =
                    rental.getStartTime() != null
                            && !rental.getStartTime()
                            .isAfter(validationTime);

            if (paymentWindowExpired
                    || rentalAlreadyStarted) {

                rental.setStatus("EXPIRED");

                roomRentalRepository.save(rental);

                expiredCount++;

                logger.info(
                        "Studio rental SR-{} has expired.",
                        rental.getRentalId()
                );
            }
        }

        roomRentalRepository.flush();

        if (expiredCount > 0) {

            logger.info(
                    "Studio rental expiry processed {} reservations.",
                    expiredCount
            );
        }
    }
}