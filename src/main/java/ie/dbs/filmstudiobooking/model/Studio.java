package ie.dbs.filmstudiobooking.model;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
public class Studio {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Existing studio details

    private String name;
    private String location;
    private int capacity;
    private boolean available;

    // Associated venue

    @ManyToOne
    @JoinColumn(name = "venue_id")
    private Venue venue;

    // Additional studio details

    @Column(length = 2000)
    private String description;

    @Column(name = "studio_type")
    private String studioType;

    @Column(name = "hourly_rate", precision = 10, scale = 2)
    private BigDecimal hourlyRate;

    @Column(name = "daily_rate", precision = 10, scale = 2)
    private BigDecimal dailyRate;

    @Column(name = "image_url", length = 1000)
    private String imageUrl;

    @Column(length = 2000)
    private String facilities;

    @Column(name = "floor_area")
    private Double floorArea;

    // Empty constructor

    public Studio() {
    }

    // Existing constructor

    public Studio(Long id, String name, String location,
                  int capacity, boolean available) {

        this.id = id;
        this.name = name;
        this.location = location;
        this.capacity = capacity;
        this.available = available;
    }

    // Extended constructor

    public Studio(String name,
                  String location,
                  int capacity,
                  boolean available,
                  Venue venue,
                  String description,
                  String studioType,
                  BigDecimal hourlyRate,
                  BigDecimal dailyRate,
                  String imageUrl,
                  String facilities,
                  Double floorArea) {

        this.name = name;
        this.location = location;
        this.capacity = capacity;
        this.available = available;
        this.venue = venue;
        this.description = description;
        this.studioType = studioType;
        this.hourlyRate = hourlyRate;
        this.dailyRate = dailyRate;
        this.imageUrl = imageUrl;
        this.facilities = facilities;
        this.floorArea = floorArea;
    }

    // Getters and Setters

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getLocation() {
        return location;
    }

    public void setLocation(String location) {
        this.location = location;
    }

    public int getCapacity() {
        return capacity;
    }

    public void setCapacity(int capacity) {
        this.capacity = capacity;
    }

    public boolean isAvailable() {
        return available;
    }

    public void setAvailable(boolean available) {
        this.available = available;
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

    public String getStudioType() {
        return studioType;
    }

    public void setStudioType(String studioType) {
        this.studioType = studioType;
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

    public String getImageUrl() {
        return imageUrl;
    }

    public void setImageUrl(String imageUrl) {
        this.imageUrl = imageUrl;
    }

    public String getFacilities() {
        return facilities;
    }

    public void setFacilities(String facilities) {
        this.facilities = facilities;
    }

    public Double getFloorArea() {
        return floorArea;
    }

    public void setFloorArea(Double floorArea) {
        this.floorArea = floorArea;
    }
}