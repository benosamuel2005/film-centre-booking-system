package ie.dbs.filmstudiobooking.repository;

import ie.dbs.filmstudiobooking.model.EquipmentRental;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface EquipmentRentalRepository
        extends JpaRepository<EquipmentRental, Long> {

    // ==========================================
    // CUSTOMER RENTALS
    // ==========================================

    List<EquipmentRental>
    findByCustomer_CustomerId(
            Long customerId);

    List<EquipmentRental>
    findByCustomer_CustomerIdOrderByCreatedAtDesc(
            Long customerId);

    List<EquipmentRental>
    findByCustomer_CustomerIdAndRentalStatus(
            Long customerId,
            String rentalStatus);

    Optional<EquipmentRental>
    findByEquipmentRentalIdAndCustomer_CustomerId(
            Long equipmentRentalId,
            Long customerId);

    // ==========================================
    // EQUIPMENT RENTAL HISTORY
    // ==========================================

    List<EquipmentRental>
    findByEquipment_EquipmentId(
            Long equipmentId);

    List<EquipmentRental>
    findByEquipment_EquipmentIdOrderByStartTimeAsc(
            Long equipmentId);

    List<EquipmentRental>
    findByEquipment_EquipmentIdAndRentalStatus(
            Long equipmentId,
            String rentalStatus);

    // ==========================================
    // VENUE RENTALS
    // ==========================================

    List<EquipmentRental>
    findByEquipment_Venue_VenueId(
            Long venueId);

    List<EquipmentRental>
    findByEquipment_Venue_VenueIdAndRentalStatus(
            Long venueId,
            String rentalStatus);

    List<EquipmentRental>
    findByEquipment_Venue_VenueIdOrderByStartTimeAsc(
            Long venueId);

    // ==========================================
    // RENTAL STATUS
    // ==========================================

    List<EquipmentRental>
    findByRentalStatus(
            String rentalStatus);

    List<EquipmentRental>
    findByRentalStatusOrderByStartTimeAsc(
            String rentalStatus);

    List<EquipmentRental>
    findAllByOrderByCreatedAtDesc();

    // ==========================================
    // OVERLAPPING EQUIPMENT RESERVATIONS
    // ==========================================

    @Query("""
            SELECT r
            FROM EquipmentRental r
            WHERE r.equipment.equipmentId = :equipmentId
            AND r.startTime < :endTime
            AND r.endTime > :startTime
            AND (
                r.rentalStatus = 'CONFIRMED'
                OR (
                    r.rentalStatus = 'PENDING'
                    AND r.startTime > :currentTime
                    AND (
                        r.expiryTime IS NULL
                        OR r.expiryTime > :currentTime
                    )
                )
            )
            ORDER BY r.startTime ASC
            """)
    List<EquipmentRental> findOverlappingRentals(
            @Param("equipmentId")
            Long equipmentId,

            @Param("startTime")
            LocalDateTime startTime,

            @Param("endTime")
            LocalDateTime endTime,

            @Param("currentTime")
            LocalDateTime currentTime);

    // ==========================================
    // COLLECTED EQUIPMENT
    // ==========================================

    @Query("""
            SELECT r
            FROM EquipmentRental r
            WHERE r.equipment.equipmentId = :equipmentId
            AND r.rentalStatus = 'COLLECTED'
            AND r.returnDate IS NULL
            """)
    List<EquipmentRental> findUnreturnedRentals(
            @Param("equipmentId")
            Long equipmentId);

    // ==========================================
    // EXPIRED PENDING RESERVATIONS
    // ==========================================

    @Query("""
            SELECT r.equipmentRentalId
            FROM EquipmentRental r
            WHERE r.rentalStatus = 'PENDING'
            AND (
                (
                    r.expiryTime IS NOT NULL
                    AND r.expiryTime <= :currentTime
                )
                OR r.startTime <= :currentTime
            )
            ORDER BY r.equipmentRentalId ASC
            """)
    List<Long> findExpiredPendingRentalIds(
            @Param("currentTime")
            LocalDateTime currentTime);

    // ==========================================
    // UPCOMING CUSTOMER RENTALS
    // ==========================================

    List<EquipmentRental>
    findByCustomer_CustomerIdAndRentalStatusAndStartTimeAfterOrderByStartTimeAsc(
            Long customerId,
            String rentalStatus,
            LocalDateTime currentTime);

    // ==========================================
    // EQUIPMENT COLLECTION
    // ==========================================

    @Query("""
            SELECT r
            FROM EquipmentRental r
            WHERE r.equipment.venue.venueId = :venueId
            AND r.rentalStatus = 'CONFIRMED'
            AND r.collectionDate IS NULL
            AND r.startTime <= :currentTime
            AND r.endTime > :currentTime
            ORDER BY r.startTime ASC
            """)
    List<EquipmentRental> findAwaitingCollection(
            @Param("venueId")
            Long venueId,

            @Param("currentTime")
            LocalDateTime currentTime);

    // ==========================================
    // OVERDUE EQUIPMENT RETURNS
    // ==========================================

    @Query("""
            SELECT r
            FROM EquipmentRental r
            WHERE r.rentalStatus = 'COLLECTED'
            AND r.returnDate IS NULL
            AND r.endTime < :currentTime
            ORDER BY r.endTime ASC
            """)
    List<EquipmentRental> findOverdueRentals(
            @Param("currentTime")
            LocalDateTime currentTime);

    @Query("""
            SELECT r
            FROM EquipmentRental r
            WHERE r.equipment.venue.venueId = :venueId
            AND r.rentalStatus = 'COLLECTED'
            AND r.returnDate IS NULL
            AND r.endTime < :currentTime
            ORDER BY r.endTime ASC
            """)
    List<EquipmentRental> findOverdueRentalsByVenue(
            @Param("venueId")
            Long venueId,

            @Param("currentTime")
            LocalDateTime currentTime);

    // ==========================================
    // RENTAL DATABASE LOCKING
    // ==========================================

    @Query(value = """
            SELECT *
            FROM equipment_rentals
            WHERE equipment_rental_id = :rentalId
            FOR UPDATE
            """, nativeQuery = true)
    Optional<EquipmentRental> findByIdForUpdate(
            @Param("rentalId")
            Long rentalId);

    // ==========================================
    // RENTAL STATISTICS
    // ==========================================

    long countByRentalStatus(
            String rentalStatus);

    long countByCustomer_CustomerId(
            Long customerId);

    long countByEquipment_EquipmentId(
            Long equipmentId);

    long countByEquipment_Venue_VenueId(
            Long venueId);

    long countByCustomer_CustomerIdAndRentalStatus(
            Long customerId,
            String rentalStatus);

    long countByEquipment_Venue_VenueIdAndRentalStatus(
            Long venueId,
            String rentalStatus);

    @Query("""
            SELECT COALESCE(SUM(r.quantity), 0)
            FROM EquipmentRental r
            WHERE r.equipment.equipmentId = :equipmentId
            AND r.rentalStatus = 'COLLECTED'
            AND r.returnDate IS NULL
            """)
    Long getCollectedEquipmentQuantity(
            @Param("equipmentId")
            Long equipmentId);
}