
package ie.dbs.filmstudiobooking.model;

import jakarta.persistence.*;

@Entity
@Table(
        name = "ticket_allocations",
        uniqueConstraints = @UniqueConstraint(
                columnNames = {"ticket_price_id"}
        )
)
public class TicketAllocation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "allocation_id")
    private Long allocationId;

    @OneToOne
    @JoinColumn(name = "ticket_price_id", nullable = false)
    private TicketPrice ticketPrice;

    @Column(name = "total_tickets", nullable = false)
    private Integer totalTickets;

    @Column(name = "reserved_tickets", nullable = false)
    private Integer reservedTickets = 0;

    public TicketAllocation() {
    }

    public TicketAllocation(TicketPrice ticketPrice,
                            Integer totalTickets) {
        this.ticketPrice = ticketPrice;
        this.totalTickets = totalTickets;
        this.reservedTickets = 0;
    }

    public Long getAllocationId() {
        return allocationId;
    }

    public void setAllocationId(Long allocationId) {
        this.allocationId = allocationId;
    }

    public TicketPrice getTicketPrice() {
        return ticketPrice;
    }

    public void setTicketPrice(TicketPrice ticketPrice) {
        this.ticketPrice = ticketPrice;
    }

    public Integer getTotalTickets() {
        return totalTickets;
    }

    public void setTotalTickets(Integer totalTickets) {
        this.totalTickets = totalTickets;
    }

    public Integer getReservedTickets() {
        return reservedTickets;
    }

    public void setReservedTickets(Integer reservedTickets) {
        this.reservedTickets = reservedTickets;
    }

    @Transient
    public Integer getAvailableTickets() {
        if (totalTickets == null || reservedTickets == null) {
            return 0;
        }
        return totalTickets - reservedTickets;
    }
}
