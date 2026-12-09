
package ie.dbs.filmstudiobooking;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class FilmstudiobookingApplication {

    public static void main(String[] args) {

        SpringApplication.run(
                FilmstudiobookingApplication.class, args
        );
    }
}
