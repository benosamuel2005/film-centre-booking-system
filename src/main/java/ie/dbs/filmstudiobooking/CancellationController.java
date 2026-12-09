
package ie.dbs.filmstudiobooking;

import ie.dbs.filmstudiobooking.model.*;
import ie.dbs.filmstudiobooking.repository.*;

import ie.dbs.filmstudiobooking.service.BookingAccessService;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.servlet.http.HttpSession;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;

@Controller
@RequestMapping("/cancellations")
public class CancellationController {

    private final BookingRepository bookingRepository;
    private final InvoiceRepository invoiceRepository;
    private final PaymentRepository paymentRepository;
    private final SeatReservationRepository seatReservationRepository;
    private final CancellationRequestRepository cancellationRequestRepository;
    private final RefundRequestRepository refundRequestRepository;
    private final EntityManager entityManager;
    private final BookingAccessService bookingAccessService;

    public CancellationController(
            BookingRepository bookingRepository,
            InvoiceRepository invoiceRepository,
            PaymentRepository paymentRepository,
            SeatReservationRepository seatReservationRepository,
            CancellationRequestRepository cancellationRequestRepository,
            RefundRequestRepository refundRequestRepository,
            EntityManager entityManager,
            BookingAccessService bookingAccessService) {

        this.bookingRepository = bookingRepository;
        this.invoiceRepository = invoiceRepository;
        this.paymentRepository = paymentRepository;
        this.seatReservationRepository = seatReservationRepository;
        this.cancellationRequestRepository = cancellationRequestRepository;
        this.refundRequestRepository = refundRequestRepository;
        this.entityManager = entityManager;
        this.bookingAccessService = bookingAccessService;
    }

    // ==========================================
    // STEP 1: DISPLAY CANCELLATION PAGE
    // ==========================================

