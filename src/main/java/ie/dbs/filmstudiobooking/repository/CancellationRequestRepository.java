
package ie.dbs.filmstudiobooking.repository;

import ie.dbs.filmstudiobooking.model.CancellationRequest;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.time.LocalDateTime;

@Repository
public interface CancellationRequestRepository
        extends JpaRepository<CancellationRequest, Long> {

    // ==========================================
    // CINEMA BOOKING CANCELLATIONS
    // ==========================================

    List<CancellationRequest> findByBooking_BookingId(
            Long bookingId);

    boolean existsByBooking_BookingIdAndStatus(
            Long bookingId,
            String status);

    List<CancellationRequest> findByBookingIsNotNull();

    // ==========================================
    // STUDIO RENTAL CANCELLATIONS
    // ==========================================

    List<CancellationRequest> findByRoomRental_RentalId(
            Long rentalId);

    boolean existsByRoomRental_RentalIdAndStatus(
            Long rentalId,
            String status);

    List<CancellationRequest> findByRoomRentalIsNotNull();

    Optional<CancellationRequest>
    findFirstByRoomRental_RentalIdAndStatusOrderByRequestDateDescCancellationIdDesc(
            Long rentalId,
            String status);

    // ==========================================
    // EQUIPMENT RENTAL CANCELLATIONS
    // ==========================================

    List<CancellationRequest>
    findByEquipmentRental_EquipmentRentalId(
            Long equipmentRentalId);

    boolean existsByEquipmentRental_EquipmentRentalIdAndStatus(
            Long equipmentRentalId,
            String status);

    List<CancellationRequest>
    findByEquipmentRentalIsNotNull();

    Optional<CancellationRequest>
    findFirstByEquipmentRental_EquipmentRentalIdAndStatusOrderByRequestDateDescCancellationIdDesc(
            Long equipmentRentalId,
            String status);

    List<CancellationRequest>
    findByEquipmentRentalIsNotNullAndStatus(
            String status);

    List<CancellationRequest>
    findByEquipmentRentalIsNotNullOrderByRequestDateDesc();

    // ==========================================
    // MEMBERSHIP SUBSCRIPTION CANCELLATIONS
    // ==========================================

    List<CancellationRequest>
    findBySubscription_SubscriptionId(
            Long subscriptionId);

    List<CancellationRequest>
    findBySubscription_SubscriptionIdOrderByRequestDateDesc(
            Long subscriptionId);

    List<CancellationRequest>
    findBySubscription_SubscriptionIdAndStatus(
            Long subscriptionId,
            String status);

    boolean existsBySubscription_SubscriptionId(
            Long subscriptionId);

    boolean existsBySubscription_SubscriptionIdAndStatus(
            Long subscriptionId,
            String status);

    boolean existsBySubscription_SubscriptionIdAndStatusIn(
            Long subscriptionId,
            List<String> statuses);

    Optional<CancellationRequest>
    findFirstBySubscription_SubscriptionIdAndStatusOrderByRequestDateDescCancellationIdDesc(
            Long subscriptionId,
            String status);

    Optional<CancellationRequest>
    findFirstBySubscription_SubscriptionIdOrderByRequestDateDescCancellationIdDesc(
            Long subscriptionId);

    List<CancellationRequest>
    findBySubscriptionIsNotNull();

    List<CancellationRequest>
    findBySubscriptionIsNotNullAndStatus(
            String status);

    List<CancellationRequest>
    findBySubscriptionIsNotNullOrderByRequestDateDesc();

    // ==========================================
    // PLATFORM MEMBERSHIP CANCELLATIONS
    // ==========================================

    List<CancellationRequest>
    findBySubscription_PlatformPlanIsNotNull();

    List<CancellationRequest>
    findBySubscription_PlatformPlanIsNotNullOrderByRequestDateDesc();

    List<CancellationRequest>
    findBySubscription_PlatformPlanIsNotNullAndStatus(
            String status);

    List<CancellationRequest>
    findBySubscription_PlatformPlan_PlanId(
            Long planId);

    List<CancellationRequest>
    findBySubscription_PlatformPlan_PlanIdAndStatus(
            Long planId,
            String status);

    // ==========================================
    // VENUE MEMBERSHIP CANCELLATIONS
    // ==========================================

    List<CancellationRequest>
    findBySubscription_VenuePlanIsNotNull();

    List<CancellationRequest>
    findBySubscription_VenuePlanIsNotNullOrderByRequestDateDesc();

    List<CancellationRequest>
    findBySubscription_VenuePlanIsNotNullAndStatus(
            String status);

    List<CancellationRequest>
    findBySubscription_VenuePlan_VenuePlanId(
            Long venuePlanId);

    List<CancellationRequest>
    findBySubscription_VenuePlan_VenuePlanIdAndStatus(
            Long venuePlanId,
            String status);

    // ==========================================
    // CUSTOMER CANCELLATION HISTORY
    // ==========================================

    List<CancellationRequest>
    findByBooking_Customer_CustomerId(
            Long customerId);

    List<CancellationRequest>
    findByRoomRental_Customer_CustomerId(
            Long customerId);

    List<CancellationRequest>
    findByEquipmentRental_Customer_CustomerId(
            Long customerId);

    List<CancellationRequest>
    findByEquipmentRental_Customer_CustomerIdOrderByRequestDateDesc(
            Long customerId);

    // ==========================================
    // CUSTOMER MEMBERSHIP CANCELLATION HISTORY
    // ==========================================

    List<CancellationRequest>
    findBySubscription_Customer_CustomerId(
            Long customerId);

    List<CancellationRequest>
    findBySubscription_Customer_CustomerIdOrderByRequestDateDesc(
            Long customerId);

    List<CancellationRequest>
    findBySubscription_Customer_CustomerIdAndStatus(
            Long customerId,
            String status);

    Optional<CancellationRequest>
    findByCancellationIdAndSubscription_Customer_CustomerId(
            Long cancellationId,
            Long customerId);

    List<CancellationRequest>
    findBySubscription_SubscriptionIdAndSubscription_Customer_CustomerId(
            Long subscriptionId,
            Long customerId);

    Optional<CancellationRequest>
    findFirstBySubscription_SubscriptionIdAndSubscription_Customer_CustomerIdOrderByRequestDateDescCancellationIdDesc(
            Long subscriptionId,
            Long customerId);

    // ==========================================
    // EQUIPMENT VENUE CANCELLATIONS
    // ==========================================

    List<CancellationRequest>
    findByEquipmentRental_Equipment_Venue_VenueId(
            Long venueId);

    List<CancellationRequest>
    findByEquipmentRental_Equipment_Venue_VenueIdAndStatus(
            Long venueId,
            String status);

    List<CancellationRequest>
    findByEquipmentRental_Equipment_Venue_VenueIdOrderByRequestDateDesc(
            Long venueId);

    // ==========================================
    // MEMBERSHIP CANCELLATIONS BY VENUE
    // ==========================================

    List<CancellationRequest>
    findBySubscription_VenuePlan_Venue_VenueId(
            Long venueId);

    List<CancellationRequest>
    findBySubscription_VenuePlan_Venue_VenueIdAndStatus(
            Long venueId,
            String status);

    List<CancellationRequest>
    findBySubscription_VenuePlan_Venue_VenueIdOrderByRequestDateDesc(
            Long venueId);

    Optional<CancellationRequest>
    findByCancellationIdAndSubscription_VenuePlan_Venue_VenueId(
            Long cancellationId,
            Long venueId);

    // ==========================================
    // MEMBERSHIP CANCELLATIONS BY VENUE OWNER
    // ==========================================

    List<CancellationRequest>
    findBySubscription_VenuePlan_Venue_VenueOwner_OwnerId(
            Long ownerId);

    List<CancellationRequest>
    findBySubscription_VenuePlan_Venue_VenueOwner_OwnerIdAndStatus(
            Long ownerId,
            String status);

    List<CancellationRequest>
    findBySubscription_VenuePlan_Venue_VenueOwner_OwnerIdOrderByRequestDateDesc(
            Long ownerId);

    Optional<CancellationRequest>
    findByCancellationIdAndSubscription_VenuePlan_Venue_VenueOwner_OwnerId(
            Long cancellationId,
            Long ownerId);

    // ==========================================
    // MEMBERSHIP CANCELLATIONS BY BILLING CYCLE
    // ==========================================

    List<CancellationRequest>
    findBySubscription_BillingCycle(
            String billingCycle);

    List<CancellationRequest>
    findBySubscription_BillingCycleAndStatus(
            String billingCycle,
            String status);

    // ==========================================
    // MEMBERSHIP CANCELLATIONS BY DATE RANGE
    // Start inclusive, end exclusive.
    // ==========================================

    List<CancellationRequest>
    findBySubscriptionIsNotNullAndRequestDateGreaterThanEqualAndRequestDateLessThan(
            LocalDateTime startTime,
            LocalDateTime endTime);

    List<CancellationRequest>
    findBySubscriptionIsNotNullAndStatusAndRequestDateGreaterThanEqualAndRequestDateLessThan(
            String status,
            LocalDateTime startTime,
            LocalDateTime endTime);

    List<CancellationRequest>
    findBySubscription_VenuePlan_Venue_VenueIdAndRequestDateGreaterThanEqualAndRequestDateLessThan(
            Long venueId,
            LocalDateTime startTime,
            LocalDateTime endTime);

    // ==========================================
    // CANCELLATION STATUS
    // ==========================================

    List<CancellationRequest> findByStatus(
            String status);

    List<CancellationRequest>
    findAllByOrderByRequestDateDesc();

    // ==========================================
    // CANCELLATION STATISTICS
    // ==========================================

    long countByStatus(
            String status);

    long countByBookingIsNotNull();

    long countByRoomRentalIsNotNull();

    long countByRoomRentalIsNotNullAndStatus(
            String status);

    long countByBookingIsNotNullAndStatus(
            String status);

    // ==========================================
    // EQUIPMENT CANCELLATION STATISTICS
    // ==========================================

    long countByEquipmentRentalIsNotNull();

    long countByEquipmentRentalIsNotNullAndStatus(
            String status);

    long countByEquipmentRental_Customer_CustomerId(
            Long customerId);

    long countByEquipmentRental_Customer_CustomerIdAndStatus(
            Long customerId,
            String status);

    long countByEquipmentRental_Equipment_Venue_VenueId(
            Long venueId);

    long countByEquipmentRental_Equipment_Venue_VenueIdAndStatus(
            Long venueId,
            String status);

    // ==========================================
    // MEMBERSHIP CANCELLATION STATISTICS
    // ==========================================

    long countBySubscriptionIsNotNull();

    long countBySubscriptionIsNotNullAndStatus(
            String status);

    long countBySubscription_SubscriptionId(
            Long subscriptionId);

    long countBySubscription_SubscriptionIdAndStatus(
            Long subscriptionId,
            String status);

    // ==========================================
    // PLATFORM MEMBERSHIP STATISTICS
    // ==========================================

    long countBySubscription_PlatformPlanIsNotNull();

    long countBySubscription_PlatformPlanIsNotNullAndStatus(
            String status);

    long countBySubscription_PlatformPlan_PlanId(
            Long planId);

    long countBySubscription_PlatformPlan_PlanIdAndStatus(
            Long planId,
            String status);

    // ==========================================
    // VENUE MEMBERSHIP STATISTICS
    // ==========================================

    long countBySubscription_VenuePlanIsNotNull();

    long countBySubscription_VenuePlanIsNotNullAndStatus(
            String status);

    long countBySubscription_VenuePlan_VenuePlanId(
            Long venuePlanId);

    long countBySubscription_VenuePlan_VenuePlanIdAndStatus(
            Long venuePlanId,
            String status);

    // ==========================================
    // CUSTOMER MEMBERSHIP STATISTICS
    // ==========================================

    long countBySubscription_Customer_CustomerId(
            Long customerId);

    long countBySubscription_Customer_CustomerIdAndStatus(
            Long customerId,
            String status);

    // ==========================================
    // VENUE CANCELLATION STATISTICS
    // ==========================================

    long countBySubscription_VenuePlan_Venue_VenueId(
            Long venueId);

    long countBySubscription_VenuePlan_Venue_VenueIdAndStatus(
            Long venueId,
            String status);

    // ==========================================
    // VENUE OWNER CANCELLATION STATISTICS
    // ==========================================

    long countBySubscription_VenuePlan_Venue_VenueOwner_OwnerId(
            Long ownerId);

    long countBySubscription_VenuePlan_Venue_VenueOwner_OwnerIdAndStatus(
            Long ownerId,
            String status);

    // ==========================================
    // BILLING CYCLE STATISTICS
    // ==========================================

    long countBySubscription_BillingCycle(
            String billingCycle);

    long countBySubscription_BillingCycleAndStatus(
            String billingCycle,
            String status);

    // ==========================================
    // DATE RANGE STATISTICS
    // ==========================================

    long countBySubscriptionIsNotNullAndRequestDateGreaterThanEqualAndRequestDateLessThan(
            LocalDateTime startTime,
            LocalDateTime endTime);

    long countBySubscriptionIsNotNullAndStatusAndRequestDateGreaterThanEqualAndRequestDateLessThan(
            String status,
            LocalDateTime startTime,
            LocalDateTime endTime);
}
