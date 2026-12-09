package ie.dbs.filmstudiobooking.repository;

import ie.dbs.filmstudiobooking.model.RoomType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface RoomTypeRepository
        extends JpaRepository<RoomType, Long> {

}