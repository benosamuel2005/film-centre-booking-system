
package ie.dbs.filmstudiobooking;

import ie.dbs.filmstudiobooking.model.Equipment;
import ie.dbs.filmstudiobooking.model.EquipmentRental;
import ie.dbs.filmstudiobooking.model.Invoice;

import ie.dbs.filmstudiobooking.repository.VenueRepository;

import ie.dbs.filmstudiobooking.service.EquipmentRentalService;
import ie.dbs.filmstudiobooking.service.EquipmentRentalPaymentService;
import ie.dbs.filmstudiobooking.service.EquipmentRentalCancellationService;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import org.springframework.format.annotation.DateTimeFormat;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.Map;
import java.util.LinkedHashMap;

@Controller
@RequestMapping("/equipment-rentals")
public class EquipmentRentalController {

    private final EquipmentRentalService equipmentRentalService;

    private final EquipmentRentalPaymentService
            equipmentRentalPaymentService;

    private final EquipmentRentalCancellationService
            equipmentRentalCancellationService;

    private final VenueRepository venueRepository;

    // ==========================================
    // CONSTRUCTOR
    // ==========================================

    public EquipmentRentalController(
            EquipmentRentalService equipmentRentalService,
            EquipmentRentalPaymentService equipmentRentalPaymentService,
            EquipmentRentalCancellationService equipmentRentalCancellationService,
            VenueRepository venueRepository) {

        this.equipmentRentalService =
                equipmentRentalService;

        this.equipmentRentalPaymentService =
                equipmentRentalPaymentService;

        this.equipmentRentalCancellationService =
                equipmentRentalCancellationService;

        this.venueRepository =
                venueRepository;
    }

    // ==========================================
    // EQUIPMENT CATALOGUE
    // ==========================================

    @GetMapping
    public String showEquipment(

            @RequestParam(required = false)
            String search,

            @RequestParam(required = false)
            Long categoryId,

            @RequestParam(required = false)
            Long venueId,

            @RequestParam(required = false)
            Integer quantity,

            @RequestParam(required = false)
            BigDecimal maxPrice,

            Model model) {

        List<Equipment> allEquipment =
                equipmentRentalService.getAvailableEquipment();

        String searchTerm =
                search == null
                        ? ""
                        : search.trim().toLowerCase(Locale.ROOT);

        List<Equipment> filteredEquipment =
                allEquipment.stream()

                        // Search equipment details.

                        .filter(equipment ->
                                searchTerm.isBlank()
                                        || containsIgnoreCase(
                                        equipment.getEquipmentName(),
                                        searchTerm)
                                        || containsIgnoreCase(
                                        equipment.getBrand(),
                                        searchTerm)
                                        || containsIgnoreCase(
                                        equipment.getModelNumber(),
                                        searchTerm)
                                        || containsIgnoreCase(
                                        equipment.getDescription(),
                                        searchTerm))

                        // Filter equipment category.

                        .filter(equipment ->
                                categoryId == null
                                        || categoryId <= 0
                                        || Objects.equals(
                                        equipment
                                                .getEquipmentCategory()
                                                .getCategoryId(),
                                        categoryId))

                        // Filter equipment venue.

                        .filter(equipment ->
                                venueId == null
                                        || venueId <= 0
                                        || Objects.equals(
                                        equipment
                                                .getVenue()
                                                .getVenueId(),
                                        venueId))

                        // Filter total inventory.

                        .filter(equipment ->
                                quantity == null
                                        || quantity <= 0
                                        || equipment.getQuantity()
                                        >= quantity)

                        // Filter hourly rental price.

                        .filter(equipment ->
                                maxPrice == null
                                        || equipment.getHourlyRate()
                                        .compareTo(maxPrice) <= 0)

                        .toList();

        // ==========================================
        // EQUIPMENT CATALOGUE MODEL ATTRIBUTES
        // ==========================================

        model.addAttribute(
                "equipmentList",
                filteredEquipment);

        model.addAttribute(
                "categories",
                equipmentRentalService.getActiveCategories());

        // Retrieve all venues alphabetically
        // for the dynamic venue dropdown.

        model.addAttribute(
                "venues",
                venueRepository.findAllByOrderByNameAsc());

        model.addAttribute(
                "totalEquipment",
                filteredEquipment.size());

        model.addAttribute(
                "search",
                search == null ? "" : search);

        model.addAttribute(
                "selectedCategoryId",
                categoryId);

        model.addAttribute(
                "selectedVenueId",
                venueId);

        model.addAttribute(
                "selectedQuantity",
                quantity);

        model.addAttribute(
                "selectedMaxPrice",
                maxPrice);

        return "equipment-rentals";
    }

