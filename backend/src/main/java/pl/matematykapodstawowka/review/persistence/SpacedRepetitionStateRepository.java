package pl.matematykapodstawowka.review.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface SpacedRepetitionStateRepository extends JpaRepository<SpacedRepetitionStateEntity, Long> {

    Optional<SpacedRepetitionStateEntity> findByUser_IdAndExercise_Id(Long userId, String exerciseId);

    List<SpacedRepetitionStateEntity> findByUser_Id(Long userId);

    List<SpacedRepetitionStateEntity> findByUser_IdAndNextReviewOnLessThanEqualOrderByNextReviewOnAscUpdatedAtAsc(
            Long userId,
            LocalDate date
    );
}
