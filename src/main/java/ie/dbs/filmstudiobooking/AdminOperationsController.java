
package ie.dbs.filmstudiobooking;

import jakarta.persistence.EntityManager;

import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Controller
@RequestMapping("/admin")
@Transactional(readOnly = true)
public class AdminOperationsController {

    private final EntityManager entityManager;

    public AdminOperationsController(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    // ==========================================
    // STUDIO RENTAL MANAGEMENT
    // ==========================================

    @GetMapping("/studio-rentals")
    public String studioRentals(
            @RequestParam(defaultValue = "") String search,
            @RequestParam(defaultValue = "ALL") String status,
            Model model,
            Principal principal) {

        return loadPage(
                "RoomRental",
                "Studio Rental Management",
                "studio-rentals",
                "Manage studio and production room rental records.",
                search, status, model, principal
        );
    }




    // ==========================================
    // PAYMENT MANAGEMENT
    // ==========================================

    @GetMapping("/payments")
    public String payments(
            @RequestParam(defaultValue = "") String search,
            @RequestParam(defaultValue = "ALL") String status,
            Model model,
            Principal principal) {

        return loadPage(
                "Payment",
                "Payment Management",
                "payments",
                "Monitor payment transactions and invoice records.",
                search, status, model, principal
        );
    }

    // ==========================================
    // SHARED MANAGEMENT PAGE
    // ==========================================

    private String loadPage(
            String entity,
            String title,
            String module,
            String description,
            String search,
            String status,
            Model model,
            Principal principal) {

        List<?> records = entityManager.createQuery(
                "SELECT e FROM " + entity + " e"
        ).getResultList();

        List<Map<String, Object>> rows = new ArrayList<>();
        Set<String> statuses = new TreeSet<>();

        long successful = 0;
        long pending = 0;
        long other = 0;

        BigDecimal totalAmount = BigDecimal.ZERO;

        String keyword = search.trim()
                .toLowerCase(Locale.ROOT);

        for (Object record : records) {

            Object id;
            Object customer = read(record, "getCustomer");
            Object service = null;
            Object venue = null;
            Object amount;
            Object date;
            Object endDate;
            Object reference = null;

            String details = "";
            String recordStatus;

            // STUDIO RENTALS

            if ("RoomRental".equals(entity)) {

                id = read(record, "getRentalId");

                service = read(record, "getRoom");

                venue = read(service, "getVenue");

                amount = read(record,
                        "getTotalAmount",
                        "getTotalPrice",
                        "getRentalAmount",
                        "getTotalCost");

                date = read(record, "getStartTime");

                endDate = read(record, "getEndTime");

                recordStatus = display(
                        read(record, "getStatus"));

                // EQUIPMENT RENTALS

            } else if ("EquipmentRental".equals(entity)) {

                id = read(record, "getEquipmentRentalId");

                service = read(record, "getEquipment");

                venue = read(service, "getVenue");

                amount = read(record,
                        "getTotalAmount",
                        "getTotalPrice",
                        "getRentalAmount",
                        "getTotalCost");

                date = read(record,
                        "getStartTime",
                        "getStartDate",
                        "getRentalDate");

                endDate = read(record,
                        "getEndTime",
                        "getEndDate",
                        "getReturnDate");

                recordStatus = display(
                        read(record,
                                "getStatus",
                                "getRentalStatus"));

                Object quantity = read(record, "getQuantity");

                if (quantity != null) {
                    details = "Quantity: " + quantity;
                }

                // MEMBERSHIPS

            } else if ("Subscription".equals(entity)) {

                id = read(record, "getSubscriptionId");

                Object platformPlan =
                        read(record, "getPlatformPlan");

                Object venuePlan =
                        read(record, "getVenuePlan");

                service = platformPlan != null
                        ? platformPlan : venuePlan;

                venue = read(venuePlan, "getVenue");

                amount = read(record,
                        "getSubscriptionPrice",
                        "getTotalAmount",
                        "getPrice");

                date = read(record,
                        "getStartDate",
                        "getStartTime",
                        "getCreatedAt");

                endDate = read(record,
                        "getEndDate",
                        "getEndTime",
                        "getExpiryDate");

                recordStatus = display(
                        read(record,
                                "getStatus",
                                "getSubscriptionStatus"));

                details = platformPlan != null
                        ? "Platform Membership"
                        : "Venue Membership";

                Object cycle = read(record, "getBillingCycle");

                if (cycle != null) {
                    details += " | " + cycle;
                }

                // PAYMENTS

            } else {

                id = read(record, "getPaymentId");

                Object invoice = read(record, "getInvoice");

                Object booking = read(invoice, "getBooking");

                Object roomRental =
                        read(invoice, "getRoomRental");

                Object equipmentRental =
                        read(invoice, "getEquipmentRental");

                Object subscription =
                        read(invoice, "getSubscription");

                if (booking != null) {

                    customer = read(booking, "getCustomer");

                    service = read(
                            read(booking, "getEventSession"),
                            "getMovie");

                } else if (roomRental != null) {

                    customer = read(roomRental, "getCustomer");

                    service = read(roomRental, "getRoom");

                } else if (equipmentRental != null) {

                    customer = read(
                            equipmentRental, "getCustomer");

                    service = read(
                            equipmentRental, "getEquipment");

                } else if (subscription != null) {

                    customer = read(
                            subscription, "getCustomer");

                    service = read(
                            subscription, "getPlatformPlan");

                    if (service == null) {
                        service = read(
                                subscription, "getVenuePlan");
                    }
                }

                amount = read(record, "getAmount");

                date = read(record, "getPaymentDate");

                endDate = null;

                recordStatus = display(
                        read(record, "getPaymentStatus"));

                reference = read(
                        record, "getTransactionReference");

                details = display(
                        read(invoice, "getInvoiceType"));

                Object invoiceId =
                        read(invoice, "getInvoiceId");

                if (invoiceId != null) {
                    details += " | INV-" + invoiceId;
                }

                Object method =
                        read(record, "getPaymentMethod");

                venue = read(method, "getName");
            }

            // ==========================================
            // STATISTICS
            // ==========================================

            statuses.add(recordStatus);

            boolean isSuccessful =
                    "CONFIRMED".equalsIgnoreCase(recordStatus)
                            || "COMPLETED".equalsIgnoreCase(recordStatus)
                            || "ACTIVE".equalsIgnoreCase(recordStatus)
                            || "PAID".equalsIgnoreCase(recordStatus);

            if (isSuccessful) {
                successful++;
            } else if ("PENDING".equalsIgnoreCase(recordStatus)) {
                pending++;
            } else {
                other++;
            }

            if (isSuccessful && amount instanceof Number) {
                totalAmount = totalAmount.add(
                        new BigDecimal(amount.toString()));
            }

            // ==========================================
            // CUSTOMER AND SERVICE INFORMATION
            // ==========================================

            String customerName = display(
                    read(customer, "getFullName"));

            String email = display(
                    read(customer, "getEmail"));

            String serviceName = display(
                    read(service,
                            "getName",
                            "getTitle",
                            "getPlanName",
                            "getEquipmentName"));

            String venueName;

            if (venue instanceof String) {
                venueName = venue.toString();
            } else {
                venueName = display(read(venue, "getName"));
            }

            // ==========================================
            // SEARCH AND FILTER
            // ==========================================

            String searchable = (
                    display(id) + " "
                            + customerName + " "
                            + email + " "
                            + serviceName + " "
                            + venueName + " "
                            + details + " "
                            + display(reference)
            ).toLowerCase(Locale.ROOT);

            if (!searchable.contains(keyword)) {
                continue;
            }

            if (!"ALL".equalsIgnoreCase(status)
                    && !recordStatus.equalsIgnoreCase(status)) {
                continue;
            }

            Map<String, Object> row = new LinkedHashMap<>();

            row.put("id", display(id));

            row.put("sortId",
                    id instanceof Number
                            ? ((Number) id).longValue()
                            : 0L);

            row.put("customer", customerName);
            row.put("email", email);
            row.put("service", serviceName);
            row.put("venue", venueName);
            row.put("details", details);
            row.put("amount", money(amount));
            row.put("date", formatDate(date));
            row.put("endDate", formatDate(endDate));
            row.put("status", recordStatus);
            row.put("reference", display(reference));

            row.put("statusClass",
                    isSuccessful ? "status-green"
                            : "PENDING".equalsIgnoreCase(recordStatus)
                            ? "status-yellow"
                            : "status-red");

            rows.add(row);
        }

        rows.sort((a, b) -> Long.compare(
                (Long) b.get("sortId"),
                (Long) a.get("sortId")
        ));

        model.addAttribute("adminEmail", principal.getName());
        model.addAttribute("title", title);
        model.addAttribute("module", module);
        model.addAttribute("description", description);
        model.addAttribute("rows", rows);

        model.addAttribute("totalRecords", records.size());
        model.addAttribute("successfulRecords", successful);
        model.addAttribute("pendingRecords", pending);
        model.addAttribute("otherRecords", other);
        model.addAttribute("totalAmount", money(totalAmount));

        model.addAttribute("statuses", statuses);
        model.addAttribute("search", search);
        model.addAttribute("selectedStatus", status);

        model.addAttribute("pageUrl", "/admin/" + module);

        return "admin/operations";
    }

    // ==========================================
    // SHARED FIELD READER
    // ==========================================

    private Object read(Object object, String... getters) {

        if (object == null) {
            return null;
        }

        for (String getter : getters) {

            try {

                Object result = object.getClass()
                        .getMethod(getter)
                        .invoke(object);

                if (result != null) {
                    return result;
                }

            } catch (ReflectiveOperationException ignored) {
                // Try another supported getter.
            }
        }

        return null;
    }

    private String display(Object value) {
        return value == null ? "—" : value.toString();
    }

    private String money(Object value) {

        if (value == null) {
            return "—";
        }

        try {

            return String.format(
                    Locale.US,
                    "€%,.2f",
                    new BigDecimal(value.toString())
            );

        } catch (NumberFormatException exception) {
            return "—";
        }
    }

    private String formatDate(Object value) {

        if (value == null) {
            return "—";
        }

        if (value instanceof LocalDateTime dateTime) {

            return dateTime.format(
                    DateTimeFormatter.ofPattern(
                            "dd MMM yyyy HH:mm"));
        }

        if (value instanceof java.time.LocalDate date) {

            return date.format(
                    DateTimeFormatter.ofPattern(
                            "dd MMM yyyy"));
        }

        return value.toString();
    }
}
