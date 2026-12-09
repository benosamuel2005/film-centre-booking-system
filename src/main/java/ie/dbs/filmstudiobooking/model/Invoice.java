
package ie.dbs.filmstudiobooking.model;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "invoices")
public class Invoice {

    // ==========================================
    // PRIMARY KEY
    // ==========================================

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "invoice_id")
    private Long invoiceId;

    // ==========================================
    // CINEMA BOOKING RELATIONSHIP
    // ==========================================

    @OneToOne
    @JoinColumn(
            name = "booking_id",
            nullable = true,
            unique = true
    )
    private Booking booking;

    // ==========================================
    // STUDIO RENTAL RELATIONSHIP
    // ==========================================

    @OneToOne
    @JoinColumn(
            name = "rental_id",
            nullable = true,
            unique = true
    )
    private RoomRental roomRental;

    // ==========================================
    // EQUIPMENT RENTAL RELATIONSHIP
    // ==========================================

    @OneToOne
    @JoinColumn(
            name = "equipment_rental_id",
            nullable = true,
            unique = true
    )
    private EquipmentRental equipmentRental;

    // ==========================================
    // MEMBERSHIP SUBSCRIPTION RELATIONSHIP
    // ==========================================

    @OneToOne
    @JoinColumn(
            name = "subscription_id",
            nullable = true,
            unique = true
    )
    private Subscription subscription;

    // ==========================================
    // INVOICE INFORMATION
    // ==========================================

    @Column(name = "invoice_date", nullable = false)
    private LocalDateTime invoiceDate =
            LocalDateTime.now();

    @Column(
            name = "total_amount",
            nullable = false,
            precision = 10,
            scale = 2
    )
    private BigDecimal totalAmount;

    @Column(name = "payment_status", nullable = false)
    private String paymentStatus = "UNPAID";

    // ==========================================
    // DEFAULT CONSTRUCTOR
    // ==========================================

    public Invoice() {
    }

    // ==========================================
    // CINEMA BOOKING CONSTRUCTOR
    // ==========================================

    public Invoice(
            Booking booking,
            BigDecimal totalAmount) {

        this.booking = booking;
        this.totalAmount = totalAmount;
    }

    // ==========================================
    // STUDIO RENTAL CONSTRUCTOR
    // ==========================================

    public Invoice(
            RoomRental roomRental,
            BigDecimal totalAmount) {

        this.roomRental = roomRental;
        this.totalAmount = totalAmount;
    }

    // ==========================================
    // EQUIPMENT RENTAL CONSTRUCTOR
    // ==========================================

    public Invoice(
            EquipmentRental equipmentRental,
            BigDecimal totalAmount) {

        this.equipmentRental = equipmentRental;
        this.totalAmount = totalAmount;
    }

    // ==========================================
    // MEMBERSHIP SUBSCRIPTION CONSTRUCTOR
    // ==========================================

    public Invoice(
            Subscription subscription,
            BigDecimal totalAmount) {

        this.subscription = subscription;
        this.totalAmount = totalAmount;
    }

    // ==========================================
    // SERVICE RELATIONSHIP COUNT
    // ==========================================

    @Transient
    private int getReservationCount() {

        int count = 0;

        if (booking != null) {
            count++;
        }

        if (roomRental != null) {
            count++;
        }

        if (equipmentRental != null) {
            count++;
        }

        if (subscription != null) {
            count++;
        }

        return count;
    }

    // ==========================================
    // INVOICE VALIDATION
    // ==========================================

    @PrePersist
    @PreUpdate
    public void validateInvoice() {

        // An invoice must belong to exactly
        // one of the four supported service types.

        if (getReservationCount() != 1) {

            throw new IllegalStateException(
                    "An invoice must belong to exactly "
                            + "one cinema booking, studio rental, "
                            + "equipment rental or membership subscription."
            );
        }

        // Validate invoice amount.

        if (totalAmount == null
                || totalAmount.signum() <= 0) {

            throw new IllegalStateException(
                    "Invoice amount must be greater than zero."
            );
        }

        // Validate supported monetary precision.

        if (totalAmount.compareTo(
                new BigDecimal("99999999.99")) > 0

                || totalAmount
                .stripTrailingZeros().scale() > 2) {

            throw new IllegalStateException(
                    "Invoice amount exceeds "
                            + "the supported monetary precision."
            );
        }

        // Validate membership invoice information.

        if (subscription != null) {

            if (!subscription.hasPurchaseSnapshot()) {

                throw new IllegalStateException(
                        "Complete membership purchase "
                                + "information is required."
                );
            }

            BigDecimal subscriptionPrice =
                    subscription.getSubscriptionPrice();

            if (subscriptionPrice == null
                    || subscriptionPrice.signum() <= 0) {

                throw new IllegalStateException(
                        "A valid membership subscription "
                                + "price is required."
                );
            }

            if (totalAmount.compareTo(
                    subscriptionPrice) != 0) {

                throw new IllegalStateException(
                        "Invoice amount must match "
                                + "the purchased membership price."
                );
            }
        }

        // Default invoice date.

        if (invoiceDate == null) {

            invoiceDate = LocalDateTime.now();
        }

        // Default payment status.

        if (paymentStatus == null
                || paymentStatus.isBlank()) {

            paymentStatus = "UNPAID";
        }
    }

    // ==========================================
    // INVOICE TYPE
    // ==========================================

    @Transient
    public String getInvoiceType() {

        if (getReservationCount() != 1) {
            return "UNKNOWN";
        }

        if (booking != null) {
            return "CINEMA_BOOKING";
        }

        if (roomRental != null) {
            return "STUDIO_RENTAL";
        }

        if (equipmentRental != null) {
            return "EQUIPMENT_RENTAL";
        }

        if (subscription != null) {
            return "MEMBERSHIP_SUBSCRIPTION";
        }

        return "UNKNOWN";
    }

    // ==========================================
    // INVOICE TYPE CHECKS
    // ==========================================

    @Transient
    public boolean isCinemaBookingInvoice() {

        return booking != null

                && roomRental == null

                && equipmentRental == null

                && subscription == null;
    }

    @Transient
    public boolean isStudioRentalInvoice() {

        return roomRental != null

                && booking == null

                && equipmentRental == null

                && subscription == null;
    }

    @Transient
    public boolean isEquipmentRentalInvoice() {

        return equipmentRental != null

                && booking == null

                && roomRental == null

                && subscription == null;
    }

    @Transient
    public boolean isMembershipSubscriptionInvoice() {

        return subscription != null

                && booking == null

                && roomRental == null

                && equipmentRental == null;
    }

    // ==========================================
    // MEMBERSHIP TYPE CHECKS
    // ==========================================

    @Transient
    public boolean isPlatformMembershipInvoice() {

        return isMembershipSubscriptionInvoice()

                && subscription.isPlatformMembership();
    }

    @Transient
    public boolean isVenueMembershipInvoice() {

        return isMembershipSubscriptionInvoice()

                && subscription.isVenueMembership();
    }

    // ==========================================
    // GETTERS AND SETTERS
    // ==========================================

    public Long getInvoiceId() {
        return invoiceId;
    }

    public void setInvoiceId(Long invoiceId) {
        this.invoiceId = invoiceId;
    }

    public Booking getBooking() {
        return booking;
    }

    public void setBooking(Booking booking) {
        this.booking = booking;
    }

    public RoomRental getRoomRental() {
        return roomRental;
    }

    public void setRoomRental(RoomRental roomRental) {
        this.roomRental = roomRental;
    }

    public EquipmentRental getEquipmentRental() {
        return equipmentRental;
    }

    public void setEquipmentRental(
            EquipmentRental equipmentRental) {

        this.equipmentRental = equipmentRental;
    }

    public Subscription getSubscription() {
        return subscription;
    }

    public void setSubscription(
            Subscription subscription) {

        this.subscription = subscription;
    }

    public LocalDateTime getInvoiceDate() {
        return invoiceDate;
    }

    public void setInvoiceDate(
            LocalDateTime invoiceDate) {

        this.invoiceDate = invoiceDate;
    }

    public BigDecimal getTotalAmount() {
        return totalAmount;
    }

    public void setTotalAmount(
            BigDecimal totalAmount) {

        this.totalAmount = totalAmount;
    }

    public String getPaymentStatus() {
        return paymentStatus;
    }

    public void setPaymentStatus(
            String paymentStatus) {

        this.paymentStatus = paymentStatus;
    }
}
