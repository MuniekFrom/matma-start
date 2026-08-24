package pl.matematykapodstawowka.admin.content;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/admin/content")
public class AdminContentController {

    private final AdminContentService adminContentService;

    public AdminContentController(AdminContentService adminContentService) {
        this.adminContentService = adminContentService;
    }

    @GetMapping("/overview")
    public AdminContentOverviewResponse overview() {
        return adminContentService.overview();
    }

    @GetMapping("/lessons/{lessonId}")
    public AdminLessonResponse lesson(@PathVariable String lessonId) {
        return adminContentService.getLesson(lessonId);
    }

    @GetMapping("/lessons/{lessonId}/exercises")
    public List<AdminExerciseResponse> exercises(@PathVariable String lessonId) {
        return adminContentService.getExercises(lessonId);
    }

    @PostMapping("/topics/{topicId}/lessons")
    @ResponseStatus(HttpStatus.CREATED)
    public AdminLessonResponse createLesson(
            @PathVariable String topicId,
            @Valid @RequestBody AdminLessonRequest request
    ) {
        return adminContentService.createLesson(topicId, request);
    }

    @PutMapping("/lessons/{lessonId}")
    public AdminLessonResponse updateLesson(
            @PathVariable String lessonId,
            @Valid @RequestBody AdminLessonRequest request
    ) {
        return adminContentService.updateLesson(lessonId, request);
    }

    @PostMapping("/lessons/{lessonId}/exercises")
    @ResponseStatus(HttpStatus.CREATED)
    public AdminExerciseResponse createExercise(
            @PathVariable String lessonId,
            @Valid @RequestBody AdminExerciseRequest request
    ) {
        return adminContentService.createExercise(lessonId, request);
    }

    @PutMapping("/exercises/{exerciseId}")
    public AdminExerciseResponse updateExercise(
            @PathVariable String exerciseId,
            @Valid @RequestBody AdminExerciseRequest request
    ) {
        return adminContentService.updateExercise(exerciseId, request);
    }
}
