
package ie.dbs.filmstudiobooking;

import ie.dbs.filmstudiobooking.model.Equipment;
import ie.dbs.filmstudiobooking.model.EquipmentRental;
import ie.dbs.filmstudiobooking.model.Invoice;
import ie.dbs.filmstudiobooking.model.Payment;
import ie.dbs.filmstudiobooking.model.PaymentMethod;
import ie.dbs.filmstudiobooking.model.CancellationRequest;
import ie.dbs.filmstudiobooking.model.RefundRequest;

import ie.dbs.filmstudiobooking.service.EquipmentRentalPaymentService;
import ie.dbs.filmstudiobooking.service.EquipmentRentalCancellationService;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;

import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Objects;

@Controller
@RequestMapping("/equipment-rentals")
public class EquipmentRentalPaymentController {

    private final EquipmentRentalPaymentService
            paymentService;

    private final EquipmentRentalCancellationService
            cancellationService;

    // ==========================================
    // CONSTRUCTOR
    // ==========================================

    public EquipmentRentalPaymentController(

            EquipmentRentalPaymentService paymentService,

            EquipmentRentalCancellationService
                    cancellationService) {

        this.paymentService = paymentService;

        this.cancellationService = cancellationService;
    }

    // ==========================================
    // DISPLAY PAYMENT PAGE
    // ==========================================

    @GetMapping("/payment/{rentalId}")
    public String showPaymentPage(

            @PathVariable Long rentalId,

            Model model,

            RedirectAttributes redirectAttributes) {

        // Verify customer ownership.

        EquipmentRental rental =
                paymentService.getCustomerRental(
                        rentalId);

        // Check for an existing invoice.

        Optional<Invoice> existingInvoice =
                paymentService.findRentalInvoice(
                        rentalId);

        if (existingInvoice.isPresent()) {

            return "redirect:/equipment-rentals/invoice/"
                    + rentalId;
        }

        // Check payment availability.

        if (!paymentService.isPaymentAvailable(rental)) {

            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    "This equipment reservation is no longer "
                            + "available for payment."
            );

            return "redirect:/equipment-rentals/reservation/"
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

            return "redirect:/equipment-rentals/reservation/"
                    + rentalId;
        }

        // ==========================================
        // PAYMENT PAGE INFORMATION
        // ==========================================

        addRentalDetails(rental, model);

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

        model.addAttribute(
                "currentTime",
                LocalDateTime.now()
        );

