
package ie.dbs.filmstudiobooking;

import ie.dbs.filmstudiobooking.model.EquipmentRental;
import ie.dbs.filmstudiobooking.model.Venue;

import ie.dbs.filmstudiobooking.service.EquipmentRentalManagementService;
import ie.dbs.filmstudiobooking.service.EquipmentRentalManagementPaymentService;
import ie.dbs.filmstudiobooking.service.VenueManagementAccessService;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;

import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Set;

@Controller
@RequestMapping({
        "/admin/equipment-rentals",
        "/owner/equipment-rentals"
})
public class EquipmentRentalManagementController {

    private final EquipmentRentalManagementService
            managementService;

    private final EquipmentRentalManagementPaymentService
            managementPaymentService;

    private final VenueManagementAccessService
            accessService;

    public EquipmentRentalManagementController(
            EquipmentRentalManagementService managementService,
            EquipmentRentalManagementPaymentService managementPaymentService,
            VenueManagementAccessService accessService) {

        this.managementService = managementService;
        this.managementPaymentService = managementPaymentService;
        this.accessService = accessService;
    }

    // ==========================================
    // MANAGEMENT BASE URL
    // ==========================================

    private String getBaseUrl() {

        return accessService.isAdministrator()
                ? "/admin/equipment-rentals"
                : "/owner/equipment-rentals";
    }

    // ==========================================
    // EQUIPMENT RENTAL MANAGEMENT DASHBOARD
    // ==========================================

    @GetMapping
    public String managementDashboard(
            @RequestParam(required = false) Long venueId,
            @RequestParam(defaultValue = "ALL") String status,
            Model model) {

        List<Venue> venues =
                managementService.getAccessibleVenues();

        String selectedStatus =
                normaliseStatus(status);

        model.addAttribute("venues", venues);

        model.addAttribute(
                "selectedStatus",
                selectedStatus);

        model.addAttribute(
                "baseUrl",
                getBaseUrl());

        model.addAttribute(
                "isAdministrator",
                accessService.isAdministrator());

        model.addAttribute(
                "currentTime",
                LocalDateTime.now());

        // ==========================================
        // NO ACCESSIBLE VENUES
        // ==========================================

        if (venues.isEmpty()) {

            if (venueId != null) {

                accessService.verifyVenueAccess(venueId);
            }

            model.addAttribute("selectedVenue", null);
            model.addAttribute("selectedVenueId", null);
            model.addAttribute("rentals", List.of());
            model.addAttribute("rentalStatusMap", Map.of());

            model.addAttribute("totalRentals", 0);
            model.addAttribute("filteredCount", 0);
            model.addAttribute("pendingCount", 0);
            model.addAttribute("confirmedCount", 0);
            model.addAttribute("collectedCount", 0);
            model.addAttribute("completedCount", 0);
            model.addAttribute("overdueCount", 0);
            model.addAttribute("cancelledCount", 0);
            model.addAttribute("expiredCount", 0);
            model.addAttribute("awaitingCollectionCount", 0);

            return "equipment-rental-management";
        }

        // ==========================================
        // SELECT VENUE
        // ==========================================

        Long selectedVenueId = venueId == null
                ? venues.get(0).getVenueId()
                : venueId;

        Venue selectedVenue =
                accessService.verifyVenueAccess(
                        selectedVenueId);

        List<EquipmentRental> allRentals =
                managementService.getVenueRentals(
                        selectedVenueId);

        Map<Long, String> rentalStatusMap =
                new LinkedHashMap<>();

        for (EquipmentRental rental : allRentals) {

            rentalStatusMap.put(
                    rental.getEquipmentRentalId(),
                    managementService.getDisplayStatus(
                            rental));
        }

        // ==========================================
        // RENTAL STATISTICS
        // ==========================================

        long pendingCount =
                countStatus(rentalStatusMap, "PENDING");

        long confirmedCount =
                countStatus(rentalStatusMap, "CONFIRMED");

        long overdueCount =
                countStatus(rentalStatusMap, "OVERDUE");

        long collectedCount =
                countStatus(rentalStatusMap, "COLLECTED")
                        + overdueCount;

        long completedCount =
                countStatus(rentalStatusMap, "COMPLETED");

        long cancelledCount =
                countStatus(rentalStatusMap, "CANCELLED");

        long expiredCount =
                countStatus(rentalStatusMap, "EXPIRED");

        long awaitingCollectionCount =
                managementService
                        .getAwaitingCollection(
                                selectedVenueId)
                        .size();

        // ==========================================
        // FILTER RENTALS
        // ==========================================

        List<EquipmentRental> filteredRentals =
                allRentals.stream()
                        .filter(rental -> {

                            String displayStatus =
                                    rentalStatusMap.get(
                                            rental.getEquipmentRentalId());

                            if ("ALL".equals(selectedStatus)) {

                                return true;
                            }

                            if ("COLLECTED".equals(
                                    selectedStatus)) {

                                return "COLLECTED".equals(
                                        displayStatus)
                                        || "OVERDUE".equals(
                                        displayStatus);
                            }

                            return selectedStatus.equals(
                                    displayStatus);
                        })
                        .toList();

        // ==========================================
        // DASHBOARD MODEL
        // ==========================================

        model.addAttribute(
                "selectedVenue",
                selectedVenue);

        model.addAttribute(
                "selectedVenueId",
                selectedVenueId);

        model.addAttribute(
                "rentals",
                filteredRentals);

        model.addAttribute(
                "rentalStatusMap",
                rentalStatusMap);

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
                "overdueCount",
                overdueCount);

