package pl.matematykapodstawowka.mistakebook;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pl.matematykapodstawowka.account.persistence.UserAccountEntity;
import pl.matematykapodstawowka.curriculum.persistence.ExerciseEntity;
import pl.matematykapodstawowka.mistakebook.persistence.MistakeNotebookEntryEntity;
import pl.matematykapodstawowka.mistakebook.persistence.MistakeNotebookEntryRepository;
import pl.matematykapodstawowka.mistakebook.persistence.MistakeSource;

@Service
public class MistakeNotebookRecorder {

    private final MistakeNotebookEntryRepository repository;

    public MistakeNotebookRecorder(MistakeNotebookEntryRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public Long record(
            UserAccountEntity user,
            ExerciseEntity exercise,
            String submittedAnswer,
            boolean correct,
            MistakeSource source
    ) {
        var existing = repository.findByUser_IdAndExercise_Id(user.getId(), exercise.getId());
        if (existing.isPresent()) {
            MistakeNotebookEntryEntity entry = existing.get();
            boolean newlyResolved = correct && !entry.isResolved();
            if (correct) entry.resolve(exercise);
            else entry.recordMistake(submittedAnswer, source);
            repository.save(entry);
            return newlyResolved ? entry.getId() : null;
        }

        if (!correct) {
            repository.save(new MistakeNotebookEntryEntity(user, exercise, submittedAnswer, source));
        }
        return null;
    }
}
