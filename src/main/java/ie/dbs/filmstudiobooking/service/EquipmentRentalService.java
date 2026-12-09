package ie.dbs.filmstudiobooking.service;

import ie.dbs.filmstudiobooking.model.*;
import ie.dbs.filmstudiobooking.repository.*;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

@Service
public class EquipmentRentalService {

    private final EquipmentRepository equipmentRepository;

    private final EquipmentCategoryRepository
            equipmentCategoryRepository;

    private final EquipmentRentalRepository
            equipmentRentalRepository;

    private final EquipmentMaintenanceRepository
            equipmentMaintenanceRepository;

    private final VenueOpeningHoursRepository
            openingHoursRepository;

    private final BookingAccessService bookingAccessService;

    @PersistenceContext
    private EntityManager entityManager;

    public EquipmentRentalService(
            EquipmentRepository equipmentRepository,
            EquipmentCategoryRepository equipmentCategoryRepository,
            EquipmentRentalRepository equipmentRentalRepository,
            EquipmentMaintenanceRepository equipmentMaintenanceRepository,
            VenueOpeningHoursRepository openingHoursRepository,
            BookingAccessService bookingAccessService) {

        this.equipmentRepository = equipmentRepository;

        this.equipmentCategoryRepository =
                equipmentCategoryRepository;

        this.equipmentRentalRepository =
                equipmentRentalRepository;

        this.equipmentMaintenanceRepository =
                equipmentMaintenanceRepository;

        this.openingHoursRepository =
                openingHoursRepository;

        this.bookingAccessService =
                bookingAccessService;
    }

    // ==========================================
    // EQUIPMENT CATALOGUE
    // ==========================================

    @Transactional(readOnly = true)
    public List<Equipment> getAvailableEquipment() {

        return equipmentRepository
                .findRentableEquipment();
    }

    @Transactional(readOnly = true)
    public List<EquipmentCategory> getActiveCategories() {

        return equipmentCategoryRepository
                .findByActiveTrueOrderByCategoryNameAsc();
    }

    @Transactional(readOnly = true)
    public Equipment getEquipmentById(
            Long equipmentId) {

        return equipmentRepository
                .findById(equipmentId)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Equipment was not found."));
    }

    // ==========================================
    // LOCK EQUIPMENT INVENTORY
    // ==========================================

    private Equipment lockEquipment(
            Long equipmentId) {

        Equipment equipment =
                equipmentRepository
                        .findByIdForUpdate(equipmentId)
                        .orElseThrow(() ->
                                new ResponseStatusException(
                                        HttpStatus.NOT_FOUND,
                                        "Equipment was not found."));

        entityManager.refresh(equipment);

        return equipment;
    }

    // ==========================================
    // EQUIPMENT ELIGIBILITY
    // ==========================================

    private void validateEquipment(
            Equipment equipment) {

        if (!equipment.isRentable()) {

            throw new IllegalArgumentException(
                    "This equipment is currently "
                            + "unavailable for rental.");
        }

        if (equipment.getEquipmentCategory() == null
                || !Boolean.TRUE.equals(
                equipment.getEquipmentCategory()
                        .getActive())) {

            throw new IllegalArgumentException(
                    "This equipment category "
                            + "is currently unavailable.");
        }

        if (equipment.getVenue() == null) {

            throw new IllegalArgumentException(
                    "Equipment venue is unavailable.");
        }
    }

    // ==========================================
    // VALIDATE RENTAL DATE AND TIME
    // ==========================================

    private void validateDateAndTime(
            LocalDateTime startTime,
            LocalDateTime endTime) {

        if (startTime == null || endTime == null) {

            throw new IllegalArgumentException(
                    "Please select a rental "
                            + "start and end time.");
        }

        if (!startTime.isAfter(
                LocalDateTime.now())) {

            throw new IllegalArgumentException(
                    "Rental start time must "
                            + "be in the future.");
        }

        if (!endTime.isAfter(startTime)) {

            throw new IllegalArgumentException(
                    "Rental end time must be "
                            + "after start time.");
        }

        if (!startTime.toLocalDate()
                .equals(endTime.toLocalDate())) {

            throw new IllegalArgumentException(
                    "Equipment rentals must start "
                            + "and finish on the same day.");
        }

        if (startTime.getSecond() != 0
                || startTime.getNano() != 0
                || endTime.getSecond() != 0
                || endTime.getNano() != 0) {

            throw new IllegalArgumentException(
                    "Please select times "
                            + "using whole minutes.");
        }

        long durationMinutes =
                Duration.between(
                        startTime,
                        endTime).toMinutes();

        if (durationMinutes < 60) {

            throw new IllegalArgumentException(
                    "The minimum rental duration "
                            + "is one hour.");
        }
    }

