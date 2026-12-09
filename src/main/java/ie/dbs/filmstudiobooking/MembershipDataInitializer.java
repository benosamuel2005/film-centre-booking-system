
package ie.dbs.filmstudiobooking;

import ie.dbs.filmstudiobooking.model.PlatformMembershipPlan;
import ie.dbs.filmstudiobooking.model.VenueMembershipPlan;
import ie.dbs.filmstudiobooking.model.Venue;
import ie.dbs.filmstudiobooking.repository.PlatformMembershipPlanRepository;
import ie.dbs.filmstudiobooking.repository.VenueMembershipPlanRepository;
import ie.dbs.filmstudiobooking.repository.VenueRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Component
@ConditionalOnProperty(
        name = "filmcentre.seed.memberships",
        havingValue = "true"
)
public class MembershipDataInitializer
        implements CommandLineRunner {

    private final PlatformMembershipPlanRepository platformRepository;
    private final VenueMembershipPlanRepository venuePlanRepository;
    private final VenueRepository venueRepository;

    public MembershipDataInitializer(
            PlatformMembershipPlanRepository platformRepository,
            VenueMembershipPlanRepository venuePlanRepository,
            VenueRepository venueRepository) {

        this.platformRepository = platformRepository;
        this.venuePlanRepository = venuePlanRepository;
        this.venueRepository = venueRepository;
    }

    @Override
    @Transactional
    public void run(String... args) {

        // PLATFORM MEMBERSHIPS

        createPlatformPlan(
                "Basic",
                "Affordable membership for regular film lovers.",
                "5% discount on cinema bookings, studio rentals and equipment rentals.",
                "9.99", "99.99",
                5, 5, 5
        );

        createPlatformPlan(
                "Premium",
                "Enhanced membership for frequent customers.",
                "10% discount on cinema bookings, studio rentals and equipment rentals.",
                "19.99", "199.99",
                10, 10, 10
        );

        createPlatformPlan(
                "Professional",
                "Professional membership for filmmakers and creators.",
                "20% cinema discount, 15% studio discount and 15% equipment discount.",
                "39.99", "399.99",
                20, 15, 15
        );

        // FIND EXISTING VENUES

        Venue dublin = findVenue("Dublin Film Centre");

        Venue creative = findVenue("Creative Film Studios");

        Venue cinematic = findVenue("Cinematic Arts Centre");

        // DUBLIN FILM CENTRE

        createVenuePlan(
                dublin,
                "Basic Member",
                "Entry-level membership for Dublin Film Centre.",
                "8.99", "89.99",
                10, 5, 5
        );

        createVenuePlan(
                dublin,
                "Creator Plus",
                "Enhanced benefits for regular visitors and creators.",
                "16.99", "169.99",
                15, 10, 10
        );

        createVenuePlan(
                dublin,
                "Professional Creator",
                "Advanced membership for professional filmmakers.",
                "29.99", "299.99",
                25, 15, 15
        );

        // CREATIVE FILM STUDIOS

        createVenuePlan(
                creative,
                "Basic Member",
                "Affordable membership for studio customers.",
                "7.99", "79.99",
                5, 10, 5
        );

        createVenuePlan(
                creative,
                "Creator Plus",
                "Enhanced studio and equipment rental benefits.",
                "14.99", "149.99",
                10, 15, 10
        );

        createVenuePlan(
                creative,
                "Professional Creator",
                "Professional membership for production teams.",
                "29.99", "299.99",
                15, 25, 20
        );

        // CINEMATIC ARTS CENTRE

        createVenuePlan(
                cinematic,
                "Basic Member",
                "Entry-level membership for cinematic arts customers.",
                "9.99", "99.99",
                10, 5, 5
        );

        createVenuePlan(
                cinematic,
                "Creator Plus",
                "Enhanced membership for creative professionals.",
                "17.99", "179.99",
                15, 10, 10
        );

        createVenuePlan(
                cinematic,
                "Professional Creator",
                "Advanced cinema and production membership.",
                "34.99", "349.99",
                20, 20, 15
        );

        System.out.println(
                "Membership data initialization completed."
        );
    }

    // FIND VENUE

    private Venue findVenue(String name) {

        List<Venue> matches = venueRepository.findAll()
                .stream()
                .filter(venue ->
                        name.equalsIgnoreCase(venue.getName()))
                .toList();

        if (matches.size() != 1) {

            throw new IllegalStateException(
                    "Expected exactly one venue named: " + name
            );
        }

        return matches.get(0);
    }

    // CREATE PLATFORM MEMBERSHIP

    private void createPlatformPlan(
            String name,
            String description,
            String benefits,
            String monthlyPrice,
            String annualPrice,
            int cinemaDiscount,
            int studioDiscount,
            int equipmentDiscount) {

        boolean exists = platformRepository.findAll()
                .stream()
                .anyMatch(plan ->
                        name.equalsIgnoreCase(plan.getPlanName()));

        if (exists) {
            return;
        }

        PlatformMembershipPlan plan =
                new PlatformMembershipPlan();

        plan.setPlanName(name);
        plan.setDescription(description);
        plan.setBenefits(benefits);

        plan.setMonthlyPrice(new BigDecimal(monthlyPrice));
        plan.setAnnualPrice(new BigDecimal(annualPrice));

        plan.setDurationMonths(1);

        plan.setDiscountPercentage(
                BigDecimal.valueOf(
                        Math.min(cinemaDiscount,
                                Math.min(studioDiscount,
                                        equipmentDiscount))
                )
        );

        plan.setCinemaDiscountPercentage(
                BigDecimal.valueOf(cinemaDiscount)
        );

        plan.setStudioDiscountPercentage(
                BigDecimal.valueOf(studioDiscount)
        );

        plan.setEquipmentDiscountPercentage(
                BigDecimal.valueOf(equipmentDiscount)
        );

        plan.setActive(true);

        platformRepository.save(plan);

        System.out.println(
                "Created platform membership: " + name
        );
    }

    // CREATE VENUE MEMBERSHIP

    private void createVenuePlan(
            Venue venue,
            String name,
            String description,
            String monthlyPrice,
            String annualPrice,
            int cinemaDiscount,
            int studioDiscount,
            int equipmentDiscount) {

        boolean exists = venuePlanRepository.findAll()
                .stream()
                .anyMatch(plan ->
                        plan.getVenue() != null
                                && venue.getVenueId().equals(
                                plan.getVenue().getVenueId())
                                && name.equalsIgnoreCase(
                                plan.getPlanName()));

        if (exists) {
            return;
        }

        VenueMembershipPlan plan =
                new VenueMembershipPlan();

        plan.setVenue(venue);
        plan.setPlanName(name);
        plan.setDescription(description);

        plan.setBenefits(
                cinemaDiscount + "% discount on cinema bookings, "
                        + studioDiscount + "% discount on studio rentals and "
                        + equipmentDiscount + "% discount on equipment rentals "
                        + "at " + venue.getName() + "."
        );

        plan.setMonthlyPrice(new BigDecimal(monthlyPrice));
        plan.setAnnualPrice(new BigDecimal(annualPrice));

        plan.setDurationMonths(1);

        plan.setDiscountPercentage(
                BigDecimal.valueOf(
                        Math.min(cinemaDiscount,
                                Math.min(studioDiscount,
                                        equipmentDiscount))
                )
        );

        plan.setCinemaDiscountPercentage(
                BigDecimal.valueOf(cinemaDiscount)
        );

        plan.setStudioDiscountPercentage(
                BigDecimal.valueOf(studioDiscount)
        );

        plan.setEquipmentDiscountPercentage(
                BigDecimal.valueOf(equipmentDiscount)
        );

        plan.setActive(true);

        venuePlanRepository.save(plan);

        System.out.println(
                "Created venue membership: "
                        + venue.getName()
                        + " - "
                        + name
        );
    }
}
