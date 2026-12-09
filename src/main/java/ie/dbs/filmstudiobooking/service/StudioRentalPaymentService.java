package ie.dbs.filmstudiobooking.service;

import ie.dbs.filmstudiobooking.model.Customer;
import ie.dbs.filmstudiobooking.model.Invoice;
import ie.dbs.filmstudiobooking.model.Payment;
import ie.dbs.filmstudiobooking.model.PaymentMethod;
import ie.dbs.filmstudiobooking.model.RoomRental;

import ie.dbs.filmstudiobooking.repository.InvoiceRepository;
import ie.dbs.filmstudiobooking.repository.PaymentRepository;
import ie.dbs.filmstudiobooking.repository.PaymentMethodRepository;
import ie.dbs.filmstudiobooking.repository.RoomRentalRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

@Service
public class StudioRentalPaymentService {

    private final RoomRentalRepository roomRentalRepository;

    private final InvoiceRepository invoiceRepository;

    private final PaymentRepository paymentRepository;

    private final PaymentMethodRepository paymentMethodRepository;

    private final BookingAccessService bookingAccessService;

    // ==========================================
    // CONSTRUCTOR
    // ==========================================

    public StudioRentalPaymentService(
            RoomRentalRepository roomRentalRepository,
            InvoiceRepository invoiceRepository,
            PaymentRepository paymentRepository,
            PaymentMethodRepository paymentMethodRepository,
            BookingAccessService bookingAccessService) {

        this.roomRentalRepository = roomRentalRepository;
        this.invoiceRepository = invoiceRepository;
        this.paymentRepository = paymentRepository;
        this.paymentMethodRepository = paymentMethodRepository;
        this.bookingAccessService = bookingAccessService;
    }

    // ==========================================
    // GET AUTHENTICATED CUSTOMER
    // ==========================================

