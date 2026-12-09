package ie.dbs.filmstudiobooking;

import ie.dbs.filmstudiobooking.model.Invoice;
import ie.dbs.filmstudiobooking.model.Payment;
import ie.dbs.filmstudiobooking.model.PaymentMethod;
import ie.dbs.filmstudiobooking.model.RoomRental;

import ie.dbs.filmstudiobooking.repository.CancellationRequestRepository;

import ie.dbs.filmstudiobooking.service.StudioRentalPaymentService;
import ie.dbs.filmstudiobooking.service.StudioRentalCancellationService;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestMapping;

import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Controller
@RequestMapping("/studio-rentals")
public class StudioRentalPaymentController {

    private final StudioRentalPaymentService paymentService;

    private final StudioRentalCancellationService
            cancellationService;

    private final CancellationRequestRepository
            cancellationRequestRepository;

    // ==========================================
    // CONSTRUCTOR
    // ==========================================

    public StudioRentalPaymentController(
            StudioRentalPaymentService paymentService,
            StudioRentalCancellationService cancellationService,
            CancellationRequestRepository cancellationRequestRepository) {

        this.paymentService = paymentService;

        this.cancellationService = cancellationService;

        this.cancellationRequestRepository =
                cancellationRequestRepository;
    }

    // ==========================================
    // DISPLAY PAYMENT PAGE
    // ==========================================

    @GetMapping("/payment/{rentalId}")
    public String showPaymentPage(
            @PathVariable Long rentalId,
            Model model,
            RedirectAttributes redirectAttributes) {

        // Retrieve rental and verify customer ownership.

        RoomRental rental =
                paymentService.getCustomerRental(rentalId);

        // Check whether an invoice already exists.

        Optional<Invoice> existingInvoice =
                paymentService.findRentalInvoice(rentalId);

        if (existingInvoice.isPresent()) {

            return "redirect:/studio-rentals/invoice/"
                    + rentalId;
        }

        // Validate payment availability.

        if (!paymentService.isPaymentAvailable(rental)) {

            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    "This reservation is no longer available for payment."
            );

            return "redirect:/studio-rentals/reservation/"
                    + rentalId;
        }

        // Retrieve active payment methods.

        List<PaymentMethod> paymentMethods =
                paymentService.getAvailablePaymentMethods();

        if (paymentMethods.isEmpty()) {

            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    "No payment methods are currently available."
            );

