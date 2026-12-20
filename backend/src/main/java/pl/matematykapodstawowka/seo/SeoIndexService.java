package pl.matematykapodstawowka.seo;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pl.matematykapodstawowka.curriculum.persistence.GradeRepository;
import pl.matematykapodstawowka.curriculum.persistence.LessonRepository;
import pl.matematykapodstawowka.curriculum.persistence.TopicRepository;

import java.util.Comparator;

@Service
@Transactional(readOnly = true)
public class SeoIndexService {

    private final GradeRepository gradeRepository;
    private final TopicRepository topicRepository;
    private final LessonRepository lessonRepository;

    public SeoIndexService(
            GradeRepository gradeRepository,
            TopicRepository topicRepository,
            LessonRepository lessonRepository
    ) {
        this.gradeRepository = gradeRepository;
        this.topicRepository = topicRepository;
        this.lessonRepository = lessonRepository;
    }

    public SeoIndexResponse getIndex() {
        var grades = gradeRepository.findAllByOrderByNumberAsc().stream()
                .map(grade -> grade.getNumber())
                .toList();
        var topics = topicRepository.findAll().stream()
                .sorted(Comparator.comparingInt(topic -> topic.getGradeNumber() * 100 + topic.getSortOrder()))
                .map(topic -> new SeoTopicEntry(topic.getId(), topic.getGradeNumber()))
                .toList();
        var lessons = lessonRepository.findAll().stream()
                .sorted(Comparator
                        .comparingInt((pl.matematykapodstawowka.curriculum.persistence.LessonEntity lesson) -> lesson.getGradeNumber())
                        .thenComparing(lesson -> lesson.getTopicId())
                        .thenComparingInt(lesson -> lesson.getSortOrder()))
                .map(lesson -> new SeoLessonEntry(lesson.getId(), lesson.getTopicId(), lesson.getGradeNumber(), lesson.getTitle()))
                .toList();

        return new SeoIndexResponse(grades, topics, lessons);
    }
}
