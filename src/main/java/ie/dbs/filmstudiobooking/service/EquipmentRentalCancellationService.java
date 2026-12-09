
package ie.dbs.filmstudiobooking.service;

import ie.dbs.filmstudiobooking.model.CancellationRequest;
import ie.dbs.filmstudiobooking.model.EquipmentRental;
import ie.dbs.filmstudiobooking.model.Invoice;
import ie.dbs.filmstudiobooking.model.Payment;
import ie.dbs.filmstudiobooking.model.RefundRequest;

import ie.dbs.filmstudiobooking.repository.CancellationRequestRepository;
import ie.dbs.filmstudiobooking.repository.EquipmentRentalRepository;
import ie.dbs.filmstudiobooking.repository.InvoiceRepository;
import ie.dbs.filmstudiobooking.repository.PaymentRepository;
import ie.dbs.filmstudiobooking.repository.RefundRequestRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Objects;

@Service
public class EquipmentRentalCancellationService {

    private final EquipmentRentalService equipmentRentalService;

    private final EquipmentRentalRepository equipmentRentalRepository;

    private final CancellationRequestRepository cancellationRequestRepository;

    private final RefundRequestRepository refundRequestRepository;

    private final InvoiceRepository invoiceRepository;

    private final PaymentRepository paymentRepository;

    // ==========================================
    // CONSTRUCTOR
    // ==========================================

    public EquipmentRentalCancellationService(
            EquipmentRentalService equipmentRentalService,
            EquipmentRentalRepository equipmentRentalRepository,
            CancellationRequestRepository cancellationRequestRepository,
            RefundRequestRepository refundRequestRepository,
            InvoiceRepository invoiceRepository,
            PaymentRepository paymentRepository) {

        this.equipmentRentalService =
                equipmentRentalService;

        this.equipmentRentalRepository =
                equipmentRentalRepository;

        this.cancellationRequestRepository =
                cancellationRequestRepository;

        this.refundRequestRepository =
                refundRequestRepository;

        this.invoiceRepository =
                invoiceRepository;

        this.paymentRepository =
                paymentRepository;
    }

    // ==========================================
    // GET AUTHENTICATED CUSTOMER RENTAL
    // ==========================================

    @Transactional(readOnly = true)
    public EquipmentRental getCustomerRental(
            Long rentalId) {

        return equipmentRentalService
                .getCustomerRental(rentalId);
    }

    // ==========================================
    // CHECK CANCELLATION ELIGIBILITY
    // ==========================================

    @Transactional(readOnly = true)
    public boolean isCancellationEligible(
            Long rentalId) {

        EquipmentRental rental =
                getCustomerRental(rentalId);

        Optional<Invoice> invoice =
                invoiceRepository
                        .findByEquipmentRental_EquipmentRentalId(
                                rentalId
                        );

        return isEligible(
                rental,
                invoice,
                LocalDateTime.now()
        );
    }

    // ==========================================
    // INTERNAL ELIGIBILITY VALIDATION
    // ==========================================

    private boolean isEligible(
            EquipmentRental rental,
            Optional<Invoice> invoice,
            LocalDateTime currentTime) {

        // Cancellation must occur before
        // the scheduled rental start time.

        if (rental.getStartTime() == null
                || !rental.getStartTime()
                .isAfter(currentTime)) {

            return false;
        }

        // Physically collected or returned
        // equipment cannot be cancelled.

        if (rental.getCollectionDate() != null
                || rental.getReturnDate() != null) {

            return false;
        }

        // Prevent duplicate approved cancellations.

        boolean alreadyCancelled =
                cancellationRequestRepository
                        .existsByEquipmentRental_EquipmentRentalIdAndStatus(
                                rental.getEquipmentRentalId(),
                                "APPROVED"
                        );

        if (alreadyCancelled) {

            return false;
        }

        // Pending reservation without an invoice.

        if ("PENDING".equals(
                rental.getRentalStatus())) {

            return rental.getExpiryTime() != null
                    && rental.getExpiryTime()
                    .isAfter(currentTime)
                    && invoice.isEmpty();
        }

        // Confirmed reservation with an invoice.

        if ("CONFIRMED".equals(
                rental.getRentalStatus())
                && invoice.isPresent()) {

            String paymentStatus =
                    invoice.get().getPaymentStatus();

            return "PAID".equals(paymentStatus)
                    || "UNPAID".equals(paymentStatus);
        }

        return false;
    }

