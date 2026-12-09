package ie.dbs.filmstudiobooking.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "equipment_rentals")
public class EquipmentRental {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "equipment_rental_id")
    private Long equipmentRentalId;

    @ManyToOne
    @JoinColumn(name = "equipment_id", nullable = false)
    private Equipment equipment;

    @ManyToOne
    @JoinColumn(name = "customer_id", nullable = false)
    private Customer customer;

    @Column(name = "start_time", nullable = false)
    private LocalDateTime startTime;

    @Column(name = "end_time", nullable = false)
    private LocalDateTime endTime;

    @Column(name = "quantity", nullable = false)
    private Integer quantity = 1;

    @Column(name = "total_price", nullable = false,
            precision = 10, scale = 2)
    private BigDecimal totalPrice;

    @Column(name = "rental_status", nullable = false)
    private String rentalStatus = "PENDING";

    @Column(name = "return_date")
    private LocalDateTime returnDate;

    // ==========================================
    // ADDITIONAL RENTAL DETAILS
    // ==========================================

    @Column(name = "rental_type", length = 30)
    private String rentalType;

    @Column(name = "hourly_rate",
            precision = 10, scale = 2)
    private BigDecimal hourlyRate;

    @Column(name = "daily_rate",
            precision = 10, scale = 2)
    private BigDecimal dailyRate;

    @Column(name = "created_at")
    private LocalDateTime createdAt =
            LocalDateTime.now();

    @Column(name = "expiry_time")
    private LocalDateTime expiryTime;

    @Column(name = "special_requirements",
            length = 2000)
    private String specialRequirements;

    @Column(name = "collection_date")
    private LocalDateTime collectionDate;

    // ==========================================
    // CONSTRUCTORS
    // ==========================================

    public EquipmentRental() {
    }

    // Existing constructor preserved

    public EquipmentRental(
            Equipment equipment,
            Customer customer,
            LocalDateTime startTime,
            LocalDateTime endTime,
            Integer quantity,
            BigDecimal totalPrice) {

        this.equipment = equipment;
        this.customer = customer;
        this.startTime = startTime;
        this.endTime = endTime;
        this.quantity = quantity;
        this.totalPrice = totalPrice;
    }

    // Extended constructor

    public EquipmentRental(
            Equipment equipment,
            Customer customer,
            LocalDateTime startTime,
            LocalDateTime endTime,
            Integer quantity,
            BigDecimal totalPrice,
            String rentalType,
            BigDecimal hourlyRate,
            BigDecimal dailyRate,
            String specialRequirements) {

        this(
                equipment,
                customer,
                startTime,
                endTime,
                quantity,
                totalPrice
        );

        this.rentalType = rentalType;
        this.hourlyRate = hourlyRate;
        this.dailyRate = dailyRate;
        this.specialRequirements =
                specialRequirements;

        this.rentalStatus = "PENDING";
        this.createdAt = LocalDateTime.now();
    }

    // ==========================================
    // GETTERS AND SETTERS
    // ==========================================

    public Long getEquipmentRentalId() {
        return equipmentRentalId;
    }

    public void setEquipmentRentalId(
            Long equipmentRentalId) {

        this.equipmentRentalId =
                equipmentRentalId;
    }

    public Equipment getEquipment() {
        return equipment;
    }

    public void setEquipment(Equipment equipment) {
        this.equipment = equipment;
    }

    public Customer getCustomer() {
        return customer;
    }

    public void setCustomer(Customer customer) {
        this.customer = customer;
    }

    public LocalDateTime getStartTime() {
        return startTime;
    }

    public void setStartTime(
            LocalDateTime startTime) {

        this.startTime = startTime;
    }

    public LocalDateTime getEndTime() {
        return endTime;
    }

    public void setEndTime(
            LocalDateTime endTime) {

        this.endTime = endTime;
    }

    public Integer getQuantity() {
        return quantity;
    }

    public void setQuantity(Integer quantity) {
        this.quantity = quantity;
    }

    public BigDecimal getTotalPrice() {
        return totalPrice;
    }

    public void setTotalPrice(
            BigDecimal totalPrice) {

        this.totalPrice = totalPrice;
    }

    public String getRentalStatus() {
        return rentalStatus;
    }

    public void setRentalStatus(
            String rentalStatus) {

        this.rentalStatus = rentalStatus;
    }

    public LocalDateTime getReturnDate() {
        return returnDate;
    }

    public void setReturnDate(
            LocalDateTime returnDate) {

        this.returnDate = returnDate;
    }

    public String getRentalType() {
        return rentalType;
    }

    public void setRentalType(
            String rentalType) {

        this.rentalType = rentalType;
    }

    public BigDecimal getHourlyRate() {
        return hourlyRate;
    }

    public void setHourlyRate(
            BigDecimal hourlyRate) {

        this.hourlyRate = hourlyRate;
    }

    public BigDecimal getDailyRate() {
        return dailyRate;
    }

    public void setDailyRate(
            BigDecimal dailyRate) {

        this.dailyRate = dailyRate;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(
            LocalDateTime createdAt) {

        this.createdAt = createdAt;
    }

    public LocalDateTime getExpiryTime() {
        return expiryTime;
    }

    public void setExpiryTime(
            LocalDateTime expiryTime) {

        this.expiryTime = expiryTime;
    }

    public String getSpecialRequirements() {
        return specialRequirements;
    }

    public void setSpecialRequirements(
            String specialRequirements) {

        this.specialRequirements =
                specialRequirements;
    }

    public LocalDateTime getCollectionDate() {
        return collectionDate;
    }

    public void setCollectionDate(
            LocalDateTime collectionDate) {

        this.collectionDate = collectionDate;
    }

    // ==========================================
    // INITIALISE RENTAL
    // ==========================================

    @PrePersist
    private void initialiseRental() {

        if (createdAt == null) {

            createdAt = LocalDateTime.now();
        }

        if (rentalStatus == null
                || rentalStatus.isBlank()) {

            rentalStatus = "PENDING";
        }

        // Pending reservations have a maximum
        // payment window of 15 minutes.

        if ("PENDING".equals(rentalStatus)
                && expiryTime == null) {

            LocalDateTime paymentDeadline =
                    createdAt.plusMinutes(15);

            if (startTime != null
                    && startTime.isBefore(
                    paymentDeadline)) {

                expiryTime = startTime;

            } else {

                expiryTime = paymentDeadline;
            }
        }

        validateRental();
    }

    // ==========================================
    // VALIDATE RENTAL
    // ==========================================

    @PreUpdate
    private void validateRental() {

        if (equipment == null) {

            throw new IllegalStateException(
                    "Equipment is required.");
        }

        if (customer == null) {

            throw new IllegalStateException(
                    "Customer is required.");
        }

        if (startTime == null
                || endTime == null) {

            throw new IllegalStateException(
                    "Rental start and end times "
                            + "are required.");
        }

        if (!endTime.isAfter(startTime)) {

            throw new IllegalStateException(
                    "Rental end time must be "
                            + "after start time.");
        }

        if (quantity == null || quantity <= 0) {

            throw new IllegalStateException(
                    "Rental quantity must be "
                            + "greater than zero.");
        }

        if (totalPrice == null
                || totalPrice.compareTo(
                BigDecimal.ZERO) <= 0) {

            throw new IllegalStateException(
                    "Total rental price must be "
                            + "greater than zero.");
        }

        if (rentalType != null
                && !"HOURLY".equals(rentalType)
                && !"DAILY".equals(rentalType)) {

            throw new IllegalStateException(
                    "Invalid equipment rental type.");
        }

        if (hourlyRate != null
                && hourlyRate.compareTo(
                BigDecimal.ZERO) <= 0) {

            throw new IllegalStateException(
                    "Invalid hourly rental rate.");
        }

        if (dailyRate != null
                && dailyRate.compareTo(
                BigDecimal.ZERO) <= 0) {

            throw new IllegalStateException(
                    "Invalid daily rental rate.");
        }

        if (specialRequirements != null
                && specialRequirements.length() > 2000) {

            throw new IllegalStateException(
                    "Special requirements cannot "
                            + "exceed 2000 characters.");
        }

        if (collectionDate != null
                && returnDate != null
                && returnDate.isBefore(collectionDate)) {

            throw new IllegalStateException(
                    "Return date cannot be before "
                            + "collection date.");
        }
    }

    // ==========================================
    // RENTAL STATUS SUPPORT METHODS
    // ==========================================

    @Transient
    public boolean isExpired() {

        if ("EXPIRED".equals(rentalStatus)) {
            return true;
        }

        if (!"PENDING".equals(rentalStatus)) {
            return false;
        }

        LocalDateTime now = LocalDateTime.now();

        return (expiryTime != null
                && !now.isBefore(expiryTime))

                || (startTime != null
                && !now.isBefore(startTime));
    }

    @Transient
    public boolean isPending() {

        return "PENDING".equals(rentalStatus);
    }

    @Transient
    public boolean isConfirmed() {

        return "CONFIRMED".equals(rentalStatus);
    }

    @Transient
    public boolean isCollected() {

        return collectionDate != null;
    }

    @Transient
    public boolean isReturned() {

        return returnDate != null;
    }

    @Transient
    public boolean isCancelled() {

        return "CANCELLED".equals(rentalStatus);
    }

    @Transient
    public boolean isCompleted() {

        return "COMPLETED".equals(rentalStatus);
    }

    @Transient
    public boolean isOverdue() {

        return "COLLECTED".equals(rentalStatus)
                && collectionDate != null
                && returnDate == null
                && endTime != null
                && LocalDateTime.now()
                .isAfter(endTime);
    }

    @Transient
    public boolean isPaymentWindowOpen() {

        return "PENDING".equals(rentalStatus)
                && expiryTime != null
                && startTime != null
                && !isExpired();
    }
}