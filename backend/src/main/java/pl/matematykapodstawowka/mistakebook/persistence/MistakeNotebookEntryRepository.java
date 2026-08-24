package pl.matematykapodstawowka.mistakebook.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface MistakeNotebookEntryRepository extends JpaRepository<MistakeNotebookEntryEntity, Long> {

    Optional<MistakeNotebookEntryEntity> findByUser_IdAndExercise_Id(Long userId, String exerciseId);

    Optional<MistakeNotebookEntryEntity> findByIdAndUser_Id(Long id, Long userId);

    List<MistakeNotebookEntryEntity> findByUser_IdOrderByResolvedAscLastMistakeAtDesc(Long userId);
}