    // ==========================================
    // GET CANCELLATION DEADLINE
    // ==========================================

    @Transactional(readOnly = true)
    public LocalDateTime getCancellationDeadline(
            Long rentalId) {

        EquipmentRental rental =
                getCustomerRental(rentalId);

        LocalDateTime startTime =
                rental.getStartTime();

        LocalDateTime expiryTime =
                rental.getExpiryTime();

        if ("PENDING".equals(
                rental.getRentalStatus())
                && expiryTime != null) {

            if (startTime == null
                    || expiryTime.isBefore(startTime)) {

                return expiryTime;
            }
        }

        return startTime;
    }

    // ==========================================
    // GET RENTAL INVOICE
    // ==========================================

    @Transactional(readOnly = true)
    public Optional<Invoice> findRentalInvoice(
            Long rentalId) {

        getCustomerRental(rentalId);

        return invoiceRepository
                .findByEquipmentRental_EquipmentRentalId(
                        rentalId
                );
    }

    // ==========================================
    // ESTIMATED REFUND AMOUNT
    // ==========================================

    @Transactional(readOnly = true)
    public BigDecimal calculateRefundAmount(
            Long rentalId) {

        EquipmentRental rental =
                getCustomerRental(rentalId);

        Optional<Invoice> invoiceOptional =
                invoiceRepository
                        .findByEquipmentRental_EquipmentRentalId(
                                rentalId
                        );

        if (!isEligible(
                rental,
                invoiceOptional,
                LocalDateTime.now())) {

            return BigDecimal.ZERO;
        }

        if (invoiceOptional.isEmpty()) {

            return BigDecimal.ZERO;
        }

        Invoice invoice =
                invoiceOptional.get();

        validateInvoiceAmount(rental, invoice);

        List<Payment> payments =
                paymentRepository
                        .findByInvoice_InvoiceId(
                                invoice.getInvoiceId()
                        );

        if ("PAID".equals(
                invoice.getPaymentStatus())) {

            validatePaidInvoice(
                    invoice,
                    payments
            );

            return invoice.getTotalAmount();
        }

        if ("UNPAID".equals(
                invoice.getPaymentStatus())) {

            validateUnpaidInvoice(
                    invoice,
                    payments
            );
        }

        return BigDecimal.ZERO;
    }

    // ==========================================
    // VALIDATE RENTAL AND INVOICE AMOUNT
    // ==========================================

