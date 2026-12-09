
package ie.dbs.filmstudiobooking.config;

import org.springframework.security.authentication.AnonymousAuthenticationToken;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import org.springframework.ui.Model;

import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

@ControllerAdvice
public class GlobalControllerAdvice {

    // ==========================================
    // GLOBAL AUTHENTICATION INFORMATION
    // ==========================================

    @ModelAttribute
    public void addGlobalAttributes(Model model) {

        Authentication authentication =
                SecurityContextHolder.getContext()
                        .getAuthentication();

        boolean loggedIn =
                authentication != null
                        && authentication.isAuthenticated()
                        && !(authentication instanceof
                        AnonymousAuthenticationToken);

        // Default visitor information

        model.addAttribute("loggedIn", loggedIn);

        model.addAttribute("currentUser", null);

        model.addAttribute("currentUserRole", null);

        model.addAttribute("isCustomer", false);

        model.addAttribute("isAdmin", false);

        model.addAttribute("isVenueOwner", false);

        // Authenticated account information

        if (loggedIn) {

            String role = authentication.getAuthorities()
                    .stream()
                    .map(GrantedAuthority::getAuthority)
                    .findFirst()
                    .orElse("");

            model.addAttribute(
                    "currentUser",
                    authentication.getName()
            );

            model.addAttribute(
                    "currentUserRole",
                    role
            );

            model.addAttribute(
                    "isCustomer",
                    "ROLE_CUSTOMER".equals(role)
            );

            model.addAttribute(
                    "isAdmin",
                    "ROLE_ADMIN".equals(role)
            );

            model.addAttribute(
                    "isVenueOwner",
                    "ROLE_VENUE_OWNER".equals(role)
            );
        }
    }
}
