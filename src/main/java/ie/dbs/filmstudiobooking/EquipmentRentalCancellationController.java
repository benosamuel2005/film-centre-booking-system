
package ie.dbs.filmstudiobooking;

import ie.dbs.filmstudiobooking.model.CancellationRequest;
import ie.dbs.filmstudiobooking.model.EquipmentRental;
import ie.dbs.filmstudiobooking.model.Invoice;
import ie.dbs.filmstudiobooking.model.RefundRequest;

import ie.dbs.filmstudiobooking.service.EquipmentRentalCancellationService;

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
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Objects;

@Controller
@RequestMapping("/equipment-rentals/cancellation")
public class EquipmentRentalCancellationController {

    private final EquipmentRentalCancellationService
            cancellationService;

    // ==========================================
    // CONSTRUCTOR
    // ==========================================

    public EquipmentRentalCancellationController(
            EquipmentRentalCancellationService cancellationService) {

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

        // Authenticate customer and verify ownership.

        EquipmentRental rental =
                cancellationService.getCustomerRental(
                        rentalId
                );

        // Redirect previously cancelled rentals
        // to their cancellation confirmation.

        if ("CANCELLED".equals(
                rental.getRentalStatus())) {

            return "redirect:/equipment-rentals/cancellation/"
                    + "confirmation/" + rentalId;
        }

        try {

            // Check cancellation eligibility.

            boolean cancellationEligible =
                    cancellationService
                            .isCancellationEligible(rentalId);

            if (!cancellationEligible) {

                redirectAttributes.addFlashAttribute(
                        "errorMessage",
                        "This equipment reservation is not "
                                + "eligible for cancellation."
                );

                return "redirect:/equipment-rentals/reservation/"
                        + rentalId;
            }

            // ==========================================
            // GET INVOICE AND REFUND INFORMATION
            // ==========================================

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
                    "PENDING".equals(
                            rental.getRentalStatus()
                    );

            boolean isConfirmed =
                    "CONFIRMED".equals(
                            rental.getRentalStatus()
                    );

            BigDecimal outstandingBalance =
                    isUnpaid && invoice != null
                            ? invoice.getTotalAmount()
                            : BigDecimal.ZERO;

            BigDecimal totalAmount =
                    invoice != null
                            ? invoice.getTotalAmount()
                            : rental.getTotalPrice();

            // ==========================================
            // CANCELLATION DEADLINE
            // ==========================================

            LocalDateTime cancellationDeadline =
                    cancellationService
                            .getCancellationDeadline(
                                    rentalId
                            );

            LocalDateTime currentTime =
                    LocalDateTime.now();

            // Recheck eligibility before displaying
            // the cancellation form.

            if (cancellationDeadline == null
                    || !cancellationDeadline.isAfter(
                    currentTime
            )
                    || !cancellationService
                    .isCancellationEligible(
                            rentalId
                    )) {

                redirectAttributes.addFlashAttribute(
                        "errorMessage",
                        "Cancellation is no longer available "
                                + "for this reservation."
                );

                return "redirect:/equipment-rentals/reservation/"
                        + rentalId;
            }

            // ==========================================
            // RESERVATION INFORMATION
            // ==========================================

            addRentalDetails(
                    rental,
                    model
            );

            // ==========================================
            // PAYMENT INFORMATION
            // ==========================================

            model.addAttribute(
                    "invoice",
                    invoice
            );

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
                    totalAmount
            );

            model.addAttribute(
                    "refundAmount",
                    refundAmount
            );

            model.addAttribute(
                    "outstandingBalance",
                    outstandingBalance
            );

            // ==========================================
            // CANCELLATION INFORMATION
            // ==========================================

            model.addAttribute(
                    "isPaid",
                    isPaid
            );

            model.addAttribute(
                    "isUnpaid",
                    isUnpaid
            );

            model.addAttribute(
                    "isPending",
                    isPending
            );

            model.addAttribute(
                    "isConfirmed",
                    isConfirmed
            );

            model.addAttribute(
                    "cancellationEligible",
                    true
            );

            model.addAttribute(
                    "canCancel",
                    true
            );

            model.addAttribute(
                    "refundAvailable",
                    refundAmount.compareTo(
                            BigDecimal.ZERO
                    ) > 0
            );

            model.addAttribute(
                    "cancellationDeadline",
                    cancellationDeadline
            );

            model.addAttribute(
                    "currentTime",
                    currentTime
            );

            model.addAttribute(
                    "cancellationFee",
                    BigDecimal.ZERO
            );

            model.addAttribute(
                    "noPaymentRequired",
                    invoice == null
            );

            return "equipment-rental-cancellation";

        } catch (ResponseStatusException exception) {

            // Preserve authentication, ownership
            // and missing-resource errors.

            if (isAccessError(exception)) {

                throw exception;
            }

            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    exception.getReason() != null
                            ? exception.getReason()
                            : "Unable to load equipment "
                            + "cancellation details."
            );

