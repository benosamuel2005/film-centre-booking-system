
package ie.dbs.filmstudiobooking.model;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(
        name = "ticket_prices",
        uniqueConstraints = @UniqueConstraint(
                columnNames = {"session_id", "ticket_type_id"}
        )
)
public class TicketPrice {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ticket_price_id")
    private Long ticketPriceId;

    @ManyToOne
    @JoinColumn(name = "session_id", nullable = false)
    private EventSession eventSession;

    @ManyToOne
    @JoinColumn(name = "ticket_type_id", nullable = false)
    private TicketType ticketType;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal price;

    public TicketPrice() {
    }

    public TicketPrice(EventSession eventSession,
                       TicketType ticketType,
                       BigDecimal price) {
        this.eventSession = eventSession;
        this.ticketType = ticketType;
        this.price = price;
    }

    public Long getTicketPriceId() {
        return ticketPriceId;
    }

    public void setTicketPriceId(Long ticketPriceId) {
        this.ticketPriceId = ticketPriceId;
    }

    public EventSession getEventSession() {
        return eventSession;
    }

    public void setEventSession(EventSession eventSession) {
        this.eventSession = eventSession;
    }

    public TicketType getTicketType() {
        return ticketType;
    }

    public void setTicketType(TicketType ticketType) {
        this.ticketType = ticketType;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public void setPrice(BigDecimal price) {
        this.price = price;
    }
}
