package ie.dbs.filmstudiobooking;

import ie.dbs.filmstudiobooking.model.Room;
import ie.dbs.filmstudiobooking.model.RoomRental;
import ie.dbs.filmstudiobooking.model.Studio;
import ie.dbs.filmstudiobooking.model.Invoice;

import ie.dbs.filmstudiobooking.repository.InvoiceRepository;
import ie.dbs.filmstudiobooking.repository.CancellationRequestRepository;

import ie.dbs.filmstudiobooking.service.StudioRentalService;
import ie.dbs.filmstudiobooking.service.StudioRentalCancellationService;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.Map;
import java.util.HashMap;

@Controller
@RequestMapping("/studio-rentals")
public class StudioRentalController {

    private final StudioRentalService studioRentalService;
    private final InvoiceRepository invoiceRepository;

    private final StudioRentalCancellationService
            cancellationService;

    private final CancellationRequestRepository
            cancellationRequestRepository;

    public StudioRentalController(
            StudioRentalService studioRentalService,
            InvoiceRepository invoiceRepository,
            StudioRentalCancellationService cancellationService,
            CancellationRequestRepository cancellationRequestRepository) {

        this.studioRentalService = studioRentalService;
        this.invoiceRepository = invoiceRepository;
        this.cancellationService = cancellationService;
        this.cancellationRequestRepository =
                cancellationRequestRepository;
    }

    // ==========================================
    // DISPLAY ALL AVAILABLE STUDIOS
    // ==========================================

    @GetMapping
    public String showStudios(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String studioType,
            @RequestParam(required = false) Long venueId,
            @RequestParam(required = false) Integer capacity,
            @RequestParam(required = false) BigDecimal maxPrice,
            Model model) {

        List<Studio> allStudios =
                studioRentalService.getAvailableStudios();

        List<String> studioTypes = allStudios.stream()
                .map(Studio::getStudioType)
                .filter(Objects::nonNull)
                .filter(type -> !type.isBlank())
                .distinct()
                .sorted()
                .toList();

        List<Studio> studios = allStudios.stream()

                .filter(studio ->
                        matchesSearch(studio, search))

                .filter(studio ->
                        studioType == null
                                || studioType.isBlank()
                                || "ALL".equalsIgnoreCase(studioType)
                                || studioType.equalsIgnoreCase(
                                studio.getStudioType()))

                .filter(studio ->
                        venueId == null
                                || (
                                studio.getVenue() != null
                                        && Objects.equals(
                                        studio.getVenue().getVenueId(),
                                        venueId)
                        ))

                .filter(studio ->
                        capacity == null
                                || studio.getCapacity() >= capacity)

                .filter(studio ->
                        maxPrice == null
                                || (
                                studio.getHourlyRate() != null
                                        && studio.getHourlyRate()
                                        .compareTo(maxPrice) <= 0
                        ))

                .toList();

        model.addAttribute("studios", studios);
        model.addAttribute("studioTypes", studioTypes);
        model.addAttribute("totalStudios", studios.size());

        model.addAttribute("search", search);
        model.addAttribute("selectedStudioType", studioType);
        model.addAttribute("selectedVenueId", venueId);
        model.addAttribute("selectedCapacity", capacity);
        model.addAttribute("selectedMaxPrice", maxPrice);

        return "studio-rentals";
    }

    // ==========================================
    // DISPLAY STUDIO DETAILS
    // ==========================================

    @GetMapping("/{studioId}")
    public String showStudioDetails(
            @PathVariable Long studioId,
            Model model) {

        addStudioDetails(studioId, model);

        return "studio-rental-details";
    }

    // ==========================================
    // CHECK AVAILABILITY AND RENTAL PRICE
    // ==========================================

