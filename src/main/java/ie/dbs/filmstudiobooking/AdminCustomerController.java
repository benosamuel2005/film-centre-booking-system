
package ie.dbs.filmstudiobooking;

import ie.dbs.filmstudiobooking.model.Customer;
import ie.dbs.filmstudiobooking.repository.CustomerRepository;
import ie.dbs.filmstudiobooking.repository.BookingRepository;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.security.Principal;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.HashMap;
import java.util.Locale;

@Controller
@RequestMapping("/admin/customers")
public class AdminCustomerController {

    private final CustomerRepository customerRepository;
    private final BookingRepository bookingRepository;

    public AdminCustomerController(
            CustomerRepository customerRepository,
            BookingRepository bookingRepository) {

        this.customerRepository = customerRepository;
        this.bookingRepository = bookingRepository;
    }

    // ==========================================
    // CUSTOMER MANAGEMENT PAGE
    // ==========================================

    @GetMapping
    public String customers(
            @RequestParam(defaultValue = "") String keyword,
            @RequestParam(defaultValue = "ALL") String status,
            Model model,
            Principal principal) {

        List<Customer> allCustomers =
                customerRepository.findAll()
                        .stream()
                        .filter(c -> "CUSTOMER".equalsIgnoreCase(
                                c.getRole()))
                        .sorted(Comparator.comparing(
                                Customer::getCustomerId).reversed())
                        .toList();

        long totalCustomers = allCustomers.size();

        long registeredCustomers = allCustomers.stream()
                .filter(Customer::isRegistered)
                .count();

        long guestCustomers =
                totalCustomers - registeredCustomers;

        long activeCustomers = allCustomers.stream()
                .filter(c -> Boolean.TRUE.equals(c.getActive()))
                .count();

        long inactiveCustomers =
                totalCustomers - activeCustomers;

        String search = keyword.trim()
                .toLowerCase(Locale.ROOT);

        List<Customer> filteredCustomers =
                allCustomers.stream()

                        .filter(c -> search.isEmpty()
                                || matches(c.getFullName(), search)
                                || matches(c.getEmail(), search)
                                || matches(c.getPhoneNumber(), search))

                        .filter(c -> switch (
                                status.toUpperCase(Locale.ROOT)) {

                            case "ACTIVE" ->
                                    Boolean.TRUE.equals(c.getActive());

                            case "INACTIVE" ->
                                    !Boolean.TRUE.equals(c.getActive());

                            case "REGISTERED" ->
                                    c.isRegistered();

                            case "GUEST" ->
                                    !c.isRegistered();

                            default -> true;
                        })

                        .toList();

        Map<Long, Integer> bookingCounts = new HashMap<>();

        for (Customer customer : filteredCustomers) {

            bookingCounts.put(
                    customer.getCustomerId(),

                    bookingRepository
                            .findByCustomer_CustomerId(
                                    customer.getCustomerId())
                            .size()
            );
        }

        model.addAttribute("adminEmail", principal.getName());

        model.addAttribute("customers", filteredCustomers);

        model.addAttribute("totalCustomers", totalCustomers);

        model.addAttribute("registeredCustomers",
                registeredCustomers);

        model.addAttribute("guestCustomers", guestCustomers);

        model.addAttribute("activeCustomers", activeCustomers);

        model.addAttribute("inactiveCustomers",
                inactiveCustomers);

        model.addAttribute("bookingCounts", bookingCounts);

        model.addAttribute("keyword", keyword);

        model.addAttribute("status", status);

        return "admin/customers";
    }

    // ==========================================
    // ACTIVATE OR DEACTIVATE CUSTOMER
    // ==========================================

    @Transactional
    @PostMapping("/{id}/toggle-status")
    public String toggleStatus(
            @PathVariable Long id,
            RedirectAttributes redirectAttributes) {

        Customer customer = customerRepository
                .findByIdForUpdate(id)
                .orElse(null);

        if (customer == null) {

            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    "Customer not found.");

            return "redirect:/admin/customers";
        }

        // Protect administrators and venue owners

        if (!"CUSTOMER".equalsIgnoreCase(customer.getRole())) {

            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    "This account cannot be modified.");

            return "redirect:/admin/customers";
        }

        // Only registered accounts can be disabled

        if (!customer.isRegistered()) {

            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    "Guest records do not have login accounts.");

            return "redirect:/admin/customers";
        }

        boolean newStatus =
                !Boolean.TRUE.equals(customer.getActive());

        customer.setActive(newStatus);

        customerRepository.save(customer);

        redirectAttributes.addFlashAttribute(
                "successMessage",

                newStatus
                        ? "Customer account activated successfully."
                        : "Customer account deactivated successfully."
        );

        return "redirect:/admin/customers";
    }

    // ==========================================
    // SEARCH HELPER
    // ==========================================

    private boolean matches(String value, String search) {

        return value != null
                && value.toLowerCase(Locale.ROOT)
                .contains(search);
    }
}
