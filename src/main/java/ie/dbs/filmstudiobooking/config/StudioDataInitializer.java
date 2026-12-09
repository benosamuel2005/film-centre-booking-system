package ie.dbs.filmstudiobooking.config;

import ie.dbs.filmstudiobooking.model.Room;
import ie.dbs.filmstudiobooking.model.RoomType;
import ie.dbs.filmstudiobooking.model.Studio;
import ie.dbs.filmstudiobooking.model.Venue;
import ie.dbs.filmstudiobooking.model.VenueOpeningHours;

import ie.dbs.filmstudiobooking.repository.RoomRepository;
import ie.dbs.filmstudiobooking.repository.RoomTypeRepository;
import ie.dbs.filmstudiobooking.repository.StudioRepository;
import ie.dbs.filmstudiobooking.repository.VenueRepository;
import ie.dbs.filmstudiobooking.repository.VenueOpeningHoursRepository;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.List;

@Component
@ConditionalOnProperty(
        name = "filmcentre.seed.studios",
        havingValue = "true"
)
public class StudioDataInitializer
        implements CommandLineRunner {

    private static final Logger logger =
            LoggerFactory.getLogger(
                    StudioDataInitializer.class);

    private final VenueRepository venueRepository;
    private final RoomRepository roomRepository;
    private final RoomTypeRepository roomTypeRepository;
    private final StudioRepository studioRepository;
    private final VenueOpeningHoursRepository openingHoursRepository;

    public StudioDataInitializer(
            VenueRepository venueRepository,
            RoomRepository roomRepository,
            RoomTypeRepository roomTypeRepository,
            StudioRepository studioRepository,
            VenueOpeningHoursRepository openingHoursRepository) {

        this.venueRepository = venueRepository;
        this.roomRepository = roomRepository;
        this.roomTypeRepository = roomTypeRepository;
        this.studioRepository = studioRepository;
        this.openingHoursRepository = openingHoursRepository;
    }

    // ==========================================
    // INITIALISE STUDIO SAMPLE DATA
    // ==========================================

    @Override
    @Transactional
    public void run(String... args) {

        logger.info(
                "Preparing Film Centre studio sample data.");

        Venue dublin = findVenue(
                "Dublin Film Centre");

        Venue tallaght = findVenue(
                "Creative Film Studios");

        Venue sandyford = findVenue(
                "Cinematic Arts Centre");

        RoomType productionStudioType =
                findProductionStudioType();

        // ==========================================
        // VENUE OPENING HOURS
        // ==========================================

        initialiseOpeningHours(dublin);
        initialiseOpeningHours(tallaght);
        initialiseOpeningHours(sandyford);

        // ==========================================
        // FILM PRODUCTION STUDIO
        // ==========================================

        createStudio(
                tallaght,
                productionStudioType,
                "Film Production Studio A",
                "Film Production Studio",
                25,
                "75.00",
                "550.00",
                250.0,
                "A professional film production space "
                        + "designed for independent filmmakers, "
                        + "commercial productions and creative teams.",
                "Lighting rigs, production space, "
                        + "power supply, changing area",
                "/images/studios/film.production.jpg",
                true
        );

        // ==========================================
        // PHOTOGRAPHY STUDIO
        // ==========================================

        createStudio(
                dublin,
                productionStudioType,
                "Photography Studio",
                "Photography Studio",
                12,
                "40.00",
                "280.00",
                90.0,
                "A versatile photography studio suitable "
                        + "for portraits, fashion photography, "
                        + "product photography and commercial shoots.",
                "Photography backdrops, softbox lighting, "
                        + "changing area, mirrors",
                "/images/studios/photography.studio.jpg",
                false
        );

        // ==========================================
        // GREEN SCREEN STUDIO
        // ==========================================

        createStudio(
                tallaght,
                productionStudioType,
                "Green Screen Studio",
                "Green Screen Studio",
                20,
                "60.00",
                "420.00",
                150.0,
                "A dedicated chroma key production studio "
                        + "for visual effects, virtual backgrounds "
                        + "and professional video production.",
                "Green screen walls, studio lighting, "
                        + "soundproofing, production space",
                "/images/studios/green.screen.jpg",
                false
        );

        // ==========================================
        // RECORDING STUDIO
        // ==========================================

        createStudio(
                sandyford,
                productionStudioType,
                "Recording Studio",
                "Recording Studio",
                8,
                "45.00",
                "320.00",
                60.0,
                "A professional audio recording environment "
                        + "for music production, podcasts, "
                        + "voiceovers and film sound recording.",
                "Microphones, mixing console, "
                        + "acoustic treatment, headphones",
                "/images/studios/recording%20studio%20images.jpg",
                false
        );

        // ==========================================
        // EDITING SUITE
        // ==========================================

        createStudio(
                sandyford,
                productionStudioType,
                "Editing Suite",
                "Editing Suite",
                5,
                "30.00",
                "210.00",
                35.0,
                "A dedicated post-production workspace "
                        + "for video editing, colour grading "
                        + "and digital content creation.",
                "Editing workstations, professional monitors, "
                        + "high-speed internet, editing facilities",
                "/images/studios/editing.suite.jpg",
                false
        );

        // ==========================================
        // REHEARSAL STUDIO
        // ==========================================

        createStudio(
                dublin,
                productionStudioType,
                "Rehearsal Studio",
                "Rehearsal Studio",
                25,
                "35.00",
                "250.00",
                120.0,
                "A spacious rehearsal environment for "
                        + "performers, actors, dance groups "
                        + "and creative production teams.",
                "Full-length mirrors, sound system, "
                        + "open floor, changing area",
                "/images/studios/rehearsal.studio.jpg",
                false
        );

        logger.info(
                "Studio sample data preparation completed.");
    }

    // ==========================================
    // FIND EXISTING VENUE
    // ==========================================

    private Venue findVenue(String venueName) {

        List<Venue> matches =
                venueRepository.findAll()
                        .stream()

                        .filter(venue ->
                                venueName.equalsIgnoreCase(
                                        venue.getName()))

                        .toList();

        if (matches.size() != 1) {

            throw new IllegalStateException(
                    "Expected exactly one venue named: "
                            + venueName);
        }

        return matches.get(0);
    }

    // ==========================================
    // FIND EXISTING ROOM TYPE
    // ==========================================

    private RoomType findProductionStudioType() {

        return roomTypeRepository.findAll()
                .stream()

                .filter(roomType ->
                        "Production Studio".equalsIgnoreCase(
                                roomType.getName()))

                .findFirst()

                .orElseThrow(() ->
                        new IllegalStateException(
                                "Production Studio room type "
                                        + "was not found."));
    }

    // ==========================================
    // INITIALISE VENUE OPENING HOURS
    // ==========================================

    private void initialiseOpeningHours(
            Venue venue) {

        for (DayOfWeek day : DayOfWeek.values()) {

            boolean alreadyExists =
                    openingHoursRepository
                            .existsByVenue_VenueIdAndDayOfWeek(
                                    venue.getVenueId(),
                                    day);

            if (alreadyExists) {

                continue;
            }

            LocalTime openingTime;
            LocalTime closingTime;

            if (day == DayOfWeek.SUNDAY) {

                openingTime = LocalTime.of(10, 0);
                closingTime = LocalTime.of(18, 0);

            } else {

                openingTime = LocalTime.of(9, 0);
                closingTime = LocalTime.of(21, 0);
            }

            VenueOpeningHours openingHours =
                    new VenueOpeningHours();

            openingHours.setVenue(venue);
            openingHours.setDayOfWeek(day);
            openingHours.setOpeningTime(openingTime);
            openingHours.setClosingTime(closingTime);
            openingHours.setClosed(false);

            openingHoursRepository.save(openingHours);

            logger.info(
                    "Opening hours created: {} - {}",
                    venue.getName(),
                    day);
        }
    }

    // ==========================================
    // CREATE STUDIO AND CONNECT PHYSICAL ROOM
    // ==========================================

    private void createStudio(
            Venue venue,
            RoomType roomType,
            String studioName,
            String studioType,
            int capacity,
            String hourlyRate,
            String dailyRate,
            Double floorArea,
            String description,
            String facilities,
            String imageUrl,
            boolean reuseExistingRoom) {

        // Find an existing physical room.

        List<Room> matchingRooms =
                roomRepository
                        .findByVenue_VenueId(
                                venue.getVenueId())

                        .stream()

                        .filter(room ->
                                studioName.equalsIgnoreCase(
                                        room.getName()))

                        .toList();

        if (matchingRooms.size() > 1) {

            throw new IllegalStateException(
                    "Duplicate rooms found for: "
                            + studioName);
        }

        Room room;

        if (!matchingRooms.isEmpty()) {

            room = matchingRooms.get(0);

            if (room.getStudio() != null) {

                Studio existingStudio =
                        room.getStudio();

                // Only add the sample image when missing.
                // Preserve existing customised images.

                if (studioName.equalsIgnoreCase(
                        existingStudio.getName())
                        && existingStudio.getVenue() != null
                        && venue.getVenueId().equals(
                        existingStudio.getVenue().getVenueId())) {

                    addImageIfMissing(
                            existingStudio,
                            imageUrl);
                }

                logger.info(
                        "Room already has a studio listing: {}",
                        studioName);

                return;
            }

            if (room.getRoomType() == null
                    || !"Production Studio".equalsIgnoreCase(
                    room.getRoomType().getName())) {

                throw new IllegalStateException(
                        "Unexpected room type for: "
                                + studioName);
            }

            if (room.getCapacity() <= 0) {

                throw new IllegalStateException(
                        "Invalid room capacity for: "
                                + studioName);
            }

        } else {

            if (reuseExistingRoom) {

                throw new IllegalStateException(
                        "Required existing room not found: "
                                + studioName);
            }

            room = new Room();

            room.setName(studioName);
            room.setVenue(venue);
            room.setRoomType(roomType);
            room.setCapacity(capacity);
            room.setAvailable(true);
        }

        // Check for an existing studio listing.

        List<Studio> matchingStudios =
                studioRepository.findAll()
                        .stream()

                        .filter(studio ->
                                studio.getVenue() != null)

                        .filter(studio ->
                                venue.getVenueId().equals(
                                        studio.getVenue()
                                                .getVenueId()))

                        .filter(studio ->
                                studioName.equalsIgnoreCase(
                                        studio.getName()))

                        .toList();

        if (matchingStudios.size() > 1) {

            throw new IllegalStateException(
                    "Duplicate studio listings found: "
                            + studioName);
        }

        Studio studio;

        if (!matchingStudios.isEmpty()) {

            studio = matchingStudios.get(0);

            if (roomRepository.findByStudio_Id(
                    studio.getId()).isPresent()) {

                throw new IllegalStateException(
                        "Studio already belongs to another room: "
                                + studioName);
            }

            addImageIfMissing(studio, imageUrl);

        } else {

            studio = new Studio();

            studio.setName(studioName);
            studio.setVenue(venue);
            studio.setLocation(venue.getAddress());

            studio.setStudioType(studioType);
            studio.setDescription(description);

            studio.setCapacity(
                    Math.min(capacity, room.getCapacity()));

            studio.setAvailable(room.isAvailable());

            studio.setHourlyRate(
                    new BigDecimal(hourlyRate));

            studio.setDailyRate(
                    new BigDecimal(dailyRate));

            studio.setFloorArea(floorArea);
            studio.setFacilities(facilities);

            // Connect the studio image.

            studio.setImageUrl(imageUrl);

            studio = studioRepository.saveAndFlush(studio);
        }

        // Connect the studio listing to its physical room.

        room.setStudio(studio);

        roomRepository.saveAndFlush(room);

        logger.info(
                "Studio listing connected: {} at {}",
                studioName,
                venue.getName());
    }

    // ==========================================
    // ADD IMAGE TO EXISTING STUDIO IF MISSING
    // ==========================================

    private void addImageIfMissing(
            Studio studio,
            String imageUrl) {

        if (studio.getImageUrl() == null
                || studio.getImageUrl().isBlank()) {

            studio.setImageUrl(imageUrl);

            studioRepository.saveAndFlush(studio);

            logger.info(
                    "Studio image added: {}",
                    studio.getName());
        }
    }
}