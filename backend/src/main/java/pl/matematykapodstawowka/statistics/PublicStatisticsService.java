package pl.matematykapodstawowka.statistics;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pl.matematykapodstawowka.curriculum.persistence.ExerciseRepository;
import pl.matematykapodstawowka.curriculum.persistence.GradeRepository;
import pl.matematykapodstawowka.curriculum.persistence.LessonRepository;
import pl.matematykapodstawowka.curriculum.persistence.TopicRepository;

@Service
@Transactional(readOnly = true)
public class PublicStatisticsService {

    private final GradeRepository gradeRepository;
    private final TopicRepository topicRepository;
    private final LessonRepository lessonRepository;
    private final ExerciseRepository exerciseRepository;

    public PublicStatisticsService(
            GradeRepository gradeRepository,
            TopicRepository topicRepository,
            LessonRepository lessonRepository,
            ExerciseRepository exerciseRepository
    ) {
        this.gradeRepository = gradeRepository;
        this.topicRepository = topicRepository;
        this.lessonRepository = lessonRepository;
        this.exerciseRepository = exerciseRepository;
    }

    public PublicStatisticsResponse getStatistics() {
        return new PublicStatisticsResponse(
                gradeRepository.count(),
                topicRepository.count(),
                lessonRepository.count(),
                exerciseRepository.countPublishedAndComplete()
        );
    }
}