    @GetMapping("/{bookingId}")
    @Transactional(readOnly = true)
    public String showCancellationPage(
            @PathVariable Long bookingId,
            HttpSession httpSession,
            Model model) {

        Booking booking = findBooking(bookingId);

        // Verify registered customer or guest ownership

        bookingAccessService.verifyBookingAccess(
                booking,
                httpSession
        );

        // Validate cancellation eligibility

        validateCancellationEligibility(booking);

        // Find invoice

        Invoice invoice = invoiceRepository
                .findByBooking_BookingId(bookingId)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Invoice not found"
                        )
                );

        validateInvoiceStatus(invoice);

        // Find seat reservations

        List<SeatReservation> reservations =
                seatReservationRepository
                        .findByBooking_BookingId(bookingId);

        List<String> seatLabels = reservations.stream()
                .map(reservation ->
                        reservation.getSeat().getRowLabel()
                                + reservation.getSeat().getSeatNumber()
                )
                .sorted()
                .toList();

        // Send information to cancellation template

        model.addAttribute("booking", booking);
        model.addAttribute("invoice", invoice);
        model.addAttribute("seatLabels", seatLabels);

        model.addAttribute(
                "authenticatedBooking",
                bookingAccessService.isAuthenticated()
        );

        return "cancellation";
    }

    // ==========================================
    // STEP 2: PROCESS CANCELLATION
    // ==========================================

    @PostMapping("/process")
    @Transactional
    public String processCancellation(
            @RequestParam Long bookingId,
            @RequestParam(required = false) String email,
            @RequestParam String reason,
            HttpSession httpSession) {

        // Verify ownership before acquiring a write lock

        Booking existingBooking =
                findBooking(bookingId);

        bookingAccessService.verifyBookingAccess(
                existingBooking,
                httpSession
        );

        // Lock booking to prevent simultaneous
        // payment, cancellation and expiry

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

        // Refresh booking after acquiring the lock

        entityManager.refresh(
                booking,
                LockModeType.PESSIMISTIC_WRITE
        );

        // Verify booking ownership again

        bookingAccessService.verifyBookingAccess(
                booking,
                httpSession
        );

        // ======================================
        // GUEST EMAIL VERIFICATION
        // ======================================

        if (!bookingAccessService.isAuthenticated()) {

            if (email == null
                    || email.isBlank()
                    || !booking.getCustomer()
                    .getEmail()
                    .equalsIgnoreCase(email.trim())) {

                throw new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "Incorrect customer email"
                );
            }
        }

        // Registered customers are verified using
        // their authenticated account and customer ID.

        // ======================================
        // STEP 3: VALIDATE CANCELLATION
        // ======================================

        validateCancellationEligibility(booking);

        // Validate cancellation reason

        if (reason == null
                || reason.isBlank()
                || reason.trim().length() > 255) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Please enter a valid cancellation reason"
            );
        }

        reason = reason.trim();

        // Find invoice

        Invoice invoice = invoiceRepository
                .findByBooking_BookingId(bookingId)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Invoice not found"
                        )
                );

        validateInvoiceStatus(invoice);

        // Find payments associated with invoice

        List<Payment> payments =
                paymentRepository
                        .findByInvoice_InvoiceId(
                                invoice.getInvoiceId()
                        );

        boolean paid =
                "PAID".equals(invoice.getPaymentStatus());

        boolean unpaid =
                "UNPAID".equals(invoice.getPaymentStatus());

        // Validate completed payment amount

        if (paid) {

            BigDecimal completedAmount = payments.stream()
                    .filter(payment ->
                            "COMPLETED".equals(
                                    payment.getPaymentStatus()
                            )
                    )
                    .map(Payment::getAmount)
                    .reduce(
                            BigDecimal.ZERO,
                            BigDecimal::add
                    );

            if (completedAmount.signum() <= 0
                    || completedAmount.compareTo(
                    booking.getTotalAmount()) != 0) {

                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Payment amount requires review"
                );
            }
        }

        // Validate unpaid bookings

        if (unpaid && payments.stream().anyMatch(
                payment -> "COMPLETED".equals(
                        payment.getPaymentStatus()
                )
        )) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Payment status requires review"
            );
        }

        // ======================================
        // STEP 4: CREATE CANCELLATION REQUEST
        // ======================================

        CancellationRequest cancellation =
                new CancellationRequest(
                        booking,
                        reason
                );

        cancellation.setStatus("APPROVED");

        cancellation.setReviewedDate(
                LocalDateTime.now()
        );

        cancellation.setAdminNotes(
                "Automatically approved by demonstration system"
        );

        cancellation =
                cancellationRequestRepository.save(
                        cancellation
                );

        // ======================================
        // STEP 5: PROCESS SIMULATED REFUNDS
        // ======================================

        for (Payment payment : payments) {

            if (paid && "COMPLETED".equals(
                    payment.getPaymentStatus())) {

                // Prevent duplicate refunds

                if (refundRequestRepository
                        .existsByPayment_PaymentIdAndRefundStatus(
                                payment.getPaymentId(),
                                "COMPLETED"
                        )) {

                    throw new ResponseStatusException(
                            HttpStatus.CONFLICT,
                            "Refund already processed"
                    );
                }

                // Create refund request

                RefundRequest refund =
                        new RefundRequest(
                                cancellation,
                                payment,
                                payment.getAmount(),
                                reason
                        );

                refund.setRefundStatus("COMPLETED");

                refund.setProcessedDate(
                        LocalDateTime.now()
                );

                refundRequestRepository.save(refund);

                // Update payment status

                payment.setPaymentStatus("REFUNDED");

                paymentRepository.save(payment);

            } else if ("PENDING".equals(
                    payment.getPaymentStatus())) {

                // Cancel outstanding venue payment

                payment.setPaymentStatus("CANCELLED");

                paymentRepository.save(payment);
            }
        }

        // ======================================
        // STEP 6: UPDATE INVOICE STATUS
        // ======================================

        if (paid) {

            invoice.setPaymentStatus("REFUNDED");

        } else {

            invoice.setPaymentStatus("CANCELLED");
        }

        invoiceRepository.save(invoice);

        // ======================================
        // STEP 7: RELEASE RESERVED SEATS
        // ======================================

        List<SeatReservation> reservations =
                seatReservationRepository
                        .findByBooking_BookingId(bookingId);

        for (SeatReservation reservation : reservations) {

            reservation.setReservationStatus(
                    "CANCELLED"
            );
        }

        seatReservationRepository.saveAll(
                reservations
        );

        // ======================================
        // STEP 8: UPDATE BOOKING STATUS
        // ======================================

        booking.setBookingStatus("CANCELLED");

        bookingRepository.save(booking);

        // Redirect to cancellation confirmation

        return "redirect:/cancellations/confirmation/"
                + bookingId;
    }

    // ==========================================
    // STEP 9: DISPLAY CANCELLATION CONFIRMATION
    // ==========================================

    @GetMapping("/confirmation/{bookingId}")
    @Transactional(readOnly = true)
    public String showCancellationConfirmation(
            @PathVariable Long bookingId,
            HttpSession httpSession,
            Model model) {

        Booking booking = findBooking(bookingId);

        // Verify booking ownership

        bookingAccessService.verifyBookingAccess(
                booking,
                httpSession
        );

        // Verify booking cancellation status

        if (!"CANCELLED".equals(
                booking.getBookingStatus())) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Booking has not been cancelled"
            );
        }

        // Find cancellation records

        List<CancellationRequest> cancellations =
                cancellationRequestRepository
                        .findByBooking_BookingId(bookingId);

        // Find latest approved cancellation

        CancellationRequest cancellation =
                cancellations.stream()
                        .filter(request ->
                                "APPROVED".equals(
                                        request.getStatus()
                                )
                        )
                        .max(
                                Comparator.comparing(
                                        CancellationRequest::getCancellationId
                                )
                        )
                        .orElseThrow(() ->
                                new ResponseStatusException(
                                        HttpStatus.NOT_FOUND,
                                        "Cancellation record not found"
                                )
                        );

        // Find associated refunds

        List<RefundRequest> refunds =
                refundRequestRepository
                        .findByCancellationRequest_CancellationId(
                                cancellation.getCancellationId()
                        );

        // Calculate total completed refund amount

        BigDecimal totalRefund = refunds.stream()
                .filter(refund ->
                        "COMPLETED".equals(
                                refund.getRefundStatus()
                        )
                )
                .map(RefundRequest::getRefundAmount)
                .reduce(
                        BigDecimal.ZERO,
                        BigDecimal::add
                );

        // Send information to confirmation template

        model.addAttribute("booking", booking);
        model.addAttribute("cancellation", cancellation);
        model.addAttribute("refunds", refunds);
        model.addAttribute("totalRefund", totalRefund);

        model.addAttribute(
                "authenticatedBooking",
                bookingAccessService.isAuthenticated()
        );

        return "cancellation-confirmation";
    }

    // ==========================================
    // STEP 10: VALIDATE CANCELLATION ELIGIBILITY
    // ==========================================

    private void validateCancellationEligibility(
            Booking booking) {

        // Only confirmed bookings can be cancelled

        if (!"CONFIRMED".equals(
                booking.getBookingStatus())) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "This booking cannot be cancelled"
            );
        }

        // Prevent duplicate cancellations

        if (cancellationRequestRepository
                .existsByBooking_BookingIdAndStatus(
                        booking.getBookingId(),
                        "APPROVED"
                )) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Booking cannot be cancelled again"
            );
        }

        // Prevent cancellation after screening begins

        if (!booking.getEventSession()
                .getStartTime()
                .isAfter(LocalDateTime.now())) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "The screening has already started"
            );
        }
    }

    // ==========================================
    // STEP 11: VALIDATE INVOICE STATUS
    // ==========================================

    private void validateInvoiceStatus(
            Invoice invoice) {

        boolean paid =
                "PAID".equals(invoice.getPaymentStatus());

        boolean unpaid =
                "UNPAID".equals(invoice.getPaymentStatus());

        if (!paid && !unpaid) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Unsupported invoice status"
            );
        }
    }

    // ==========================================
    // STEP 12: FIND BOOKING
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
