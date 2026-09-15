package pl.matematykapodstawowka.dailychallenge;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
public interface DailyChallengeRepository extends JpaRepository<DailyChallengeEntity, Long> {
    Optional<DailyChallengeEntity> findByUser_IdAndChallengeDate(Long userId, LocalDate date);
    @Query("select c.challengeDate from DailyChallengeEntity c where c.user.id = :userId and c.completed = true order by c.challengeDate desc")
    List<LocalDate> completedDates(@Param("userId") Long userId);
}
