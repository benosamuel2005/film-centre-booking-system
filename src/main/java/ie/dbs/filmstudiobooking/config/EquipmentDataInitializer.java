
package ie.dbs.filmstudiobooking.config;

import ie.dbs.filmstudiobooking.model.Equipment;
import ie.dbs.filmstudiobooking.model.EquipmentCategory;
import ie.dbs.filmstudiobooking.model.Venue;

import ie.dbs.filmstudiobooking.repository.EquipmentRepository;
import ie.dbs.filmstudiobooking.repository.EquipmentCategoryRepository;
import ie.dbs.filmstudiobooking.repository.VenueRepository;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Component
@ConditionalOnProperty(
        name = "filmcentre.seed.equipment",
        havingValue = "true"
)
public class EquipmentDataInitializer
        implements CommandLineRunner {

    private static final Logger logger =
            LoggerFactory.getLogger(
                    EquipmentDataInitializer.class);

    private final EquipmentRepository equipmentRepository;

    private final EquipmentCategoryRepository
            equipmentCategoryRepository;

    private final VenueRepository venueRepository;

    // ==========================================
    // CONSTRUCTOR
    // ==========================================

    public EquipmentDataInitializer(
            EquipmentRepository equipmentRepository,
            EquipmentCategoryRepository equipmentCategoryRepository,
            VenueRepository venueRepository) {

        this.equipmentRepository =
                equipmentRepository;

        this.equipmentCategoryRepository =
                equipmentCategoryRepository;

        this.venueRepository =
                venueRepository;
    }

    // ==========================================
    // INITIALISE SAMPLE EQUIPMENT
    // ==========================================

    @Override
    @Transactional
    public void run(String... args) {

        logger.info(
                "Starting equipment sample data initialisation.");

        // ==========================================
        // RETRIEVE EXISTING VENUES
        // ==========================================

        Venue dublinFilmCentre =
                findRequiredVenue(
                        "Dublin Film Centre");

        Venue creativeFilmStudios =
                findRequiredVenue(
                        "Creative Film Studios");

        Venue cinematicArtsCentre =
                findRequiredVenue(
                        "Cinematic Arts Centre");

        // ==========================================
        // CREATE EQUIPMENT CATEGORIES
        // ==========================================

        EquipmentCategory cameras =
                createCategory(
                        "Cameras",
                        "Professional cinema cameras and digital "
                                + "video production equipment.");

        EquipmentCategory lighting =
                createCategory(
                        "Lighting Equipment",
                        "Professional studio lighting, LED lights "
                                + "and creative production lighting.");

        EquipmentCategory audio =
                createCategory(
                        "Audio Equipment",
                        "Professional microphones, audio recorders "
                                + "and wireless sound systems.");

        EquipmentCategory cameraSupport =
                createCategory(
                        "Camera Support & Stabilisation",
                        "Professional tripods, camera stabilisers, "
                                + "gimbals and camera sliders.");

        EquipmentCategory accessories =
                createCategory(
                        "Production Accessories",
                        "Production monitors, green screens, "
                                + "teleprompters and creative accessories.");

        // ==========================================
        // VENUE 1: DUBLIN FILM CENTRE
        // ==========================================

        // EQUIPMENT 1: SONY FX3

        createEquipment(
                "Sony FX3 Cinema Camera",
                cameras,
                dublinFilmCentre,

                "Compact full-frame cinema camera suitable "
                        + "for professional filmmaking, interviews, "
                        + "documentaries and commercial production.",

                4,
                "45.00",
                "250.00",

                "Sony",
                "FX3",

                "/images/equipment/sony-fx3.jpg",

                "Full-frame CMOS sensor\n"
                        + "4K video recording\n"
                        + "Sony E-mount lens system\n"
                        + "10-bit 4:2:2 recording\n"
                        + "In-body image stabilisation\n"
                        + "Professional audio connectivity",

                "EXCELLENT"
        );

        // EQUIPMENT 2: CANON EOS C70

        createEquipment(
                "Canon EOS C70 Cinema Camera",
                cameras,
                dublinFilmCentre,

                "Professional compact cinema camera designed "
                        + "for independent filmmaking, documentary "
                        + "production and high-quality video recording.",

                3,
                "40.00",
                "220.00",

                "Canon",
                "EOS C70",

                "/images/equipment/canon-eos-c70.jpg",

                "Super 35mm DGO sensor\n"
                        + "4K video recording\n"
                        + "Canon RF lens mount\n"
                        + "Dual Pixel autofocus\n"
                        + "Built-in ND filters\n"
                        + "Professional audio inputs",

                "EXCELLENT"
        );

        // EQUIPMENT 3: RODE NTG3

        createEquipment(
                "RODE NTG3 Shotgun Microphone",
                audio,
                dublinFilmCentre,

                "Professional directional shotgun microphone "
                        + "for film dialogue, interviews, documentaries "
                        + "and location sound recording.",

                6,
                "12.00",
                "65.00",

                "RODE",
                "NTG3",

                "/images/equipment/rode-ntg3.jpg",

                "Broadcast-quality shotgun microphone\n"
                        + "Supercardioid polar pattern\n"
                        + "XLR output\n"
                        + "48V phantom power required\n"
                        + "Suitable for boom-mounted recording",

                "EXCELLENT"
        );

        // EQUIPMENT 4: MANFROTTO TRIPOD

        createEquipment(
                "Manfrotto Professional Video Tripod",
                cameraSupport,
                dublinFilmCentre,

                "Professional video tripod suitable for "
                        + "stable camera positioning, interviews, "
                        + "studio production and smooth camera movements.",

                8,
                "10.00",
                "50.00",

                "Manfrotto",
                "Video Tripod Kit",

                "/images/equipment/manfrotto-tripod.jpg",

                "Adjustable tripod height\n"
                        + "Fluid video head\n"
                        + "Quick-release camera plate\n"
                        + "Adjustable pan and tilt controls\n"
                        + "Suitable for compatible video cameras",

                "GOOD"
        );

        // EQUIPMENT 5: ATOMOS NINJA V

        createEquipment(
                "Atomos Ninja V Monitor",
                accessories,
                dublinFilmCentre,

                "Professional external camera monitor and "
                        + "recorder for production monitoring, "
                        + "exposure control and video recording.",

                4,
                "15.00",
                "80.00",

                "Atomos",
                "Ninja V",

                "/images/equipment/atomos-ninja-v.jpg",

                "5-inch touchscreen monitor\n"
                        + "HDR monitoring support\n"
                        + "HDMI input and output\n"
                        + "External recording support\n"
                        + "Exposure and focus monitoring tools",

                "EXCELLENT"
        );

        // ==========================================
        // VENUE 2: CREATIVE FILM STUDIOS
        // ==========================================

        // EQUIPMENT 6: BLACKMAGIC 6K

        createEquipment(
                "Blackmagic Pocket Cinema Camera 6K",
                cameras,
                creativeFilmStudios,

                "Professional digital cinema camera designed "
                        + "for independent films, creative projects "
                        + "and high-resolution cinematic production.",

                4,
                "35.00",
                "200.00",

                "Blackmagic Design",
                "Pocket Cinema Camera 6K",

                "/images/equipment/blackmagic-6k.jpg",

                "Super 35 sensor\n"
                        + "6K video recording\n"
                        + "Canon EF lens mount\n"
                        + "Blackmagic RAW recording\n"
                        + "Large touchscreen display\n"
                        + "Professional colour grading workflow",

                "EXCELLENT"
        );

        // EQUIPMENT 7: APUTURE 300D II

        createEquipment(
                "Aputure 300D II Studio Light",
                lighting,
                creativeFilmStudios,

                "High-output daylight-balanced LED studio "
                        + "light suitable for professional filmmaking, "
                        + "interviews and commercial photography.",

                6,
                "20.00",
                "110.00",

                "Aputure",
                "LS C300d II",

                "/images/equipment/aputure-300d-ii.jpg",

                "Daylight-balanced LED lighting\n"
                        + "5600K colour temperature\n"
                        + "Adjustable brightness\n"
                        + "Bowens mount compatibility\n"
                        + "External lighting control unit",

                "EXCELLENT"
        );

        // EQUIPMENT 8: GODOX SL60W

        createEquipment(
                "Godox SL60W LED Video Light",
                lighting,
                creativeFilmStudios,

                "Continuous LED video light suitable for "
                        + "small studio productions, interviews, "
                        + "product photography and content creation.",

                8,
                "10.00",
                "55.00",

                "Godox",
                "SL60W",

                "/images/equipment/godox-sl60w.jpg",

                "60W continuous LED light\n"
                        + "Daylight-balanced illumination\n"
                        + "Adjustable brightness\n"
                        + "Bowens mount compatibility\n"
                        + "Suitable for indoor studio production",

                "GOOD"
        );

        // EQUIPMENT 9: DJI RS 3 PRO

        createEquipment(
                "DJI RS 3 Pro Camera Gimbal",
                cameraSupport,
                creativeFilmStudios,

                "Professional motorised camera stabiliser "
                        + "for smooth handheld cinematography, "
                        + "tracking shots and creative camera movements.",

                3,
                "25.00",
                "140.00",

                "DJI",
                "RS 3 Pro",

                "/images/equipment/dji-rs3-pro.jpg",

                "Three-axis motorised stabilisation\n"
                        + "Carbon fibre axis arms\n"
                        + "Up to 4.5kg tested payload\n"
                        + "Automated axis locks\n"
                        + "Touchscreen control interface",

                "EXCELLENT"
        );

        // EQUIPMENT 10: GREEN SCREEN KIT

        createEquipment(
                "Professional Green Screen Kit",
                accessories,
                creativeFilmStudios,

                "Portable green screen backdrop kit for "
                        + "chroma key production, visual effects, "
                        + "virtual backgrounds and studio filming.",

                3,
                "15.00",
                "85.00",

                "Studio Equipment",
                "Green Screen Kit",

                "/images/equipment/green-screen-kit.jpg",

                "Green chroma key backdrop\n"
                        + "Adjustable background support stand\n"
                        + "Backdrop mounting clamps\n"
                        + "Portable studio setup\n"
                        + "Suitable for visual effects production",

                "GOOD"
        );

        // ==========================================
        // VENUE 3: CINEMATIC ARTS CENTRE
        // ==========================================

        // EQUIPMENT 11: NANLITE PAVOTUBE II

        createEquipment(
                "Nanlite PavoTube II LED Light",
                lighting,
                cinematicArtsCentre,

                "Versatile LED tube light suitable for "
                        + "creative lighting effects, music videos, "
                        + "film sets and artistic photography.",

                6,
                "15.00",
                "80.00",

                "Nanlite",
                "PavoTube II",

                "/images/equipment/nanlite-pavotube-ii.jpg",

                "RGB colour lighting support\n"
                        + "Adjustable colour temperature\n"
                        + "Variable brightness\n"
                        + "Creative lighting effects\n"
                        + "Portable tube light design",

                "EXCELLENT"
        );

        // EQUIPMENT 12: ZOOM H6

        createEquipment(
                "Zoom H6 Portable Audio Recorder",
                audio,
                cinematicArtsCentre,

                "Portable multitrack audio recorder for "
                        + "location sound, interviews, podcasts "
                        + "and professional film production.",

                5,
                "12.00",
                "65.00",

                "Zoom",
                "H6",

                "/images/equipment/zoom-h6.jpg",

                "Six-track recording capability\n"
                        + "Four XLR/TRS combination inputs\n"
                        + "Interchangeable microphone capsule system\n"
                        + "Portable battery-powered operation\n"
                        + "SD card recording",

                "EXCELLENT"
        );

        // EQUIPMENT 13: RODE WIRELESS GO II

        createEquipment(
                "RODE Wireless GO II Microphone System",
                audio,
                cinematicArtsCentre,

                "Compact wireless microphone system "
                        + "for interviews, presentations, "
                        + "documentaries and content creation.",

                5,
                "10.00",
                "55.00",

                "RODE",
                "Wireless GO II",

                "/images/equipment/rode-wireless-go-ii.jpg",

                "Dual-channel wireless microphone system\n"
                        + "Compact transmitters and receiver\n"
                        + "Built-in microphone support\n"
                        + "On-board recording capability\n"
                        + "Compatible camera audio output",

                "EXCELLENT"
        );

        // EQUIPMENT 14: CAMERA SLIDER

        createEquipment(
                "Professional Camera Slider",
                cameraSupport,
                cinematicArtsCentre,

                "Camera slider for controlled cinematic "
                        + "movement, product filming, interviews "
                        + "and creative tracking shots.",

                3,
                "15.00",
                "85.00",

                "Studio Equipment",
                "Camera Slider",

                "/images/equipment/camera-slider.jpg",

                "Linear camera movement system\n"
                        + "Smooth sliding carriage\n"
                        + "Compatible camera mounting platform\n"
                        + "Adjustable support feet\n"
                        + "Suitable for controlled tracking shots",

                "GOOD"
        );

        // EQUIPMENT 15: TELEPROMPTER

        createEquipment(
                "Portable Professional Teleprompter",
                accessories,
                cinematicArtsCentre,

                "Portable teleprompter for presentations, "
                        + "training videos, interviews, "
                        + "commercials and scripted productions.",

                3,
                "20.00",
                "110.00",

                "Studio Equipment",
                "Portable Teleprompter",

                "/images/equipment/portable-teleprompter.jpg",

                "Beam-splitter glass display system\n"
                        + "Compatible tablet mounting support\n"
                        + "Adjustable camera positioning\n"
                        + "Portable production design\n"
                        + "Suitable for scripted video recording",

                "GOOD"
        );

        // ==========================================
        // INITIALISATION SUMMARY
        // ==========================================

        equipmentRepository.flush();

        logger.info(
                "Equipment sample data preparation completed.");

        logger.info(
                "Total equipment categories: {}",
                equipmentCategoryRepository.count());

        logger.info(
                "Total equipment records: {}",
                equipmentRepository.count());

        logger.info(
                "Total physical equipment units: {}",
                equipmentRepository.getTotalInventoryQuantity());

        logger.info(
                "Dublin Film Centre inventory: {}",
                equipmentRepository
                        .getTotalInventoryQuantityByVenue(
                                dublinFilmCentre.getVenueId()));

        logger.info(
                "Creative Film Studios inventory: {}",
                equipmentRepository
                        .getTotalInventoryQuantityByVenue(
                                creativeFilmStudios.getVenueId()));

        logger.info(
                "Cinematic Arts Centre inventory: {}",
                equipmentRepository
                        .getTotalInventoryQuantityByVenue(
                                cinematicArtsCentre.getVenueId()));
    }

    // ==========================================
    // FIND REQUIRED VENUE
    // ==========================================

    private Venue findRequiredVenue(String venueName) {

        List<Venue> venues =
                venueRepository.findByNameIgnoreCase(
                        venueName);

        if (venues.isEmpty()) {

            throw new IllegalStateException(
                    "Required venue not found: "
                            + venueName);
        }

        if (venues.size() > 1) {

            throw new IllegalStateException(
                    "Multiple venues found with name: "
                            + venueName);
        }

        return venues.get(0);
    }

    // ==========================================
    // CREATE EQUIPMENT CATEGORY
    // ==========================================

    private EquipmentCategory createCategory(
            String categoryName,
            String description) {

        return equipmentCategoryRepository
                .findByCategoryNameIgnoreCase(categoryName)

                .orElseGet(() -> {

                    EquipmentCategory category =
                            new EquipmentCategory(
                                    categoryName,
                                    description);

                    category.setActive(true);

                    EquipmentCategory savedCategory =
                            equipmentCategoryRepository
                                    .saveAndFlush(category);

                    logger.info(
                            "Created equipment category: {}",
                            categoryName);

                    return savedCategory;
                });
    }

    // ==========================================
    // CREATE EQUIPMENT RECORD
    // ==========================================

    private void createEquipment(
            String equipmentName,
            EquipmentCategory category,
            Venue venue,
            String description,
            Integer quantity,
            String hourlyRate,
            String dailyRate,
            String brand,
            String modelNumber,
            String imageUrl,
            String specifications,
            String conditionStatus) {

        // ==========================================
        // PREVENT DUPLICATE EQUIPMENT RECORDS
        // ==========================================

        boolean equipmentExists =
                equipmentRepository
                        .existsByVenue_VenueIdAndEquipmentNameIgnoreCase(
                                venue.getVenueId(),
                                equipmentName);

        if (equipmentExists) {

            logger.info(
                    "Equipment already exists: {} at {}",
                    equipmentName,
                    venue.getName());

            return;
        }

        // ==========================================
        // CREATE NEW EQUIPMENT
        // ==========================================

        Equipment equipment =
                new Equipment(

                        equipmentName,

                        category,

                        venue,

                        description,

                        quantity,

                        new BigDecimal(hourlyRate),

                        dailyRate == null
                                ? null
                                : new BigDecimal(dailyRate),

                        brand,

                        modelNumber,

                        imageUrl,

                        specifications,

                        conditionStatus
                );

        equipment.setAvailable(true);

        equipmentRepository.saveAndFlush(equipment);

        logger.info(
                "Created equipment: {} | Venue: {} | Quantity: {}",
                equipmentName,
                venue.getName(),
                quantity);
    }
}
