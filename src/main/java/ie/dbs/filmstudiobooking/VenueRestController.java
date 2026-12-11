package ie.dbs.filmstudiobooking;

import ie.dbs.filmstudiobooking.model.Venue;
import ie.dbs.filmstudiobooking.repository.VenueRepository;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/venues")
public class VenueRestController {

    private final VenueRepository venueRepository;

    public VenueRestController(
            VenueRepository venueRepository) {
        this.venueRepository = venueRepository;
    }

    // ==========================================
    // GET ALL VENUES
    // ==========================================

    @GetMapping
    public List<VenueResponse> getAllVenues() {

        return venueRepository
                .findAllByOrderByNameAsc()
                .stream()
                .map(this::toResponse)
                .toList();
    }

    // ==========================================
    // GET VENUE BY ID
    // ==========================================

    @GetMapping("/{id}")
    public VenueResponse getVenueById(
            @PathVariable Long id) {

        return toResponse(findVenue(id));
    }

    // ==========================================
    // SEARCH VENUES
    // ==========================================

    @GetMapping("/search")
    public List<VenueResponse> searchVenues(
            @RequestParam String name) {

        return venueRepository
                .findByNameContainingIgnoreCase(name)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    // ==========================================
    // CREATE VENUE
    // ==========================================

    @PostMapping
    public ResponseEntity<VenueResponse> createVenue(
            @RequestBody VenueRequest request) {

        validateRequest(request);

        String name = request.name().trim();

        if (!venueRepository
                .findByNameIgnoreCase(name)
                .isEmpty()) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "A venue with this name already exists");
        }

        Venue venue = new Venue();

        venue.setName(name);
        venue.setAddress(request.address().trim());
        venue.setImageUrl(request.imageUrl());

        Venue savedVenue = saveVenue(venue);

        return ResponseEntity
                .created(URI.create(
                        "/api/venues/"
                                + savedVenue.getVenueId()))
                .body(toResponse(savedVenue));
    }

    // ==========================================
    // UPDATE VENUE
    // ==========================================

    @PutMapping("/{id}")
    public VenueResponse updateVenue(
            @PathVariable Long id,
            @RequestBody VenueRequest request) {

        Venue venue = findVenue(id);

        validateRequest(request);

        String name = request.name().trim();

        boolean duplicate = venueRepository
                .findByNameIgnoreCase(name)
                .stream()
                .anyMatch(existing ->
                        !existing.getVenueId().equals(id));

        if (duplicate) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "A venue with this name already exists");
        }

        venue.setName(name);
        venue.setAddress(request.address().trim());
        venue.setImageUrl(request.imageUrl());

        return toResponse(saveVenue(venue));
    }

    // ==========================================
    // DELETE VENUE
    // ==========================================

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteVenue(
            @PathVariable Long id) {

        Venue venue = findVenue(id);

        try {

            venueRepository.delete(venue);
            venueRepository.flush();

        } catch (DataIntegrityViolationException ex) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Cannot delete venue because it "
                            + "has related records");
        }

        return ResponseEntity.noContent().build();
    }

    // ==========================================
    // FIND VENUE
    // ==========================================

    private Venue findVenue(Long id) {

        return venueRepository.findById(id)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Venue not found"));
    }

    // ==========================================
    // SAVE VENUE
    // ==========================================

    private Venue saveVenue(Venue venue) {

        try {

            return venueRepository.saveAndFlush(venue);

        } catch (DataIntegrityViolationException ex) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Venue violates a database constraint");
        }
    }

    // ==========================================
    // INPUT VALIDATION
    // ==========================================

    private void validateRequest(VenueRequest request) {

        if (request == null) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Request body is required");
        }

        if (request.name() == null
                || request.name().isBlank()) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Venue name is required");
        }

        if (request.name().trim().length() > 255) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Venue name is too long");
        }

        if (request.address() == null
                || request.address().isBlank()) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Venue address is required");
        }

        if (request.address().trim().length() > 255) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Venue address is too long");
        }

        if (request.imageUrl() != null
                && request.imageUrl().length() > 1000) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Image URL is too long");
        }
    }

    // ==========================================
    // DTO CONVERSION
    // ==========================================

    private VenueResponse toResponse(Venue venue) {

        return new VenueResponse(
                venue.getVenueId(),
                venue.getName(),
                venue.getAddress(),
                venue.getImageUrl()
        );
    }

    // ==========================================
    // REQUEST DTO
    // ==========================================

    public record VenueRequest(
            String name,
            String address,
            String imageUrl
    ) {
    }

    // ==========================================
    // RESPONSE DTO
    // ==========================================

    public record VenueResponse(
            Long venueId,
            String name,
            String address,
            String imageUrl
    ) {
    }
}