
package ie.dbs.filmstudiobooking.service;

import ie.dbs.filmstudiobooking.model.*;
import ie.dbs.filmstudiobooking.repository.*;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class EquipmentRentalManagementService {

    private final EquipmentRepository equipmentRepository;
    private final EquipmentRentalRepository rentalRepository;
    private final EquipmentMaintenanceRepository maintenanceRepository;
    private final InvoiceRepository invoiceRepository;
    private final PaymentRepository paymentRepository;
    private final VenueManagementAccessService accessService;

    @PersistenceContext
    private EntityManager entityManager;

    public EquipmentRentalManagementService(
            EquipmentRepository equipmentRepository,
            EquipmentRentalRepository rentalRepository,
            EquipmentMaintenanceRepository maintenanceRepository,
            InvoiceRepository invoiceRepository,
            PaymentRepository paymentRepository,
            VenueManagementAccessService accessService) {

        this.equipmentRepository = equipmentRepository;
        this.rentalRepository = rentalRepository;
        this.maintenanceRepository = maintenanceRepository;
        this.invoiceRepository = invoiceRepository;
        this.paymentRepository = paymentRepository;
        this.accessService = accessService;
    }

    // ==========================================
    // ACCESSIBLE VENUES
    // ==========================================

    @Transactional(readOnly = true)
    public List<Venue> getAccessibleVenues() {

        return accessService.getAccessibleVenues();
    }

    // ==========================================
    // VENUE EQUIPMENT RENTALS
    // ==========================================

    @Transactional(readOnly = true)
    public List<EquipmentRental> getVenueRentals(
            Long venueId) {

        accessService.verifyVenueAccess(venueId);

        return rentalRepository
                .findByEquipment_Venue_VenueIdOrderByStartTimeAsc(
                        venueId);
    }

    // ==========================================
    // AWAITING COLLECTION
    // ==========================================

    @Transactional(readOnly = true)
    public List<EquipmentRental> getAwaitingCollection(
            Long venueId) {

        accessService.verifyVenueAccess(venueId);

        return rentalRepository.findAwaitingCollection(
                venueId,
                LocalDateTime.now());
    }

    // ==========================================
    // OVERDUE RENTALS
    // ==========================================

    @Transactional(readOnly = true)
    public List<EquipmentRental> getOverdueRentals(
            Long venueId) {

        accessService.verifyVenueAccess(venueId);

        return rentalRepository.findOverdueRentalsByVenue(
                venueId,
                LocalDateTime.now());
    }

    // ==========================================
    // VERIFY RENTAL VENUE ACCESS
    // ==========================================

    private void verifyRentalAccess(
            EquipmentRental rental) {

        if (rental.getEquipment() == null
                || rental.getEquipment().getVenue() == null) {

            throw conflict(
                    "Rental venue is unavailable.");
        }

        accessService.verifyVenueAccess(
                rental.getEquipment()
                        .getVenue()
                        .getVenueId());
    }

    // ==========================================
    // GET MANAGEMENT RENTAL
    // ==========================================

    @Transactional(readOnly = true)
    public EquipmentRental getRental(Long rentalId) {

        EquipmentRental rental = rentalRepository
                .findById(rentalId)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Equipment rental was not found."));

        verifyRentalAccess(rental);

        return rental;
    }

    // ==========================================
    // LOCK EQUIPMENT AND RENTAL
    // ==========================================

    private EquipmentRental lockRental(Long rentalId) {

        EquipmentRental existingRental =
                getRental(rentalId);

        Long equipmentId = existingRental
                .getEquipment()
                .getEquipmentId();

        // Always lock equipment first.

        Equipment equipment = equipmentRepository
                .findByIdForUpdate(equipmentId)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Equipment was not found."));

        entityManager.refresh(equipment);

        // Lock the rental after equipment.

        EquipmentRental rental = rentalRepository
                .findByIdForUpdate(rentalId)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Equipment rental was not found."));

        entityManager.refresh(rental);

        if (rental.getEquipment() == null
                || !equipmentId.equals(
                rental.getEquipment().getEquipmentId())) {

            throw conflict(
                    "Rental equipment has changed. "
                            + "Please try again.");
        }

        verifyRentalAccess(rental);

        return rental;
    }

    // ==========================================
    // VALIDATE COLLECTION STATUS AND TIME
    // ==========================================

    private void validateCollectionWindow(
            EquipmentRental rental,
            LocalDateTime now) {

        if (!"CONFIRMED".equals(
                rental.getRentalStatus())) {

            throw conflict(
                    "Only confirmed rentals "
                            + "can be collected.");
        }

        if (rental.getCollectionDate() != null
                || rental.getReturnDate() != null) {

            throw conflict(
                    "Equipment has already been "
                            + "collected or returned.");
        }

        if (rental.getStartTime() == null
                || rental.getEndTime() == null) {

            throw conflict(
                    "Rental dates are unavailable.");
        }

        if (now.isBefore(rental.getStartTime())) {

            throw conflict(
                    "The scheduled collection "
                            + "time has not arrived.");
        }

        if (!now.isBefore(rental.getEndTime())) {

            throw conflict(
                    "The scheduled rental period "
                            + "has already ended.");
        }
    }

    // ==========================================
    // VALIDATE PHYSICAL INVENTORY
    // ==========================================

    private void validatePhysicalInventory(
            EquipmentRental rental,
            LocalDateTime now) {

        Equipment equipment = rental.getEquipment();

        if (!equipment.isRentable()
                || equipment.getEquipmentCategory() == null
                || !Boolean.TRUE.equals(
                equipment.getEquipmentCategory().getActive())) {

            throw conflict(
                    "Equipment is currently unavailable.");
        }

        Integer totalInventory = equipment.getQuantity();
        Integer requestedQuantity = rental.getQuantity();

        if (totalInventory == null
                || requestedQuantity == null
                || requestedQuantity <= 0
                || requestedQuantity > totalInventory) {

            throw conflict(
                    "Invalid equipment inventory quantity.");
        }

        long unavailableQuantity = 0;

        // Equipment still physically held by customers.

        List<EquipmentRental> unreturnedRentals =
                rentalRepository.findUnreturnedRentals(
                        equipment.getEquipmentId());

        for (EquipmentRental collected : unreturnedRentals) {

            Integer quantity = collected.getQuantity();

            if (quantity == null || quantity <= 0) {

                throw conflict(
                        "Invalid collected equipment record.");
            }

            unavailableQuantity += quantity;
        }

        // Equipment blocked by maintenance.

        List<EquipmentMaintenance> maintenanceRecords =
                maintenanceRepository.findActiveMaintenance(
                        equipment.getEquipmentId());

        for (EquipmentMaintenance maintenance
                : maintenanceRecords) {

            String status =
                    maintenance.getMaintenanceStatus();

            LocalDateTime start =
                    maintenance.getEffectiveStartTime();

            LocalDateTime end =
                    maintenance.getEffectiveEndTime();

            long quantity =
                    maintenance.getEffectiveQuantity();

            if (quantity <= 0 || start == null) {

                throw conflict(
                        "Invalid equipment maintenance record.");
            }

            if ("IN_PROGRESS".equalsIgnoreCase(status)) {

                unavailableQuantity += quantity;

            } else if ("SCHEDULED".equalsIgnoreCase(status)) {

                if (end != null && !end.isAfter(start)) {

                    throw conflict(
                            "Invalid maintenance dates.");
                }

                boolean overlapsRental =
                        start.isBefore(rental.getEndTime())
                                && (end == null
                                || end.isAfter(now));

                if (overlapsRental) {

                    unavailableQuantity += quantity;
                }

            } else {

                throw conflict(
                        "Unknown equipment maintenance status.");
            }
        }

        long availableQuantity = Math.max(
                0L,
                totalInventory - unavailableQuantity);

        if (availableQuantity < requestedQuantity) {

            throw conflict(
                    "Insufficient physical inventory. Only "
                            + availableQuantity
                            + " equipment unit(s) are available.");
        }
    }

    // ==========================================
    // VALIDATE RENTAL INVOICE
    // ==========================================

    private Invoice getValidatedInvoice(
            EquipmentRental rental) {

        Invoice invoice = invoiceRepository
                .findByEquipmentRental_EquipmentRentalId(
                        rental.getEquipmentRentalId())
                .orElseThrow(() ->
                        conflict("Rental invoice was not found."));

        if (invoice.getEquipmentRental() == null
                || !rental.getEquipmentRentalId().equals(
                invoice.getEquipmentRental()
                        .getEquipmentRentalId())
                || invoice.getBooking() != null
                || invoice.getRoomRental() != null) {

            throw conflict(
                    "Invalid rental invoice relationship.");
        }

        BigDecimal totalAmount = invoice.getTotalAmount();

        if (totalAmount == null
                || totalAmount.signum() <= 0
                || rental.getTotalPrice() == null
                || totalAmount.compareTo(
                rental.getTotalPrice()) != 0) {

            throw conflict(
                    "Invoice amount is inconsistent.");
        }

        return invoice;
    }

    // ==========================================
    // VALIDATE PAYMENT RECORD
    // ==========================================

    private Payment getValidatedPayment(
            Invoice invoice) {

        List<Payment> payments = paymentRepository
                .findByInvoice_InvoiceIdOrderByPaymentDateDesc(
                        invoice.getInvoiceId());

        if (payments.size() != 1) {

            throw conflict(
                    "Payment records require manual review.");
        }

        Payment payment = payments.get(0);

        if (payment.getInvoice() == null
                || !invoice.getInvoiceId().equals(
                payment.getInvoice().getInvoiceId())
                || payment.getAmount() == null
                || payment.getAmount().compareTo(
                invoice.getTotalAmount()) != 0
                || payment.getPaymentMethod() == null
                || payment.getPaymentMethod().getName() == null
                || payment.getTransactionReference() == null
                || payment.getTransactionReference().isBlank()) {

            throw conflict(
                    "Payment record is inconsistent.");
        }

        return payment;
    }

    // ==========================================
    // VALIDATE COMPLETED PAYMENT
    // ==========================================

    private void validateCompletedPayment(
            EquipmentRental rental) {

        Invoice invoice = getValidatedInvoice(rental);
        Payment payment = getValidatedPayment(invoice);

        if (!"PAID".equals(invoice.getPaymentStatus())
                || !"COMPLETED".equals(
                payment.getPaymentStatus())) {

            throw conflict(
                    "Payment must be completed "
                            + "before equipment collection.");
        }

        String method = payment.getPaymentMethod()
                .getName().trim();

        if (!"Debit Card".equalsIgnoreCase(method)
                && !"Credit Card".equalsIgnoreCase(method)
                && !"Pay at Venue".equalsIgnoreCase(method)) {

            throw conflict(
                    "Unsupported payment method.");
        }
    }

    // ==========================================
    // RECORD PAY AT VENUE PAYMENT
    // ==========================================

    @Transactional
    public Invoice recordVenuePayment(Long rentalId) {

        EquipmentRental rental = lockRental(rentalId);

        LocalDateTime now = LocalDateTime.now();

        validateCollectionWindow(rental, now);

        Invoice invoice = getValidatedInvoice(rental);
        Payment payment = getValidatedPayment(invoice);

        String methodName = payment.getPaymentMethod()
                .getName().trim();

        if (!"Pay at Venue".equalsIgnoreCase(methodName)) {

            throw conflict(
                    "This rental does not use "
                            + "Pay at Venue.");
        }

        if ("PAID".equals(invoice.getPaymentStatus())
                && "COMPLETED".equals(
                payment.getPaymentStatus())) {

            return invoice;
        }

        if (!"UNPAID".equals(invoice.getPaymentStatus())
                || !"PENDING".equals(
                payment.getPaymentStatus())) {

            throw conflict(
                    "Payment cannot be recorded "
                            + "in its current status.");
        }

        validatePhysicalInventory(rental, now);

        now = LocalDateTime.now();

        validateCollectionWindow(rental, now);

        // Record the payment already received
        // by the authorised venue operator.

        payment.setPaymentStatus("COMPLETED");
        payment.setPaymentDate(now);

        paymentRepository.saveAndFlush(payment);

        invoice.setPaymentStatus("PAID");

        return invoiceRepository.saveAndFlush(invoice);
    }

    // ==========================================
    // CONFIRM EQUIPMENT COLLECTION
    // ==========================================

    @Transactional
    public EquipmentRental collectEquipment(
            Long rentalId) {

        EquipmentRental rental = lockRental(rentalId);

        LocalDateTime now = LocalDateTime.now();

        validateCollectionWindow(rental, now);

        validateCompletedPayment(rental);

        validatePhysicalInventory(rental, now);

        // Recheck the collection deadline.

        now = LocalDateTime.now();

        validateCollectionWindow(rental, now);

        rental.setCollectionDate(now);
        rental.setRentalStatus("COLLECTED");

        return rentalRepository.saveAndFlush(rental);
    }

    // ==========================================
    // CONFIRM PHYSICAL EQUIPMENT RETURN
    // ==========================================

    @Transactional
    public EquipmentRental returnEquipment(
            Long rentalId) {

        EquipmentRental rental = lockRental(rentalId);

        if (!"COLLECTED".equals(
                rental.getRentalStatus())) {

            throw conflict(
                    "Only collected equipment "
                            + "can be returned.");
        }

        if (rental.getCollectionDate() == null) {

            throw conflict(
                    "Equipment collection date is missing.");
        }

        if (rental.getReturnDate() != null) {

            throw conflict(
                    "Equipment has already been returned.");
        }

        LocalDateTime now = LocalDateTime.now();

        if (now.isBefore(rental.getCollectionDate())) {

            throw conflict(
                    "Return time cannot be before "
                            + "the collection time.");
        }

        // Overdue equipment can also be returned.
        // Do not change the original inventory quantity.

        rental.setReturnDate(now);
        rental.setRentalStatus("COMPLETED");

        return rentalRepository.saveAndFlush(rental);
    }

    // ==========================================
    // DISPLAY RENTAL STATUS
    // ==========================================

    public String getDisplayStatus(
            EquipmentRental rental) {

        if (rental == null) {
            return "UNKNOWN";
        }

        if (rental.isExpired()) {
            return "EXPIRED";
        }

        if (rental.isOverdue()) {
            return "OVERDUE";
        }

        return rental.getRentalStatus() == null
                ? "UNKNOWN"
                : rental.getRentalStatus();
    }

    // ==========================================
    // CONFLICT RESPONSE
    // ==========================================

    private ResponseStatusException conflict(
            String message) {

        return new ResponseStatusException(
                HttpStatus.CONFLICT,
                message);
    }
}
