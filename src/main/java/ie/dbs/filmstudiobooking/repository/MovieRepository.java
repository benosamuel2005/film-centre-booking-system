
package ie.dbs.filmstudiobooking.repository;

import ie.dbs.filmstudiobooking.model.Movie;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface MovieRepository extends JpaRepository<Movie, Long> {

    // Find all active movies
    List<Movie> findByActiveTrueOrderByTitleAsc();

    // Find movies by genre
    List<Movie> findByGenreIgnoreCase(String genre);

    // Search movies by title
    List<Movie> findByTitleContainingIgnoreCase(String title);
}
