package ie.dbs.filmstudiobooking.service;

import ie.dbs.filmstudiobooking.model.*;
import ie.dbs.filmstudiobooking.repository.*;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class EquipmentRentalPaymentService {

    private final EquipmentRentalService
            equipmentRentalService;

    private final EquipmentRentalRepository
            equipmentRentalRepository;

    private final InvoiceRepository
            invoiceRepository;

    private final PaymentRepository
            paymentRepository;

    private final PaymentMethodRepository
            paymentMethodRepository;

    public EquipmentRentalPaymentService(
            EquipmentRentalService equipmentRentalService,
            EquipmentRentalRepository equipmentRentalRepository,
            InvoiceRepository invoiceRepository,
            PaymentRepository paymentRepository,
            PaymentMethodRepository paymentMethodRepository) {

        this.equipmentRentalService =
                equipmentRentalService;

        this.equipmentRentalRepository =
                equipmentRentalRepository;

        this.invoiceRepository =
                invoiceRepository;

        this.paymentRepository =
                paymentRepository;

        this.paymentMethodRepository =
                paymentMethodRepository;
    }

    // ==========================================
    // CUSTOMER RENTAL OWNERSHIP
    // ==========================================

    @Transactional(readOnly = true)
    public EquipmentRental getCustomerRental(
            Long rentalId) {

        return equipmentRentalService
                .getCustomerRental(rentalId);
    }

    // ==========================================
    // PAYMENT AVAILABILITY
    // ==========================================

    public boolean isPaymentAvailable(
            EquipmentRental rental) {

        return equipmentRentalService
                .isPaymentAvailable(rental);
    }

    // ==========================================
    // SUPPORTED PAYMENT METHODS
    // ==========================================

    private boolean isSupportedPaymentMethod(
            PaymentMethod paymentMethod) {

        if (paymentMethod == null
                || paymentMethod.getName() == null) {

            return false;
        }

        String methodName =
                paymentMethod.getName().trim();

        return "Debit Card".equalsIgnoreCase(methodName)
                || "Credit Card".equalsIgnoreCase(methodName)
                || "Pay at Venue".equalsIgnoreCase(methodName);
    }

    // ==========================================
    // AVAILABLE PAYMENT METHODS
    // ==========================================

    @Transactional(readOnly = true)
    public List<PaymentMethod> getAvailablePaymentMethods() {

        return paymentMethodRepository
                .findByActiveTrue()
                .stream()
                .filter(this::isSupportedPaymentMethod)
                .toList();
    }

    // ==========================================
    // VALIDATE PAYMENT METHOD
    // ==========================================

    private PaymentMethod validatePaymentMethod(
            Long paymentMethodId) {

        if (paymentMethodId == null) {

            throw new IllegalArgumentException(
                    "Please select a payment method.");
        }

        PaymentMethod paymentMethod =
                paymentMethodRepository
                        .findById(paymentMethodId)
                        .orElseThrow(() ->
                                new IllegalArgumentException(
                                        "Invalid payment method."));

        if (!Boolean.TRUE.equals(
                paymentMethod.getActive())) {

            throw new IllegalArgumentException(
                    "This payment method is unavailable.");
        }

        if (!isSupportedPaymentMethod(paymentMethod)) {

            throw new IllegalArgumentException(
                    "This payment method is not supported.");
        }

        return paymentMethod;
    }

    // ==========================================
    // PAY AT VENUE CHECK
    // ==========================================

    private boolean isPayAtVenue(
            PaymentMethod paymentMethod) {

        return "Pay at Venue".equalsIgnoreCase(
                paymentMethod.getName().trim());
    }

    // ==========================================
    // FIND EXISTING RENTAL INVOICE
    // ==========================================

    @Transactional(readOnly = true)
    public Optional<Invoice> findRentalInvoice(
            Long rentalId) {

        equipmentRentalService
                .getCustomerRental(rentalId);

        return invoiceRepository
                .findByEquipmentRental_EquipmentRentalId(
                        rentalId);
    }

    // ==========================================
    // VALIDATE RENTAL STATUS
    // ==========================================

    private void validateRentalForPayment(
            EquipmentRental rental) {

        if ("CANCELLED".equals(
                rental.getRentalStatus())) {

            throw new IllegalArgumentException(
                    "This equipment rental has been cancelled.");
        }

        if (rental.isExpired()) {

            throw new IllegalArgumentException(
                    "Your equipment reservation has expired. "
                            + "Please create a new reservation.");
        }

        if (!"PENDING".equals(
                rental.getRentalStatus())) {

            throw new IllegalArgumentException(
                    "This rental is not awaiting payment.");
        }

        if (!isPaymentAvailable(rental)) {

            throw new IllegalArgumentException(
                    "The payment deadline has passed "
                            + "or the reservation is invalid.");
        }

        BigDecimal totalPrice =
                rental.getTotalPrice();

        if (totalPrice == null
                || totalPrice.signum() <= 0
                || totalPrice.compareTo(
                new BigDecimal("99999999.99")) > 0) {

            throw new IllegalArgumentException(
                    "Invalid equipment rental amount.");
        }
    }

    // ==========================================
    // GENERATE TRANSACTION REFERENCE
    // ==========================================

    private String generateTransactionReference(
            boolean payAtVenue) {

        String prefix =
                payAtVenue
                        ? "VENUE-ER-"
                        : "SIM-ER-";

        return prefix + UUID.randomUUID();
    }

    // ==========================================
    // PROCESS EQUIPMENT RENTAL PAYMENT
    // ==========================================

    @Transactional
    public Invoice processPayment(
            Long rentalId,
            Long paymentMethodId) {

        // ==========================================
        // LOCK EQUIPMENT AND RENTAL
        // ==========================================

        EquipmentRental rental =
                equipmentRentalService
                        .lockCustomerRentalForPayment(
                                rentalId);

        // Cancelled reservations cannot be paid.

        if ("CANCELLED".equals(
                rental.getRentalStatus())) {

            throw new IllegalArgumentException(
                    "This equipment rental has been cancelled.");
        }

        // ==========================================
        // PREVENT DUPLICATE INVOICES
        // ==========================================

        Optional<Invoice> existingInvoice =
                invoiceRepository
                        .findByEquipmentRental_EquipmentRentalId(
                                rentalId);

        if (existingInvoice.isPresent()) {

            Invoice invoice =
                    existingInvoice.get();

            String rentalStatus =
                    rental.getRentalStatus();

            String paymentStatus =
                    invoice.getPaymentStatus();

            boolean validRentalStatus =
                    "CONFIRMED".equals(rentalStatus)
                            || "COLLECTED".equals(rentalStatus)
                            || "COMPLETED".equals(rentalStatus);

            boolean validInvoiceStatus =
                    "PAID".equals(paymentStatus)
                            || "UNPAID".equals(paymentStatus);

            if (!validRentalStatus
                    || !validInvoiceStatus) {

                throw new IllegalStateException(
                        "The existing invoice and rental "
                                + "statuses are inconsistent.");
            }

            return invoice;
        }

        // ==========================================
        // VALIDATE RESERVATION
        // ==========================================

        validateRentalForPayment(rental);

        // ==========================================
        // VALIDATE PAYMENT METHOD
        // ==========================================

        PaymentMethod paymentMethod =
                validatePaymentMethod(paymentMethodId);

        // ==========================================
        // REVALIDATE EQUIPMENT AVAILABILITY
        // ==========================================

        rental = equipmentRentalService
                .prepareRentalForPayment(rentalId);

        validateRentalForPayment(rental);

        boolean payAtVenue =
                isPayAtVenue(paymentMethod);

        BigDecimal totalAmount =
                rental.getTotalPrice();

        LocalDateTime currentTime =
                LocalDateTime.now();

        // Final deadline check.

        if (rental.getExpiryTime() == null
                || !currentTime.isBefore(
                rental.getExpiryTime())

                || rental.getStartTime() == null
                || !currentTime.isBefore(
                rental.getStartTime())) {

            throw new IllegalArgumentException(
                    "Your reservation has expired.");
        }

        // ==========================================
        // CREATE EQUIPMENT RENTAL INVOICE
        // ==========================================

        Invoice invoice =
                new Invoice(
                        rental,
                        totalAmount);

        invoice.setInvoiceDate(currentTime);

        if (payAtVenue) {

            invoice.setPaymentStatus("UNPAID");

        } else {

            invoice.setPaymentStatus("PAID");
        }

        Invoice savedInvoice =
                invoiceRepository
                        .saveAndFlush(invoice);

        // ==========================================
        // CREATE PAYMENT RECORD
        // ==========================================

        Payment payment =
                new Payment(
                        savedInvoice,
                        totalAmount,
                        paymentMethod);

        payment.setPaymentDate(currentTime);

        payment.setTransactionReference(
                generateTransactionReference(
                        payAtVenue));

        if (payAtVenue) {

            payment.setPaymentStatus("PENDING");

        } else {

            // Simulated card payment for
            // the academic booking system.

            payment.setPaymentStatus("COMPLETED");
        }

        paymentRepository
                .saveAndFlush(payment);

        // ==========================================
        // CONFIRM EQUIPMENT RENTAL
        // ==========================================

        rental.setRentalStatus("CONFIRMED");

        equipmentRentalRepository
                .saveAndFlush(rental);

        return savedInvoice;
    }

    // ==========================================
    // GET CUSTOMER RENTAL INVOICE
    // ==========================================

    @Transactional(readOnly = true)
    public Invoice getRentalInvoice(
            Long rentalId) {

        equipmentRentalService
                .getCustomerRental(rentalId);

        return invoiceRepository
                .findByEquipmentRental_EquipmentRentalId(
                        rentalId)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Equipment rental invoice "
                                        + "was not found."));
    }

    // ==========================================
    // GET CUSTOMER RENTAL PAYMENTS
    // ==========================================

    @Transactional(readOnly = true)
    public List<Payment> getRentalPayments(
            Long rentalId) {

        Invoice invoice =
                getRentalInvoice(rentalId);

        return paymentRepository
                .findByInvoice_InvoiceIdOrderByPaymentDateDesc(
                        invoice.getInvoiceId());
    }
}