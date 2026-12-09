package ie.dbs.filmstudiobooking.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.math.BigDecimal;

@Entity
@Table(name = "bookings")
public class Booking {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "booking_id")
    private Long bookingId;

    @ManyToOne
    @JoinColumn(name = "customer_id", nullable = false)
    private Customer customer;

    @ManyToOne
    @JoinColumn(name = "session_id", nullable = false)
    private EventSession eventSession;

    @Column(name = "booking_date", nullable = false)
    private LocalDateTime bookingDate =
            LocalDateTime.now();

    @Column(name = "number_of_tickets", nullable = false)
    private Integer numberOfTickets;

    // ==========================================
    // BOOKING PRICE AND MEMBERSHIP DISCOUNT
    // ==========================================

    @Column(name = "original_amount",
            precision = 10, scale = 2)
    private BigDecimal originalAmount;

    @Column(name = "discount_percentage",
            precision = 5, scale = 2)
    private BigDecimal discountPercentage =
            new BigDecimal("0.00");

    @Column(name = "discount_amount",
            precision = 10, scale = 2)
    private BigDecimal discountAmount =
            new BigDecimal("0.00");

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "membership_subscription_id")
    private Subscription membershipSubscription;

    @Column(name = "total_amount", nullable = false,
            precision = 10, scale = 2)
    private BigDecimal totalAmount;

    @Column(name = "booking_status", nullable = false)
    private String bookingStatus = "PENDING";

    @Column(name = "expiry_time")
    private LocalDateTime expiryTime;

    // ==========================================
    // CONSTRUCTORS
    // ==========================================

    public Booking() {
    }

    public Booking(Customer customer,
                   EventSession eventSession,
                   Integer numberOfTickets,
                   BigDecimal totalAmount) {

        this.customer = customer;
        this.eventSession = eventSession;
        this.numberOfTickets = numberOfTickets;

        this.originalAmount = totalAmount;
        this.totalAmount = totalAmount;

        this.discountPercentage =
                new BigDecimal("0.00");

        this.discountAmount =
                new BigDecimal("0.00");

        this.expiryTime =
                this.bookingDate.plusMinutes(15);
    }

    // ==========================================
    // INITIALISE BOOKING
    // ==========================================

    @PrePersist
    public void initialiseExpiryTime() {

        if (bookingDate == null) {
            bookingDate = LocalDateTime.now();
        }

        if (expiryTime == null &&
                "PENDING".equals(bookingStatus)) {

            expiryTime =
                    bookingDate.plusMinutes(15);
        }

        if (originalAmount == null) {
            originalAmount = totalAmount;
        }

        if (discountPercentage == null) {
            discountPercentage =
                    new BigDecimal("0.00");
        }

        if (discountAmount == null) {
            discountAmount =
                    new BigDecimal("0.00");
        }
    }

    // ==========================================
    // BOOKING ID
    // ==========================================

    public Long getBookingId() {
        return bookingId;
    }

    public void setBookingId(Long bookingId) {
        this.bookingId = bookingId;
    }

    // ==========================================
    // CUSTOMER
    // ==========================================

    public Customer getCustomer() {
        return customer;
    }

    public void setCustomer(Customer customer) {
        this.customer = customer;
    }

    // ==========================================
    // EVENT SESSION
    // ==========================================

    public EventSession getEventSession() {
        return eventSession;
    }

    public void setEventSession(
            EventSession eventSession) {

        this.eventSession = eventSession;
    }

    // ==========================================
    // BOOKING DATE
    // ==========================================

    public LocalDateTime getBookingDate() {
        return bookingDate;
    }

    public void setBookingDate(
            LocalDateTime bookingDate) {

        this.bookingDate = bookingDate;
    }

    // ==========================================
    // NUMBER OF TICKETS
    // ==========================================

    public Integer getNumberOfTickets() {
        return numberOfTickets;
    }

    public void setNumberOfTickets(
            Integer numberOfTickets) {

        this.numberOfTickets = numberOfTickets;
    }

    // ==========================================
    // ORIGINAL AMOUNT
    // ==========================================

    public BigDecimal getOriginalAmount() {

        return originalAmount != null
                ? originalAmount
                : totalAmount;
    }

    public void setOriginalAmount(
            BigDecimal originalAmount) {

        this.originalAmount = originalAmount;
    }

    // ==========================================
    // DISCOUNT PERCENTAGE
    // ==========================================

    public BigDecimal getDiscountPercentage() {

        return discountPercentage != null
                ? discountPercentage
                : new BigDecimal("0.00");
    }

    public void setDiscountPercentage(
            BigDecimal discountPercentage) {

        this.discountPercentage = discountPercentage;
    }

    // ==========================================
    // DISCOUNT AMOUNT
    // ==========================================

    public BigDecimal getDiscountAmount() {

        return discountAmount != null
                ? discountAmount
                : new BigDecimal("0.00");
    }

    public void setDiscountAmount(
            BigDecimal discountAmount) {

        this.discountAmount = discountAmount;
    }

    // ==========================================
    // MEMBERSHIP SUBSCRIPTION
    // ==========================================

    public Subscription getMembershipSubscription() {
        return membershipSubscription;
    }

    public void setMembershipSubscription(
            Subscription membershipSubscription) {

        this.membershipSubscription =
                membershipSubscription;
    }

    // ==========================================
    // FINAL PAYABLE AMOUNT
    // ==========================================

    public BigDecimal getTotalAmount() {
        return totalAmount;
    }

    public void setTotalAmount(
            BigDecimal totalAmount) {

        this.totalAmount = totalAmount;
    }

    // ==========================================
    // BOOKING STATUS
    // ==========================================

    public String getBookingStatus() {
        return bookingStatus;
    }

    public void setBookingStatus(
            String bookingStatus) {

        this.bookingStatus = bookingStatus;
    }

    // ==========================================
    // RESERVATION EXPIRY TIME
    // ==========================================

    public LocalDateTime getExpiryTime() {
        return expiryTime;
    }

    public void setExpiryTime(
            LocalDateTime expiryTime) {

        this.expiryTime = expiryTime;
    }

    // ==========================================
    // CHECK WHETHER BOOKING HAS EXPIRED
    // ==========================================

    @Transient
    public boolean isExpired() {

        return "PENDING".equals(bookingStatus)
                && expiryTime != null
                && !LocalDateTime.now()
                .isBefore(expiryTime);
    }

    // ==========================================
    // CHECK MEMBERSHIP DISCOUNT
    // ==========================================

    @Transient
    public boolean hasMembershipDiscount() {

        return membershipSubscription != null
                && getDiscountAmount().signum() > 0;
    }
}