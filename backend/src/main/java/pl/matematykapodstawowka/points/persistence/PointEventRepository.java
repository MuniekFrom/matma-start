package pl.matematykapodstawowka.points.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import pl.matematykapodstawowka.points.PointEventType;

import java.util.List;

public interface PointEventRepository extends JpaRepository<PointEventEntity, Long> {

    boolean existsByUser_IdAndEventTypeAndEventKey(Long userId, PointEventType eventType, String eventKey);

    List<PointEventEntity> findTop50ByUser_IdOrderByCreatedAtDescIdDesc(Long userId);

    @Query("select coalesce(sum(event.points), 0) from PointEventEntity event where event.user.id = :userId")
    long sumPointsByUserId(@Param("userId") Long userId);

    @Query("select event.eventType, sum(event.points) from PointEventEntity event where event.user.id = :userId group by event.eventType")
    List<Object[]> sumPointsByType(@Param("userId") Long userId);
}