    @PostMapping("/{studioId}/availability")
    public String checkAvailability(
            @PathVariable Long studioId,

            @RequestParam
            @DateTimeFormat(
                    iso = DateTimeFormat.ISO.DATE_TIME)
            LocalDateTime startTime,

            @RequestParam
            @DateTimeFormat(
                    iso = DateTimeFormat.ISO.DATE_TIME)
            LocalDateTime endTime,

            @RequestParam String rentalType,
            @RequestParam int numberOfPeople,

            Model model) {

        addStudioDetails(studioId, model);

        model.addAttribute("startTime", startTime);
        model.addAttribute("endTime", endTime);
        model.addAttribute("rentalType", rentalType);
        model.addAttribute("numberOfPeople", numberOfPeople);
        model.addAttribute("availabilityChecked", true);

        try {

            boolean available =
                    studioRentalService.checkAvailability(
                            studioId,
                            startTime,
                            endTime,
                            numberOfPeople
                    );

            if (!available) {

                model.addAttribute("rentalAvailable", false);

                model.addAttribute(
                        "errorMessage",
                        "The selected rental period is unavailable "
                                + "or does not meet the rental requirements."
                );

                return "studio-rental-details";
            }

            BigDecimal totalPrice =
                    studioRentalService.calculateRentalPrice(
                            studioId,
                            startTime,
                            endTime,
                            rentalType
                    );

            model.addAttribute("rentalAvailable", true);
            model.addAttribute("totalPrice", totalPrice);

            model.addAttribute(
                    "successMessage",
                    "The studio is available for your selected period."
            );

        } catch (IllegalArgumentException exception) {

            model.addAttribute("rentalAvailable", false);

            model.addAttribute(
                    "errorMessage",
                    exception.getMessage()
            );
        }

        return "studio-rental-details";
    }

    // ==========================================
    // CREATE RENTAL RESERVATION
    // ==========================================