    // ==========================================
    // VENUE OPENING HOURS
    // ==========================================

    private VenueOpeningHours validateOpeningHours(
            Equipment equipment,
            LocalDateTime startTime,
            LocalDateTime endTime) {

        VenueOpeningHours openingHours =
                openingHoursRepository
                        .findByVenue_VenueIdAndDayOfWeek(
                                equipment.getVenue()
                                        .getVenueId(),
                                startTime.getDayOfWeek())
                        .orElseThrow(() ->
                                new IllegalArgumentException(
                                        "Venue opening hours "
                                                + "are unavailable."));

        if (!Boolean.FALSE.equals(
                openingHours.getClosed())) {

            throw new IllegalArgumentException(
                    "The venue is closed "
                            + "on the selected day.");
        }

        LocalTime openingTime =
                openingHours.getOpeningTime();

        LocalTime closingTime =
                openingHours.getClosingTime();

        if (openingTime == null
                || closingTime == null
                || !closingTime.isAfter(openingTime)) {

            throw new IllegalArgumentException(
                    "Venue operating hours "
                            + "are not configured correctly.");
        }

        if (startTime.toLocalTime()
                .isBefore(openingTime)

                || endTime.toLocalTime()
                .isAfter(closingTime)) {

            throw new IllegalArgumentException(
                    "Rental must be within venue "
                            + "opening hours: "
                            + openingTime
                            + " - "
                            + closingTime);
        }

        return openingHours;
    }

    // ==========================================
    // INVENTORY EVENT CALCULATION
    // ==========================================

    private void addInventoryInterval(
            Map<LocalDateTime, Long> events,
            LocalDateTime intervalStart,
            LocalDateTime intervalEnd,
            LocalDateTime requestedStart,
            LocalDateTime requestedEnd,
            long quantity) {

        if (quantity <= 0) {
            return;
        }

        LocalDateTime effectiveStart =
                intervalStart == null
                        || intervalStart.isBefore(requestedStart)
                        ? requestedStart
                        : intervalStart;

        LocalDateTime effectiveEnd =
                intervalEnd == null
                        || intervalEnd.isAfter(requestedEnd)
                        ? requestedEnd
                        : intervalEnd;

        if (!effectiveEnd.isAfter(effectiveStart)) {
            return;
        }

        events.merge(
                effectiveStart,
                quantity,
                Long::sum);

        events.merge(
                effectiveEnd,
                -quantity,
                Long::sum);
    }

    // ==========================================
    // STANDARD INVENTORY CALCULATION
    // ==========================================

    private int calculateAvailableQuantity(
            Equipment equipment,
            LocalDateTime startTime,
            LocalDateTime endTime,
            LocalDateTime currentTime) {

        return calculateAvailableQuantity(
                equipment,
                startTime,
                endTime,
                currentTime,
                null);
    }

    // ==========================================
    // INVENTORY CALCULATION WITH RENTAL EXCLUSION
    // ==========================================

