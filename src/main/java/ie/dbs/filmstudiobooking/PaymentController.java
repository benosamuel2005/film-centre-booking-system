package ie.dbs.filmstudiobooking;

import ie.dbs.filmstudiobooking.model.Booking;
import ie.dbs.filmstudiobooking.model.Invoice;
import ie.dbs.filmstudiobooking.model.Payment;
import ie.dbs.filmstudiobooking.model.PaymentMethod;
import ie.dbs.filmstudiobooking.model.SeatReservation;

import ie.dbs.filmstudiobooking.repository.BookingRepository;
import ie.dbs.filmstudiobooking.repository.InvoiceRepository;
import ie.dbs.filmstudiobooking.repository.PaymentRepository;
import ie.dbs.filmstudiobooking.repository.PaymentMethodRepository;
import ie.dbs.filmstudiobooking.repository.SeatReservationRepository;

import ie.dbs.filmstudiobooking.service.BookingAccessService;
import ie.dbs.filmstudiobooking.service.MembershipDiscountService;
import ie.dbs.filmstudiobooking.service.MembershipDiscountService.DiscountResult;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.servlet.http.HttpSession;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

@Controller
public class PaymentController {

    private final BookingRepository bookingRepository;
    private final InvoiceRepository invoiceRepository;
    private final PaymentRepository paymentRepository;
    private final PaymentMethodRepository paymentMethodRepository;
    private final SeatReservationRepository seatReservationRepository;
    private final EntityManager entityManager;
    private final BookingAccessService bookingAccessService;
    private final MembershipDiscountService membershipDiscountService;

    // ==========================================
    // CONSTRUCTOR
    // ==========================================

    public PaymentController(
            BookingRepository bookingRepository,
            InvoiceRepository invoiceRepository,
            PaymentRepository paymentRepository,
            PaymentMethodRepository paymentMethodRepository,
            SeatReservationRepository seatReservationRepository,
            EntityManager entityManager,
            BookingAccessService bookingAccessService,
            MembershipDiscountService membershipDiscountService) {

        this.bookingRepository = bookingRepository;
        this.invoiceRepository = invoiceRepository;
        this.paymentRepository = paymentRepository;
        this.paymentMethodRepository = paymentMethodRepository;
        this.seatReservationRepository = seatReservationRepository;
        this.entityManager = entityManager;
        this.bookingAccessService = bookingAccessService;
        this.membershipDiscountService = membershipDiscountService;
    }

    // ==========================================
    // STEP 1: DISPLAY PAYMENT PAGE
    // ==========================================

