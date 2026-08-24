package pl.matematykapodstawowka.achievement.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AchievementShowcaseRepository extends JpaRepository<AchievementShowcaseEntity, Long> {

    List<AchievementShowcaseEntity> findByUser_IdOrderByDisplayOrderAsc(Long userId);

    void deleteByUser_Id(Long userId);
}