    private void validateInvoiceAmount(
            EquipmentRental rental,
            Invoice invoice) {

        if (rental.getTotalPrice() == null
                || rental.getTotalPrice()
                .compareTo(BigDecimal.ZERO) <= 0) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Invalid equipment rental amount."
            );
        }

        if (invoice.getTotalAmount() == null
                || invoice.getTotalAmount()
                .compareTo(BigDecimal.ZERO) <= 0) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Invalid invoice amount."
            );
        }

        if (rental.getTotalPrice()
                .compareTo(
                        invoice.getTotalAmount()
                ) != 0) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "The invoice amount does not match "
                            + "the equipment rental amount."
            );
        }

        if (invoice.getEquipmentRental() == null
                || !Objects.equals(
                invoice.getEquipmentRental()
                        .getEquipmentRentalId(),
                rental.getEquipmentRentalId())
                || invoice.getBooking() != null
                || invoice.getRoomRental() != null) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "The invoice does not belong exclusively "
                            + "to this equipment reservation."
            );
        }
    }

    // ==========================================
    // VALIDATE PAID INVOICE
    // ==========================================

    private void validatePaidInvoice(
            Invoice invoice,
            List<Payment> payments) {

        validatePaymentRecords(
                invoice,
                payments,
                "COMPLETED"
        );
    }

    // ==========================================
    // VALIDATE UNPAID INVOICE
    // ==========================================

    private void validateUnpaidInvoice(
            Invoice invoice,
            List<Payment> payments) {

        validatePaymentRecords(
                invoice,
                payments,
                "PENDING"
        );
    }

    // ==========================================
    // COMMON PAYMENT VALIDATION
    // ==========================================

    private void validatePaymentRecords(
            Invoice invoice,
            List<Payment> payments,
            String expectedStatus) {

        if (invoice.getTotalAmount() == null
                || invoice.getTotalAmount()
                .compareTo(BigDecimal.ZERO) <= 0) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Invalid invoice amount."
            );
        }

        if (payments == null || payments.isEmpty()) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "No payment transactions were found."
            );
        }

        BigDecimal totalPaymentAmount =
                BigDecimal.ZERO;

        for (Payment payment : payments) {

            // Verify payment belongs to this invoice.

            if (payment.getInvoice() == null
                    || !Objects.equals(
                    payment.getInvoice().getInvoiceId(),
                    invoice.getInvoiceId())) {

                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Invalid payment and invoice relationship."
                );
            }

            // Verify payment status.

            if (!expectedStatus.equals(
                    payment.getPaymentStatus())) {

                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "The payment records require review."
                );
            }

            // Verify payment amount.

            if (payment.getAmount() == null
                    || payment.getAmount()
                    .compareTo(BigDecimal.ZERO) <= 0) {

                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Invalid payment amount."
                );
            }

            // Verify payment method.

            if (payment.getPaymentMethod() == null
                    || payment.getPaymentMethod()
                    .getName() == null) {

                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Invalid payment method."
                );
            }

            String paymentMethodName =
                    payment.getPaymentMethod()
                            .getName()
                            .trim();

            boolean payAtVenue =
                    "Pay at Venue".equalsIgnoreCase(
                            paymentMethodName
                    );

            boolean cardPayment =
                    "Debit Card".equalsIgnoreCase(
                            paymentMethodName
                    )
                            || "Credit Card".equalsIgnoreCase(
                            paymentMethodName
                    );

            if ("PENDING".equals(expectedStatus)
                    && !payAtVenue) {

                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Invalid outstanding payment method."
                );
            }

            if ("COMPLETED".equals(expectedStatus)
                    && !cardPayment) {

                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "This payment requires manual refund review."
                );
            }

            // Prevent duplicate refunds.

            boolean existingRefund =
                    !refundRequestRepository
                            .findByPayment_PaymentId(
                                    payment.getPaymentId()
                            ).isEmpty();

            if (existingRefund) {

                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "A refund record already exists."
                );
            }

            totalPaymentAmount =
                    totalPaymentAmount.add(
                            payment.getAmount()
                    );
        }

        // Payment total must match invoice total.

        if (totalPaymentAmount.compareTo(
                invoice.getTotalAmount()) != 0) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Payment amount does not match the invoice."
            );
        }
    }

    // ==========================================
    // PROCESS EQUIPMENT RENTAL CANCELLATION
    // ==========================================

    @Transactional
    public CancellationRequest cancelRental(
            Long rentalId,
            String reason) {

        // Authenticate customer and verify ownership.

        getCustomerRental(rentalId);

        // Validate cancellation reason.

        if (reason == null || reason.isBlank()) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Please provide a cancellation reason."
            );
        }

        reason = reason.trim();

        if (reason.length() > 255) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Cancellation reason cannot exceed "
                            + "255 characters."
            );
        }

        // ==========================================
        // LOCK EQUIPMENT AND RENTAL
        // ==========================================

        // Reuse the existing equipment-first locking
        // mechanism from EquipmentRentalService.
        //
        // This coordinates cancellation with
        // concurrent booking and payment operations.

        EquipmentRental rental =
                equipmentRentalService
                        .lockCustomerRentalForPayment(
                                rentalId
                        );

        // Prevent duplicate cancellation.

        if ("CANCELLED".equals(
                rental.getRentalStatus())) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "This equipment reservation "
                            + "is already cancelled."
            );
        }

        // Prevent cancellation after collection.

        if (rental.getCollectionDate() != null
                || rental.getReturnDate() != null) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Collected or returned equipment "
                            + "cannot be cancelled."
            );
        }

        Optional<Invoice> invoiceOptional =
                invoiceRepository
                        .findByEquipmentRental_EquipmentRentalId(
                                rentalId
                        );

        // Validate current cancellation eligibility.

        if (!isEligible(
                rental,
                invoiceOptional,
                LocalDateTime.now())) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "This equipment reservation is not "
                            + "eligible for cancellation."
            );
        }

        Invoice invoice =
                invoiceOptional.orElse(null);

        List<Payment> payments =
                List.of();

        // ==========================================
        // VALIDATE FINANCIAL RECORDS
        // ==========================================

        if (invoice != null) {

            validateInvoiceAmount(
                    rental,
                    invoice
            );

            payments =
                    paymentRepository
                            .findByInvoice_InvoiceId(
                                    invoice.getInvoiceId()
                            );

            if ("PAID".equals(
                    invoice.getPaymentStatus())) {

                validatePaidInvoice(
                        invoice,
                        payments
                );

            } else if ("UNPAID".equals(
                    invoice.getPaymentStatus())) {

                validateUnpaidInvoice(
                        invoice,
                        payments
                );

            } else {

                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "The invoice requires manual review."
                );
            }
        }

        // Recheck the deadline before updating records.

        LocalDateTime currentTime =
                LocalDateTime.now();

        if (!isEligible(
                rental,
                invoiceOptional,
                currentTime)) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "The cancellation deadline has passed."
            );
        }

        // ==========================================
        // CREATE CANCELLATION RECORD
        // ==========================================

        CancellationRequest cancellation =
                new CancellationRequest(
                        rental,
                        reason
                );

        cancellation.setRequestDate(
                currentTime
        );

        cancellation.setReviewedDate(
                currentTime
        );

        cancellation.setStatus(
                "APPROVED"
        );

        cancellation.setAdminNotes(
                "Automatically approved under the "
                        + "equipment rental cancellation policy."
        );

        cancellation =
                cancellationRequestRepository
                        .saveAndFlush(cancellation);

        // ==========================================
        // PROCESS FULL SIMULATED REFUND
        // ==========================================

        if (invoice != null
                && "PAID".equals(
                invoice.getPaymentStatus())) {

            for (Payment payment : payments) {

                RefundRequest refund =
                        new RefundRequest(
                                cancellation,
                                payment,
                                payment.getAmount(),
                                reason
                        );

                refund.setRefundStatus(
                        "COMPLETED"
                );

                refund.setRequestDate(
                        currentTime
                );

                refund.setProcessedDate(
                        currentTime
                );

                refundRequestRepository.save(
                        refund
                );

                payment.setPaymentStatus(
                        "REFUNDED"
                );

                paymentRepository.save(
                        payment
                );
            }

            invoice.setPaymentStatus(
                    "REFUNDED"
            );

            invoiceRepository.save(
                    invoice
            );
        }

        // ==========================================
        // CANCEL OUTSTANDING PAY AT VENUE PAYMENT
        // ==========================================

        else if (invoice != null
                && "UNPAID".equals(
                invoice.getPaymentStatus())) {

            for (Payment payment : payments) {

                payment.setPaymentStatus(
                        "CANCELLED"
                );

                paymentRepository.save(
                        payment
                );
            }

            invoice.setPaymentStatus(
                    "CANCELLED"
            );

            invoiceRepository.save(
                    invoice
            );
        }

        // ==========================================
        // CANCEL EQUIPMENT RENTAL
        // ==========================================

        rental.setRentalStatus(
                "CANCELLED"
        );

        equipmentRentalRepository
                .saveAndFlush(rental);

        // The cancelled reservation is excluded
        // from inventory availability calculations.
        //
        // Do not increase Equipment.quantity,
        // because it represents total physical stock.

        return cancellation;
    }

    // ==========================================
    // GET APPROVED CANCELLATION
    // ==========================================

    @Transactional(readOnly = true)
    public CancellationRequest getRentalCancellation(
            Long rentalId) {

        EquipmentRental rental =
                getCustomerRental(rentalId);

        if (!"CANCELLED".equals(
                rental.getRentalStatus())) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "This equipment reservation "
                            + "has not been cancelled."
            );
        }

        return cancellationRequestRepository
                .findFirstByEquipmentRental_EquipmentRentalIdAndStatusOrderByRequestDateDescCancellationIdDesc(
                        rentalId,
                        "APPROVED"
                )
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Cancellation record not found."
                        ));
    }

    // ==========================================
    // GET RENTAL REFUND RECORDS
    // ==========================================

    @Transactional(readOnly = true)
    public List<RefundRequest> getRentalRefunds(
            Long rentalId) {

        CancellationRequest cancellation =
                getRentalCancellation(rentalId);

        return refundRequestRepository
                .findByCancellationRequest_CancellationId(
                        cancellation.getCancellationId()
                );
    }

    // ==========================================
    // GET TOTAL COMPLETED REFUND
    // ==========================================

    @Transactional(readOnly = true)
    public BigDecimal getTotalRefundAmount(
            Long rentalId) {

        return getRentalRefunds(rentalId)
                .stream()
                .filter(refund ->
                        "COMPLETED".equals(
                                refund.getRefundStatus()
                        ))
                .map(RefundRequest::getRefundAmount)
                .filter(Objects::nonNull)
                .reduce(
                        BigDecimal.ZERO,
                        BigDecimal::add
                );
    }
}