    @GetMapping("/payments/{bookingId}")
    @Transactional(readOnly = true)
    public String showPaymentPage(
            @PathVariable Long bookingId,
            Model model,
            HttpSession httpSession) {

        Booking booking = findBooking(bookingId);

        // Verify authenticated or guest booking ownership

        bookingAccessService.verifyBookingAccess(
                booking,
                httpSession
        );

        // Prevent payment for cancelled bookings

        if ("CANCELLED".equals(booking.getBookingStatus())) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "This booking has been cancelled"
            );
        }

        // Redirect existing invoices

        if (invoiceRepository
                .findByBooking_BookingId(bookingId)
                .isPresent()) {

            return "redirect:/invoices/" + bookingId;
        }

        // Validate booking before checkout

        validateBookingForPayment(booking);

        // Validate membership pricing

        validateSavedDiscount(booking);

        // Recheck membership eligibility

        validateMembershipEligibility(booking);

        // Find available payment methods

        List<PaymentMethod> paymentMethods =
                paymentMethodRepository.findByActiveTrue()
                        .stream()
                        .filter(method ->
                                isSupportedPaymentMethod(
                                        method.getName()
                                )
                        )
                        .toList();

        // Find reserved seats

        List<SeatReservation> reservations =
                seatReservationRepository
                        .findByBooking_BookingId(bookingId);

        validateReservations(booking, reservations);

        List<String> seatLabels =
                getSeatLabels(reservations);

        // Send information to payment template

        model.addAttribute("booking", booking);
        model.addAttribute("paymentMethods", paymentMethods);
        model.addAttribute("seatLabels", seatLabels);
        model.addAttribute("totalAmount", booking.getTotalAmount());

        // ======================================
        // MEMBERSHIP DISCOUNT INFORMATION
        // ======================================

        addMembershipPricingAttributes(
                booking,
                model
        );

        // Booking expiry information

        model.addAttribute(
                "expiryTime",
                booking.getExpiryTime()
        );

        model.addAttribute(
                "authenticatedBooking",
                bookingAccessService.isAuthenticated()
        );

        return "payment";
    }

    // ==========================================
    // STEP 2: PROCESS PAYMENT
    // ==========================================

    @PostMapping("/payments/process")
    @Transactional
    public String processPayment(
            @RequestParam Long bookingId,
            @RequestParam Long paymentMethodId,
            HttpSession httpSession) {

        // Verify ownership before acquiring a write lock

        Booking existingBooking = findBooking(bookingId);

        bookingAccessService.verifyBookingAccess(
                existingBooking,
                httpSession
        );

        // Lock booking to prevent simultaneous
        // payment, cancellation and automatic expiry

        Booking booking = entityManager.find(
                Booking.class,
                bookingId,
                LockModeType.PESSIMISTIC_WRITE
        );

        if (booking == null) {

            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Booking not found"
            );
        }

        // Refresh booking after obtaining the lock

        entityManager.refresh(
                booking,
                LockModeType.PESSIMISTIC_WRITE
        );

        // Verify ownership again

        bookingAccessService.verifyBookingAccess(
                booking,
                httpSession
        );

        // Prevent payments for cancelled bookings

        if ("CANCELLED".equals(booking.getBookingStatus())) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Cannot pay for a cancelled booking"
            );
        }

        // Prevent duplicate invoices and payments

        if (invoiceRepository
                .findByBooking_BookingId(bookingId)
                .isPresent()) {

            return "redirect:/invoices/" + bookingId;
        }

        // Validate booking status, expiry and screening time

        validateBookingForPayment(booking);

        // Validate stored membership pricing

        validateSavedDiscount(booking);

        // Validate seat reservations before payment

        List<SeatReservation> reservations =
                seatReservationRepository
                        .findByBooking_BookingId(bookingId);

        validateReservations(booking, reservations);

        // Find selected payment method

        PaymentMethod paymentMethod =
                paymentMethodRepository
                        .findById(paymentMethodId)
                        .orElseThrow(() ->
                                new ResponseStatusException(
                                        HttpStatus.NOT_FOUND,
                                        "Payment method not found"
                                )
                        );

        // Check whether payment method is active

        if (!Boolean.TRUE.equals(
                paymentMethod.getActive())) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Payment method is unavailable"
            );
        }

        String methodName = paymentMethod.getName();

        boolean payAtVenue =
                "Pay at Venue".equalsIgnoreCase(methodName);

        boolean simulatedCard =
                "Debit Card".equalsIgnoreCase(methodName)
                        || "Credit Card".equalsIgnoreCase(methodName);

        // Reject unsupported payment methods

        if (!payAtVenue && !simulatedCard) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Unsupported payment method"
            );
        }

        // ======================================
        // FINAL MEMBERSHIP ELIGIBILITY CHECK
        // ======================================

        validateMembershipEligibility(booking);

        // Final expiry validation before processing

        validateBookingForPayment(booking);

        // ======================================
        // FINAL PAYABLE AMOUNT
        // ======================================

        // Use the amount already calculated and saved
        // when the booking was created.
        //
        // Never apply the membership discount twice.
        // Never trust a price submitted by the browser.

        BigDecimal finalPayableAmount =
                booking.getTotalAmount();

        // ======================================
        // STEP 3: CREATE INVOICE
        // ======================================

        Invoice invoice = new Invoice(
                booking,
                finalPayableAmount
        );

        if (payAtVenue) {

            invoice.setPaymentStatus("UNPAID");

        } else {

            invoice.setPaymentStatus("PAID");
        }

        Invoice savedInvoice =
                invoiceRepository.save(invoice);

        // ======================================
        // STEP 4: CREATE PAYMENT RECORD
        // ======================================

        Payment payment = new Payment(
                savedInvoice,
                finalPayableAmount,
                paymentMethod
        );

        if (payAtVenue) {

            // Payment will be collected at the venue

            payment.setPaymentStatus("PENDING");

            payment.setTransactionReference(
                    "VENUE-" + UUID.randomUUID()
            );

        } else {

            // Simulated card payment only
            // No real money is collected

            payment.setPaymentStatus("COMPLETED");

            payment.setTransactionReference(
                    "SIM-" + UUID.randomUUID()
            );
        }

        paymentRepository.save(payment);

        // ======================================
        // STEP 5: CONFIRM BOOKING
        // ======================================

        booking.setBookingStatus("CONFIRMED");

        bookingRepository.save(booking);

        // ======================================
        // STEP 6: CONFIRM SEAT RESERVATIONS
        // ======================================

        for (SeatReservation reservation : reservations) {

            reservation.setReservationStatus(
                    "CONFIRMED"
            );
        }

        seatReservationRepository.saveAll(reservations);

        // Redirect to invoice page

        return "redirect:/invoices/" + bookingId;
    }

    // ==========================================
    // STEP 7: DISPLAY INVOICE
    // ==========================================

    @GetMapping("/invoices/{bookingId}")
    @Transactional(readOnly = true)
    public String showInvoice(
            @PathVariable Long bookingId,
            Model model,
            HttpSession httpSession) {

        // Find booking

        Booking booking = findBooking(bookingId);

        // Verify booking ownership before
        // accessing invoice information

        bookingAccessService.verifyBookingAccess(
                booking,
                httpSession
        );

        // Find invoice

        Invoice invoice = invoiceRepository
                .findByBooking_BookingId(bookingId)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Invoice not found"
                        )
                );

        // Find associated payments

        List<Payment> payments =
                paymentRepository.findByInvoice_InvoiceId(
                        invoice.getInvoiceId()
                );

        // Preserve original seat reservation history

        List<SeatReservation> reservations =
                seatReservationRepository
                        .findByBooking_BookingId(bookingId);

        List<String> seatLabels =
                getSeatLabels(reservations);

        // Allow cancellation only before screening starts

        boolean canCancel =
                "CONFIRMED".equals(
                        booking.getBookingStatus()
                )
                        && booking.getEventSession()
                        .getStartTime()
                        .isAfter(LocalDateTime.now())
                        && (
                        "PAID".equals(
                                invoice.getPaymentStatus()
                        )
                                || "UNPAID".equals(
                                invoice.getPaymentStatus()
                        )
                );

        // Identify cancelled bookings

        boolean isCancelled =
                "CANCELLED".equals(
                        booking.getBookingStatus()
                );

        // Identify refunded invoices

        boolean isRefunded =
                "REFUNDED".equals(
                        invoice.getPaymentStatus()
                );

        // Send information to invoice template

        model.addAttribute("invoice", invoice);
        model.addAttribute("booking", booking);
        model.addAttribute("payments", payments);
        model.addAttribute("seatLabels", seatLabels);

        model.addAttribute("canCancel", canCancel);
        model.addAttribute("isCancelled", isCancelled);
        model.addAttribute("isRefunded", isRefunded);

        model.addAttribute(
                "authenticatedBooking",
                bookingAccessService.isAuthenticated()
        );

        // ======================================
        // HISTORICAL MEMBERSHIP DISCOUNT
        // ======================================

        // Display the original discount used for
        // this booking, even if the membership
        // has subsequently expired.

        addMembershipPricingAttributes(
                booking,
                model
        );

        return "invoice";
    }

    // ==========================================
    // STEP 8: VALIDATE BOOKING BEFORE PAYMENT
    // ==========================================

    private void validateBookingForPayment(
            Booking booking) {

        // Prevent payment for expired bookings

        if ("EXPIRED".equals(booking.getBookingStatus())
                || booking.isExpired()) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Your booking has expired. "
                            + "Please select your seats again."
            );
        }

        // Only pending bookings can proceed to checkout

        if (!"PENDING".equals(
                booking.getBookingStatus())) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "This booking is not available for payment"
            );
        }

        // Validate expiry time for older pending bookings

        LocalDateTime expiryTime =
                booking.getExpiryTime();

        if (expiryTime == null
                && booking.getBookingDate() != null) {

            expiryTime =
                    booking.getBookingDate().plusMinutes(15);
        }

        if (expiryTime == null
                || !LocalDateTime.now().isBefore(expiryTime)) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Your booking has expired. "
                            + "Please select your seats again."
            );
        }

        // Prevent payment after screening starts

        if (!booking.getEventSession()
                .getStartTime()
                .isAfter(LocalDateTime.now())) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "This screening has already started"
            );
        }

        // Validate booking amount

        if (booking.getTotalAmount() == null
                || booking.getTotalAmount().signum() <= 0) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Invalid booking amount"
            );
        }
    }

    // ==========================================
    // STEP 9: VALIDATE SAVED MEMBERSHIP DISCOUNT
    // ==========================================

    private void validateSavedDiscount(
            Booking booking) {

        BigDecimal originalAmount =
                booking.getOriginalAmount();

        BigDecimal discountPercentage =
                booking.getDiscountPercentage();

        BigDecimal discountAmount =
                booking.getDiscountAmount();

        BigDecimal finalAmount =
                booking.getTotalAmount();

        // Support older bookings created before
        // membership discounts were introduced.

        if (originalAmount == null
                && discountPercentage == null
                && discountAmount == null
                && booking.getMembershipSubscription() == null) {

            return;
        }

        // All pricing fields must exist for new bookings.

        if (originalAmount == null
                || discountPercentage == null
                || discountAmount == null
                || finalAmount == null) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Incomplete booking pricing information"
            );
        }

        // Validate original amount.

        if (originalAmount.signum() <= 0) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Invalid original booking amount"
            );
        }

        // Validate percentage range.

        if (discountPercentage.signum() < 0
                || discountPercentage.compareTo(
                new BigDecimal("100")
        ) > 0) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Invalid membership discount percentage"
            );
        }

        // Validate discount amount.

        if (discountAmount.signum() < 0
                || discountAmount.compareTo(
                originalAmount
        ) > 0) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Invalid membership discount amount"
            );
        }

        // Verify the percentage calculation.

        BigDecimal expectedDiscount =
                originalAmount
                        .multiply(discountPercentage)
                        .divide(
                                new BigDecimal("100"),
                                2,
                                RoundingMode.HALF_UP
                        );

        if (expectedDiscount.compareTo(
                discountAmount
        ) != 0) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Membership discount calculation mismatch"
            );
        }

        // Verify the final payable amount.

        BigDecimal expectedFinalAmount =
                originalAmount.subtract(discountAmount);

        if (expectedFinalAmount.compareTo(
                finalAmount
        ) != 0) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Final booking amount does not match"
            );
        }

        // A positive discount must have a membership.

        if (discountAmount.signum() > 0
                && booking.getMembershipSubscription() == null) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Membership subscription is missing"
            );
        }

        // A booking without savings should not
        // contain a redeemed membership reference.

        if (discountAmount.signum() == 0
                && booking.getMembershipSubscription() != null) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Invalid membership discount reference"
            );
        }
    }

    // ==========================================
    // STEP 10: RECHECK MEMBERSHIP ELIGIBILITY
    // ==========================================

    private void validateMembershipEligibility(
            Booking booking) {

        // Standard and guest bookings do not
        // require membership verification.

        if (!hasMembershipDiscount(booking)) {

            return;
        }

        // A discounted booking must belong to
        // an authenticated customer.

        if (!bookingAccessService.isAuthenticated()) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Please log in to use your membership discount"
            );
        }

        if (booking.getMembershipSubscription() == null) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Membership subscription is unavailable"
            );
        }

        Long customerId =
                booking.getCustomer().getCustomerId();

        Long venueId =
                booking.getEventSession()
                        .getRoom()
                        .getVenue()
                        .getVenueId();

        BigDecimal originalAmount =
                booking.getOriginalAmount();

        // Recalculate eligibility using the existing
        // membership discount service.

        DiscountResult currentDiscount =
                membershipDiscountService
                        .calculateCinemaDiscount(
                                customerId,
                                venueId,
                                originalAmount
                        );

        // Ensure the same membership is still eligible.

        boolean sameSubscription =
                Objects.equals(
                        currentDiscount.subscriptionId(),
                        booking.getMembershipSubscription()
                                .getSubscriptionId()
                );

        boolean samePercentage =
                currentDiscount.discountPercentage()
                        .compareTo(
                                booking.getDiscountPercentage()
                        ) == 0;

        boolean sameDiscountAmount =
                currentDiscount.discountAmount()
                        .compareTo(
                                booking.getDiscountAmount()
                        ) == 0;

        boolean sameFinalAmount =
                currentDiscount.finalAmount()
                        .compareTo(
                                booking.getTotalAmount()
                        ) == 0;

        // Never silently increase or decrease
        // the customer's saved checkout price.

        if (!currentDiscount.hasDiscount()
                || !sameSubscription
                || !samePercentage
                || !sameDiscountAmount
                || !sameFinalAmount) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Your membership discount eligibility "
                            + "has changed. Please create "
                            + "a new booking."
            );
        }
    }

    // ==========================================
    // STEP 11: ADD MEMBERSHIP PRICING ATTRIBUTES
    // ==========================================

    private void addMembershipPricingAttributes(
            Booking booking,
            Model model) {

        BigDecimal originalAmount =
                booking.getOriginalAmount() != null
                        ? booking.getOriginalAmount()
                        : booking.getTotalAmount();

        BigDecimal discountPercentage =
                booking.getDiscountPercentage() != null
                        ? booking.getDiscountPercentage()
                        : BigDecimal.ZERO;

        BigDecimal discountAmount =
                booking.getDiscountAmount() != null
                        ? booking.getDiscountAmount()
                        : BigDecimal.ZERO;

        boolean hasDiscount =
                hasMembershipDiscount(booking);

        model.addAttribute(
                "originalAmount",
                originalAmount
        );

        model.addAttribute(
                "discountPercentage",
                discountPercentage
        );

        model.addAttribute(
                "discountAmount",
                discountAmount
        );

        model.addAttribute(
                "finalAmount",
                booking.getTotalAmount()
        );

        model.addAttribute(
                "totalAmount",
                booking.getTotalAmount()
        );

        model.addAttribute(
                "hasMembershipDiscount",
                hasDiscount
        );

        // Use the saved membership reference.
        // Do not recalculate historical invoice prices.

        model.addAttribute(
                "membershipSubscription",
                booking.getMembershipSubscription()
        );

        model.addAttribute(
                "membershipSubscriptionId",
                booking.getMembershipSubscription() != null
                        ? booking.getMembershipSubscription()
                        .getSubscriptionId()
                        : null
        );
    }

    // ==========================================
    // STEP 12: CHECK MEMBERSHIP DISCOUNT
    // ==========================================

    private boolean hasMembershipDiscount(
            Booking booking) {

        return booking.getDiscountAmount() != null
                && booking.getDiscountAmount().signum() > 0;
    }

    // ==========================================
    // STEP 13: VALIDATE SEAT RESERVATIONS
    // ==========================================

    private void validateReservations(
            Booking booking,
            List<SeatReservation> reservations) {

        // Ensure all booked tickets have reserved seats

        if (reservations.isEmpty()
                || reservations.size()
                != booking.getNumberOfTickets()) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Invalid seat reservations"
            );
        }

        // All reservations must be pending before payment

        for (SeatReservation reservation : reservations) {

            if (!"PENDING".equals(
                    reservation.getReservationStatus())) {

                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "One or more seat reservations are invalid"
                );
            }
        }
    }

    // ==========================================
    // STEP 14: GET SEAT LABELS
    // ==========================================

    private List<String> getSeatLabels(
            List<SeatReservation> reservations) {

        return reservations.stream()
                .map(reservation ->
                        reservation.getSeat().getRowLabel()
                                + reservation.getSeat().getSeatNumber()
                )
                .sorted()
                .toList();
    }

    // ==========================================
    // STEP 15: CHECK SUPPORTED PAYMENT METHODS
    // ==========================================

    private boolean isSupportedPaymentMethod(
            String methodName) {

        return "Debit Card".equalsIgnoreCase(methodName)
                || "Credit Card".equalsIgnoreCase(methodName)
                || "Pay at Venue".equalsIgnoreCase(methodName);
    }

    // ==========================================
    // STEP 16: FIND BOOKING
    // ==========================================

    private Booking findBooking(Long bookingId) {

        return bookingRepository
                .findById(bookingId)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Booking not found"
                        )
                );
    }
}