package ie.dbs.filmstudiobooking;

import ie.dbs.filmstudiobooking.repository.VenueRepository;
import ie.dbs.filmstudiobooking.repository.CustomerRepository;
import ie.dbs.filmstudiobooking.repository.BookingRepository;
import ie.dbs.filmstudiobooking.repository.RoomRentalRepository;
import ie.dbs.filmstudiobooking.repository.EquipmentRentalRepository;
import ie.dbs.filmstudiobooking.repository.PaymentRepository;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import java.security.Principal;
import java.math.BigDecimal;

@Controller
@RequestMapping("/admin")
public class AdminController {

    private final VenueRepository venueRepository;
    private final CustomerRepository customerRepository;
    private final BookingRepository bookingRepository;
    private final RoomRentalRepository roomRentalRepository;
    private final EquipmentRentalRepository equipmentRentalRepository;
    private final PaymentRepository paymentRepository;

    // ==========================================
    // CONSTRUCTOR
    // ==========================================

    public AdminController(
            VenueRepository venueRepository,
            CustomerRepository customerRepository,
            BookingRepository bookingRepository,
            RoomRentalRepository roomRentalRepository,
            EquipmentRentalRepository equipmentRentalRepository,
            PaymentRepository paymentRepository) {

        this.venueRepository = venueRepository;
        this.customerRepository = customerRepository;
        this.bookingRepository = bookingRepository;
        this.roomRentalRepository = roomRentalRepository;
        this.equipmentRentalRepository = equipmentRentalRepository;
        this.paymentRepository = paymentRepository;
    }

    // ==========================================
    // ADMINISTRATOR DASHBOARD
    // ==========================================

    @GetMapping({"", "/", "/dashboard"})
    public String dashboard(Model model, Principal principal) {

        // Administrator information

        model.addAttribute("adminEmail", principal.getName());

        // Total venues

        long totalVenues = venueRepository.count();

        // Registered customers

        long totalCustomers = customerRepository.count();

        // Cinema bookings

        long totalBookings = bookingRepository.count();

        // Studio rentals

        long totalStudioRentals = roomRentalRepository.count();

        // Equipment rentals

        long totalEquipmentRentals = equipmentRentalRepository.count();

        // Total completed payments

        BigDecimal totalRevenue =
                paymentRepository.getTotalCompletedPayments();

        if (totalRevenue == null) {
            totalRevenue = BigDecimal.ZERO;
        }

        // ==========================================
        // DASHBOARD MODEL ATTRIBUTES
        // ==========================================

        model.addAttribute("totalVenues", totalVenues);
        model.addAttribute("totalCustomers", totalCustomers);
        model.addAttribute("totalBookings", totalBookings);
        model.addAttribute("totalStudioRentals", totalStudioRentals);
        model.addAttribute("totalEquipmentRentals", totalEquipmentRentals);
        model.addAttribute("totalRevenue", totalRevenue);

        return "admin/dashboard";
    }
}