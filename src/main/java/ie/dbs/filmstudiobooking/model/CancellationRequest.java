
package ie.dbs.filmstudiobooking.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "cancellation_requests")
public class CancellationRequest {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "cancellation_id")
    private Long cancellationId;

    // ==========================================
    // CINEMA BOOKING RELATIONSHIP
    // ==========================================

    @ManyToOne
    @JoinColumn(name = "booking_id", nullable = true)
    private Booking booking;

    // ==========================================
    // STUDIO RENTAL RELATIONSHIP
    // ==========================================

    @ManyToOne
    @JoinColumn(name = "rental_id", nullable = true)
    private RoomRental roomRental;

    // ==========================================
    // EQUIPMENT RENTAL RELATIONSHIP
    // ==========================================

    @ManyToOne
    @JoinColumn(
            name = "equipment_rental_id",
            nullable = true
    )
    private EquipmentRental equipmentRental;

    // ==========================================
    // MEMBERSHIP SUBSCRIPTION RELATIONSHIP
    // ==========================================

    @ManyToOne
    @JoinColumn(
            name = "subscription_id",
            nullable = true
    )
    private Subscription subscription;

    // ==========================================
    // CANCELLATION INFORMATION
    // ==========================================

    @Column(name = "reason", length = 255)
    private String reason;

    @Column(name = "request_date", nullable = false)
    private LocalDateTime requestDate =
            LocalDateTime.now();

    @Column(name = "reviewed_date")
    private LocalDateTime reviewedDate;

    @Column(name = "status", nullable = false)
    private String status = "PENDING";

    @Column(name = "admin_notes")
    private String adminNotes;

    // ==========================================
    // DEFAULT CONSTRUCTOR
    // ==========================================

    public CancellationRequest() {
    }

    // ==========================================
    // CINEMA BOOKING CONSTRUCTOR
    // ==========================================

    public CancellationRequest(
            Booking booking,
            String reason) {

        this.booking = booking;
        this.reason = reason;
        this.requestDate = LocalDateTime.now();
        this.status = "PENDING";
    }

    // ==========================================
    // STUDIO RENTAL CONSTRUCTOR
    // ==========================================

    public CancellationRequest(
            RoomRental roomRental,
            String reason) {

        this.roomRental = roomRental;
        this.reason = reason;
        this.requestDate = LocalDateTime.now();
        this.status = "PENDING";
    }

    // ==========================================
    // EQUIPMENT RENTAL CONSTRUCTOR
    // ==========================================

    public CancellationRequest(
            EquipmentRental equipmentRental,
            String reason) {

        this.equipmentRental = equipmentRental;
        this.reason = reason;
        this.requestDate = LocalDateTime.now();
        this.status = "PENDING";
    }

    // ==========================================
    // MEMBERSHIP SUBSCRIPTION CONSTRUCTOR
    // ==========================================

    public CancellationRequest(
            Subscription subscription,
            String reason) {

        this.subscription = subscription;
        this.reason = reason;
        this.requestDate = LocalDateTime.now();
        this.status = "PENDING";
    }

    // ==========================================
    // COUNT ASSOCIATED RESERVATION TYPES
    // ==========================================

    @Transient
    private int getReservationCount() {

        int reservationCount = 0;

        if (booking != null) {

            reservationCount++;
        }

        if (roomRental != null) {

            reservationCount++;
        }

        if (equipmentRental != null) {

            reservationCount++;
        }

        if (subscription != null) {

            reservationCount++;
        }

        return reservationCount;
    }

    // ==========================================
    // VALIDATE CANCELLATION REQUEST
    // ==========================================

    @PrePersist
    @PreUpdate
    private void validateCancellationRequest() {

        // A cancellation must belong to exactly
        // one of the four supported types.

        int reservationCount =
                getReservationCount();

        if (reservationCount == 0) {

            throw new IllegalStateException(
                    "A cancellation request must belong "
                            + "to a cinema booking, studio rental, "
                            + "equipment rental or membership "
                            + "subscription."
            );
        }

        if (reservationCount > 1) {

            throw new IllegalStateException(
                    "A cancellation request cannot belong "
                            + "to multiple reservation types."
            );
        }

        if (requestDate == null) {

            requestDate = LocalDateTime.now();
        }

        if (status == null || status.isBlank()) {

            status = "PENDING";
        }

        if (reason != null
                && reason.length() > 255) {

            throw new IllegalStateException(
                    "Cancellation reason cannot exceed "
                            + "255 characters."
            );
        }

        // Additional membership validation.

        if (subscription != null) {

            if (subscription.getSubscriptionId() == null) {

                throw new IllegalStateException(
                        "Membership subscription must exist "
                                + "before cancellation."
                );
            }

            if (!subscription.isPlatformMembership()

                    && !subscription.isVenueMembership()) {

                throw new IllegalStateException(
                        "Invalid membership subscription type."
                );
            }

            if (reason == null || reason.isBlank()) {

                throw new IllegalStateException(
                        "A membership cancellation reason "
                                + "is required."
                );
            }
        }
    }

    // ==========================================
    // CANCELLATION TYPE
    // ==========================================

    @Transient
    public String getCancellationType() {

        if (isCinemaBookingCancellation()) {

            return "CINEMA_BOOKING";
        }

        if (isStudioRentalCancellation()) {

            return "STUDIO_RENTAL";
        }

        if (isEquipmentRentalCancellation()) {

            return "EQUIPMENT_RENTAL";
        }

        if (isMembershipSubscriptionCancellation()) {

            return "MEMBERSHIP_SUBSCRIPTION";
        }

        return "UNKNOWN";
    }

    // ==========================================
    // CINEMA BOOKING CANCELLATION
    // ==========================================

    @Transient
    public boolean isCinemaBookingCancellation() {

        return booking != null

                && roomRental == null

                && equipmentRental == null

                && subscription == null;
    }

    // ==========================================
    // STUDIO RENTAL CANCELLATION
    // ==========================================

    @Transient
    public boolean isStudioRentalCancellation() {

        return roomRental != null

                && booking == null

                && equipmentRental == null

                && subscription == null;
    }

    // ==========================================
    // EQUIPMENT RENTAL CANCELLATION
    // ==========================================

    @Transient
    public boolean isEquipmentRentalCancellation() {

        return equipmentRental != null

                && booking == null

                && roomRental == null

                && subscription == null;
    }

    // ==========================================
    // MEMBERSHIP SUBSCRIPTION CANCELLATION
    // ==========================================

    @Transient
    public boolean
    isMembershipSubscriptionCancellation() {

        return subscription != null

                && booking == null

                && roomRental == null

                && equipmentRental == null;
    }

    // ==========================================
    // PLATFORM MEMBERSHIP CANCELLATION
    // ==========================================

    @Transient
    public boolean isPlatformMembershipCancellation() {

        return isMembershipSubscriptionCancellation()

                && subscription.isPlatformMembership();
    }

    // ==========================================
    // VENUE MEMBERSHIP CANCELLATION
    // ==========================================

    @Transient
    public boolean isVenueMembershipCancellation() {

        return isMembershipSubscriptionCancellation()

                && subscription.isVenueMembership();
    }

    // ==========================================
    // MEMBERSHIP CANCELLATION TYPE
    // ==========================================

    @Transient
    public String getMembershipCancellationType() {

        if (isPlatformMembershipCancellation()) {

            return "PLATFORM";
        }

        if (isVenueMembershipCancellation()) {

            return "VENUE";
        }

        return "NONE";
    }

    // ==========================================
    // CANCELLATION STATUS HELPERS
    // ==========================================

    @Transient
    public boolean isPending() {

        return "PENDING".equals(status);
    }

    @Transient
    public boolean isApproved() {

        return "APPROVED".equals(status);
    }

    @Transient
    public boolean isRejected() {

        return "REJECTED".equals(status);
    }

    // ==========================================
    // GETTERS AND SETTERS
    // ==========================================

    public Long getCancellationId() {

        return cancellationId;
    }

    public void setCancellationId(
            Long cancellationId) {

        this.cancellationId = cancellationId;
    }

    // ==========================================
    // CINEMA BOOKING
    // ==========================================

    public Booking getBooking() {

        return booking;
    }

    public void setBooking(Booking booking) {

        this.booking = booking;
    }

    // ==========================================
    // STUDIO RENTAL
    // ==========================================

    public RoomRental getRoomRental() {

        return roomRental;
    }

    public void setRoomRental(
            RoomRental roomRental) {

        this.roomRental = roomRental;
    }

    // ==========================================
    // EQUIPMENT RENTAL
    // ==========================================

    public EquipmentRental getEquipmentRental() {

        return equipmentRental;
    }

    public void setEquipmentRental(
            EquipmentRental equipmentRental) {

        this.equipmentRental = equipmentRental;
    }

    // ==========================================
    // MEMBERSHIP SUBSCRIPTION
    // ==========================================

    public Subscription getSubscription() {

        return subscription;
    }

    public void setSubscription(
            Subscription subscription) {

        this.subscription = subscription;
    }

    // ==========================================
    // CANCELLATION REASON
    // ==========================================

    public String getReason() {

        return reason;
    }

    public void setReason(String reason) {

        this.reason = reason;
    }

    // ==========================================
    // REQUEST DATE
    // ==========================================

    public LocalDateTime getRequestDate() {

        return requestDate;
    }

    public void setRequestDate(
            LocalDateTime requestDate) {

        this.requestDate = requestDate;
    }

    // ==========================================
    // REVIEWED DATE
    // ==========================================

    public LocalDateTime getReviewedDate() {

        return reviewedDate;
    }

    public void setReviewedDate(
            LocalDateTime reviewedDate) {

        this.reviewedDate = reviewedDate;
    }

    // ==========================================
    // CANCELLATION STATUS
    // ==========================================

    public String getStatus() {

        return status;
    }

    public void setStatus(String status) {

        this.status = status;
    }

    // ==========================================
    // ADMIN NOTES
    // ==========================================

    public String getAdminNotes() {

        return adminNotes;
    }

    public void setAdminNotes(
            String adminNotes) {

        this.adminNotes = adminNotes;
    }
}
