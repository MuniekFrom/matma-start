package pl.matematykapodstawowka.topic;

import pl.matematykapodstawowka.curriculum.CurriculumService;
import pl.matematykapodstawowka.exercise.ExerciseResponse;
import pl.matematykapodstawowka.lesson.LessonResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/topics")
public class TopicController {

    private final CurriculumService curriculumService;

    public TopicController(CurriculumService curriculumService) {
        this.curriculumService = curriculumService;
    }

    @GetMapping("/{topicId}")
    public TopicResponse getTopic(@PathVariable String topicId) {
        return curriculumService.getTopic(topicId);
    }

    @GetMapping("/{topicId}/lessons")
    public List<LessonResponse> getLessons(@PathVariable String topicId) {
        return curriculumService.getLessonsForTopic(topicId);
    }

    @GetMapping("/{topicId}/exercises")
    public List<ExerciseResponse> getExercises(@PathVariable String topicId) {
        return curriculumService.getExercisesForTopic(topicId);
    }
}
