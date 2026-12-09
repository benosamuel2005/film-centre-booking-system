package ie.dbs.filmstudiobooking.service;

import ie.dbs.filmstudiobooking.model.CancellationRequest;
import ie.dbs.filmstudiobooking.model.Customer;
import ie.dbs.filmstudiobooking.model.Invoice;
import ie.dbs.filmstudiobooking.model.Payment;
import ie.dbs.filmstudiobooking.model.RefundRequest;
import ie.dbs.filmstudiobooking.model.RoomRental;

import ie.dbs.filmstudiobooking.repository.CancellationRequestRepository;
import ie.dbs.filmstudiobooking.repository.InvoiceRepository;
import ie.dbs.filmstudiobooking.repository.PaymentRepository;
import ie.dbs.filmstudiobooking.repository.RefundRequestRepository;
import ie.dbs.filmstudiobooking.repository.RoomRentalRepository;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.persistence.PersistenceContext;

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
public class StudioRentalCancellationService {

    private final RoomRentalRepository roomRentalRepository;
    private final CancellationRequestRepository cancellationRequestRepository;
    private final RefundRequestRepository refundRequestRepository;
    private final InvoiceRepository invoiceRepository;
    private final PaymentRepository paymentRepository;
    private final BookingAccessService bookingAccessService;

    @PersistenceContext
    private EntityManager entityManager;