    private int calculateAvailableQuantity(
            Equipment equipment,
            LocalDateTime startTime,
            LocalDateTime endTime,
            LocalDateTime currentTime,
            Long excludedRentalId) {

        Long equipmentId =
                equipment.getEquipmentId();

        int totalInventory =
                equipment.getQuantity();

        Map<LocalDateTime, Long> events =
                new TreeMap<>();

        // ==========================================
        // CONFIRMED AND ACTIVE PENDING RESERVATIONS
        // ==========================================

        List<EquipmentRental> overlappingRentals =
                equipmentRentalRepository
                        .findOverlappingRentals(
                                equipmentId,
                                startTime,
                                endTime,
                                currentTime);

        for (EquipmentRental rental
                : overlappingRentals) {

            // Exclude only the current pending
            // reservation during payment validation.

            if (excludedRentalId != null
                    && excludedRentalId.equals(
                    rental.getEquipmentRentalId())
                    && "PENDING".equals(
                    rental.getRentalStatus())) {

                continue;
            }

            long reservedQuantity =
                    rental.getQuantity() == null
                            || rental.getQuantity() <= 0
                            ? totalInventory
                            : rental.getQuantity();

            addInventoryInterval(
                    events,
                    rental.getStartTime(),
                    rental.getEndTime(),
                    startTime,
                    endTime,
                    reservedQuantity);
        }

        // ==========================================
        // COLLECTED AND UNRETURNED EQUIPMENT
        // ==========================================

        List<EquipmentRental> unreturnedRentals =
                equipmentRentalRepository
                        .findUnreturnedRentals(
                                equipmentId);

        for (EquipmentRental rental
                : unreturnedRentals) {

            long collectedQuantity =
                    rental.getQuantity() == null
                            || rental.getQuantity() <= 0
                            ? totalInventory
                            : rental.getQuantity();

            // Collected equipment remains unavailable
            // until its return is recorded.

            addInventoryInterval(
                    events,
                    startTime,
                    endTime,
                    startTime,
                    endTime,
                    collectedQuantity);
        }

        // ==========================================
        // EQUIPMENT MAINTENANCE
        // ==========================================

        List<EquipmentMaintenance> maintenanceRecords =
                equipmentMaintenanceRepository
                        .findActiveMaintenance(
                                equipmentId);

        for (EquipmentMaintenance maintenance
                : maintenanceRecords) {

            String status =
                    maintenance.getMaintenanceStatus();

            boolean inProgress =
                    "IN_PROGRESS".equalsIgnoreCase(
                            status);

            LocalDateTime maintenanceStart =
                    maintenance.getEffectiveStartTime();

            LocalDateTime maintenanceEnd =
                    maintenance.getEffectiveEndTime();

            long maintenanceQuantity =
                    maintenance.getEffectiveQuantity();

            if (maintenanceQuantity <= 0) {

                maintenanceQuantity =
                        totalInventory;
            }

            // Invalid or unknown maintenance data
            // conservatively blocks inventory.

            if (maintenanceStart == null
                    || (!inProgress
                    && !"SCHEDULED".equalsIgnoreCase(status))) {

                addInventoryInterval(
                        events,
                        startTime,
                        endTime,
                        startTime,
                        endTime,
                        totalInventory);

                continue;
            }

            // In-progress maintenance does not
            // release inventory automatically.

            if (inProgress) {

                maintenanceEnd = null;

                if (maintenanceStart.isAfter(currentTime)) {
                    maintenanceStart = currentTime;
                }
            }

            if (maintenanceEnd != null
                    && !maintenanceEnd.isAfter(
                    maintenanceStart)) {

                addInventoryInterval(
                        events,
                        startTime,
                        endTime,
                        startTime,
                        endTime,
                        totalInventory);

                continue;
            }

            addInventoryInterval(
                    events,
                    maintenanceStart,
                    maintenanceEnd,
                    startTime,
                    endTime,
                    maintenanceQuantity);
        }

        // ==========================================
        // PEAK SIMULTANEOUS INVENTORY USAGE
        // ==========================================

        long currentUsage = 0;
        long peakUsage = 0;

        for (Long change : events.values()) {

            currentUsage += change;

            peakUsage = Math.max(
                    peakUsage,
                    currentUsage);
        }

        return (int) Math.max(
                0L,
                (long) totalInventory - peakUsage);
    }

    // ==========================================
    // PUBLIC INVENTORY AVAILABILITY
    // ==========================================

    @Transactional(readOnly = true)
    public int getAvailableQuantity(
            Long equipmentId,
            LocalDateTime startTime,
            LocalDateTime endTime) {

        Equipment equipment =
                getEquipmentById(equipmentId);

        validateEquipment(equipment);

        validateDateAndTime(
                startTime,
                endTime);

        validateOpeningHours(
                equipment,
                startTime,
                endTime);

        return calculateAvailableQuantity(
                equipment,
                startTime,
                endTime,
                LocalDateTime.now());
    }

    // ==========================================
    // VALIDATE REQUESTED QUANTITY
    // ==========================================

    private void validateQuantity(
            Equipment equipment,
            Integer quantity) {

        if (quantity == null || quantity <= 0) {

            throw new IllegalArgumentException(
                    "Please select at least "
                            + "one equipment unit.");
        }

        if (quantity > equipment.getQuantity()) {

            throw new IllegalArgumentException(
                    "Requested quantity exceeds "
                            + "the total equipment inventory.");
        }
    }

