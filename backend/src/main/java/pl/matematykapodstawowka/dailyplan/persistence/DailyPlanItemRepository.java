package pl.matematykapodstawowka.dailyplan.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface DailyPlanItemRepository extends JpaRepository<DailyPlanItemEntity, Long> {
    List<DailyPlanItemEntity> findByUser_IdAndPlanDateOrderByItemOrderAsc(Long userId, LocalDate planDate);
}
