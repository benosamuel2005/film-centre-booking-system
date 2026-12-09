package ie.dbs.filmstudiobooking.service;

import ie.dbs.filmstudiobooking.model.*;
import ie.dbs.filmstudiobooking.repository.*;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

@Service
public class StudioRentalService {

    private final StudioRepository studioRepository;
    private final RoomRepository roomRepository;
    private final RoomRentalRepository roomRentalRepository;
    private final EventSessionRepository eventSessionRepository;
    private final RoomMaintenanceRepository roomMaintenanceRepository;
    private final VenueOpeningHoursRepository openingHoursRepository;
    private final BookingAccessService bookingAccessService;

    public StudioRentalService(
            StudioRepository studioRepository,
            RoomRepository roomRepository,
            RoomRentalRepository roomRentalRepository,
            EventSessionRepository eventSessionRepository,
            RoomMaintenanceRepository roomMaintenanceRepository,
            VenueOpeningHoursRepository openingHoursRepository,
            BookingAccessService bookingAccessService) {

        this.studioRepository = studioRepository;
        this.roomRepository = roomRepository;
        this.roomRentalRepository = roomRentalRepository;
        this.eventSessionRepository = eventSessionRepository;
        this.roomMaintenanceRepository = roomMaintenanceRepository;
        this.openingHoursRepository = openingHoursRepository;
        this.bookingAccessService = bookingAccessService;
    }

    // Retrieve available studio listings

    @Transactional(readOnly = true)
    public List<Studio> getAvailableStudios() {

        return roomRepository
                .findByAvailableTrueAndStudio_AvailableTrue()
                .stream()
                .map(Room::getStudio)
                .toList();
    }

    // Retrieve studio details

    @Transactional(readOnly = true)
    public Studio getStudioById(Long studioId) {

        return studioRepository.findById(studioId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Studio not found."));
    }

    // Retrieve the physical room associated with a studio

    @Transactional(readOnly = true)
    public Room getRoomByStudioId(Long studioId) {

        return roomRepository.findByStudio_Id(studioId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "This studio is not connected to a room."));
    }

    // Check rental availability

    @Transactional(readOnly = true)
    public boolean checkAvailability(
            Long studioId,
            LocalDateTime startTime,
            LocalDateTime endTime,
            int numberOfPeople) {

        Room room = getRoomByStudioId(studioId);

        try {

            validateAvailability(
                    room,
                    startTime,
                    endTime,
                    numberOfPeople
            );

            return true;

        } catch (IllegalArgumentException exception) {

            return false;
        }
    }

    // Calculate rental price

    @Transactional(readOnly = true)
    public BigDecimal calculateRentalPrice(
            Long studioId,
            LocalDateTime startTime,
            LocalDateTime endTime,
            String rentalType) {

        Room room = getRoomByStudioId(studioId);

        validateDateAndTime(startTime, endTime);

        VenueOpeningHours openingHours =
                validateOpeningHours(room, startTime, endTime);

        return calculatePrice(
                room.getStudio(),
                startTime,
                endTime,
                rentalType,
                openingHours
        );
    }

    // Create a new studio rental

    @Transactional
    public RoomRental createRental(
            Long studioId,
            LocalDateTime startTime,
            LocalDateTime endTime,
            String rentalType,
            int numberOfPeople,
            String specialRequirements) {

        // Require an authenticated customer

        Customer customer = bookingAccessService
                .getAuthenticatedCustomer()
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Please log in to rent a studio."));

        Room existingRoom = getRoomByStudioId(studioId);

        // Lock the physical room

        Room room = roomRepository
                .findByIdForUpdate(existingRoom.getRoomId())
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Room not found."));

        if (room.getStudio() == null
                || !Objects.equals(
                room.getStudio().getId(), studioId)) {

            throw new IllegalArgumentException(
                    "The studio listing is no longer available.");
        }

        // Validate availability while holding the room lock

        validateAvailability(
                room,
                startTime,
                endTime,
                numberOfPeople
        );

        VenueOpeningHours openingHours =
                validateOpeningHours(room, startTime, endTime);

        String normalisedType =
                normaliseRentalType(rentalType);

        BigDecimal totalPrice = calculatePrice(
                room.getStudio(),
                startTime,
                endTime,
                normalisedType,
                openingHours
        );

        if (specialRequirements != null
                && specialRequirements.length() > 2000) {

            throw new IllegalArgumentException(
                    "Special requirements cannot exceed 2000 characters.");
        }

        LocalDateTime now = LocalDateTime.now();

        if (!startTime.isAfter(now)) {

            throw new IllegalArgumentException(
                    "The rental start time must be in the future.");
        }

        RoomRental rental = new RoomRental();

        rental.setRoom(room);
        rental.setCustomer(customer);
        rental.setCustomerName(customer.getFullName());

        rental.setStartTime(startTime);
        rental.setEndTime(endTime);
        rental.setRentalType(normalisedType);
        rental.setNumberOfPeople(numberOfPeople);

        rental.setHourlyRate(
                room.getStudio().getHourlyRate());

        rental.setDailyRate(
                room.getStudio().getDailyRate());

        rental.setTotalPrice(totalPrice);
        rental.setStatus("PENDING");
        rental.setCreatedAt(now);

        // Payment deadline cannot extend beyond rental start

        LocalDateTime paymentDeadline = now.plusMinutes(15);

        rental.setExpiryTime(
                startTime.isBefore(paymentDeadline)
                        ? startTime
                        : paymentDeadline
        );

        rental.setSpecialRequirements(
                specialRequirements == null
                        ? null
                        : specialRequirements.trim()
        );

        return roomRentalRepository.saveAndFlush(rental);
    }