    // ==========================================
    // EQUIPMENT DETAILS
    // ==========================================

    @GetMapping("/{equipmentId}")
    public String showEquipmentDetails(

            @PathVariable Long equipmentId,

            Model model) {

        addEquipmentDetails(
                equipmentId,
                model);

        return "equipment-rental-details";
    }

    // ==========================================
    // CHECK EQUIPMENT AVAILABILITY
    // ==========================================

    @PostMapping("/{equipmentId}/availability")
    public String checkAvailability(

            @PathVariable Long equipmentId,

            @RequestParam
            @DateTimeFormat(
                    iso = DateTimeFormat.ISO.DATE_TIME)
            LocalDateTime startTime,

            @RequestParam
            @DateTimeFormat(
                    iso = DateTimeFormat.ISO.DATE_TIME)
            LocalDateTime endTime,

            @RequestParam
            String rentalType,

            @RequestParam
            Integer quantity,

            Model model) {

        addEquipmentDetails(
                equipmentId,
                model);

        model.addAttribute(
                "startTime",
                startTime);

        model.addAttribute(
                "endTime",
                endTime);

        model.addAttribute(
                "rentalType",
                rentalType);

        model.addAttribute(
                "quantity",
                quantity);

        model.addAttribute(
                "availabilityChecked",
                true);

        try {

            // Calculate and validate rental price.

            BigDecimal totalPrice =
                    equipmentRentalService
                            .calculateRentalPrice(
                                    equipmentId,
                                    startTime,
                                    endTime,
                                    rentalType,
                                    quantity);

            // Calculate available equipment quantity.

            int availableQuantity =
                    equipmentRentalService
                            .getAvailableQuantity(
                                    equipmentId,
                                    startTime,
                                    endTime);

            model.addAttribute(
                    "availableQuantity",
                    availableQuantity);

            if (availableQuantity < quantity) {

                model.addAttribute(
                        "rentalAvailable",
                        false);

                model.addAttribute(
                        "errorMessage",
                        "Only "
                                + availableQuantity
                                + " equipment unit(s) are available "
                                + "during the selected period.");

            } else {

                model.addAttribute(
                        "rentalAvailable",
                        true);

                model.addAttribute(
                        "totalPrice",
                        totalPrice);

                model.addAttribute(
                        "successMessage",
                        "Equipment is available "
                                + "for your selected period.");
            }

        } catch (IllegalArgumentException exception) {

            model.addAttribute(
                    "rentalAvailable",
                    false);

            model.addAttribute(
                    "errorMessage",
                    exception.getMessage());
        }

        return "equipment-rental-details";
    }

    // ==========================================
    // CREATE EQUIPMENT RESERVATION
    // ==========================================