    @PostMapping("/{studioId}/book")
    public String createRental(

            @PathVariable Long studioId,

            @RequestParam
            @DateTimeFormat(
                    iso = DateTimeFormat.ISO.DATE_TIME)
            LocalDateTime startTime,

            @RequestParam
            @DateTimeFormat(
                    iso = DateTimeFormat.ISO.DATE_TIME)
            LocalDateTime endTime,

            @RequestParam String rentalType,
            @RequestParam int numberOfPeople,

            @RequestParam(required = false)
            String specialRequirements,

            RedirectAttributes redirectAttributes) {

        try {

            RoomRental rental =
                    studioRentalService.createRental(
                            studioId,
                            startTime,
                            endTime,
                            rentalType,
                            numberOfPeople,
                            specialRequirements
                    );

            redirectAttributes.addFlashAttribute(
                    "successMessage",
                    "Your studio reservation has been created."
            );

            return "redirect:/studio-rentals/reservation/"
                    + rental.getRentalId();

        } catch (IllegalArgumentException exception) {

            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    exception.getMessage()
            );

            return "redirect:/studio-rentals/" + studioId;
        }
    }

    // ==========================================
    // DISPLAY INDIVIDUAL RENTAL RESERVATION
    // ==========================================

    @GetMapping("/reservation/{rentalId}")
    public String showRentalReservation(
            @PathVariable Long rentalId,
            Model model) {

        // Validate customer ownership first.

        RoomRental rental =
                studioRentalService.getCustomerRental(rentalId);

        // Retrieve the invoice associated with this rental.

        Optional<Invoice> invoiceOptional =
                invoiceRepository.findByRoomRental_RentalId(
                        rental.getRentalId()
                );

        boolean invoiceAvailable =
                invoiceOptional.isPresent();

        LocalDateTime currentTime =
                LocalDateTime.now();

        boolean paymentAvailable =
                !invoiceAvailable
                        && isPaymentAvailable(
                        rental,
                        currentTime
                );

        String paymentStatus = invoiceOptional
                .map(Invoice::getPaymentStatus)
                .orElse("NOT_CREATED");

        // ==========================================
        // CANCELLATION INFORMATION
        // ==========================================

        boolean cancellationEligible =
                cancellationService.isCancellationEligible(
                        rentalId
                );

        boolean cancellationAvailable =
                hasApprovedCancellation(rental);

        // ==========================================
        // RESERVATION MODEL ATTRIBUTES
        // ==========================================

        model.addAttribute("rental", rental);
        model.addAttribute("room", rental.getRoom());
        model.addAttribute("studio", rental.getRoom().getStudio());

        model.addAttribute(
                "venue",
                rental.getRoom().getVenue()
        );

        model.addAttribute(
                "paymentAvailable",
                paymentAvailable
        );

        model.addAttribute(
                "invoiceAvailable",
                invoiceAvailable
        );

        model.addAttribute(
                "paymentStatus",
                paymentStatus
        );

        model.addAttribute(
                "cancellationEligible",
                cancellationEligible
        );

        model.addAttribute(
                "canCancel",
                cancellationEligible
        );

        model.addAttribute(
                "cancellationAvailable",
                cancellationAvailable
        );

        model.addAttribute(
                "currentTime",
                currentTime
        );

        return "studio-rental-reservation";
    }

    // ==========================================
    // DISPLAY CUSTOMER RENTAL HISTORY
    // ==========================================

    @GetMapping("/my-rentals")
    public String showMyRentals(
            @RequestParam(defaultValue = "ALL") String status,
            Model model) {

        List<RoomRental> allRentals =
                studioRentalService.getCustomerRentals();

        String requestedStatus =
                status.trim().toUpperCase(Locale.ROOT);

        String selectedStatus = switch (requestedStatus) {

            case "PENDING",
                 "CONFIRMED",
                 "CANCELLED",
                 "EXPIRED",
                 "COMPLETED" -> requestedStatus;

            default -> "ALL";
        };

        List<RoomRental> rentals = allRentals.stream()

                .filter(rental ->
                        "ALL".equals(selectedStatus)
                                || selectedStatus.equals(
                                rental.getStatus()))

                .sorted(
                        Comparator.comparing(
                                RoomRental::getCreatedAt,
                                Comparator.nullsLast(
                                        Comparator.reverseOrder())
                        )
                )

                .toList();

        // ==========================================
        // INVOICE AND PAYMENT INFORMATION
        // ==========================================

        Map<Long, Boolean> invoiceAvailability =
                new HashMap<>();

        Map<Long, String> paymentStatuses =
                new HashMap<>();

        Map<Long, Boolean> paymentAvailability =
                new HashMap<>();

        Map<Long, Invoice> invoicesByRentalId =
                new HashMap<>();

        // ==========================================
        // CANCELLATION INFORMATION
        // ==========================================

        Map<Long, Boolean> cancellationEligibility =
                new HashMap<>();

        Map<Long, Boolean> cancellationAvailability =
                new HashMap<>();

        LocalDateTime currentTime =
                LocalDateTime.now();

        // Retrieve invoices belonging to the current customer.

        if (!allRentals.isEmpty()) {

            Long customerId =
                    allRentals.get(0)
                            .getCustomer()
                            .getCustomerId();

            List<Invoice> customerInvoices =
                    invoiceRepository
                            .findByRoomRental_Customer_CustomerId(
                                    customerId
                            );

            for (Invoice invoice : customerInvoices) {

                if (invoice.getRoomRental() != null) {

                    invoicesByRentalId.put(
                            invoice.getRoomRental().getRentalId(),
                            invoice
                    );
                }
            }
        }

        // Prepare payment and cancellation information
        // for each displayed rental.

        for (RoomRental rental : rentals) {

            Long rentalId =
                    rental.getRentalId();

            Invoice invoice =
                    invoicesByRentalId.get(rentalId);

            boolean hasInvoice =
                    invoice != null;

            invoiceAvailability.put(
                    rentalId,
                    hasInvoice
            );

            paymentStatuses.put(
                    rentalId,
                    hasInvoice
                            ? invoice.getPaymentStatus()
                            : "NOT_CREATED"
            );

            paymentAvailability.put(
                    rentalId,
                    !hasInvoice
                            && isPaymentAvailable(
                            rental,
                            currentTime
                    )
            );

            // Check whether the reservation can be cancelled.

            boolean canCancel =
                    cancellationService
                            .isCancellationEligible(rentalId);

            cancellationEligibility.put(
                    rentalId,
                    canCancel
            );

            // Check whether a cancellation record exists.

            cancellationAvailability.put(
                    rentalId,
                    hasApprovedCancellation(rental)
            );
        }

        // ==========================================
        // RENTAL HISTORY MODEL ATTRIBUTES
        // ==========================================

        model.addAttribute("rentals", rentals);
        model.addAttribute("selectedStatus", selectedStatus);
        model.addAttribute("totalRentals", allRentals.size());
        model.addAttribute("filteredCount", rentals.size());

        model.addAttribute(
                "invoiceAvailability",
                invoiceAvailability
        );

        model.addAttribute(
                "paymentStatuses",
                paymentStatuses
        );

        model.addAttribute(
                "paymentAvailability",
                paymentAvailability
        );

        model.addAttribute(
                "cancellationEligibility",
                cancellationEligibility
        );

        model.addAttribute(
                "cancellationAvailability",
                cancellationAvailability
        );

        model.addAttribute(
                "currentTime",
                currentTime
        );

        // ==========================================
        // RENTAL STATISTICS
        // ==========================================

        model.addAttribute(
                "pendingCount",
                countByStatus(allRentals, "PENDING")
        );

        model.addAttribute(
                "confirmedCount",
                countByStatus(allRentals, "CONFIRMED")
        );

        model.addAttribute(
                "cancelledCount",
                countByStatus(allRentals, "CANCELLED")
        );

        model.addAttribute(
                "expiredCount",
                countByStatus(allRentals, "EXPIRED")
        );

        model.addAttribute(
                "completedCount",
                countByStatus(allRentals, "COMPLETED")
        );

        return "customer-studio-rentals";
    }

    // ==========================================
    // CHECK WHETHER PAYMENT IS AVAILABLE
    // ==========================================

    private boolean isPaymentAvailable(
            RoomRental rental,
            LocalDateTime currentTime) {

        return "PENDING".equals(rental.getStatus())

                && rental.getExpiryTime() != null

                && rental.getExpiryTime()
                .isAfter(currentTime)

                && rental.getStartTime() != null

                && rental.getStartTime()
                .isAfter(currentTime)

                && rental.getTotalPrice() != null

                && rental.getTotalPrice()
                .compareTo(BigDecimal.ZERO) > 0;
    }

    // ==========================================
    // CHECK APPROVED CANCELLATION RECORD
    // ==========================================

    private boolean hasApprovedCancellation(
            RoomRental rental) {

        return "CANCELLED".equals(rental.getStatus())

                && cancellationRequestRepository
                .existsByRoomRental_RentalIdAndStatus(
                        rental.getRentalId(),
                        "APPROVED"
                );
    }

    // ==========================================
    // ADD COMMON STUDIO DETAILS
    // ==========================================

    private void addStudioDetails(
            Long studioId,
            Model model) {

        Studio studio =
                studioRentalService.getStudioById(studioId);

        Room room =
                studioRentalService.getRoomByStudioId(studioId);

        if (!studio.isAvailable() || !room.isAvailable()) {

            throw new org.springframework.web.server
                    .ResponseStatusException(
                    org.springframework.http.HttpStatus.NOT_FOUND,
                    "Studio is currently unavailable."
            );
        }

        model.addAttribute("studio", studio);
        model.addAttribute("room", room);
        model.addAttribute("venue", room.getVenue());

        model.addAttribute(
                "maximumCapacity",
                Math.min(
                        studio.getCapacity(),
                        room.getCapacity()
                )
        );

        model.addAttribute("minimumDate", LocalDate.now());

        model.addAttribute("availabilityChecked", false);
        model.addAttribute("rentalAvailable", false);
    }

    // ==========================================
    // SEARCH STUDIOS
    // ==========================================

    private boolean matchesSearch(
            Studio studio,
            String search) {

        if (search == null || search.isBlank()) {

            return true;
        }

        String keyword =
                search.trim().toLowerCase(Locale.ROOT);

        return containsKeyword(studio.getName(), keyword)
                || containsKeyword(studio.getLocation(), keyword)
                || containsKeyword(studio.getStudioType(), keyword);
    }

    private boolean containsKeyword(
            String value,
            String keyword) {

        return value != null
                && value.toLowerCase(Locale.ROOT)
                .contains(keyword);
    }

    // ==========================================
    // COUNT RENTALS BY STATUS
    // ==========================================

    private long countByStatus(
            List<RoomRental> rentals,
            String status) {

        return rentals.stream()
                .filter(rental ->
                        status.equals(rental.getStatus()))
                .count();
    }
}