    // ==========================================
    // CHECK EQUIPMENT AVAILABILITY
    // ==========================================

    @Transactional(readOnly = true)
    public boolean checkAvailability(
            Long equipmentId,
            LocalDateTime startTime,
            LocalDateTime endTime,
            Integer quantity) {

        Equipment equipment =
                getEquipmentById(equipmentId);

        try {

            validateEquipment(equipment);

            validateQuantity(
                    equipment,
                    quantity);

            validateDateAndTime(
                    startTime,
                    endTime);

            validateOpeningHours(
                    equipment,
                    startTime,
                    endTime);

            int availableQuantity =
                    calculateAvailableQuantity(
                            equipment,
                            startTime,
                            endTime,
                            LocalDateTime.now());

            return availableQuantity >= quantity;

        } catch (IllegalArgumentException exception) {

            return false;
        }
    }

    // ==========================================
    // NORMALISE RENTAL TYPE
    // ==========================================

    private String normaliseRentalType(
            String rentalType) {

        if (rentalType == null
                || rentalType.isBlank()) {

            throw new IllegalArgumentException(
                    "Please select a rental type.");
        }

        String normalisedType =
                rentalType.trim()
                        .toUpperCase(Locale.ROOT);

        if (!"HOURLY".equals(normalisedType)
                && !"DAILY".equals(normalisedType)) {

            throw new IllegalArgumentException(
                    "Invalid rental type.");
        }

        return normalisedType;
    }

    // ==========================================
    // EQUIPMENT PRICE CALCULATION
    // ==========================================

    private BigDecimal calculatePrice(
            Equipment equipment,
            LocalDateTime startTime,
            LocalDateTime endTime,
            String rentalType,
            Integer quantity,
            VenueOpeningHours openingHours) {

        String type =
                normaliseRentalType(rentalType);

        BigDecimal totalPrice;

        if ("HOURLY".equals(type)) {

            long durationMinutes =
                    Duration.between(
                            startTime,
                            endTime).toMinutes();

            BigDecimal hourlyRate =
                    equipment.getHourlyRate();

            totalPrice = hourlyRate
                    .multiply(
                            BigDecimal.valueOf(
                                    durationMinutes))
                    .multiply(
                            BigDecimal.valueOf(quantity))
                    .divide(
                            BigDecimal.valueOf(60),
                            2,
                            RoundingMode.HALF_UP);

        } else {

            if (!equipment.isDailyRentalAvailable()) {

                throw new IllegalArgumentException(
                        "Daily rental is unavailable "
                                + "for this equipment.");
            }

            if (!startTime.toLocalTime().equals(
                    openingHours.getOpeningTime())

                    || !endTime.toLocalTime().equals(
                    openingHours.getClosingTime())) {

                throw new IllegalArgumentException(
                        "Daily rentals must cover "
                                + "the full venue operating day.");
            }

            totalPrice =
                    equipment.getDailyRate()
                            .multiply(
                                    BigDecimal.valueOf(quantity))
                            .setScale(
                                    2,
                                    RoundingMode.HALF_UP);
        }

        if (totalPrice.compareTo(
                BigDecimal.ZERO) <= 0) {

            throw new IllegalArgumentException(
                    "Invalid rental price.");
        }

        if (totalPrice.compareTo(
                new BigDecimal("99999999.99")) > 0) {

            throw new IllegalArgumentException(
                    "Rental price exceeds "
                            + "the permitted limit.");
        }

        return totalPrice;
    }

    // ==========================================
    // PUBLIC RENTAL PRICE CALCULATION
    // ==========================================

    @Transactional(readOnly = true)
    public BigDecimal calculateRentalPrice(
            Long equipmentId,
            LocalDateTime startTime,
            LocalDateTime endTime,
            String rentalType,
            Integer quantity) {

        Equipment equipment =
                getEquipmentById(equipmentId);

        validateEquipment(equipment);

        validateQuantity(
                equipment,
                quantity);

        validateDateAndTime(
                startTime,
                endTime);

        VenueOpeningHours openingHours =
                validateOpeningHours(
                        equipment,
                        startTime,
                        endTime);

        return calculatePrice(
                equipment,
                startTime,
                endTime,
                rentalType,
                quantity,
                openingHours);
    }

    // ==========================================
    // AUTHENTICATED CUSTOMER
    // ==========================================