    // Validate all availability conditions

    private void validateAvailability(
            Room room,
            LocalDateTime startTime,
            LocalDateTime endTime,
            int numberOfPeople) {

        Studio studio = room.getStudio();

        if (studio == null || !studio.isAvailable()) {

            throw new IllegalArgumentException(
                    "This studio is currently unavailable.");
        }

        if (!room.isAvailable()) {

            throw new IllegalArgumentException(
                    "This room is currently unavailable.");
        }

        if (room.getVenue() == null
                || studio.getVenue() == null
                || !Objects.equals(
                room.getVenue().getVenueId(),
                studio.getVenue().getVenueId())) {

            throw new IllegalArgumentException(
                    "The studio venue configuration is invalid.");
        }

        int maximumCapacity = Math.min(
                room.getCapacity(),
                studio.getCapacity()
        );

        if (numberOfPeople < 1
                || numberOfPeople > maximumCapacity) {

            throw new IllegalArgumentException(
                    "Maximum studio capacity is "
                            + maximumCapacity + " people.");
        }

        validateDateAndTime(startTime, endTime);

        validateOpeningHours(room, startTime, endTime);

        // Check existing rental reservations

        if (!roomRentalRepository.findOverlappingRentals(
                room.getRoomId(),
                startTime,
                endTime,
                LocalDateTime.now()
        ).isEmpty()) {

            throw new IllegalArgumentException(
                    "This studio is already reserved during the selected period.");
        }

        // Check existing movie screenings

        if (eventSessionRepository.countOverlappingScreenings(
                room.getRoomId(),
                startTime,
                endTime
        ) > 0) {

            throw new IllegalArgumentException(
                    "A movie screening is scheduled during the selected period.");
        }

        // Check maintenance schedules

        if (!roomMaintenanceRepository
                .findOverlappingMaintenance(
                        room.getRoomId(),
                        startTime,
                        endTime
                ).isEmpty()) {

            throw new IllegalArgumentException(
                    "This studio is undergoing maintenance during the selected period.");
        }
    }

    // Validate rental dates and times

    private void validateDateAndTime(
            LocalDateTime startTime,
            LocalDateTime endTime) {

        if (startTime == null || endTime == null) {

            throw new IllegalArgumentException(
                    "Please select a rental start and end time.");
        }

        if (!startTime.isAfter(LocalDateTime.now())) {

            throw new IllegalArgumentException(
                    "The rental start time must be in the future.");
        }

        if (!endTime.isAfter(startTime)) {

            throw new IllegalArgumentException(
                    "The end time must be after the start time.");
        }

        if (!startTime.toLocalDate()
                .equals(endTime.toLocalDate())) {

            throw new IllegalArgumentException(
                    "Rentals must start and finish on the same day.");
        }

        if (startTime.getSecond() != 0
                || endTime.getSecond() != 0
                || startTime.getNano() != 0
                || endTime.getNano() != 0) {

            throw new IllegalArgumentException(
                    "Please select times using hours and minutes.");
        }

        if (Duration.between(startTime, endTime)
                .toMinutes() < 60) {

            throw new IllegalArgumentException(
                    "The minimum rental duration is one hour.");
        }
    }

    // Validate venue opening hours

