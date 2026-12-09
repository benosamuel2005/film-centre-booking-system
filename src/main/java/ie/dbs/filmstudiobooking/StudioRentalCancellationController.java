package ie.dbs.filmstudiobooking;

import ie.dbs.filmstudiobooking.model.CancellationRequest;
import ie.dbs.filmstudiobooking.model.Invoice;
import ie.dbs.filmstudiobooking.model.RefundRequest;
import ie.dbs.filmstudiobooking.model.RoomRental;

import ie.dbs.filmstudiobooking.service.StudioRentalCancellationService;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

@Controller
@RequestMapping("/studio-rentals/cancellation")
public class StudioRentalCancellationController {

    private final StudioRentalCancellationService
            cancellationService;

    public StudioRentalCancellationController(
            StudioRentalCancellationService cancellationService) {

        this.cancellationService = cancellationService;
    }

    // ==========================================
    // DISPLAY CANCELLATION PAGE
    // ==========================================

    @GetMapping("/{rentalId}")
    public String showCancellationPage(
            @PathVariable Long rentalId,
            Model model,
            RedirectAttributes redirectAttributes) {

        RoomRental rental =
                cancellationService.getCustomerRental(
                        rentalId
                );

        // Redirect previously cancelled rentals
        // to their cancellation confirmation.

        if ("CANCELLED".equals(rental.getStatus())) {

            return "redirect:/studio-rentals/cancellation/"
                    + "confirmation/" + rentalId;
        }

        try {

            boolean cancellationEligible =
                    cancellationService
                            .isCancellationEligible(rentalId);

            if (!cancellationEligible) {

                redirectAttributes.addFlashAttribute(
                        "errorMessage",
                        "This reservation is not eligible "
                                + "for cancellation."
                );

                return "redirect:/studio-rentals/reservation/"
                        + rentalId;
            }

            Optional<Invoice> invoiceOptional =
                    cancellationService
                            .findRentalInvoice(rentalId);

            Invoice invoice =
                    invoiceOptional.orElse(null);

            BigDecimal refundAmount =
                    cancellationService
                            .calculateRefundAmount(rentalId);

            String paymentStatus = invoice != null
                    ? invoice.getPaymentStatus()
                    : "NOT_CREATED";

            boolean isPaid =
                    "PAID".equals(paymentStatus);

            boolean isUnpaid =
                    "UNPAID".equals(paymentStatus);

            boolean isPending =
                    "PENDING".equals(rental.getStatus());

            BigDecimal outstandingBalance =
                    isUnpaid && invoice != null
                            ? invoice.getTotalAmount()
                            : BigDecimal.ZERO;

            // Reservation information.

            model.addAttribute("rental", rental);

            model.addAttribute(
                    "room",
                    rental.getRoom()
            );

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

            // Payment information.

            model.addAttribute("invoice", invoice);

            model.addAttribute(
                    "hasInvoice",
                    invoice != null
            );

            model.addAttribute(
                    "paymentStatus",
                    paymentStatus
            );

            model.addAttribute(
                    "totalAmount",
                    invoice != null
                            ? invoice.getTotalAmount()
                            : rental.getTotalPrice()
            );

            model.addAttribute(
                    "refundAmount",
                    refundAmount
            );

            model.addAttribute(
                    "outstandingBalance",
                    outstandingBalance
            );

            // Cancellation information.

            model.addAttribute("isPaid", isPaid);

            model.addAttribute("isUnpaid", isUnpaid);

            model.addAttribute("isPending", isPending);

            model.addAttribute(
                    "cancellationEligible",
                    true
            );

            model.addAttribute(
                    "refundAvailable",
                    refundAmount.compareTo(
                            BigDecimal.ZERO
                    ) > 0
            );

            return "studio-rental-cancellation";

        } catch (ResponseStatusException exception) {

            if (isAccessError(exception)) {

                throw exception;
            }

            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    exception.getReason() != null
                            ? exception.getReason()
                            : "Unable to load cancellation details."
            );

            return "redirect:/studio-rentals/reservation/"
                    + rentalId;
        }
    }

    // ==========================================
    // PROCESS CANCELLATION
    // ==========================================

    @PostMapping("/process")
    public String processCancellation(
            @RequestParam Long rentalId,
            @RequestParam String reason,
            RedirectAttributes redirectAttributes) {

        try {

            cancellationService.cancelRental(
                    rentalId,
                    reason
            );

            redirectAttributes.addFlashAttribute(
                    "successMessage",
                    "Your studio reservation has been "
                            + "successfully cancelled."
            );

            return "redirect:/studio-rentals/cancellation/"
                    + "confirmation/" + rentalId;

        } catch (ResponseStatusException exception) {

            // Do not redirect authentication,
            // ownership or missing-resource errors.

            if (isAccessError(exception)) {

                throw exception;
            }

            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    exception.getReason() != null
                            ? exception.getReason()
                            : "Unable to cancel this reservation."
            );

            // Return to the reservation if its
            // cancellation eligibility has changed.

            if (!cancellationService
                    .isCancellationEligible(rentalId)) {

                return "redirect:/studio-rentals/reservation/"
                        + rentalId;
            }

            return "redirect:/studio-rentals/cancellation/"
                    + rentalId;
        }
    }

    // ==========================================
    // CANCELLATION CONFIRMATION PAGE
    // ==========================================

    @GetMapping("/confirmation/{rentalId}")
    public String showCancellationConfirmation(
            @PathVariable Long rentalId,
            Model model) {

        RoomRental rental =
                cancellationService
                        .getCustomerRental(rentalId);

        CancellationRequest cancellation =
                cancellationService
                        .getRentalCancellation(rentalId);

        List<RefundRequest> refunds =
                cancellationService
                        .getRentalRefunds(rentalId);

        BigDecimal totalRefundAmount =
                cancellationService
                        .getTotalRefundAmount(rentalId);

        Optional<Invoice> invoiceOptional =
                cancellationService
                        .findRentalInvoice(rentalId);

        Invoice invoice =
                invoiceOptional.orElse(null);

        String paymentStatus = invoice != null
                ? invoice.getPaymentStatus()
                : "NOT_CREATED";

        boolean isRefunded =
                "REFUNDED".equals(paymentStatus);

        boolean isPaymentCancelled =
                "CANCELLED".equals(paymentStatus);

        // Reservation details.

        model.addAttribute("rental", rental);

        model.addAttribute(
                "room",
                rental.getRoom()
        );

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

        // Cancellation details.

        model.addAttribute(
                "cancellation",
                cancellation
        );

        model.addAttribute(
                "cancellationReason",
                cancellation.getReason()
        );

        model.addAttribute(
                "cancellationDate",
                cancellation.getReviewedDate()
        );

        // Invoice details.

        model.addAttribute("invoice", invoice);

        model.addAttribute(
                "hasInvoice",
                invoice != null
        );

        model.addAttribute(
                "paymentStatus",
                paymentStatus
        );

        model.addAttribute(
                "totalAmount",
                invoice != null
                        ? invoice.getTotalAmount()
                        : rental.getTotalPrice()
        );

        // Refund details.

        model.addAttribute("refunds", refunds);

        model.addAttribute(
                "totalRefundAmount",
                totalRefundAmount
        );

        model.addAttribute(
                "hasRefund",
                !refunds.isEmpty()
        );

        model.addAttribute(
                "isRefunded",
                isRefunded
        );

        model.addAttribute(
                "isPaymentCancelled",
                isPaymentCancelled
        );

        model.addAttribute(
                "noPaymentRequired",
                invoice == null
        );

        return "studio-rental-cancellation-confirmation";
    }

    // ==========================================
    // SECURITY ERROR CHECK
    // ==========================================

    private boolean isAccessError(
            ResponseStatusException exception) {

        int status =
                exception.getStatusCode().value();

        return status == HttpStatus.UNAUTHORIZED.value()
                || status == HttpStatus.FORBIDDEN.value()
                || status == HttpStatus.NOT_FOUND.value();
    }
}