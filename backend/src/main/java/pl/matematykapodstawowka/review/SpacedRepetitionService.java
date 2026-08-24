package pl.matematykapodstawowka.review;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pl.matematykapodstawowka.account.persistence.UserAccountEntity;
import pl.matematykapodstawowka.curriculum.persistence.ExerciseEntity;
import pl.matematykapodstawowka.curriculum.persistence.ExerciseType;
import pl.matematykapodstawowka.review.persistence.SpacedRepetitionStateEntity;
import pl.matematykapodstawowka.review.persistence.SpacedRepetitionStateRepository;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Optional;

@Service
public class SpacedRepetitionService {

    private static final ZoneId POLAND_ZONE = ZoneId.of("Europe/Warsaw");

    private final SpacedRepetitionStateRepository repository;

    public SpacedRepetitionService(SpacedRepetitionStateRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public void recordAnswer(UserAccountEntity user, ExerciseEntity exercise, boolean correct) {
        if (exercise.getExerciseType() != ExerciseType.PRACTICE || exercise.getLessonId() == null) return;

        LocalDate today = LocalDate.now(POLAND_ZONE);
        Optional<SpacedRepetitionStateEntity> existing = repository
                .findByUser_IdAndExercise_Id(user.getId(), exercise.getId());
        SpacedRepetitionStateEntity state = existing
                .orElseGet(() -> new SpacedRepetitionStateEntity(user, exercise, correct, today));

        if (existing.isPresent()) {
            state.recordAnswer(correct, today);
        }
        repository.save(state);
    }
}
