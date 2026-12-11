
package ie.dbs.filmstudiobooking;

import ie.dbs.filmstudiobooking.model.Booking;
import ie.dbs.filmstudiobooking.model.Invoice;
import ie.dbs.filmstudiobooking.model.Payment;
import ie.dbs.filmstudiobooking.repository.BookingRepository;
import ie.dbs.filmstudiobooking.repository.PaymentRepository;

import jakarta.persistence.EntityManager;

import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.math.BigDecimal;
import java.util.*;

@Controller
@RequestMapping("/admin/bookings")
public class AdminBookingController {

    private final BookingRepository bookingRepository;
    private final PaymentRepository paymentRepository;
    private final EntityManager entityManager;

    public AdminBookingController(
            BookingRepository bookingRepository,
            PaymentRepository paymentRepository,
            EntityManager entityManager) {

        this.bookingRepository = bookingRepository;
        this.paymentRepository = paymentRepository;
        this.entityManager = entityManager;
    }

    @GetMapping
    @Transactional(readOnly = true)
    public String bookings(
            @RequestParam(defaultValue = "") String search,
            @RequestParam(defaultValue = "ALL") String status,
            Model model,
            Principal principal) {

        List<Booking> bookings = bookingRepository.findAll();

        bookings.sort(
                Comparator.comparing(Booking::getBookingDate)
                        .reversed()
        );

        Map<Long, Invoice> invoices = new HashMap<>();

        entityManager.createQuery(
                "SELECT i FROM Invoice i WHERE i.booking IS NOT NULL",
                Invoice.class
        ).getResultList().forEach(invoice ->
                invoices.put(
                        invoice.getBooking().getBookingId(),
                        invoice
                )
        );

        Map<Long, BigDecimal> completedPayments = new HashMap<>();

        for (Payment payment :
                paymentRepository.findByInvoice_BookingIsNotNull()) {

            if ("COMPLETED".equals(payment.getPaymentStatus())) {

                Long bookingId = payment.getInvoice()
                        .getBooking().getBookingId();

                completedPayments.merge(
                        bookingId,
                        payment.getAmount(),
                        BigDecimal::add
                );
            }
        }

        long confirmed = 0;
        long pending = 0;
        long cancelled = 0;

        BigDecimal totalCollected = BigDecimal.ZERO;

        List<Map<String, Object>> rows = new ArrayList<>();
        Set<String> statuses = new TreeSet<>();

        String keyword = search.trim().toLowerCase(Locale.ROOT);

        for (Booking booking : bookings) {

            String bookingStatus = booking.getBookingStatus();

            statuses.add(bookingStatus);

            if ("CONFIRMED".equals(bookingStatus)) confirmed++;
            if ("PENDING".equals(bookingStatus)) pending++;
            if ("CANCELLED".equals(bookingStatus)) cancelled++;

            Long id = booking.getBookingId();

            Invoice invoice = invoices.get(id);

            String paymentStatus = invoice == null
                    ? "NO INVOICE"
                    : invoice.getPaymentStatus();

            BigDecimal paidAmount = completedPayments.getOrDefault(
                    id, BigDecimal.ZERO
            );

            totalCollected = totalCollected.add(paidAmount);

            var session = booking.getEventSession();
            var customer = booking.getCustomer();
            var room = session.getRoom();

            String movie = session.getMovie() != null
                    ? session.getMovie().getTitle()
                    : session.getTitle();

            String venue = room.getVenue().getName();

            String searchable = (
                    id + " " +
                            customer.getFullName() + " " +
                            customer.getEmail() + " " +
                            movie + " " +
                            venue + " " +
                            room.getName()
            ).toLowerCase(Locale.ROOT);

            if (!searchable.contains(keyword)) continue;

            if (!"ALL".equalsIgnoreCase(status)
                    && !bookingStatus.equalsIgnoreCase(status)) {
                continue;
            }

            Map<String, Object> row = new HashMap<>();

            row.put("id", id);
            row.put("customer", customer.getFullName());
            row.put("email", customer.getEmail());
            row.put("movie", movie);
            row.put("venue", venue);
            row.put("room", room.getName());
            row.put("screeningTime", session.getStartTime());
            row.put("bookingDate", booking.getBookingDate());
            row.put("tickets", booking.getNumberOfTickets());
            row.put("originalAmount", booking.getOriginalAmount());
            row.put("discount", booking.getDiscountAmount());
            row.put("total", booking.getTotalAmount());
            row.put("status", bookingStatus);
            row.put("paymentStatus", paymentStatus);
            row.put("paidAmount", paidAmount);

            rows.add(row);
        }

        model.addAttribute("adminEmail", principal.getName());
        model.addAttribute("bookings", rows);
        model.addAttribute("totalBookings", bookings.size());
        model.addAttribute("confirmedBookings", confirmed);
        model.addAttribute("pendingBookings", pending);
        model.addAttribute("cancelledBookings", cancelled);
        model.addAttribute("totalCollected", totalCollected);
        model.addAttribute("statuses", statuses);
        model.addAttribute("search", search);
        model.addAttribute("selectedStatus", status);

        return "admin/bookings";
    }
}