        model.addAttribute(
                "cancelledCount",
                cancelledCount);

        model.addAttribute(
                "expiredCount",
                expiredCount);

        model.addAttribute(
                "awaitingCollectionCount",
                awaitingCollectionCount);

        return "equipment-rental-management";
    }

    // ==========================================
    // RENTAL MANAGEMENT DETAILS
    // ==========================================

    @GetMapping("/{rentalId}")
    public String rentalDetails(
            @PathVariable Long rentalId,
            Model model) {

        // Verify administrator or venue owner access.

        EquipmentRental rental =
                managementService.getRental(rentalId);

        LocalDateTime now =
                LocalDateTime.now();

        String rentalStatus =
                managementService.getDisplayStatus(rental);

        // ==========================================
        // EQUIPMENT AND CUSTOMER INFORMATION
        // ==========================================

        model.addAttribute(
                "rental",
                rental);

        model.addAttribute(
                "rentalId",
                rental.getEquipmentRentalId());

        model.addAttribute(
                "equipment",
                rental.getEquipment());

        model.addAttribute(
                "venue",
                rental.getEquipment().getVenue());

        model.addAttribute(
                "category",
                rental.getEquipment()
                        .getEquipmentCategory());

        model.addAttribute(
                "customer",
                rental.getCustomer());

        model.addAttribute(
                "quantity",
                rental.getQuantity());

        model.addAttribute(
                "rentalType",
                rental.getRentalType());

        model.addAttribute(
                "totalPrice",
                rental.getTotalPrice());

        model.addAttribute(
                "startTime",
                rental.getStartTime());

        model.addAttribute(
                "endTime",
                rental.getEndTime());

        model.addAttribute(
                "collectionDate",
                rental.getCollectionDate());

        model.addAttribute(
                "returnDate",
                rental.getReturnDate());

        model.addAttribute(
                "expiryTime",
                rental.getExpiryTime());

        model.addAttribute(
                "specialRequirements",
                rental.getSpecialRequirements());

        // ==========================================
        // MANAGEMENT ACCOUNT INFORMATION
        // ==========================================

        model.addAttribute(
                "baseUrl",
                getBaseUrl());

        model.addAttribute(
                "isAdministrator",
                accessService.isAdministrator());

        model.addAttribute(
                "selectedVenueId",
                rental.getEquipment()
                        .getVenue()
                        .getVenueId());

        model.addAttribute(
                "currentTime",
                now);

        // ==========================================
        // RENTAL STATUS INFORMATION
        // ==========================================

        model.addAttribute(
                "rentalStatus",
                rentalStatus);

        model.addAttribute(
                "isPending",
                "PENDING".equals(rentalStatus));

        model.addAttribute(
                "isConfirmed",
                "CONFIRMED".equals(rentalStatus));

        model.addAttribute(
                "isCollected",
                "COLLECTED".equals(
                        rental.getRentalStatus()));

        model.addAttribute(
                "isCompleted",
                "COMPLETED".equals(rentalStatus));

        model.addAttribute(
                "isCancelled",
                "CANCELLED".equals(rentalStatus));

        model.addAttribute(
                "isExpired",
                "EXPIRED".equals(rentalStatus));

        model.addAttribute(
                "isOverdue",
                "OVERDUE".equals(rentalStatus));

        // ==========================================
        // COLLECTION WINDOW INFORMATION
        // ==========================================

        boolean collectionNotStarted =
                "CONFIRMED".equals(rentalStatus)
                        && rental.getStartTime() != null
                        && rental.getCollectionDate() == null
                        && rental.getReturnDate() == null
                        && now.isBefore(
                        rental.getStartTime());

        boolean missedCollectionWindow =
                "CONFIRMED".equals(rentalStatus)
                        && rental.getEndTime() != null
                        && rental.getCollectionDate() == null
                        && rental.getReturnDate() == null
                        && !now.isBefore(
                        rental.getEndTime());

        model.addAttribute(
                "collectionNotStarted",
                collectionNotStarted);

        model.addAttribute(
                "missedCollectionWindow",
                missedCollectionWindow);

        // ==========================================
        // PAYMENT AND FINANCIAL INFORMATION
        // ==========================================

        Map<String, Object> paymentInformation =
                managementPaymentService
                        .getPaymentInformation(rentalId);

        model.addAllAttributes(paymentInformation);

        // The payment information service supplies:
        //
        // invoice
        // hasInvoice
        // payments
        // paymentStatus
        // paymentMethodName
        // totalAmount
        // totalPaidAmount
        // outstandingBalance
        // balanceAvailable
        // isPaid
        // isUnpaid
        // isRefunded
        // isPaymentCancelled
        // paymentRequiresReview
        // recordPaymentAvailable
        // collectionAvailable
        // returnAvailable
        // withinCollectionWindow
        // isOverdue

        return "equipment-rental-management-details";
    }

    // ==========================================
    // RECORD PAY AT VENUE PAYMENT
    // ==========================================

    @PostMapping("/{rentalId}/record-payment")
    public String recordPayment(
            @PathVariable Long rentalId,
            RedirectAttributes redirectAttributes) {

        managementService.getRental(rentalId);

        try {

            managementService.recordVenuePayment(rentalId);

            redirectAttributes.addFlashAttribute(
                    "successMessage",
                    "Venue payment is recorded successfully.");

        } catch (ResponseStatusException exception) {

            handleManagementError(
                    exception,
                    redirectAttributes);
        }

        return redirectToRental(rentalId);
    }

    // ==========================================
    // CONFIRM EQUIPMENT COLLECTION
    // ==========================================

    @PostMapping("/{rentalId}/collect")
    public String collectEquipment(
            @PathVariable Long rentalId,
            RedirectAttributes redirectAttributes) {

        managementService.getRental(rentalId);

        try {

            managementService.collectEquipment(rentalId);

            redirectAttributes.addFlashAttribute(
                    "successMessage",
                    "Equipment collection confirmed successfully.");

        } catch (ResponseStatusException exception) {

            handleManagementError(
                    exception,
                    redirectAttributes);
        }

        return redirectToRental(rentalId);
    }

    // ==========================================
    // CONFIRM EQUIPMENT RETURN
    // ==========================================

    @PostMapping("/{rentalId}/return")
    public String returnEquipment(
            @PathVariable Long rentalId,
            RedirectAttributes redirectAttributes) {

        managementService.getRental(rentalId);

        try {

            managementService.returnEquipment(rentalId);

            redirectAttributes.addFlashAttribute(
                    "successMessage",
                    "Equipment returned successfully. "
                            + "The rental is now completed.");

        } catch (ResponseStatusException exception) {

            handleManagementError(
                    exception,
                    redirectAttributes);
        }

        return redirectToRental(rentalId);
    }

    // ==========================================
    // REDIRECT TO MANAGEMENT DETAILS
    // ==========================================

    private String redirectToRental(Long rentalId) {

        return "redirect:"
                + getBaseUrl()
                + "/"
                + rentalId;
    }

    // ==========================================
    // HANDLE MANAGEMENT ERRORS
    // ==========================================

    private void handleManagementError(
            ResponseStatusException exception,
            RedirectAttributes redirectAttributes) {

        int statusCode =
                exception.getStatusCode().value();

        if (statusCode != HttpStatus.BAD_REQUEST.value()
                && statusCode != HttpStatus.CONFLICT.value()) {

            throw exception;
        }

        String message =
                exception.getReason();

        redirectAttributes.addFlashAttribute(
                "errorMessage",
                message == null || message.isBlank()
                        ? "Unable to complete the requested action."
                        : message);
    }

    // ==========================================
    // NORMALISE STATUS FILTER
    // ==========================================

    private String normaliseStatus(String status) {

        if (status == null || status.isBlank()) {

            return "ALL";
        }

        String normalisedStatus =
                status.trim().toUpperCase(Locale.ROOT);

        Set<String> validStatuses = Set.of(
                "ALL",
                "PENDING",
                "CONFIRMED",
                "COLLECTED",
                "COMPLETED",
                "OVERDUE",
                "CANCELLED",
                "EXPIRED"
        );

        return validStatuses.contains(normalisedStatus)
                ? normalisedStatus
                : "ALL";
    }

    // ==========================================
    // COUNT RENTAL STATUS
    // ==========================================

    private long countStatus(
            Map<Long, String> rentalStatusMap,
            String status) {

        return rentalStatusMap.values()
                .stream()
                .filter(status::equals)
                .count();
    }
}