    public StudioRentalCancellationService(
            RoomRentalRepository roomRentalRepository,
            CancellationRequestRepository cancellationRequestRepository,
            RefundRequestRepository refundRequestRepository,
            InvoiceRepository invoiceRepository,
            PaymentRepository paymentRepository,
            BookingAccessService bookingAccessService) {

        this.roomRentalRepository = roomRentalRepository;
        this.cancellationRequestRepository =
                cancellationRequestRepository;
        this.refundRequestRepository = refundRequestRepository;
        this.invoiceRepository = invoiceRepository;
        this.paymentRepository = paymentRepository;
        this.bookingAccessService = bookingAccessService;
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
                                "Please log in to continue."
                        ));
    }

    // ==========================================
    // VERIFY RENTAL OWNERSHIP
    // ==========================================

    private void verifyRentalOwnership(
            RoomRental rental,
            Customer customer) {

        if (rental.getCustomer() == null
                || !Objects.equals(
                rental.getCustomer().getCustomerId(),
                customer.getCustomerId())) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You cannot access this reservation."
            );
        }
    }

    // ==========================================
    // GET CUSTOMER RENTAL
    // ==========================================

    @Transactional(readOnly = true)
    public RoomRental getCustomerRental(Long rentalId) {

        Customer customer = getCurrentCustomer();

        RoomRental rental = roomRentalRepository
                .findById(rentalId)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Studio reservation not found."
                        ));

        verifyRentalOwnership(rental, customer);

        return rental;
    }

    // ==========================================
    // CHECK CANCELLATION ELIGIBILITY
    // ==========================================

    @Transactional(readOnly = true)
    public boolean isCancellationEligible(Long rentalId) {

        RoomRental rental = getCustomerRental(rentalId);

        Optional<Invoice> invoice =
                invoiceRepository
                        .findByRoomRental_RentalId(rentalId);

        return isEligible(
                rental,
                invoice,
                LocalDateTime.now()
        );
    }

    private boolean isEligible(
            RoomRental rental,
            Optional<Invoice> invoice,
            LocalDateTime currentTime) {

        if (rental.getStartTime() == null
                || !rental.getStartTime().isAfter(currentTime)) {

            return false;
        }

        boolean alreadyCancelled =
                cancellationRequestRepository
                        .existsByRoomRental_RentalIdAndStatus(
                                rental.getRentalId(),
                                "APPROVED"
                        );

        if (alreadyCancelled) {

            return false;
        }

        if ("PENDING".equals(rental.getStatus())) {

            return rental.getExpiryTime() != null
                    && rental.getExpiryTime()
                    .isAfter(currentTime)
                    && invoice.isEmpty();
        }

        if ("CONFIRMED".equals(rental.getStatus())
                && invoice.isPresent()) {

            String paymentStatus =
                    invoice.get().getPaymentStatus();

            return "PAID".equals(paymentStatus)
                    || "UNPAID".equals(paymentStatus);
        }

        return false;
    }

    // ==========================================
    // GET RENTAL INVOICE
    // ==========================================

    @Transactional(readOnly = true)
    public Optional<Invoice> findRentalInvoice(
            Long rentalId) {

        getCustomerRental(rentalId);

        return invoiceRepository
                .findByRoomRental_RentalId(rentalId);
    }

    // ==========================================
    // ESTIMATED REFUND AMOUNT
    // ==========================================

    @Transactional(readOnly = true)
    public BigDecimal calculateRefundAmount(
            Long rentalId) {

        RoomRental rental = getCustomerRental(rentalId);

        Optional<Invoice> invoiceOptional =
                invoiceRepository
                        .findByRoomRental_RentalId(rentalId);

        if (!isEligible(
                rental,
                invoiceOptional,
                LocalDateTime.now())) {

            return BigDecimal.ZERO;
        }

        if (invoiceOptional.isEmpty()) {

            return BigDecimal.ZERO;
        }

        Invoice invoice = invoiceOptional.get();

        if (!"PAID".equals(invoice.getPaymentStatus())) {

            return BigDecimal.ZERO;
        }

        List<Payment> payments =
                paymentRepository.findByInvoice_InvoiceId(
                        invoice.getInvoiceId()
                );

        validatePaidInvoice(invoice, payments);

        return invoice.getTotalAmount();
    }

    // ==========================================
    // VALIDATE PAID INVOICE
    // ==========================================

    private void validatePaidInvoice(
            Invoice invoice,
            List<Payment> payments) {

        if (invoice.getTotalAmount() == null
                || invoice.getTotalAmount()
                .compareTo(BigDecimal.ZERO) <= 0) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Invalid invoice amount."
            );
        }

        if (payments.isEmpty()) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "No payment transactions were found."
            );
        }

        BigDecimal completedAmount = BigDecimal.ZERO;

        for (Payment payment : payments) {

            if (!"COMPLETED".equals(
                    payment.getPaymentStatus())) {

                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "The payment records require review."
                );
            }

            if (payment.getAmount() == null
                    || payment.getAmount()
                    .compareTo(BigDecimal.ZERO) <= 0) {

                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Invalid payment amount."
                );
            }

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

            completedAmount = completedAmount.add(
                    payment.getAmount()
            );
        }

        if (completedAmount.compareTo(
                invoice.getTotalAmount()) != 0) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Payment amount does not match the invoice."
            );
        }
    }

    // ==========================================
    // VALIDATE UNPAID INVOICE
    // ==========================================

    private void validateUnpaidInvoice(
            Invoice invoice,
            List<Payment> payments) {

        if (invoice.getTotalAmount() == null
                || invoice.getTotalAmount()
                .compareTo(BigDecimal.ZERO) <= 0
                || payments.isEmpty()) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Invalid outstanding payment records."
            );
        }

        BigDecimal outstandingAmount = BigDecimal.ZERO;

        for (Payment payment : payments) {

            if (!"PENDING".equals(
                    payment.getPaymentStatus())) {

                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "The payment records require review."
                );
            }

            if (payment.getAmount() == null
                    || payment.getAmount()
                    .compareTo(BigDecimal.ZERO) <= 0) {

                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Invalid outstanding payment amount."
                );
            }

            if (!refundRequestRepository
                    .findByPayment_PaymentId(
                            payment.getPaymentId()
                    ).isEmpty()) {

                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "An unexpected refund record exists."
                );
            }

            outstandingAmount = outstandingAmount.add(
                    payment.getAmount()
            );
        }

        if (outstandingAmount.compareTo(
                invoice.getTotalAmount()) != 0) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Outstanding payments do not match the invoice."
            );
        }
    }

    // ==========================================
    // PROCESS STUDIO RENTAL CANCELLATION
    // ==========================================

    @Transactional
    public CancellationRequest cancelRental(
            Long rentalId,
            String reason) {

        Customer customer = getCurrentCustomer();

        RoomRental existingRental =
                roomRentalRepository.findById(rentalId)
                        .orElseThrow(() ->
                                new ResponseStatusException(
                                        HttpStatus.NOT_FOUND,
                                        "Studio reservation not found."
                                ));

        verifyRentalOwnership(existingRental, customer);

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

        // Lock the rental to coordinate with
        // payment, expiry and completion services.

        RoomRental rental =
                roomRentalRepository
                        .findByIdForUpdate(rentalId)
                        .orElseThrow(() ->
                                new ResponseStatusException(
                                        HttpStatus.NOT_FOUND,
                                        "Studio reservation not found."
                                ));

        entityManager.refresh(
                rental,
                LockModeType.PESSIMISTIC_WRITE
        );

        verifyRentalOwnership(rental, customer);

        // Prevent duplicate cancellation.

        if ("CANCELLED".equals(rental.getStatus())) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "This reservation is already cancelled."
            );
        }

        Optional<Invoice> invoiceOptional =
                invoiceRepository
                        .findByRoomRental_RentalId(rentalId);

        if (!isEligible(
                rental,
                invoiceOptional,
                LocalDateTime.now())) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "This reservation is not eligible "
                            + "for cancellation."
            );
        }

        Invoice invoice = invoiceOptional.orElse(null);

        List<Payment> payments = List.of();

        // Validate financial records before cancellation.

        if (invoice != null) {

            payments =
                    paymentRepository.findByInvoice_InvoiceId(
                            invoice.getInvoiceId()
                    );

            if ("PAID".equals(
                    invoice.getPaymentStatus())) {

                validatePaidInvoice(invoice, payments);

            } else if ("UNPAID".equals(
                    invoice.getPaymentStatus())) {

                validateUnpaidInvoice(invoice, payments);
            }
        }

        LocalDateTime currentTime =
                LocalDateTime.now();

        // Recheck the deadline before making changes.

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

        cancellation.setRequestDate(currentTime);
        cancellation.setReviewedDate(currentTime);
        cancellation.setStatus("APPROVED");

        cancellation.setAdminNotes(
                "Automatically approved under the "
                        + "studio rental cancellation policy."
        );

        cancellation =
                cancellationRequestRepository
                        .saveAndFlush(cancellation);

        // ==========================================
        // PROCESS SIMULATED REFUNDS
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

                refund.setRefundStatus("COMPLETED");
                refund.setRequestDate(currentTime);
                refund.setProcessedDate(currentTime);

                refundRequestRepository.save(refund);

                payment.setPaymentStatus("REFUNDED");

                paymentRepository.save(payment);
            }

            invoice.setPaymentStatus("REFUNDED");

            invoiceRepository.save(invoice);
        }

        // ==========================================
        // CANCEL OUTSTANDING PAY AT VENUE PAYMENT
        // ==========================================

        else if (invoice != null
                && "UNPAID".equals(
                invoice.getPaymentStatus())) {

            for (Payment payment : payments) {

                payment.setPaymentStatus("CANCELLED");

                paymentRepository.save(payment);
            }

            invoice.setPaymentStatus("CANCELLED");

            invoiceRepository.save(invoice);
        }

        // ==========================================
        // CANCEL RENTAL AND RELEASE TIME SLOT
        // ==========================================

        rental.setStatus("CANCELLED");

        roomRentalRepository.saveAndFlush(rental);

        return cancellation;
    }

    // ==========================================
    // GET APPROVED CANCELLATION
    // ==========================================

    @Transactional(readOnly = true)
    public CancellationRequest getRentalCancellation(
            Long rentalId) {

        RoomRental rental = getCustomerRental(rentalId);

        if (!"CANCELLED".equals(rental.getStatus())) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "This reservation has not been cancelled."
            );
        }

        return cancellationRequestRepository
                .findFirstByRoomRental_RentalIdAndStatusOrderByRequestDateDescCancellationIdDesc(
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
    // GET RENTAL REFUNDS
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