    @PostMapping("/{equipmentId}/book")
    public String createReservation(

            @PathVariable Long equipmentId,

            @RequestParam
            @DateTimeFormat(
                    iso = DateTimeFormat.ISO.DATE_TIME)
            LocalDateTime startTime,

            @RequestParam
            @DateTimeFormat(
                    iso = DateTimeFormat.ISO.DATE_TIME)
            LocalDateTime endTime,

            @RequestParam
            String rentalType,

            @RequestParam
            Integer quantity,

            @RequestParam(required = false)
            String specialRequirements,

            RedirectAttributes redirectAttributes) {

        try {

            EquipmentRental rental =
                    equipmentRentalService
                            .createRental(
                                    equipmentId,
                                    startTime,
                                    endTime,
                                    rentalType,
                                    quantity,
                                    specialRequirements);

            redirectAttributes.addFlashAttribute(
                    "successMessage",
                    "Equipment reserved successfully. "
                            + "Please complete your payment "
                            + "before the reservation expires.");

            return "redirect:/equipment-rentals/reservation/"
                    + rental.getEquipmentRentalId();

        } catch (IllegalArgumentException exception) {

            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    exception.getMessage());

            return "redirect:/equipment-rentals/"
                    + equipmentId;
        }
    }

    // ==========================================
    // EQUIPMENT RESERVATION DETAILS
    // ==========================================

    @GetMapping("/reservation/{rentalId}")
    public String showReservation(

            @PathVariable Long rentalId,

            Model model) {

        // Validate customer ownership.

        EquipmentRental rental =
                equipmentRentalService
                        .getCustomerRental(rentalId);

        Equipment equipment =
                rental.getEquipment();

        LocalDateTime currentTime =
                LocalDateTime.now();

        // Retrieve associated invoice.

        Optional<Invoice> invoiceOptional =
                equipmentRentalPaymentService
                        .findRentalInvoice(rentalId);

        Invoice invoice =
                invoiceOptional.orElse(null);

        boolean hasInvoice =
                invoice != null;

        String rentalStatus =
                getEffectiveRentalStatus(
                        rental,
                        currentTime);

        String paymentStatus =
                getEffectivePaymentStatus(
                        rental,
                        invoice,
                        currentTime);

        boolean paymentAvailable =
                !hasInvoice
                        && equipmentRentalService
                        .isPaymentAvailable(rental)
                        && "PENDING".equals(rentalStatus);

        // ==========================================
        // RESERVATION STATUS
        // ==========================================

        boolean isPending =
                "PENDING".equals(rentalStatus);

        boolean isConfirmed =
                "CONFIRMED".equals(rentalStatus);

        boolean isCollected =
                "COLLECTED".equals(
                        rental.getRentalStatus());

        boolean isCompleted =
                "COMPLETED".equals(rentalStatus);

        boolean isCancelled =
                "CANCELLED".equals(rentalStatus);

        boolean isExpired =
                "EXPIRED".equals(rentalStatus);

        boolean isOverdue =
                "OVERDUE".equals(rentalStatus);

        // ==========================================
        // PAYMENT STATUS
        // ==========================================

        boolean isPaid =
                "PAID".equals(paymentStatus);

        boolean isUnpaid =
                "UNPAID".equals(paymentStatus);

        boolean isRefunded =
                "REFUNDED".equals(paymentStatus);

        boolean isPaymentCancelled =
                "CANCELLED".equals(paymentStatus);

        // ==========================================
        // EQUIPMENT AVAILABILITY
        // ==========================================

        boolean equipmentRentable =
                isEquipmentRentable(equipment);

        boolean canBookAgain =
                equipmentRentable
                        && (isCompleted
                        || isCancelled
                        || isExpired);

        // ==========================================
        // CANCELLATION ELIGIBILITY
        // ==========================================

        boolean cancellationEligible =
                isCancellationEligible(
                        rentalId,
                        rentalStatus);

        LocalDateTime cancellationDeadline =
                equipmentRentalCancellationService
                        .getCancellationDeadline(rentalId);

        // Recheck the deadline before displaying
        // the cancellation action.

        if (cancellationEligible
                && (cancellationDeadline == null
                || !LocalDateTime.now().isBefore(
                cancellationDeadline))) {

            cancellationEligible = false;
        }

        // Check whether an approved cancellation
        // confirmation record exists.

        boolean cancellationAvailable =
                hasCancellationRecord(
                        rentalId,
                        rentalStatus);

        // ==========================================
        // BASIC RESERVATION INFORMATION
        // ==========================================

        model.addAttribute(
                "rental",
                rental);

        model.addAttribute(
                "equipment",
                equipment);

        model.addAttribute(
                "venue",
                equipment.getVenue());

        model.addAttribute(
                "category",
                equipment.getEquipmentCategory());

        model.addAttribute(
                "customer",
                rental.getCustomer());

        model.addAttribute(
                "currentTime",
                currentTime);

        model.addAttribute(
                "totalPrice",
                rental.getTotalPrice());

        model.addAttribute(
                "expiryTime",
                rental.getExpiryTime());

        model.addAttribute(
                "collectionDate",
                rental.getCollectionDate());

        model.addAttribute(
                "returnDate",
                rental.getReturnDate());

        // ==========================================
        // INVOICE INFORMATION
        // ==========================================

        model.addAttribute(
                "invoice",
                invoice);

        model.addAttribute(
                "hasInvoice",
                hasInvoice);

        model.addAttribute(
                "invoiceAvailable",
                hasInvoice);

        model.addAttribute(
                "paymentAvailable",
                paymentAvailable);

        model.addAttribute(
                "paymentStatus",
                paymentStatus);

        model.addAttribute(
                "rentalStatus",
                rentalStatus);

        // ==========================================
        // RENTAL STATUS FLAGS
        // ==========================================

        model.addAttribute(
                "isPending",
                isPending);

        model.addAttribute(
                "isConfirmed",
                isConfirmed);

        model.addAttribute(
                "isCollected",
                isCollected);

        model.addAttribute(
                "isCompleted",
                isCompleted);

        model.addAttribute(
                "isCancelled",
                isCancelled);

        model.addAttribute(
                "isExpired",
                isExpired);

        model.addAttribute(
                "isOverdue",
                isOverdue);

        // ==========================================
        // PAYMENT STATUS FLAGS
        // ==========================================

        model.addAttribute(
                "isPaid",
                isPaid);

        model.addAttribute(
                "isUnpaid",
                isUnpaid);

        model.addAttribute(
                "isRefunded",
                isRefunded);

        model.addAttribute(
                "isPaymentCancelled",
                isPaymentCancelled);

        // ==========================================
        // EQUIPMENT ACTIONS
        // ==========================================

        model.addAttribute(
                "equipmentRentable",
                equipmentRentable);

        model.addAttribute(
                "canBookAgain",
                canBookAgain);

        // ==========================================
        // CANCELLATION INFORMATION
        // ==========================================

        model.addAttribute(
                "canCancel",
                cancellationEligible);

        model.addAttribute(
                "cancellationEligible",
                cancellationEligible);

        model.addAttribute(
                "cancellationAvailable",
                cancellationAvailable);

        model.addAttribute(
                "cancellationDeadline",
                cancellationDeadline);

        return "equipment-rental-reservation";
    }

    // ==========================================
    // CUSTOMER EQUIPMENT RENTAL HISTORY
    // ==========================================

    @GetMapping("/my-rentals")
    public String showMyRentals(

            @RequestParam(defaultValue = "ALL")
            String status,

            Model model) {

        // Retrieve rentals belonging only to
        // the currently authenticated customer.

        List<EquipmentRental> allRentals =
                equipmentRentalService
                        .getCustomerRentals();

        LocalDateTime currentTime =
                LocalDateTime.now();

        String selectedStatus =
                status.trim()
                        .toUpperCase(Locale.ROOT);

        selectedStatus = switch (selectedStatus) {

            case "PENDING",
                 "CONFIRMED",
                 "COLLECTED",
                 "COMPLETED",
                 "CANCELLED",
                 "EXPIRED",
                 "OVERDUE",
                 "ALL" -> selectedStatus;

            default -> "ALL";
        };

        String filterStatus =
                selectedStatus;

        // ==========================================
        // FILTER RENTALS
        // ==========================================

        List<EquipmentRental> filteredRentals =
                allRentals.stream()

                        .filter(rental -> {

                            if ("ALL".equals(filterStatus)) {

                                return true;
                            }

                            // Collected includes
                            // equipment that is overdue.

                            if ("COLLECTED".equals(
                                    filterStatus)) {

                                return "COLLECTED".equals(
                                        rental.getRentalStatus());
                            }

                            return filterStatus.equals(
                                    getEffectiveRentalStatus(
                                            rental,
                                            currentTime));
                        })

                        .toList();

        // ==========================================
        // RENTAL STATISTICS
        // ==========================================

        long pendingCount =
                countByStatus(
                        allRentals,
                        "PENDING",
                        currentTime);

        long confirmedCount =
                countByStatus(
                        allRentals,
                        "CONFIRMED",
                        currentTime);

        long collectedCount =
                countByStatus(
                        allRentals,
                        "COLLECTED",
                        currentTime);

        long completedCount =
                countByStatus(
                        allRentals,
                        "COMPLETED",
                        currentTime);

        long cancelledCount =
                countByStatus(
                        allRentals,
                        "CANCELLED",
                        currentTime);

        long expiredCount =
                countByStatus(
                        allRentals,
                        "EXPIRED",
                        currentTime);

        long overdueCount =
                countByStatus(
                        allRentals,
                        "OVERDUE",
                        currentTime);

        // ==========================================
        // RENTAL PAYMENT AND INVOICE MAPS
        // ==========================================

        Map<Long, Invoice> invoiceMap =
                new LinkedHashMap<>();

        Map<Long, Boolean> hasInvoiceMap =
                new LinkedHashMap<>();

        Map<Long, String> paymentStatusMap =
                new LinkedHashMap<>();

        Map<Long, String> rentalStatusMap =
                new LinkedHashMap<>();

        Map<Long, Boolean> paymentAvailableMap =
                new LinkedHashMap<>();

        Map<Long, Boolean> bookAgainMap =
                new LinkedHashMap<>();

        // ==========================================
        // CANCELLATION MAPS
        // ==========================================

        Map<Long, Boolean> cancellationEligibleMap =
                new LinkedHashMap<>();

        Map<Long, Boolean> cancellationAvailableMap =
                new LinkedHashMap<>();

        Map<Long, LocalDateTime> cancellationDeadlineMap =
                new LinkedHashMap<>();

        // ==========================================
        // BUILD RENTAL INFORMATION
        // ==========================================

        for (EquipmentRental rental : filteredRentals) {

            Long rentalId =
                    rental.getEquipmentRentalId();

            Optional<Invoice> invoiceOptional =
                    equipmentRentalPaymentService
                            .findRentalInvoice(rentalId);

            Invoice invoice =
                    invoiceOptional.orElse(null);

            boolean hasInvoice =
                    invoice != null;

            String rentalStatus =
                    getEffectiveRentalStatus(
                            rental,
                            currentTime);

            String paymentStatus =
                    getEffectivePaymentStatus(
                            rental,
                            invoice,
                            currentTime);

            boolean paymentAvailable =
                    !hasInvoice
                            && "PENDING".equals(rentalStatus)
                            && equipmentRentalService
                            .isPaymentAvailable(rental);

            boolean canBookAgain =
                    isEquipmentRentable(
                            rental.getEquipment())

                            && ("COMPLETED".equals(rentalStatus)
                            || "CANCELLED".equals(rentalStatus)
                            || "EXPIRED".equals(rentalStatus));

            // ======================================
            // CHECK CANCELLATION ELIGIBILITY
            // ======================================

            boolean cancellationEligible =
                    isCancellationEligible(
                            rentalId,
                            rentalStatus);

            LocalDateTime cancellationDeadline =
                    null;

            if (cancellationEligible) {

                cancellationDeadline =
                        equipmentRentalCancellationService
                                .getCancellationDeadline(
                                        rentalId);

                if (cancellationDeadline == null
                        || !LocalDateTime.now().isBefore(
                        cancellationDeadline)) {

                    cancellationEligible = false;
                }
            }

            // ======================================
            // CHECK CANCELLATION RECORD
            // ======================================

            boolean cancellationAvailable =
                    hasCancellationRecord(
                            rentalId,
                            rentalStatus);

            // ======================================
            // STORE INVOICE INFORMATION
            // ======================================

            if (hasInvoice) {

                invoiceMap.put(
                        rentalId,
                        invoice);
            }

            hasInvoiceMap.put(
                    rentalId,
                    hasInvoice);

            paymentStatusMap.put(
                    rentalId,
                    paymentStatus);

            rentalStatusMap.put(
                    rentalId,
                    rentalStatus);

            paymentAvailableMap.put(
                    rentalId,
                    paymentAvailable);

            bookAgainMap.put(
                    rentalId,
                    canBookAgain);

            // ======================================
            // STORE CANCELLATION INFORMATION
            // ======================================

            cancellationEligibleMap.put(
                    rentalId,
                    cancellationEligible);

            cancellationAvailableMap.put(
                    rentalId,
                    cancellationAvailable);

            if (cancellationDeadline != null) {

                cancellationDeadlineMap.put(
                        rentalId,
                        cancellationDeadline);
            }
        }

        // ==========================================
        // FRONTEND MODEL ATTRIBUTES
        // ==========================================

        model.addAttribute(
                "rentals",
                filteredRentals);

        model.addAttribute(
                "selectedStatus",
                selectedStatus);

        model.addAttribute(
                "totalRentals",
                allRentals.size());

        model.addAttribute(
                "filteredCount",
                filteredRentals.size());

        model.addAttribute(
                "pendingCount",
                pendingCount);

        model.addAttribute(
                "confirmedCount",
                confirmedCount);

        model.addAttribute(
                "collectedCount",
                collectedCount);

        model.addAttribute(
                "completedCount",
                completedCount);

        model.addAttribute(
                "cancelledCount",
                cancelledCount);

        model.addAttribute(
                "expiredCount",
                expiredCount);

        model.addAttribute(
                "overdueCount",
                overdueCount);

        model.addAttribute(
                "currentTime",
                currentTime);

        // ==========================================
        // PAYMENT AND INVOICE MODEL ATTRIBUTES
        // ==========================================

        model.addAttribute(
                "invoiceMap",
                invoiceMap);

        model.addAttribute(
                "hasInvoiceMap",
                hasInvoiceMap);

        model.addAttribute(
                "paymentStatusMap",
                paymentStatusMap);

        model.addAttribute(
                "rentalStatusMap",
                rentalStatusMap);

        model.addAttribute(
                "paymentAvailableMap",
                paymentAvailableMap);

        model.addAttribute(
                "bookAgainMap",
                bookAgainMap);

        // ==========================================
        // CANCELLATION MODEL ATTRIBUTES
        // ==========================================

        model.addAttribute(
                "cancellationEligibleMap",
                cancellationEligibleMap);

        model.addAttribute(
                "cancellationAvailableMap",
                cancellationAvailableMap);

        model.addAttribute(
                "cancellationDeadlineMap",
                cancellationDeadlineMap);

        // ==========================================
        // FRONTEND COMPATIBILITY ATTRIBUTES
        // ==========================================

        // Preserve compatibility with templates
        // using the original studio-style names.

        model.addAttribute(
                "invoiceAvailability",
                hasInvoiceMap);

        model.addAttribute(
                "paymentStatuses",
                paymentStatusMap);

        model.addAttribute(
                "paymentAvailability",
                paymentAvailableMap);

        model.addAttribute(
                "cancellationEligibility",
                cancellationEligibleMap);

        model.addAttribute(
                "cancellationAvailability",
                cancellationAvailableMap);

        return "customer-equipment-rentals";
    }

    // ==========================================
    // CANCELLATION ELIGIBILITY HELPER
    // ==========================================

    private boolean isCancellationEligible(

            Long rentalId,

            String rentalStatus) {

        // Only pending and confirmed reservations
        // may be considered for cancellation.

        if (!"PENDING".equals(rentalStatus)
                && !"CONFIRMED".equals(rentalStatus)) {

            return false;
        }

        // The cancellation service performs
        // ownership and business rule validation.

        return equipmentRentalCancellationService
                .isCancellationEligible(rentalId);
    }

    // ==========================================
    // CANCELLATION RECORD HELPER
    // ==========================================

    private boolean hasCancellationRecord(

            Long rentalId,

            String rentalStatus) {

        if (!"CANCELLED".equals(rentalStatus)) {

            return false;
        }

        try {

            return equipmentRentalCancellationService
                    .getRentalCancellation(rentalId)
                    != null;

        } catch (ResponseStatusException exception) {

            // A cancelled legacy reservation may
            // not have a cancellation request record.

            if (exception.getStatusCode().equals(
                    HttpStatus.NOT_FOUND)) {

                return false;
            }

            // Never suppress ownership or
            // authentication errors.

            throw exception;
        }
    }

    // ==========================================
    // EQUIPMENT DETAILS HELPER
    // ==========================================

    private void addEquipmentDetails(

            Long equipmentId,

            Model model) {

        Equipment equipment =
                equipmentRentalService
                        .getEquipmentById(equipmentId);

        boolean rentable =
                isEquipmentRentable(equipment);

        model.addAttribute(
                "equipment",
                equipment);

        model.addAttribute(
                "venue",
                equipment.getVenue());

        model.addAttribute(
                "category",
                equipment.getEquipmentCategory());

        model.addAttribute(
                "maximumQuantity",
                equipment.getQuantity());

        model.addAttribute(
                "minimumDate",
                LocalDate.now());

        model.addAttribute(
                "equipmentRentable",
                rentable);

        model.addAttribute(
                "dailyRentalAvailable",
                rentable
                        && equipment.isDailyRentalAvailable());

        model.addAttribute(
                "availabilityChecked",
                false);

        model.addAttribute(
                "rentalAvailable",
                false);
    }

    // ==========================================
    // EQUIPMENT RENTABLE HELPER
    // ==========================================

    private boolean isEquipmentRentable(
            Equipment equipment) {

        return equipment != null

                && equipment.isRentable()

                && equipment.getEquipmentCategory()
                != null

                && Boolean.TRUE.equals(
                equipment
                        .getEquipmentCategory()
                        .getActive())

                && equipment.getVenue() != null;
    }

    // ==========================================
    // EFFECTIVE RENTAL STATUS HELPER
    // ==========================================

    private String getEffectiveRentalStatus(

            EquipmentRental rental,

            LocalDateTime currentTime) {

        String status =
                rental.getRentalStatus();

        if (status == null) {

            return "UNKNOWN";
        }

        // Recognise expired pending reservations
        // without waiting for the scheduled job.

        if ("PENDING".equals(status)) {

            boolean expiryReached =
                    rental.getExpiryTime() != null

                            && !currentTime.isBefore(
                            rental.getExpiryTime());

            boolean startTimeReached =
                    rental.getStartTime() != null

                            && !currentTime.isBefore(
                            rental.getStartTime());

            if (expiryReached || startTimeReached) {

                return "EXPIRED";
            }
        }

        // Equipment remains collected until
        // its physical return is recorded.

        if ("COLLECTED".equals(status)

                && rental.getCollectionDate() != null

                && rental.getReturnDate() == null

                && rental.getEndTime() != null

                && currentTime.isAfter(
                rental.getEndTime())) {

            return "OVERDUE";
        }

        return status;
    }

    // ==========================================
    // EFFECTIVE PAYMENT STATUS HELPER
    // ==========================================

    private String getEffectivePaymentStatus(

            EquipmentRental rental,

            Invoice invoice,

            LocalDateTime currentTime) {

        // An existing invoice is the primary
        // source of payment information.

        if (invoice != null) {

            return invoice.getPaymentStatus() == null
                    ? "UNKNOWN"
                    : invoice.getPaymentStatus();
        }

        String rentalStatus =
                getEffectiveRentalStatus(
                        rental,
                        currentTime);

        return switch (rentalStatus) {

            case "PENDING" -> "AWAITING_PAYMENT";

            case "EXPIRED" -> "EXPIRED";

            case "CANCELLED" -> "NOT_REQUIRED";

            case "CONFIRMED",
                 "COLLECTED",
                 "COMPLETED",
                 "OVERDUE" -> "REQUIRES_REVIEW";

            default -> "NOT_AVAILABLE";
        };
    }

    // ==========================================
    // CASE-INSENSITIVE SEARCH HELPER
    // ==========================================

    private boolean containsIgnoreCase(

            String value,

            String searchTerm) {

        return value != null

                && value.toLowerCase(Locale.ROOT)
                .contains(searchTerm);
    }

    // ==========================================
    // RENTAL STATUS COUNT HELPER
    // ==========================================

    private long countByStatus(

            List<EquipmentRental> rentals,

            String status,

            LocalDateTime currentTime) {

        return rentals.stream()

                .filter(rental -> {

                    if ("COLLECTED".equals(status)) {

                        return "COLLECTED".equals(
                                rental.getRentalStatus());
                    }

                    return status.equals(
                            getEffectiveRentalStatus(
                                    rental,
                                    currentTime));
                })

                .count();
    }
}