    private VenueOpeningHours validateOpeningHours(
            Room room,
            LocalDateTime startTime,
            LocalDateTime endTime) {

        VenueOpeningHours openingHours =
                openingHoursRepository
                        .findByVenue_VenueIdAndDayOfWeek(
                                room.getVenue().getVenueId(),
                                startTime.getDayOfWeek()
                        )
                        .orElseThrow(() ->
                                new IllegalArgumentException(
                                        "Opening hours are not configured for this day."));

        if (!Boolean.FALSE.equals(openingHours.getClosed())) {

            throw new IllegalArgumentException(
                    "The venue is closed on the selected day.");
        }

        if (openingHours.getOpeningTime() == null
                || openingHours.getClosingTime() == null
                || !openingHours.getClosingTime().isAfter(
                openingHours.getOpeningTime())) {

            throw new IllegalArgumentException(
                    "Venue opening hours are invalid or unsupported.");
        }

        if (startTime.toLocalTime().isBefore(
                openingHours.getOpeningTime())
                || endTime.toLocalTime().isAfter(
                openingHours.getClosingTime())) {

            throw new IllegalArgumentException(
                    "The rental must be within venue opening hours: "
                            + openingHours.getOpeningTime()
                            + " - "
                            + openingHours.getClosingTime());
        }

        return openingHours;
    }

    // Calculate hourly or daily rental price

    private BigDecimal calculatePrice(
            Studio studio,
            LocalDateTime startTime,
            LocalDateTime endTime,
            String rentalType,
            VenueOpeningHours openingHours) {

        String type = normaliseRentalType(rentalType);

        BigDecimal total;

        if ("HOURLY".equals(type)) {

            BigDecimal hourlyRate = studio.getHourlyRate();

            if (hourlyRate == null
                    || hourlyRate.signum() <= 0) {

                throw new IllegalArgumentException(
                        "Hourly rental pricing is unavailable.");
            }

            long minutes = Duration.between(
                    startTime,
                    endTime
            ).toMinutes();

            total = hourlyRate
                    .multiply(BigDecimal.valueOf(minutes))
                    .divide(
                            BigDecimal.valueOf(60),
                            2,
                            RoundingMode.HALF_UP
                    );

        } else {

            BigDecimal dailyRate = studio.getDailyRate();

            if (dailyRate == null
                    || dailyRate.signum() <= 0) {

                throw new IllegalArgumentException(
                        "Daily rental pricing is unavailable.");
            }

            if (!startTime.toLocalTime().equals(
                    openingHours.getOpeningTime())
                    || !endTime.toLocalTime().equals(
                    openingHours.getClosingTime())) {

                throw new IllegalArgumentException(
                        "Daily rentals must cover the full operating day.");
            }

            total = dailyRate.setScale(
                    2,
                    RoundingMode.HALF_UP
            );
        }

        if (total.signum() <= 0
                || total.compareTo(
                new BigDecimal("99999999.99")) > 0) {

            throw new IllegalArgumentException(
                    "The calculated rental price is invalid.");
        }

        return total;
    }

    // Validate rental type

    private String normaliseRentalType(String rentalType) {

        if (rentalType == null) {

            throw new IllegalArgumentException(
                    "Please select a rental type.");
        }

        String type = rentalType.trim()
                .toUpperCase(Locale.ROOT);

        if (!"HOURLY".equals(type)
                && !"DAILY".equals(type)) {

            throw new IllegalArgumentException(
                    "Invalid rental type.");
        }

        return type;
    }

    // Retrieve the signed-in customer's rentals

    @Transactional(readOnly = true)
    public List<RoomRental> getCustomerRentals() {

        Customer customer = bookingAccessService
                .getAuthenticatedCustomer()
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Please log in to view your rentals."));

        return roomRentalRepository
                .findByCustomer_CustomerId(
                        customer.getCustomerId()
                );
    }

    // Retrieve a rental with ownership validation

    @Transactional(readOnly = true)
    public RoomRental getCustomerRental(Long rentalId) {

        Customer customer = bookingAccessService
                .getAuthenticatedCustomer()
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Please log in to view this rental."));

        RoomRental rental = roomRentalRepository
                .findById(rentalId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Rental reservation not found."));

        if (rental.getCustomer() == null
                || !Objects.equals(
                rental.getCustomer().getCustomerId(),
                customer.getCustomerId())) {

            throw new org.springframework.web.server
                    .ResponseStatusException(
                    org.springframework.http.HttpStatus.FORBIDDEN,
                    "You do not have access to this rental."
            );
        }

        return rental;
    }
}