            return "redirect:/studio-rentals/reservation/"
                    + rentalId;
        }

        // ======================================
        // PAYMENT PAGE INFORMATION
        // ======================================

        model.addAttribute("rental", rental);

        model.addAttribute("room", rental.getRoom());

        model.addAttribute(
                "studio",
                rental.getRoom().getStudio()
        );

        model.addAttribute(
                "venue",
                rental.getRoom().getVenue()
        );

        model.addAttribute(
                "customer",
                rental.getCustomer()
        );

        model.addAttribute(
                "paymentMethods",
                paymentMethods
        );

        model.addAttribute(
                "totalAmount",
                rental.getTotalPrice()
        );

        model.addAttribute(
                "expiryTime",
                rental.getExpiryTime()
        );

        model.addAttribute(
                "paymentAvailable",
                true
        );

        return "studio-rental-payment";
    }

    // ==========================================
    // PROCESS PAYMENT
    // ==========================================

    @PostMapping("/payment/process")
    public String processPayment(
            @RequestParam Long rentalId,
            @RequestParam Long paymentMethodId,
            RedirectAttributes redirectAttributes) {

        try {

            Invoice invoice =
                    paymentService.processPayment(
                            rentalId,
                            paymentMethodId
                    );

            // Display appropriate confirmation message.

            String paymentStatus =
                    invoice.getPaymentStatus();

            if ("PAID".equals(paymentStatus)) {

                redirectAttributes.addFlashAttribute(
                        "successMessage",
                        "Simulated payment completed successfully. "
                                + "Your studio reservation is confirmed."
                );

            } else if ("UNPAID".equals(paymentStatus)) {

                redirectAttributes.addFlashAttribute(
                        "successMessage",
                        "Your studio reservation is confirmed. "
                                + "Payment is due at the venue."
                );

            } else if ("REFUNDED".equals(paymentStatus)) {

                redirectAttributes.addFlashAttribute(
                        "errorMessage",
                        "This reservation has already been refunded."
                );

            } else if ("CANCELLED".equals(paymentStatus)) {

                redirectAttributes.addFlashAttribute(
                        "errorMessage",
                        "The payment for this reservation has been cancelled."
                );

            } else {

                redirectAttributes.addFlashAttribute(
                        "errorMessage",
                        "Please review the current invoice status."
                );
            }

            return "redirect:/studio-rentals/invoice/"
                    + rentalId;

        } catch (ResponseStatusException exception) {

            // Do not redirect unauthorised customers.

            if (exception.getStatusCode()
                    .equals(HttpStatus.FORBIDDEN)

                    || exception.getStatusCode()
                    .equals(HttpStatus.UNAUTHORIZED)

                    || exception.getStatusCode()
                    .equals(HttpStatus.NOT_FOUND)) {

                throw exception;
            }

            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    exception.getReason() != null
                            ? exception.getReason()
                            : "Unable to process payment."
            );

            // Return to the reservation if checkout is unavailable.

            RoomRental rental =
                    paymentService.getCustomerRental(rentalId);

            if (!paymentService.isPaymentAvailable(rental)) {

                return "redirect:/studio-rentals/reservation/"
                        + rentalId;
            }

            return "redirect:/studio-rentals/payment/"
                    + rentalId;
        }
    }

    // ==========================================
    // DISPLAY STUDIO RENTAL INVOICE
    // ==========================================

    @GetMapping("/invoice/{rentalId}")
    public String showInvoice(
            @PathVariable Long rentalId,
            Model model) {

        // Verify customer ownership.

        RoomRental rental =
                paymentService.getCustomerRental(rentalId);

        // Retrieve invoice and payment records.

        Invoice invoice =
                paymentService.getRentalInvoice(rentalId);

        List<Payment> payments =
                paymentService.getRentalPayments(rentalId);

        // ======================================
        // PAYMENT AND RESERVATION STATUS
        // ======================================

        String paymentStatus =
                invoice.getPaymentStatus();

        boolean isPaid =
                "PAID".equals(paymentStatus);

        boolean isUnpaid =
                "UNPAID".equals(paymentStatus);

        boolean isRefunded =
                "REFUNDED".equals(paymentStatus);

        boolean isPaymentCancelled =
                "CANCELLED".equals(paymentStatus);

        boolean isCancelled =
                "CANCELLED".equals(rental.getStatus());

        boolean isCompleted =
                "COMPLETED".equals(rental.getStatus());

        boolean isConfirmed =
                "CONFIRMED".equals(rental.getStatus());

        // ======================================
        // CANCELLATION ELIGIBILITY
        // ======================================

        boolean cancellationEligible =

                isConfirmed

                        && (isPaid || isUnpaid)

                        && cancellationService
                        .isCancellationEligible(rentalId);

        // ======================================
        // APPROVED CANCELLATION RECORD
        // ======================================

        boolean cancellationAvailable =

                isCancelled

                        && cancellationRequestRepository
                        .existsByRoomRental_RentalIdAndStatus(
                                rentalId,
                                "APPROVED"
                        );

        // ======================================
        // CANCELLATION DEADLINE
        // ======================================

        LocalDateTime cancellationDeadline =
                rental.getStartTime();

        // ======================================
        // INVOICE PAGE INFORMATION
        // ======================================

        model.addAttribute("rental", rental);

        model.addAttribute("invoice", invoice);

        model.addAttribute("payments", payments);

        model.addAttribute("room", rental.getRoom());

        model.addAttribute(
                "studio",
                rental.getRoom().getStudio()
        );

        model.addAttribute(
                "venue",
                rental.getRoom().getVenue()
        );

        model.addAttribute(
                "customer",
                rental.getCustomer()
        );

        model.addAttribute(
                "totalAmount",
                invoice.getTotalAmount()
        );

        // ======================================
        // PAYMENT STATUS ATTRIBUTES
        // ======================================

        model.addAttribute(
                "paymentStatus",
                paymentStatus
        );

        model.addAttribute("isPaid", isPaid);

        model.addAttribute("isUnpaid", isUnpaid);

        model.addAttribute("isRefunded", isRefunded);

        model.addAttribute(
                "isPaymentCancelled",
                isPaymentCancelled
        );

        // ======================================
        // RESERVATION STATUS ATTRIBUTES
        // ======================================

        model.addAttribute(
                "isCancelled",
                isCancelled
        );

        model.addAttribute(
                "isCompleted",
                isCompleted
        );

        model.addAttribute(
                "isConfirmed",
                isConfirmed
        );

        // ======================================
        // CANCELLATION MODEL ATTRIBUTES
        // ======================================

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
                "cancellationDeadline",
                cancellationDeadline
        );

        model.addAttribute(
                "currentTime",
                LocalDateTime.now()
        );

        return "studio-rental-invoice";
    }
}