        return "equipment-rental-payment";
    }

    // ==========================================
    // PROCESS EQUIPMENT RENTAL PAYMENT
    // ==========================================

    @PostMapping("/payment/process")
    public String processPayment(

            @RequestParam Long rentalId,

            @RequestParam(required = false)
            Long paymentMethodId,

            RedirectAttributes redirectAttributes) {

        try {

            Invoice invoice =
                    paymentService.processPayment(
                            rentalId,
                            paymentMethodId
                    );

            String paymentStatus =
                    invoice.getPaymentStatus();

            // ======================================
            // SUCCESSFUL SIMULATED CARD PAYMENT
            // ======================================

            if ("PAID".equals(paymentStatus)) {

                redirectAttributes.addFlashAttribute(
                        "successMessage",
                        "Simulated payment completed successfully. "
                                + "Your equipment reservation "
                                + "is confirmed."
                );

                // ======================================
                // PAY AT VENUE
                // ======================================

            } else if ("UNPAID".equals(paymentStatus)) {

                redirectAttributes.addFlashAttribute(
                        "successMessage",
                        "Your equipment reservation is confirmed. "
                                + "Payment is due at the venue."
                );

                // ======================================
                // REFUNDED PAYMENT
                // ======================================

            } else if ("REFUNDED".equals(paymentStatus)) {

                redirectAttributes.addFlashAttribute(
                        "errorMessage",
                        "This reservation has already been refunded."
                );

                // ======================================
                // CANCELLED PAYMENT
                // ======================================

            } else if ("CANCELLED".equals(paymentStatus)) {

                redirectAttributes.addFlashAttribute(
                        "errorMessage",
                        "The payment for this reservation "
                                + "has been cancelled."
                );

            } else {

                redirectAttributes.addFlashAttribute(
                        "errorMessage",
                        "Please review the current invoice status."
                );
            }

            return "redirect:/equipment-rentals/invoice/"
                    + rentalId;

            // ==========================================
            // HANDLE PAYMENT VALIDATION ERRORS
            // ==========================================

        } catch (IllegalArgumentException exception) {

            return handlePaymentError(
                    rentalId,
                    exception.getMessage(),
                    redirectAttributes
            );

            // ==========================================
            // HANDLE HTTP ERRORS
            // ==========================================

        } catch (ResponseStatusException exception) {

            if (exception.getStatusCode()
                    .equals(HttpStatus.FORBIDDEN)

                    || exception.getStatusCode()
                    .equals(HttpStatus.UNAUTHORIZED)

                    || exception.getStatusCode()
                    .equals(HttpStatus.NOT_FOUND)) {

                throw exception;
            }

            return handlePaymentError(
                    rentalId,
                    exception.getReason(),
                    redirectAttributes
            );
        }
    }

    // ==========================================
    // DISPLAY EQUIPMENT RENTAL INVOICE
    // ==========================================

    @GetMapping("/invoice/{rentalId}")
    public String showInvoice(

            @PathVariable Long rentalId,

            Model model) {

        // Verify customer ownership.

        EquipmentRental rental =
                paymentService.getCustomerRental(
                        rentalId);

        // Retrieve invoice.

        Invoice invoice =
                paymentService.getRentalInvoice(
                        rentalId);

        // Retrieve payment history.

        List<Payment> payments =
                paymentService.getRentalPayments(
                        rentalId);

        LocalDateTime currentTime =
                LocalDateTime.now();

        BigDecimal totalAmount =
                invoice.getTotalAmount();

        // ==========================================
        // PAYMENT STATUS
        // ==========================================

        String paymentStatus =
                invoice.getPaymentStatus() == null
                        ? "UNKNOWN"
                        : invoice.getPaymentStatus();

        boolean isPaid =
                "PAID".equals(paymentStatus);

        boolean isUnpaid =
                "UNPAID".equals(paymentStatus);

        boolean isRefunded =
                "REFUNDED".equals(paymentStatus);

        boolean isPaymentCancelled =
                "CANCELLED".equals(paymentStatus);

        // ==========================================
        // RENTAL STATUS
        // ==========================================

        String rentalStatus =
                rental.getRentalStatus();

        boolean isExpired =
                rental.isExpired();

        boolean isOverdue =
                rental.isOverdue();

        boolean isCollected =
                "COLLECTED".equals(rentalStatus);

        // Display the effective rental status.

        if (isExpired) {

            rentalStatus = "EXPIRED";

        } else if (isOverdue) {

            rentalStatus = "OVERDUE";

        } else if (rentalStatus == null) {

            rentalStatus = "UNKNOWN";
        }

        boolean isPending =
                "PENDING".equals(rentalStatus);

        boolean isConfirmed =
                "CONFIRMED".equals(rentalStatus);

        boolean isCompleted =
                "COMPLETED".equals(rentalStatus);

        boolean isCancelled =
                "CANCELLED".equals(rentalStatus);

        // ==========================================
        // CANCELLATION ELIGIBILITY
        // ==========================================

        boolean cancellationEligible = false;

        LocalDateTime cancellationDeadline =
                cancellationService
                        .getCancellationDeadline(
                                rentalId);

        if (isPending || isConfirmed) {

            cancellationEligible =
                    cancellationService
                            .isCancellationEligible(
                                    rentalId);
        }

        // Recheck the cancellation deadline.

        if (cancellationEligible

                && (cancellationDeadline == null

                || !LocalDateTime.now().isBefore(
                cancellationDeadline))) {

            cancellationEligible = false;
        }

        // ==========================================
        // CANCELLATION RECORD
        // ==========================================

        CancellationRequest cancellation = null;

        boolean cancellationAvailable = false;

        String cancellationReason = null;

        String cancellationStatus = null;

        LocalDateTime cancellationDate = null;

        // ==========================================
        // REFUND INFORMATION
        // ==========================================

        List<RefundRequest> refunds = List.of();

        BigDecimal totalRefundAmount =
                BigDecimal.ZERO;

        BigDecimal cancellationFee =
                BigDecimal.ZERO;

        if (isCancelled) {

            try {

                cancellation =
                        cancellationService
                                .getRentalCancellation(
                                        rentalId);

                cancellationAvailable =
                        cancellation != null;

            } catch (ResponseStatusException exception) {

                // Older cancelled reservations may
                // not contain a cancellation record.

                if (!exception.getStatusCode()
                        .equals(HttpStatus.NOT_FOUND)) {

                    throw exception;
                }
            }

            // Retrieve refund records only when
            // a valid cancellation record exists.

            if (cancellationAvailable) {

                cancellationReason =
                        cancellation.getReason();

                cancellationStatus =
                        cancellation.getStatus();

                cancellationDate =
                        cancellation.getReviewedDate() != null

                                ? cancellation.getReviewedDate()

                                : cancellation.getRequestDate();

                refunds =
                        cancellationService
                                .getRentalRefunds(
                                        rentalId);

                // Calculate completed refunds only.

                totalRefundAmount =
                        refunds.stream()

                                .filter(Objects::nonNull)

                                .filter(refund ->
                                        "COMPLETED".equals(
                                                refund.getRefundStatus()))

                                .map(RefundRequest::getRefundAmount)

                                .filter(Objects::nonNull)

                                .reduce(
                                        BigDecimal.ZERO,
                                        BigDecimal::add);
            }
        }

        boolean hasRefund =
                !refunds.isEmpty();

        boolean hasCompletedRefund =
                totalRefundAmount.compareTo(
                        BigDecimal.ZERO) > 0;

        // ==========================================
        // COMPLETED PAYMENT TOTAL
        // ==========================================

        BigDecimal totalPaidAmount =
                payments.stream()

                        .filter(Objects::nonNull)

                        .filter(payment ->
                                "COMPLETED".equals(
                                        payment.getPaymentStatus())

                                        || "REFUNDED".equals(
                                        payment.getPaymentStatus()))

                        .map(Payment::getAmount)

                        .filter(Objects::nonNull)

                        .reduce(
                                BigDecimal.ZERO,
                                BigDecimal::add);

        // ==========================================
        // OUTSTANDING BALANCE
        // ==========================================

        BigDecimal outstandingBalance =
                BigDecimal.ZERO;

        if (isUnpaid && totalAmount != null) {

            outstandingBalance =
                    totalAmount
                            .subtract(totalPaidAmount)
                            .max(BigDecimal.ZERO);
        }

        // ==========================================
        // REFUND CONSISTENCY VALIDATION
        // ==========================================

        boolean refundRequiresReview = false;

        if (isRefunded) {

            refundRequiresReview =
                    !isCancelled

                            || !cancellationAvailable

                            || !hasCompletedRefund

                            || totalAmount == null

                            || totalRefundAmount.compareTo(
                            totalAmount) != 0

                            || totalPaidAmount.compareTo(
                            totalRefundAmount) != 0;
        }

        // A refund should not exist against
        // an invoice that is not marked refunded.

        if (hasRefund && !isRefunded) {

            refundRequiresReview = true;
        }

        // ==========================================
        // PAYMENT CONSISTENCY VALIDATION
        // ==========================================

        boolean paymentRequiresReview =

                totalAmount == null

                        || totalAmount.signum() <= 0

                        || payments.isEmpty()

                        || (!isPaid
                        && !isUnpaid
                        && !isRefunded
                        && !isPaymentCancelled);

        // A cancelled rental must have a refunded
        // or cancelled invoice.

        if (isCancelled

                && (!cancellationAvailable

                || (!isRefunded
                && !isPaymentCancelled))) {

            paymentRequiresReview = true;
        }

        // A refunded or cancelled invoice should
        // correspond to a cancelled reservation.

        if (!isCancelled

                && (isRefunded
                || isPaymentCancelled)) {

            paymentRequiresReview = true;
        }

        // Validate expected payment record status.

        String expectedPaymentStatus = null;

        if (isPaid) {

            expectedPaymentStatus = "COMPLETED";

        } else if (isUnpaid) {

            expectedPaymentStatus = "PENDING";

        } else if (isRefunded) {

            expectedPaymentStatus = "REFUNDED";

        } else if (isPaymentCancelled) {

            expectedPaymentStatus = "CANCELLED";
        }

        BigDecimal recordedPaymentTotal =
                BigDecimal.ZERO;

        for (Payment payment : payments) {

            if (payment == null

                    || payment.getAmount() == null

                    || payment.getAmount().signum() <= 0

                    || payment.getInvoice() == null

                    || !Objects.equals(
                    payment.getInvoice().getInvoiceId(),
                    invoice.getInvoiceId())) {

                paymentRequiresReview = true;

                continue;
            }

            recordedPaymentTotal =
                    recordedPaymentTotal.add(
                            payment.getAmount());

            if (expectedPaymentStatus != null

                    && !expectedPaymentStatus.equals(
                    payment.getPaymentStatus())) {

                paymentRequiresReview = true;
            }
        }

        if (totalAmount != null

                && recordedPaymentTotal.compareTo(
                totalAmount) != 0) {

            paymentRequiresReview = true;
        }

        // ==========================================
        // BALANCE DISPLAY AVAILABILITY
        // ==========================================

        boolean balanceAvailable =
                !paymentRequiresReview
                        && !refundRequiresReview;

        // ==========================================
        // BOOK AGAIN AVAILABILITY
        // ==========================================

        Equipment equipment =
                rental.getEquipment();

        boolean equipmentRentable =
                equipment != null

                        && equipment.isRentable()

                        && equipment.getEquipmentCategory()
                        != null

                        && Boolean.TRUE.equals(
                        equipment.getEquipmentCategory()
                                .getActive())

                        && equipment.getVenue() != null;

        boolean canBookAgain =
                equipmentRentable

                        && (isCancelled
                        || isCompleted
                        || isExpired);

        // ==========================================
        // INVOICE PAGE INFORMATION
        // ==========================================

        addRentalDetails(rental, model);

        model.addAttribute(
                "invoice",
                invoice);

        model.addAttribute(
                "payments",
                payments);

        model.addAttribute(
                "totalAmount",
                totalAmount);

        model.addAttribute(
                "hasInvoice",
                true);

        model.addAttribute(
                "invoiceAvailable",
                true);

        // ==========================================
        // PAYMENT STATUS ATTRIBUTES
        // ==========================================

        model.addAttribute(
                "paymentStatus",
                paymentStatus);

        model.addAttribute(
                "isPaid",
                isPaid);

        model.addAttribute(
                "isUnpaid",
                isUnpaid);

        model.addAttribute(
                "isRefunded",
                isRefunded);

        model.addAttribute(
                "isPaymentCancelled",
                isPaymentCancelled);

        // ==========================================
        // RENTAL STATUS ATTRIBUTES
        // ==========================================

        model.addAttribute(
                "rentalStatus",
                rentalStatus);

        model.addAttribute(
                "isPending",
                isPending);

        model.addAttribute(
                "isConfirmed",
                isConfirmed);

        model.addAttribute(
                "isCollected",
                isCollected);

        model.addAttribute(
                "isCompleted",
                isCompleted);

        model.addAttribute(
                "isCancelled",
                isCancelled);

        model.addAttribute(
                "isExpired",
                isExpired);

        model.addAttribute(
                "isOverdue",
                isOverdue);

        // ==========================================
        // COLLECTION AND RETURN INFORMATION
        // ==========================================

        model.addAttribute(
                "collectionDate",
                rental.getCollectionDate());

        model.addAttribute(
                "returnDate",
                rental.getReturnDate());

        model.addAttribute(
                "expiryTime",
                rental.getExpiryTime());

        // ==========================================
        // CANCELLATION INFORMATION
        // ==========================================

        model.addAttribute(
                "cancellationEligible",
                cancellationEligible);

        model.addAttribute(
                "canCancel",
                cancellationEligible);

        model.addAttribute(
                "cancellationAvailable",
                cancellationAvailable);

        model.addAttribute(
                "cancellationDeadline",
                cancellationDeadline);

        model.addAttribute(
                "cancellation",
                cancellation);

        model.addAttribute(
                "cancellationReason",
                cancellationReason);

        model.addAttribute(
                "cancellationStatus",
                cancellationStatus);

        model.addAttribute(
                "cancellationDate",
                cancellationDate);

        model.addAttribute(
                "cancellationFee",
                cancellationFee);

        // ==========================================
        // REFUND INFORMATION
        // ==========================================

        model.addAttribute(
                "refunds",
                refunds);

        model.addAttribute(
                "hasRefund",
                hasRefund);

        model.addAttribute(
                "hasCompletedRefund",
                hasCompletedRefund);

        model.addAttribute(
                "totalRefundAmount",
                totalRefundAmount);

        model.addAttribute(
                "refundAmount",
                totalRefundAmount);

        // ==========================================
        // FINANCIAL INFORMATION
        // ==========================================

        model.addAttribute(
                "totalPaidAmount",
                totalPaidAmount);

        model.addAttribute(
                "outstandingBalance",
                outstandingBalance);

        model.addAttribute(
                "balanceAvailable",
                balanceAvailable);

        model.addAttribute(
                "refundRequiresReview",
                refundRequiresReview);

        model.addAttribute(
                "paymentRequiresReview",
                paymentRequiresReview);

        // ==========================================
        // EQUIPMENT ACTIONS
        // ==========================================

        model.addAttribute(
                "equipmentRentable",
                equipmentRentable);

        model.addAttribute(
                "canBookAgain",
                canBookAgain);

        model.addAttribute(
                "paymentAvailable",
                false);

        model.addAttribute(
                "currentTime",
                currentTime);

        return "equipment-rental-invoice";
    }

    // ==========================================
    // COMMON RENTAL INFORMATION
    // ==========================================

    private void addRentalDetails(

            EquipmentRental rental,

            Model model) {

        Equipment equipment =
                rental.getEquipment();

        model.addAttribute(
                "rental",
                rental);

        model.addAttribute(
                "equipment",
                equipment);

        model.addAttribute(
                "venue",
                equipment.getVenue());

        model.addAttribute(
                "category",
                equipment.getEquipmentCategory());

        model.addAttribute(
                "customer",
                rental.getCustomer());

        model.addAttribute(
                "quantity",
                rental.getQuantity());

        model.addAttribute(
                "startTime",
                rental.getStartTime());

        model.addAttribute(
                "endTime",
                rental.getEndTime());

        model.addAttribute(
                "rentalType",
                rental.getRentalType());

        model.addAttribute(
                "totalPrice",
                rental.getTotalPrice());

        model.addAttribute(
                "specialRequirements",
                rental.getSpecialRequirements());
    }

    // ==========================================
    // HANDLE PAYMENT ERRORS
    // ==========================================

    private String handlePaymentError(

            Long rentalId,

            String message,

            RedirectAttributes redirectAttributes) {

        // Recheck customer ownership.

        EquipmentRental rental =
                paymentService.getCustomerRental(
                        rentalId);

        redirectAttributes.addFlashAttribute(
                "errorMessage",

                message != null && !message.isBlank()

                        ? message

                        : "Unable to process payment."
        );

        // Redirect to an existing invoice.

        if (paymentService.findRentalInvoice(rentalId)
                .isPresent()) {

            return "redirect:/equipment-rentals/invoice/"
                    + rentalId;
        }

        // Return to reservation if payment expired.

        if (!paymentService.isPaymentAvailable(rental)) {

            return "redirect:/equipment-rentals/reservation/"
                    + rentalId;
        }

        // Otherwise allow the customer to try again.

        return "redirect:/equipment-rentals/payment/"
                + rentalId;
    }
}
