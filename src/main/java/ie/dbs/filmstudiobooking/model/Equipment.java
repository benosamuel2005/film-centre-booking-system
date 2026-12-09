package ie.dbs.filmstudiobooking.model;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "equipment")
public class Equipment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "equipment_id")
    private Long equipmentId;

    @Column(name = "equipment_name", nullable = false)
    private String equipmentName;

    @ManyToOne
    @JoinColumn(name = "category_id", nullable = false)
    private EquipmentCategory equipmentCategory;

    @ManyToOne
    @JoinColumn(name = "venue_id", nullable = false)
    private Venue venue;

    @Column(name = "description", length = 1000)
    private String description;

    @Column(name = "quantity", nullable = false)
    private Integer quantity = 1;

    @Column(name = "hourly_rate", nullable = false,
            precision = 10, scale = 2)
    private BigDecimal hourlyRate;

    @Column(name = "daily_rate",
            precision = 10, scale = 2)
    private BigDecimal dailyRate;

    @Column(name = "is_available", nullable = false)
    private Boolean available = true;

    // ==========================================
    // ADDITIONAL EQUIPMENT DETAILS
    // ==========================================

    @Column(name = "brand", length = 100)
    private String brand;

    @Column(name = "model_number", length = 100)
    private String modelNumber;

    @Column(name = "image_url", length = 1000)
    private String imageUrl;

    @Column(name = "specifications", length = 2000)
    private String specifications;

    @Column(name = "condition_status", length = 50)
    private String conditionStatus;

    // ==========================================
    // CONSTRUCTORS
    // ==========================================

    public Equipment() {
    }

    // Existing constructor preserved

    public Equipment(
            String equipmentName,
            EquipmentCategory equipmentCategory,
            Venue venue,
            String description,
            Integer quantity,
            BigDecimal hourlyRate,
            BigDecimal dailyRate) {

        this.equipmentName = equipmentName;
        this.equipmentCategory = equipmentCategory;
        this.venue = venue;
        this.description = description;
        this.quantity = quantity;
        this.hourlyRate = hourlyRate;
        this.dailyRate = dailyRate;
    }

    // Extended constructor

    public Equipment(
            String equipmentName,
            EquipmentCategory equipmentCategory,
            Venue venue,
            String description,
            Integer quantity,
            BigDecimal hourlyRate,
            BigDecimal dailyRate,
            String brand,
            String modelNumber,
            String imageUrl,
            String specifications,
            String conditionStatus) {

        this(
                equipmentName,
                equipmentCategory,
                venue,
                description,
                quantity,
                hourlyRate,
                dailyRate
        );

        this.brand = brand;
        this.modelNumber = modelNumber;
        this.imageUrl = imageUrl;
        this.specifications = specifications;
        this.conditionStatus = conditionStatus;
    }

    // ==========================================
    // GETTERS AND SETTERS
    // ==========================================

    public Long getEquipmentId() {
        return equipmentId;
    }

    public void setEquipmentId(Long equipmentId) {
        this.equipmentId = equipmentId;
    }

    public String getEquipmentName() {
        return equipmentName;
    }

    public void setEquipmentName(String equipmentName) {
        this.equipmentName = equipmentName;
    }

    public EquipmentCategory getEquipmentCategory() {
        return equipmentCategory;
    }

    public void setEquipmentCategory(
            EquipmentCategory equipmentCategory) {

        this.equipmentCategory = equipmentCategory;
    }

    public Venue getVenue() {
        return venue;
    }

    public void setVenue(Venue venue) {
        this.venue = venue;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public Integer getQuantity() {
        return quantity;
    }

    public void setQuantity(Integer quantity) {
        this.quantity = quantity;
    }

    public BigDecimal getHourlyRate() {
        return hourlyRate;
    }

    public void setHourlyRate(BigDecimal hourlyRate) {
        this.hourlyRate = hourlyRate;
    }

    public BigDecimal getDailyRate() {
        return dailyRate;
    }

    public void setDailyRate(BigDecimal dailyRate) {
        this.dailyRate = dailyRate;
    }

    public Boolean getAvailable() {
        return available;
    }

    public void setAvailable(Boolean available) {
        this.available = available;
    }

    public String getBrand() {
        return brand;
    }

    public void setBrand(String brand) {
        this.brand = brand;
    }

    public String getModelNumber() {
        return modelNumber;
    }

    public void setModelNumber(String modelNumber) {
        this.modelNumber = modelNumber;
    }

    public String getImageUrl() {
        return imageUrl;
    }

    public void setImageUrl(String imageUrl) {
        this.imageUrl = imageUrl;
    }

    public String getSpecifications() {
        return specifications;
    }

    public void setSpecifications(String specifications) {
        this.specifications = specifications;
    }

    public String getConditionStatus() {
        return conditionStatus;
    }

    public void setConditionStatus(String conditionStatus) {
        this.conditionStatus = conditionStatus;
    }

    // ==========================================
    // INVENTORY AND PRICING VALIDATION
    // ==========================================

    @PrePersist
    @PreUpdate
    private void validateEquipment() {

        if (equipmentName == null
                || equipmentName.isBlank()) {

            throw new IllegalStateException(
                    "Equipment name is required.");
        }

        if (quantity == null || quantity < 0) {

            throw new IllegalStateException(
                    "Equipment quantity cannot be negative.");
        }

        if (hourlyRate == null
                || hourlyRate.compareTo(BigDecimal.ZERO) <= 0) {

            throw new IllegalStateException(
                    "Hourly rate must be greater than zero.");
        }

        if (dailyRate != null
                && dailyRate.compareTo(BigDecimal.ZERO) <= 0) {

            throw new IllegalStateException(
                    "Daily rate must be greater than zero.");
        }

        if (available == null) {
            available = false;
        }
    }

    // ==========================================
    // RENTAL SUPPORT METHODS
    // ==========================================

    @Transient
    public boolean isRentable() {

        return Boolean.TRUE.equals(available)
                && quantity != null
                && quantity > 0
                && hourlyRate != null
                && hourlyRate.compareTo(BigDecimal.ZERO) > 0;
    }

    @Transient
    public boolean isDailyRentalAvailable() {

        return isRentable()
                && dailyRate != null
                && dailyRate.compareTo(BigDecimal.ZERO) > 0;
    }
}