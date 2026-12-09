
package ie.dbs.filmstudiobooking.service;

import ie.dbs.filmstudiobooking.model.EquipmentRental;
import ie.dbs.filmstudiobooking.model.Invoice;
import ie.dbs.filmstudiobooking.model.Payment;

import ie.dbs.filmstudiobooking.repository.InvoiceRepository;
import ie.dbs.filmstudiobooking.repository.PaymentRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

@Service
public class EquipmentRentalManagementPaymentService {

    private final EquipmentRentalManagementService
            managementService;

    private final InvoiceRepository invoiceRepository;
    private final PaymentRepository paymentRepository;

    public EquipmentRentalManagementPaymentService(
            EquipmentRentalManagementService managementService,
            InvoiceRepository invoiceRepository,
            PaymentRepository paymentRepository) {

        this.managementService = managementService;
        this.invoiceRepository = invoiceRepository;
        this.paymentRepository = paymentRepository;
    }

    // ==========================================
    // MANAGEMENT PAYMENT INFORMATION
    // ==========================================

    @Transactional(readOnly = true)
    public Map<String, Object> getPaymentInformation(
            Long rentalId) {

        // Verify administrator or venue owner access.

        EquipmentRental rental =
                managementService.getRental(rentalId);

        LocalDateTime now = LocalDateTime.now();

        Invoice invoice = invoiceRepository
                .findByEquipmentRental_EquipmentRentalId(
                        rentalId)
                .orElse(null);

        List<Payment> payments = invoice == null
                ? List.of()
                : paymentRepository
                .findByInvoice_InvoiceIdOrderByPaymentDateDesc(
                        invoice.getInvoiceId());

        boolean hasInvoice = invoice != null;

        String rentalStatus =
                managementService.getDisplayStatus(rental);

        String paymentStatus = hasInvoice
                ? invoice.getPaymentStatus()
                : "NOT_CREATED";

        if (paymentStatus == null) {
            paymentStatus = "UNKNOWN";
        }

        BigDecimal totalAmount = hasInvoice
                ? invoice.getTotalAmount()
                : rental.getTotalPrice();

        BigDecimal totalPaidAmount = BigDecimal.ZERO;

        BigDecimal outstandingBalance = null;

        String paymentMethodName = "Not available";

        boolean paymentRequiresReview = false;
        boolean balanceAvailable = false;

        boolean isPaid = false;
        boolean isUnpaid = false;
        boolean isRefunded = false;
        boolean isPaymentCancelled = false;

        boolean recordPaymentAvailable = false;
        boolean collectionAvailable = false;

        // ==========================================
        // COLLECTION WINDOW
        // ==========================================

        boolean withinCollectionWindow =
                "CONFIRMED".equals(rental.getRentalStatus())
                        && rental.getCollectionDate() == null
                        && rental.getReturnDate() == null
                        && rental.getStartTime() != null
                        && rental.getEndTime() != null
                        && !now.isBefore(rental.getStartTime())
                        && now.isBefore(rental.getEndTime());

        // ==========================================
        // RETURN AVAILABILITY
        // ==========================================

        boolean returnAvailable =
                "COLLECTED".equals(rental.getRentalStatus())
                        && rental.getCollectionDate() != null
                        && rental.getReturnDate() == null
                        && !now.isBefore(
                        rental.getCollectionDate());

        // ==========================================
        // MISSING INVOICE VALIDATION
        // ==========================================

        if (!hasInvoice) {

            if ("CONFIRMED".equals(rentalStatus)
                    || "COLLECTED".equals(rentalStatus)
                    || "OVERDUE".equals(rentalStatus)
                    || "COMPLETED".equals(rentalStatus)) {

                paymentRequiresReview = true;
            }

        } else {

            // ======================================
            // INVOICE RELATIONSHIP VALIDATION
            // ======================================

            boolean validInvoice =
                    invoice.getEquipmentRental() != null
                            && Objects.equals(
                            rentalId,
                            invoice.getEquipmentRental()
                                    .getEquipmentRentalId())
                            && invoice.getBooking() == null
                            && invoice.getRoomRental() == null
                            && totalAmount != null
                            && totalAmount.signum() > 0
                            && rental.getTotalPrice() != null
                            && totalAmount.compareTo(
                            rental.getTotalPrice()) == 0;

            // Current system supports one payment
            // transaction per equipment rental invoice.

            if (!validInvoice || payments.size() != 1) {

                paymentRequiresReview = true;

            } else {

                Payment payment = payments.get(0);

                // ==================================
                // PAYMENT METHOD
                // ==================================

                if (payment.getPaymentMethod() != null
                        && payment.getPaymentMethod()
                        .getName() != null) {

                    paymentMethodName =
                            payment.getPaymentMethod()
                                    .getName().trim();
                }

                boolean payAtVenue =
                        "Pay at Venue".equalsIgnoreCase(
                                paymentMethodName);

                boolean cardPayment =
                        "Debit Card".equalsIgnoreCase(
                                paymentMethodName)
                                || "Credit Card".equalsIgnoreCase(
                                paymentMethodName);

                boolean supportedPaymentMethod =
                        payAtVenue || cardPayment;

                // ==================================
                // PAYMENT RECORD VALIDATION
                // ==================================

                boolean validPayment =
                        payment.getInvoice() != null
                                && Objects.equals(
                                invoice.getInvoiceId(),
                                payment.getInvoice()
                                        .getInvoiceId())
                                && payment.getAmount() != null
                                && payment.getAmount().signum() > 0
                                && payment.getAmount().compareTo(
                                totalAmount) == 0
                                && payment.getTransactionReference()
                                != null
                                && !payment.getTransactionReference()
                                .isBlank()
                                && supportedPaymentMethod;

                if (!validPayment) {

                    paymentRequiresReview = true;

                } else {

                    String transactionStatus =
                            payment.getPaymentStatus();

                    boolean activeRental =
                            "CONFIRMED".equals(rentalStatus)
                                    || "COLLECTED".equals(rentalStatus)
                                    || "OVERDUE".equals(rentalStatus)
                                    || "COMPLETED".equals(rentalStatus);

                    // ==============================
                    // PAID INVOICE
                    // ==============================

                    if ("PAID".equals(paymentStatus)
                            && "COMPLETED".equals(
                            transactionStatus)
                            && activeRental) {

                        isPaid = true;

                        totalPaidAmount =
                                payment.getAmount();

                        outstandingBalance =
                                BigDecimal.ZERO;

                        balanceAvailable = true;

                        collectionAvailable =
                                withinCollectionWindow;

                        // ==============================
                        // UNPAID INVOICE
                        // ==============================

                    } else if ("UNPAID".equals(paymentStatus)
                            && "PENDING".equals(
                            transactionStatus)
                            && payAtVenue
                            && "CONFIRMED".equals(rentalStatus)) {

                        isUnpaid = true;

                        totalPaidAmount =
                                BigDecimal.ZERO;

                        outstandingBalance =
                                totalAmount;

                        balanceAvailable = true;

                        recordPaymentAvailable =
                                withinCollectionWindow;

                        // ==============================
                        // REFUNDED INVOICE
                        // ==============================

                    } else if ("REFUNDED".equals(paymentStatus)
                            && "REFUNDED".equals(
                            transactionStatus)
                            && "CANCELLED".equals(rentalStatus)) {

                        isRefunded = true;

                        // Original payment amount,
                        // before the recorded refund.

                        totalPaidAmount =
                                payment.getAmount();

                        // Refund records require separate
                        // verification before showing a
                        // verified financial balance.

                        balanceAvailable = false;

                        // ==============================
                        // CANCELLED PAYMENT
                        // ==============================

                    } else if ("CANCELLED".equals(paymentStatus)
                            && "CANCELLED".equals(
                            transactionStatus)
                            && payAtVenue
                            && "CANCELLED".equals(rentalStatus)) {

                        isPaymentCancelled = true;

                        totalPaidAmount =
                                BigDecimal.ZERO;

                        outstandingBalance =
                                BigDecimal.ZERO;

                        balanceAvailable = true;

                    } else {

                        paymentRequiresReview = true;
                    }
                }
            }
        }

        // ==========================================
        // DISABLE UNSAFE FINANCIAL ACTIONS
        // ==========================================

        if (paymentRequiresReview) {

            recordPaymentAvailable = false;
            collectionAvailable = false;
            balanceAvailable = false;
            outstandingBalance = null;
        }

        // Physical return must remain possible
        // even when financial records require review.

        // ==========================================
        // PREPARE FRONTEND MODEL ATTRIBUTES
        // ==========================================

        Map<String, Object> information =
                new LinkedHashMap<>();

        information.put("invoice", invoice);

        information.put("hasInvoice", hasInvoice);

        information.put("payments", payments);

        information.put("paymentStatus", paymentStatus);

        information.put(
                "paymentMethodName",
                paymentMethodName);

        information.put("totalAmount", totalAmount);

        information.put(
                "totalPaidAmount",
                totalPaidAmount);

        information.put(
                "outstandingBalance",
                outstandingBalance);

        information.put(
                "balanceAvailable",
                balanceAvailable);

        information.put("isPaid", isPaid);

        information.put("isUnpaid", isUnpaid);

        information.put("isRefunded", isRefunded);

        information.put(
                "isPaymentCancelled",
                isPaymentCancelled);

        information.put(
                "paymentRequiresReview",
                paymentRequiresReview);

        information.put(
                "recordPaymentAvailable",
                recordPaymentAvailable);

        information.put(
                "collectionAvailable",
                collectionAvailable);

        information.put(
                "returnAvailable",
                returnAvailable);

        information.put(
                "withinCollectionWindow",
                withinCollectionWindow);

        information.put(
                "isOverdue",
                "OVERDUE".equals(rentalStatus));

        return information;
    }
}