    private Customer getCurrentCustomer() {

        return bookingAccessService
                .getAuthenticatedCustomer()
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.UNAUTHORIZED,
                                "Please log in to continue."
                        )
                );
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
                customer.getCustomerId()
        )) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You do not have access to this reservation."
            );
        }
    }

    // ==========================================
    // RETRIEVE CUSTOMER RENTAL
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
                        )
                );

        verifyRentalOwnership(rental, customer);

        return rental;
    }

    // ==========================================
    // PAYMENT AVAILABILITY
    // ==========================================

    public boolean isPaymentAvailable(RoomRental rental) {

        LocalDateTime currentTime = LocalDateTime.now();

        return "PENDING".equals(rental.getStatus())

                && rental.getExpiryTime() != null

                && rental.getExpiryTime()
                .isAfter(currentTime)

                && rental.getStartTime() != null

                && rental.getStartTime()
                .isAfter(currentTime)

                && rental.getTotalPrice() != null

                && rental.getTotalPrice().signum() > 0;
    }

    // ==========================================
    // VALIDATE RENTAL FOR PAYMENT
    // ==========================================

    private void validateRentalForPayment(RoomRental rental) {

        if ("CANCELLED".equals(rental.getStatus())) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "This reservation has been cancelled."
            );
        }

        if ("EXPIRED".equals(rental.getStatus())) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "This reservation has expired."
            );
        }

        if (!"PENDING".equals(rental.getStatus())) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "This reservation is not awaiting payment."
            );
        }

        LocalDateTime currentTime = LocalDateTime.now();

        if (rental.getExpiryTime() == null
                || !rental.getExpiryTime()
                .isAfter(currentTime)) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "The payment deadline has passed."
            );
        }

        if (rental.getStartTime() == null
                || !rental.getStartTime()
                .isAfter(currentTime)) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "The rental period has already started."
            );
        }

        if (rental.getTotalPrice() == null
                || rental.getTotalPrice().signum() <= 0) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid rental price."
            );
        }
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

        String name = paymentMethod.getName();

        return "Debit Card".equalsIgnoreCase(name)

                || "Credit Card".equalsIgnoreCase(name)

                || "Pay at Venue".equalsIgnoreCase(name);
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
    // FIND EXISTING RENTAL INVOICE
    // ==========================================

    @Transactional(readOnly = true)
    public Optional<Invoice> findRentalInvoice(Long rentalId) {

        getCustomerRental(rentalId);

        return invoiceRepository
                .findByRoomRental_RentalId(rentalId);
    }

    // ==========================================
    // PROCESS STUDIO RENTAL PAYMENT
    // ==========================================

    @Transactional
    public Invoice processPayment(
            Long rentalId,
            Long paymentMethodId) {

        Customer customer = getCurrentCustomer();

        // Verify ownership before acquiring the lock.

        RoomRental existingRental = roomRentalRepository
                .findById(rentalId)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Studio reservation not found."
                        )
                );

        verifyRentalOwnership(existingRental, customer);

        // Lock the rental to prevent duplicate checkout.

        RoomRental rental = roomRentalRepository
                .findByIdForUpdate(rentalId)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Studio reservation not found."
                        )
                );

        // Refresh the managed entity after locking.

        entityManager.refresh(
                rental,
                jakarta.persistence.LockModeType.PESSIMISTIC_WRITE
        );

        verifyRentalOwnership(rental, customer);

        // Reject cancelled reservations.

        if ("CANCELLED".equals(rental.getStatus())) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "This reservation has been cancelled."
            );
        }

        // Prevent duplicate invoices and payments.

        Optional<Invoice> existingInvoice =
                invoiceRepository
                        .findByRoomRental_RentalId(rentalId);

        if (existingInvoice.isPresent()) {

            return existingInvoice.get();
        }

        // Validate reservation status and payment deadline.

        validateRentalForPayment(rental);

        // Retrieve selected payment method.

        PaymentMethod paymentMethod =
                paymentMethodRepository
                        .findById(paymentMethodId)
                        .orElseThrow(() ->
                                new ResponseStatusException(
                                        HttpStatus.BAD_REQUEST,
                                        "Invalid payment method."
                                )
                        );

        if (!Boolean.TRUE.equals(paymentMethod.getActive())) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "This payment method is unavailable."
            );
        }

        if (!isSupportedPaymentMethod(paymentMethod)) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Unsupported payment method."
            );
        }

        boolean payAtVenue =
                "Pay at Venue".equalsIgnoreCase(
                        paymentMethod.getName()
                );

        // Check the deadline again before creating records.

        validateRentalForPayment(rental);

        // ======================================
        // CREATE INVOICE
        // ======================================

        Invoice invoice = new Invoice(
                rental,
                rental.getTotalPrice()
        );

        invoice.setInvoiceDate(LocalDateTime.now());

        invoice.setPaymentStatus(
                payAtVenue ? "UNPAID" : "PAID"
        );

        Invoice savedInvoice =
                invoiceRepository.saveAndFlush(invoice);

        // ======================================
        // CREATE PAYMENT RECORD
        // ======================================

        Payment payment = new Payment(
                savedInvoice,
                rental.getTotalPrice(),
                paymentMethod
        );

        payment.setPaymentDate(LocalDateTime.now());

        payment.setPaymentStatus(
                payAtVenue ? "PENDING" : "COMPLETED"
        );

        String transactionReference =
                (payAtVenue ? "VENUE-SR-" : "SIM-SR-")
                        + UUID.randomUUID();

        payment.setTransactionReference(
                transactionReference
        );

        paymentRepository.saveAndFlush(payment);

        // ======================================
        // CONFIRM STUDIO RENTAL
        // ======================================

        rental.setStatus("CONFIRMED");

        roomRentalRepository.saveAndFlush(rental);

        return savedInvoice;
    }

    // ==========================================
    // RETRIEVE RENTAL INVOICE
    // ==========================================

    @Transactional(readOnly = true)
    public Invoice getRentalInvoice(Long rentalId) {

        getCustomerRental(rentalId);

        return invoiceRepository
                .findByRoomRental_RentalId(rentalId)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Invoice not found."
                        )
                );
    }

    // ==========================================
    // RETRIEVE RENTAL PAYMENTS
    // ==========================================

    @Transactional(readOnly = true)
    public List<Payment> getRentalPayments(Long rentalId) {

        Invoice invoice = getRentalInvoice(rentalId);

        return paymentRepository
                .findByInvoice_InvoiceId(
                        invoice.getInvoiceId()
                );
    }

    // ==========================================
    // ENTITY MANAGER
    // ==========================================

    @jakarta.persistence.PersistenceContext
    private jakarta.persistence.EntityManager entityManager;
}