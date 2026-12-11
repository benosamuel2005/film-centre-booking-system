
package ie.dbs.filmstudiobooking;

import ie.dbs.filmstudiobooking.model.Movie;
import ie.dbs.filmstudiobooking.model.EventSession;

import ie.dbs.filmstudiobooking.repository.MovieRepository;
import ie.dbs.filmstudiobooking.repository.EventSessionRepository;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Controller
public class MovieController {

    private final MovieRepository movieRepository;
    private final EventSessionRepository eventSessionRepository;

    public MovieController(
            MovieRepository movieRepository,
            EventSessionRepository eventSessionRepository) {

        this.movieRepository = movieRepository;
        this.eventSessionRepository = eventSessionRepository;
    }

    // ==========================================
    // DISPLAY ALL ACTIVE MOVIES
    // ==========================================

    @GetMapping("/movies")
    @Transactional(readOnly = true)
    public String showMovies(Model model) {

        List<Movie> movies =
                movieRepository.findByActiveTrueOrderByTitleAsc();

        model.addAttribute("movies", movies);

        return "movies";
    }

    // ==========================================
    // DISPLAY MOVIE DETAILS AND SCREENINGS
    // ==========================================

    @GetMapping("/movies/{movieId}")
    @Transactional(readOnly = true)
    public String showMovieDetails(
            @PathVariable Long movieId,
            Model model) {

        Movie movie = movieRepository
                .findById(movieId)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Movie not found"
                        ));

        // Prevent customers from accessing inactive movies

        if (!movie.isActive()) {

            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "This movie is currently unavailable"
            );
        }

        // Retrieve movie screening sessions

        List<EventSession> sessions =
                eventSessionRepository.findAll()
                        .stream()
                        .filter(session ->
                                session.getMovie() != null
                                        && session.getMovie()
                                        .getMovieId()
                                        .equals(movieId))
                        .sorted((a, b) ->
                                a.getStartTime()
                                        .compareTo(b.getStartTime()))
                        .toList();

        model.addAttribute("movie", movie);

        model.addAttribute("sessions", sessions);

        return "movie-details";
    }
}