            return "redirect:/equipment-rentals/reservation/"
                    + rentalId;
        }
    }

    // ==========================================
    // PROCESS CANCELLATION
    // ==========================================

    @PostMapping("/process")
    public String processCancellation(
            @RequestParam Long rentalId,
            @RequestParam(required = false) String reason,
            RedirectAttributes redirectAttributes) {

        try {

            // The service validates ownership,
            // eligibility, deadlines and payment records.
            //
            // All cancellation and refund changes
            // are processed within a transaction.

            cancellationService.cancelRental(
                    rentalId,
                    reason
            );

            redirectAttributes.addFlashAttribute(
                    "successMessage",
                    "Your equipment reservation has been "
                            + "successfully cancelled."
            );

            return "redirect:/equipment-rentals/cancellation/"
                    + "confirmation/" + rentalId;

        } catch (ResponseStatusException exception) {

            // Do not redirect authentication,
            // ownership or missing-resource errors.

            if (isAccessError(exception)) {

                throw exception;
            }

            // Retrieve the latest reservation state.

            EquipmentRental rental =
                    cancellationService
                            .getCustomerRental(
                                    rentalId
                            );

            // Handle repeated cancellation submissions.

            if ("CANCELLED".equals(
                    rental.getRentalStatus())) {

                redirectAttributes.addFlashAttribute(
                        "errorMessage",
                        "This equipment reservation "
                                + "is already cancelled."
                );

                return "redirect:/equipment-rentals/cancellation/"
                        + "confirmation/" + rentalId;
            }

            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    exception.getReason() != null
                            ? exception.getReason()
                            : "Unable to cancel this "
                            + "equipment reservation."
            );

            // Return to the reservation if
            // cancellation eligibility has changed.

            if (!cancellationService
                    .isCancellationEligible(rentalId)) {

                return "redirect:/equipment-rentals/reservation/"
                        + rentalId;
            }

            // Allow the customer to correct
            // an invalid cancellation reason.

            if (exception.getStatusCode().value()
                    == HttpStatus.BAD_REQUEST.value()) {

                return "redirect:/equipment-rentals/cancellation/"
                        + rentalId;
            }

            // Other conflicts may require manual review.

            return "redirect:/equipment-rentals/reservation/"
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

        // ==========================================
        // GET CUSTOMER RESERVATION
        // ==========================================

        EquipmentRental rental =
                cancellationService
                        .getCustomerRental(rentalId);

        // ==========================================
        // GET APPROVED CANCELLATION
        // ==========================================

        CancellationRequest cancellation =
                cancellationService
                        .getRentalCancellation(rentalId);

        // ==========================================
        // GET REFUND RECORDS
        // ==========================================

        List<RefundRequest> refunds =
                cancellationService
                        .getRentalRefunds(rentalId);

        BigDecimal totalRefundAmount =
                refunds.stream()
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

        // ==========================================
        // GET INVOICE INFORMATION
        // ==========================================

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

        boolean isPaid =
                "PAID".equals(paymentStatus);

        boolean isUnpaid =
                "UNPAID".equals(paymentStatus);

        BigDecimal totalAmount =
                invoice != null
                        ? invoice.getTotalAmount()
                        : rental.getTotalPrice();

        BigDecimal outstandingBalance =
                isUnpaid && invoice != null
                        ? invoice.getTotalAmount()
                        : BigDecimal.ZERO;

        boolean hasCompletedRefund =
                totalRefundAmount.compareTo(
                        BigDecimal.ZERO
                ) > 0;

        boolean refundRequiresReview =
                isRefunded
                        && (totalAmount == null
                        || totalRefundAmount.compareTo(
                        totalAmount
                ) != 0);

        boolean paymentRequiresReview =
                invoice != null
                        && !isRefunded
                        && !isPaymentCancelled;

        // ==========================================
        // RESERVATION DETAILS
        // ==========================================

        addRentalDetails(
                rental,
                model
        );

        // ==========================================
        // CANCELLATION DETAILS
        // ==========================================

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
                cancellation.getReviewedDate() != null
                        ? cancellation.getReviewedDate()
                        : cancellation.getRequestDate()
        );

        model.addAttribute(
                "cancellationStatus",
                cancellation.getStatus()
        );

        model.addAttribute(
                "isCancelled",
                true
        );

        model.addAttribute(
                "cancellationEligible",
                false
        );

        model.addAttribute(
                "canCancel",
                false
        );

        model.addAttribute(
                "cancellationFee",
                BigDecimal.ZERO
        );

        // ==========================================
        // INVOICE DETAILS
        // ==========================================

        model.addAttribute(
                "invoice",
                invoice
        );

        model.addAttribute(
                "hasInvoice",
                invoice != null
        );

        model.addAttribute(
                "invoiceAvailable",
                invoice != null
        );

        model.addAttribute(
                "paymentStatus",
                paymentStatus
        );

        model.addAttribute(
                "totalAmount",
                totalAmount
        );

        model.addAttribute(
                "outstandingBalance",
                outstandingBalance
        );

        model.addAttribute(
                "isPaid",
                isPaid
        );

        model.addAttribute(
                "isUnpaid",
                isUnpaid
        );

        // ==========================================
        // REFUND DETAILS
        // ==========================================

        model.addAttribute(
                "refunds",
                refunds
        );

        model.addAttribute(
                "totalRefundAmount",
                totalRefundAmount
        );

        model.addAttribute(
                "hasRefund",
                !refunds.isEmpty()
        );

        model.addAttribute(
                "hasCompletedRefund",
                hasCompletedRefund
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

        model.addAttribute(
                "refundRequiresReview",
                refundRequiresReview
        );

        model.addAttribute(
                "paymentRequiresReview",
                paymentRequiresReview
        );

        // ==========================================
        // BOOK AGAIN AVAILABILITY
        // ==========================================

        boolean canBookAgain =
                rental.getEquipment() != null
                        && rental.getEquipment().isRentable()
                        && rental.getEquipment()
                        .getEquipmentCategory() != null
                        && Boolean.TRUE.equals(
                        rental.getEquipment()
                                .getEquipmentCategory()
                                .getActive()
                )
                        && rental.getEquipment()
                        .getVenue() != null;

        model.addAttribute(
                "canBookAgain",
                canBookAgain
        );

        model.addAttribute(
                "currentTime",
                LocalDateTime.now()
        );

        return "equipment-rental-cancellation-confirmation";
    }

    // ==========================================
    // COMMON EQUIPMENT RENTAL DETAILS
    // ==========================================

    private void addRentalDetails(
            EquipmentRental rental,
            Model model) {

        model.addAttribute(
                "rental",
                rental
        );

        model.addAttribute(
                "equipment",
                rental.getEquipment()
        );

        model.addAttribute(
                "venue",
                rental.getEquipment().getVenue()
        );

        model.addAttribute(
                "category",
                rental.getEquipment()
                        .getEquipmentCategory()
        );

        model.addAttribute(
                "customer",
                rental.getCustomer()
        );

        model.addAttribute(
                "quantity",
                rental.getQuantity()
        );

        model.addAttribute(
                "startTime",
                rental.getStartTime()
        );

        model.addAttribute(
                "endTime",
                rental.getEndTime()
        );

        model.addAttribute(
                "rentalType",
                rental.getRentalType()
        );

        model.addAttribute(
                "rentalStatus",
                rental.getRentalStatus()
        );

        model.addAttribute(
                "totalPrice",
                rental.getTotalPrice()
        );

        model.addAttribute(
                "expiryTime",
                rental.getExpiryTime()
        );

        model.addAttribute(
                "collectionDate",
                rental.getCollectionDate()
        );

        model.addAttribute(
                "returnDate",
                rental.getReturnDate()
        );

        model.addAttribute(
                "specialRequirements",
                rental.getSpecialRequirements()
        );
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
