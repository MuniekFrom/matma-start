package pl.matematykapodstawowka.lesson;

import pl.matematykapodstawowka.curriculum.CurriculumService;
import pl.matematykapodstawowka.exercise.ExerciseResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/lessons")
public class LessonController {

    private final CurriculumService curriculumService;

    public LessonController(CurriculumService curriculumService) {
        this.curriculumService = curriculumService;
    }

    @GetMapping("/{lessonId}")
    public LessonResponse getLesson(@PathVariable String lessonId) {
        return curriculumService.getLesson(lessonId);
    }

    @GetMapping("/{lessonId}/exercises")
    public List<ExerciseResponse> getExercises(@PathVariable String lessonId) {
        return curriculumService.getExercisesForLesson(lessonId);
    }
}
