
package ie.dbs.filmstudiobooking.model;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "discount_rules")
public class DiscountRule {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "rule_id")
    private Long ruleId;

    @ManyToOne
    @JoinColumn(name = "promotion_id", nullable = false)
    private Promotion promotion;

    @Column(name = "rule_name", nullable = false)
    private String ruleName;

    @Column(name = "minimum_booking_amount",
            precision = 10, scale = 2)
    private BigDecimal minimumBookingAmount;

    @Column(name = "minimum_ticket_quantity")
    private Integer minimumTicketQuantity;

    @Column(name = "maximum_discount_amount",
            precision = 10, scale = 2)
    private BigDecimal maximumDiscountAmount;

    @Column(name = "is_active", nullable = false)
    private Boolean active = true;

    public DiscountRule() {
    }

    public DiscountRule(
            Promotion promotion,
            String ruleName,
            BigDecimal minimumBookingAmount,
            Integer minimumTicketQuantity,
            BigDecimal maximumDiscountAmount) {

        this.promotion = promotion;
        this.ruleName = ruleName;
        this.minimumBookingAmount = minimumBookingAmount;
        this.minimumTicketQuantity = minimumTicketQuantity;
        this.maximumDiscountAmount = maximumDiscountAmount;
    }

    public Long getRuleId() {
        return ruleId;
    }

    public void setRuleId(Long ruleId) {
        this.ruleId = ruleId;
    }

    public Promotion getPromotion() {
        return promotion;
    }

    public void setPromotion(Promotion promotion) {
        this.promotion = promotion;
    }

    public String getRuleName() {
        return ruleName;
    }

    public void setRuleName(String ruleName) {
        this.ruleName = ruleName;
    }

    public BigDecimal getMinimumBookingAmount() {
        return minimumBookingAmount;
    }

    public void setMinimumBookingAmount(
            BigDecimal minimumBookingAmount) {
        this.minimumBookingAmount = minimumBookingAmount;
    }

    public Integer getMinimumTicketQuantity() {
        return minimumTicketQuantity;
    }

    public void setMinimumTicketQuantity(
            Integer minimumTicketQuantity) {
        this.minimumTicketQuantity = minimumTicketQuantity;
    }

    public BigDecimal getMaximumDiscountAmount() {
        return maximumDiscountAmount;
    }

    public void setMaximumDiscountAmount(
            BigDecimal maximumDiscountAmount) {
        this.maximumDiscountAmount = maximumDiscountAmount;
    }

    public Boolean getActive() {
        return active;
    }

    public void setActive(Boolean active) {
        this.active = active;
    }
}
