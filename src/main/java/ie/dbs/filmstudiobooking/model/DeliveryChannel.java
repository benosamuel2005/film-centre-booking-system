
package ie.dbs.filmstudiobooking.model;

import jakarta.persistence.*;

@Entity
@Table(name = "delivery_channels")
public class DeliveryChannel {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "channel_id")
    private Long channelId;

    @ManyToOne
    @JoinColumn(name = "notification_id", nullable = false)
    private Notification notification;

    @Column(name = "channel_type", nullable = false)
    private String channelType;

    @Column(name = "recipient_address", nullable = false)
    private String recipientAddress;

    @Column(name = "delivery_status", nullable = false)
    private String deliveryStatus = "PENDING";

    @Column(name = "delivery_attempts", nullable = false)
    private Integer deliveryAttempts = 0;

    @Column(name = "is_active", nullable = false)
    private Boolean active = true;

    public DeliveryChannel() {
    }

    public DeliveryChannel(
            Notification notification,
            String channelType,
            String recipientAddress) {

        this.notification = notification;
        this.channelType = channelType;
        this.recipientAddress = recipientAddress;
    }

    public Long getChannelId() {
        return channelId;
    }

    public void setChannelId(Long channelId) {
        this.channelId = channelId;
    }

    public Notification getNotification() {
        return notification;
    }

    public void setNotification(Notification notification) {
        this.notification = notification;
    }

    public String getChannelType() {
        return channelType;
    }

    public void setChannelType(String channelType) {
        this.channelType = channelType;
    }

    public String getRecipientAddress() {
        return recipientAddress;
    }

    public void setRecipientAddress(String recipientAddress) {
        this.recipientAddress = recipientAddress;
    }

    public String getDeliveryStatus() {
        return deliveryStatus;
    }

    public void setDeliveryStatus(String deliveryStatus) {
        this.deliveryStatus = deliveryStatus;
    }

    public Integer getDeliveryAttempts() {
        return deliveryAttempts;
    }

    public void setDeliveryAttempts(Integer deliveryAttempts) {
        this.deliveryAttempts = deliveryAttempts;
    }

    public Boolean getActive() {
        return active;
    }

    public void setActive(Boolean active) {
        this.active = active;
    }
}
