package pl.matematykapodstawowka.progress.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface DailyLearningActivityRepository extends JpaRepository<DailyLearningActivityEntity, Long> {

    Optional<DailyLearningActivityEntity> findByUser_IdAndActivityDate(Long userId, LocalDate activityDate);

    List<DailyLearningActivityEntity> findByUser_IdOrderByActivityDateDesc(Long userId);
}
