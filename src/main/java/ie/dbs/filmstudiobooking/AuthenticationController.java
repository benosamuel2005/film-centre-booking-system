
package ie.dbs.filmstudiobooking;

import ie.dbs.filmstudiobooking.service.CustomerAccountService;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class AuthenticationController {

    private final CustomerAccountService customerAccountService;

    public AuthenticationController(
            CustomerAccountService customerAccountService) {

        this.customerAccountService = customerAccountService;
    }

    // Display registration page
    @GetMapping("/register")
    public String showRegistrationPage() {

        return "register";
    }

    // Process customer registration
    @PostMapping("/register")
    public String registerCustomer(

            @RequestParam String firstName,
            @RequestParam String lastName,
            @RequestParam String email,

            @RequestParam(required = false)
            String phoneNumber,

            @RequestParam String password,
            @RequestParam String confirmPassword,

            Model model,
            RedirectAttributes redirectAttributes) {

        try {

            customerAccountService.registerCustomer(
                    firstName,
                    lastName,
                    email,
                    phoneNumber,
                    password,
                    confirmPassword
            );

            redirectAttributes.addFlashAttribute(
                    "successMessage",
                    "Registration successful! You can now log in."
            );

            return "redirect:/login";

        } catch (IllegalArgumentException exception) {

            model.addAttribute(
                    "errorMessage",
                    exception.getMessage()
            );

        } catch (DataIntegrityViolationException exception) {

            model.addAttribute(
                    "errorMessage",
                    "Registration could not be completed. "
                            + "Please check your details or contact support."
            );
        }

        // Preserve entered details if registration fails
        model.addAttribute("firstName", firstName);
        model.addAttribute("lastName", lastName);
        model.addAttribute("email", email);
        model.addAttribute("phoneNumber", phoneNumber);

        return "register";
    }

    // Display login page
    @GetMapping("/login")
    public String showLoginPage(

            @RequestParam(required = false) String error,
            @RequestParam(required = false) String logout,

            Model model) {

        if (error != null) {

            model.addAttribute(
                    "errorMessage",
                    "Invalid email address or password."
            );
        }

        if (logout != null) {

            model.addAttribute(
                    "successMessage",
                    "You have been logged out successfully."
            );
        }

        return "login";
    }
}
