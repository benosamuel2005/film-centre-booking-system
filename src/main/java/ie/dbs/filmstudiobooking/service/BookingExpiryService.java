
package ie.dbs.filmstudiobooking.service;

import ie.dbs.filmstudiobooking.model.Booking;
import ie.dbs.filmstudiobooking.model.SeatReservation;

import ie.dbs.filmstudiobooking.repository.BookingRepository;
import ie.dbs.filmstudiobooking.repository.SeatReservationRepository;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class BookingExpiryService {

    private final BookingRepository bookingRepository;

    private final SeatReservationRepository seatReservationRepository;

    private final EntityManager entityManager;

    public BookingExpiryService(
            BookingRepository bookingRepository,
            SeatReservationRepository seatReservationRepository,
            EntityManager entityManager) {

        this.bookingRepository = bookingRepository;
        this.seatReservationRepository = seatReservationRepository;
        this.entityManager = entityManager;
    }

    // Check for expired bookings every 30 seconds
    @Scheduled(fixedDelay = 30000)
    @Transactional
    public void expirePendingBookings() {

        LocalDateTime currentTime = LocalDateTime.now();

        LocalDateTime legacyDeadline =
                currentTime.minusMinutes(15);

        List<Long> expiredBookingIds =
                bookingRepository.findExpiredPendingBookingIds(
                        currentTime,
                        legacyDeadline
                );

        for (Long bookingId : expiredBookingIds) {

            // Lock booking to prevent simultaneous payment
            Booking booking = entityManager.find(
                    Booking.class,
                    bookingId,
                    LockModeType.PESSIMISTIC_WRITE
            );

            if (booking == null) {
                continue;
            }

            // Refresh booking after acquiring the lock
            entityManager.refresh(
                    booking,
                    LockModeType.PESSIMISTIC_WRITE
            );

            // Never expire confirmed or cancelled bookings
            if (!"PENDING".equals(booking.getBookingStatus())) {
                continue;
            }

            LocalDateTime now = LocalDateTime.now();

            LocalDateTime expiryDeadline =
                    booking.getExpiryTime();

            // Support older bookings without expiry time
            if (expiryDeadline == null
                    && booking.getBookingDate() != null) {

                expiryDeadline =
                        booking.getBookingDate().plusMinutes(15);
            }

            boolean paymentWindowExpired =
                    expiryDeadline != null
                            && !expiryDeadline.isAfter(now);

            boolean screeningStarted =
                    !booking.getEventSession()
                            .getStartTime()
                            .isAfter(now);

            if (!paymentWindowExpired && !screeningStarted) {
                continue;
            }

            // Retrieve seat reservations
            List<SeatReservation> reservations =
                    seatReservationRepository
                            .findByBooking_BookingId(bookingId);

            // Release pending seats
            for (SeatReservation reservation : reservations) {

                if ("PENDING".equals(
                        reservation.getReservationStatus())) {

                    reservation.setReservationStatus("EXPIRED");
                }
            }

            seatReservationRepository.saveAll(reservations);

            // Mark booking as expired
            booking.setBookingStatus("EXPIRED");

            bookingRepository.save(booking);
        }
    }
}
