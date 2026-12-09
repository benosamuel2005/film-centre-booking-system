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
public class StudioRentalCompletionService {

    private static final Logger logger =
            LoggerFactory.getLogger(
                    StudioRentalCompletionService.class
            );

    private final RoomRentalRepository roomRentalRepository;

    @PersistenceContext
    private EntityManager entityManager;

    public StudioRentalCompletionService(
            RoomRentalRepository roomRentalRepository) {

        this.roomRentalRepository = roomRentalRepository;
    }

    // ==========================================
    // AUTOMATIC STUDIO RENTAL COMPLETION
    // ==========================================

    @Scheduled(fixedDelay = 60000)
    @Transactional
    public void completeFinishedRentals() {

        LocalDateTime currentTime =
                LocalDateTime.now();

        // Find confirmed rentals whose end time has passed.

        List<RoomRental> finishedRentals =
                roomRentalRepository
                        .findByStatusAndEndTimeLessThanEqual(
                                "CONFIRMED",
                                currentTime
                        );

        if (finishedRentals.isEmpty()) {

            return;
        }

        // Process rental IDs in a consistent order.

        List<Long> rentalIds = finishedRentals.stream()
                .map(RoomRental::getRentalId)
                .sorted()
                .toList();

        int completedCount = 0;

        for (Long rentalId : rentalIds) {

            // Acquire a database lock.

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

            // Only confirmed rentals can become completed.

            if (!"CONFIRMED".equals(rental.getStatus())) {

                continue;
            }

            LocalDateTime validationTime =
                    LocalDateTime.now();

            boolean rentalFinished =
                    rental.getEndTime() != null
                            && !rental.getEndTime()
                            .isAfter(validationTime);

            if (!rentalFinished) {

                continue;
            }

            // Update rental status.

            rental.setStatus("COMPLETED");

            roomRentalRepository.save(rental);

            completedCount++;

            logger.info(
                    "Studio rental SR-{} has been completed.",
                    rental.getRentalId()
            );
        }

        roomRentalRepository.flush();

        if (completedCount > 0) {

            logger.info(
                    "Studio rental completion processed {} reservations.",
                    completedCount
            );
        }
    }
}