    private Customer getCurrentCustomer() {

        return bookingAccessService
                .getAuthenticatedCustomer()
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.UNAUTHORIZED,
                                "Please log in to continue."));
    }

    // ==========================================
    // VERIFY CUSTOMER OWNERSHIP
    // ==========================================

    private void verifyOwnership(
            EquipmentRental rental,
            Customer customer) {

        if (rental.getCustomer() == null
                || !customer.getCustomerId().equals(
                rental.getCustomer()
                        .getCustomerId())) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You cannot access this rental.");
        }
    }

    // ==========================================
    // CREATE EQUIPMENT RENTAL
    // ==========================================

    @Transactional
    public EquipmentRental createRental(
            Long equipmentId,
            LocalDateTime startTime,
            LocalDateTime endTime,
            String rentalType,
            Integer quantity,
            String specialRequirements) {

        Customer customer =
                getCurrentCustomer();

        // Lock inventory before creating a reservation.

        Equipment equipment =
                lockEquipment(equipmentId);

        validateEquipment(equipment);

        validateQuantity(
                equipment,
                quantity);

        validateDateAndTime(
                startTime,
                endTime);

        VenueOpeningHours openingHours =
                validateOpeningHours(
                        equipment,
                        startTime,
                        endTime);

        String type =
                normaliseRentalType(rentalType);

        String requirements =
                specialRequirements == null
                        ? null
                        : specialRequirements.trim();

        if (requirements != null
                && requirements.length() > 2000) {

            throw new IllegalArgumentException(
                    "Special requirements cannot "
                            + "exceed 2000 characters.");
        }

        BigDecimal totalPrice =
                calculatePrice(
                        equipment,
                        startTime,
                        endTime,
                        type,
                        quantity,
                        openingHours);

        LocalDateTime currentTime =
                LocalDateTime.now();

        int availableQuantity =
                calculateAvailableQuantity(
                        equipment,
                        startTime,
                        endTime,
                        currentTime);

        if (quantity > availableQuantity) {

            throw new IllegalArgumentException(
                    "Only "
                            + availableQuantity
                            + " equipment unit(s) are available "
                            + "during the selected period.");
        }

        currentTime = LocalDateTime.now();

        if (!startTime.isAfter(currentTime)) {

            throw new IllegalArgumentException(
                    "The selected rental start time "
                            + "has already passed.");
        }

        // ==========================================
        // CREATE PENDING RESERVATION
        // ==========================================

        EquipmentRental rental =
                new EquipmentRental();

        rental.setEquipment(equipment);
        rental.setCustomer(customer);

        rental.setStartTime(startTime);
        rental.setEndTime(endTime);

        rental.setRentalType(type);
        rental.setQuantity(quantity);

        rental.setHourlyRate(
                equipment.getHourlyRate());

        rental.setDailyRate(
                equipment.getDailyRate());

        rental.setTotalPrice(totalPrice);

        rental.setSpecialRequirements(
                requirements);

        rental.setRentalStatus("PENDING");

        rental.setCreatedAt(currentTime);

        LocalDateTime expiryTime =
                currentTime.plusMinutes(15);

        if (startTime.isBefore(expiryTime)) {

            expiryTime = startTime;
        }

        rental.setExpiryTime(expiryTime);

        return equipmentRentalRepository
                .saveAndFlush(rental);
    }

    // ==========================================
    // CUSTOMER RENTAL HISTORY
    // ==========================================

    @Transactional(readOnly = true)
    public List<EquipmentRental> getCustomerRentals() {

        Customer customer =
                getCurrentCustomer();

        return equipmentRentalRepository
                .findByCustomer_CustomerIdOrderByCreatedAtDesc(
                        customer.getCustomerId());
    }

    // ==========================================
    // CUSTOMER RENTAL OWNERSHIP
    // ==========================================

    @Transactional(readOnly = true)
    public EquipmentRental getCustomerRental(
            Long rentalId) {

        Customer customer =
                getCurrentCustomer();

        EquipmentRental rental =
                equipmentRentalRepository
                        .findById(rentalId)
                        .orElseThrow(() ->
                                new ResponseStatusException(
                                        HttpStatus.NOT_FOUND,
                                        "Equipment rental was not found."));

        verifyOwnership(
                rental,
                customer);

        return rental;
    }

    // ==========================================
    // CUSTOMER PAYMENT ELIGIBILITY
    // ==========================================

    public boolean isPaymentAvailable(
            EquipmentRental rental) {

        return rental != null
                && rental.isPaymentWindowOpen()
                && rental.getTotalPrice() != null
                && rental.getTotalPrice().compareTo(
                BigDecimal.ZERO) > 0;
    }

    // ==========================================
    // LOCK CUSTOMER RENTAL FOR PAYMENT
    // ==========================================

    @Transactional(
            propagation = Propagation.MANDATORY)
    public EquipmentRental lockCustomerRentalForPayment(
            Long rentalId) {

        Customer customer =
                getCurrentCustomer();

        EquipmentRental existingRental =
                equipmentRentalRepository
                        .findById(rentalId)
                        .orElseThrow(() ->
                                new ResponseStatusException(
                                        HttpStatus.NOT_FOUND,
                                        "Equipment rental was not found."));

        verifyOwnership(
                existingRental,
                customer);

        if (existingRental.getEquipment() == null) {

            throw new IllegalStateException(
                    "Rental equipment is unavailable.");
        }

        Long equipmentId =
                existingRental.getEquipment()
                        .getEquipmentId();

        // Always lock equipment first.

        Equipment equipment =
                lockEquipment(equipmentId);

        // Lock the rental after equipment inventory.

        EquipmentRental rental =
                equipmentRentalRepository
                        .findByIdForUpdate(rentalId)
                        .orElseThrow(() ->
                                new ResponseStatusException(
                                        HttpStatus.NOT_FOUND,
                                        "Equipment rental was not found."));

        // Reload the latest rental state.

        entityManager.refresh(rental);

        verifyOwnership(
                rental,
                customer);

        if (rental.getEquipment() == null
                || !equipment.getEquipmentId().equals(
                rental.getEquipment().getEquipmentId())) {

            throw new IllegalStateException(
                    "Rental equipment has changed. "
                            + "Please try again.");
        }

        return rental;
    }

    // ==========================================
    // PREPARE RENTAL FOR PAYMENT
    // ==========================================

    @Transactional(
            propagation = Propagation.MANDATORY)
    public EquipmentRental prepareRentalForPayment(
            Long rentalId) {

        EquipmentRental rental =
                lockCustomerRentalForPayment(rentalId);

        if (!isPaymentAvailable(rental)) {

            throw new IllegalArgumentException(
                    "This reservation is no longer "
                            + "available for payment.");
        }

        Equipment equipment =
                rental.getEquipment();

        validateEquipment(equipment);

        validateQuantity(
                equipment,
                rental.getQuantity());

        validateDateAndTime(
                rental.getStartTime(),
                rental.getEndTime());

        VenueOpeningHours openingHours =
                validateOpeningHours(
                        equipment,
                        rental.getStartTime(),
                        rental.getEndTime());

        String rentalType =
                normaliseRentalType(
                        rental.getRentalType());

        // Daily rentals must still cover the
        // full operating day.

        if ("DAILY".equals(rentalType)) {

            if (!rental.getStartTime()
                    .toLocalTime()
                    .equals(openingHours.getOpeningTime())

                    || !rental.getEndTime()
                    .toLocalTime()
                    .equals(openingHours.getClosingTime())) {

                throw new IllegalArgumentException(
                        "Venue operating hours have changed. "
                                + "Please create a new reservation.");
            }
        }

        // Preserve the price recorded when the
        // customer originally created the reservation.

        BigDecimal totalPrice =
                rental.getTotalPrice();

        if (totalPrice == null
                || totalPrice.signum() <= 0
                || totalPrice.compareTo(
                new BigDecimal("99999999.99")) > 0) {

            throw new IllegalArgumentException(
                    "Invalid reservation amount.");
        }

        // ==========================================
        // REVALIDATE AVAILABLE INVENTORY
        // ==========================================

        int availableQuantity =
                calculateAvailableQuantity(
                        equipment,
                        rental.getStartTime(),
                        rental.getEndTime(),
                        LocalDateTime.now(),
                        rental.getEquipmentRentalId());

        if (availableQuantity < rental.getQuantity()) {

            throw new IllegalArgumentException(
                    "Equipment availability has changed. "
                            + "Only "
                            + availableQuantity
                            + " equipment unit(s) are currently "
                            + "available for this rental.");
        }

        // Check the payment deadline again after
        // inventory validation.

        if (!isPaymentAvailable(rental)) {

            throw new IllegalArgumentException(
                    "Your reservation has expired. "
                            + "Please create a new reservation.");
        }

        return rental;
    }
}