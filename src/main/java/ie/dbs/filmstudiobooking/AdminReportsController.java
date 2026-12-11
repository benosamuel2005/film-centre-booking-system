
package ie.dbs.filmstudiobooking;

import ie.dbs.filmstudiobooking.model.*;
import ie.dbs.filmstudiobooking.repository.*;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.security.Principal;
import java.time.YearMonth;
import java.util.*;
import java.util.stream.Collectors;

@Controller
@RequestMapping("/admin")
@Transactional(readOnly = true)
public class AdminReportsController {

    private final BookingRepository bookingRepository;
    private final PaymentRepository paymentRepository;
    private final RoomRentalRepository roomRentalRepository;
    private final EquipmentRentalRepository equipmentRentalRepository;
    private final SubscriptionRepository subscriptionRepository;
    private final CustomerRepository customerRepository;
    private final VenueRepository venueRepository;
    private final AuditLogRepository auditLogRepository;

    public AdminReportsController(
            BookingRepository bookingRepository,
            PaymentRepository paymentRepository,
            RoomRentalRepository roomRentalRepository,
            EquipmentRentalRepository equipmentRentalRepository,
            SubscriptionRepository subscriptionRepository,
            CustomerRepository customerRepository,
            VenueRepository venueRepository,
            AuditLogRepository auditLogRepository) {

        this.bookingRepository = bookingRepository;
        this.paymentRepository = paymentRepository;
        this.roomRentalRepository = roomRentalRepository;
        this.equipmentRentalRepository = equipmentRentalRepository;
        this.subscriptionRepository = subscriptionRepository;
        this.customerRepository = customerRepository;
        this.venueRepository = venueRepository;
        this.auditLogRepository = auditLogRepository;
    }

    // ==========================================
    // REPORTS AND ANALYTICS
    // ==========================================

