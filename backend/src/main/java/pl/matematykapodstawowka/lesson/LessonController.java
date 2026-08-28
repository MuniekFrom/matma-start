package pl.matematykapodstawowka.lesson;

import pl.matematykapodstawowka.curriculum.CurriculumService;
import pl.matematykapodstawowka.exercise.ExerciseResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.security.core.Authentication;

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
    public List<ExerciseResponse> getExercises(
            @PathVariable String lessonId,
            @RequestParam(defaultValue = "ADAPTIVE") String mode,
            @RequestParam(defaultValue = "preview") String session,
            @RequestParam(required = false) String exerciseId,
            Authentication authentication
    ) {
        return curriculumService.getExercisesForLesson(
                lessonId,
                mode,
                session,
                exerciseId,
                authentication == null ? null : authentication.getName()
        );
    }
}
