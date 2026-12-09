
package ie.dbs.filmstudiobooking.model;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "pricing_plans")
public class PricingPlan {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "pricing_plan_id")
    private Long pricingPlanId;

    @ManyToOne
    @JoinColumn(name = "room_id", nullable = false)
    private Room room;

    @Column(nullable = false)
    private String planName;

    @Column(nullable = false)
    private String pricingType;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal price;

    private String description;

    public PricingPlan() {
    }

    public PricingPlan(Room room, String planName,
                       String pricingType, BigDecimal price,
                       String description) {
        this.room = room;
        this.planName = planName;
        this.pricingType = pricingType;
        this.price = price;
        this.description = description;
    }

    public Long getPricingPlanId() {
        return pricingPlanId;
    }

    public void setPricingPlanId(Long pricingPlanId) {
        this.pricingPlanId = pricingPlanId;
    }

    public Room getRoom() {
        return room;
    }

    public void setRoom(Room room) {
        this.room = room;
    }

    public String getPlanName() {
        return planName;
    }

    public void setPlanName(String planName) {
        this.planName = planName;
    }

    public String getPricingType() {
        return pricingType;
    }

    public void setPricingType(String pricingType) {
        this.pricingType = pricingType;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public void setPrice(BigDecimal price) {
        this.price = price;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }
}