    @GetMapping("/reports")
    public String reports(Model model, Principal principal) {

        List<Booking> bookings = bookingRepository.findAll();

        List<Payment> payments = paymentRepository.findAll();

        List<Payment> completedPayments = payments.stream()
                .filter(p -> "COMPLETED".equalsIgnoreCase(
                        p.getPaymentStatus()))
                .toList();

        BigDecimal totalRevenue = completedPayments.stream()
                .map(Payment::getAmount)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        long registeredCustomers = customerRepository.findAll()
                .stream()
                .filter(c -> "CUSTOMER".equalsIgnoreCase(c.getRole()))
                .filter(Customer::isRegistered)
                .count();

        Map<String, Long> bookingStatuses = bookings.stream()
                .collect(Collectors.groupingBy(
                        b -> b.getBookingStatus() == null
                                ? "UNKNOWN"
                                : b.getBookingStatus(),
                        TreeMap::new,
                        Collectors.counting()));

        Map<String, Long> paymentStatuses = payments.stream()
                .collect(Collectors.groupingBy(
                        p -> p.getPaymentStatus() == null
                                ? "UNKNOWN"
                                : p.getPaymentStatus(),
                        TreeMap::new,
                        Collectors.counting()));

        Map<String, BigDecimal> paymentMethods = new TreeMap<>();

        for (Payment payment : completedPayments) {

            String method = payment.getPaymentMethod() != null
                    ? payment.getPaymentMethod().getName()
                    : "Unknown";

            if (method == null) {
                method = "Unknown";
            }

            if (payment.getAmount() != null) {
                paymentMethods.merge(
                        method,
                        payment.getAmount(),
                        BigDecimal::add);
            }
        }

        // Last six months of completed payments

        Map<String, BigDecimal> monthlyRevenue =
                new LinkedHashMap<>();

        YearMonth currentMonth = YearMonth.now();

        for (int i = 5; i >= 0; i--) {

            YearMonth month = currentMonth.minusMonths(i);

            monthlyRevenue.put(
                    month.toString(),
                    BigDecimal.ZERO);
        }

        for (Payment payment : completedPayments) {

            if (payment.getPaymentDate() == null
                    || payment.getAmount() == null) {
                continue;
            }

            String month = YearMonth.from(
                    payment.getPaymentDate()).toString();

            if (monthlyRevenue.containsKey(month)) {

                monthlyRevenue.merge(
                        month,
                        payment.getAmount(),
                        BigDecimal::add);
            }
        }

        BigDecimal totalDiscounts = bookings.stream()
                .filter(b -> "CONFIRMED".equalsIgnoreCase(
                        b.getBookingStatus())
                        || "COMPLETED".equalsIgnoreCase(
                        b.getBookingStatus()))
                .map(Booking::getDiscountAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        long totalTickets = bookings.stream()
                .filter(b -> "CONFIRMED".equalsIgnoreCase(
                        b.getBookingStatus())
                        || "COMPLETED".equalsIgnoreCase(
                        b.getBookingStatus()))
                .map(Booking::getNumberOfTickets)
                .filter(Objects::nonNull)
                .mapToLong(Integer::longValue)
                .sum();

        model.addAttribute("adminEmail", principal.getName());

        model.addAttribute("totalRevenue", totalRevenue);
        model.addAttribute("totalBookings", bookings.size());
        model.addAttribute("totalTickets", totalTickets);
        model.addAttribute("totalCustomers", registeredCustomers);
        model.addAttribute("totalVenues", venueRepository.count());

        model.addAttribute("totalStudioRentals",
                roomRentalRepository.count());

        model.addAttribute("totalEquipmentRentals",
                equipmentRentalRepository.count());

        model.addAttribute("totalSubscriptions",
                subscriptionRepository.count());

        model.addAttribute("totalPayments", payments.size());

        model.addAttribute("successfulPayments",
                completedPayments.size());

        model.addAttribute("totalDiscounts", totalDiscounts);

        model.addAttribute("bookingStatuses", bookingStatuses);
        model.addAttribute("paymentStatuses", paymentStatuses);
        model.addAttribute("paymentMethods", paymentMethods);
        model.addAttribute("monthlyRevenue", monthlyRevenue);

        return "admin/reports";
    }

    // ==========================================
    // AUDIT LOG MANAGEMENT
    // ==========================================

    @GetMapping("/audit-logs")
    public String auditLogs(
            @RequestParam(defaultValue = "") String search,
            @RequestParam(defaultValue = "ALL") String action,
            Model model,
            Principal principal) {

        List<AuditLog> allLogs =
                auditLogRepository.findAllByOrderByCreatedAtDesc();

        String keyword = search.trim()
                .toLowerCase(Locale.ROOT);

        List<String> actions = allLogs.stream()
                .map(AuditLog::getAction)
                .filter(Objects::nonNull)
                .distinct()
                .sorted()
                .toList();

        List<AuditLog> filteredLogs = allLogs.stream()

                .filter(log -> "ALL".equalsIgnoreCase(action)
                        || action.equalsIgnoreCase(log.getAction()))

                .filter(log -> keyword.isEmpty()
                        || matches(log.getAuditId(), keyword)
                        || matches(log.getUserId(), keyword)
                        || matches(log.getUserType(), keyword)
                        || matches(log.getAction(), keyword)
                        || matches(log.getEntityName(), keyword)
                        || matches(log.getEntityId(), keyword))

                .toList();

        long administratorLogs = allLogs.stream()
                .filter(log ->
                        "ADMIN".equalsIgnoreCase(log.getUserType())
                                || "ADMINISTRATOR".equalsIgnoreCase(
                                log.getUserType()))
                .count();

        long todayLogs = allLogs.stream()
                .filter(log -> log.getCreatedAt() != null)
                .filter(log -> log.getCreatedAt().toLocalDate()
                        .equals(java.time.LocalDate.now()))
                .count();

        model.addAttribute("adminEmail", principal.getName());
        model.addAttribute("logs", filteredLogs);
        model.addAttribute("totalLogs", allLogs.size());
        model.addAttribute("administratorLogs", administratorLogs);
        model.addAttribute("todayLogs", todayLogs);
        model.addAttribute("actions", actions);
        model.addAttribute("search", search);
        model.addAttribute("selectedAction", action);

        return "admin/audit-logs";
    }

    private boolean matches(Object value, String keyword) {

        return value != null
                && value.toString()
                .toLowerCase(Locale.ROOT)
                .contains(keyword);
    }
}
