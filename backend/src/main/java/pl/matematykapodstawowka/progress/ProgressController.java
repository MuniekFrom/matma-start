package pl.matematykapodstawowka.progress;

import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/progress")
public class ProgressController {

    private final ProgressService progressService;

    public ProgressController(ProgressService progressService) {
        this.progressService = progressService;
    }

    @PostMapping("/lessons/{lessonId}/complete")
    public LessonProgressItemResponse completeLesson(
            Authentication authentication,
            @PathVariable String lessonId,
            @Valid @RequestBody LessonCompletionRequest request
    ) {
        return progressService.completeLesson(authentication, lessonId, request);
    }

    @PostMapping("/topics/{topicId}/complete")
    public TopicResultItemResponse completeTopic(
            Authentication authentication,
            @PathVariable String topicId,
            @Valid @RequestBody TopicCompletionRequest request
    ) {
        return progressService.completeTopic(authentication, topicId, request);
    }

    @PutMapping("/resume/lessons/{lessonId}")
    public LearningResumeResponse saveResume(
            Authentication authentication,
            @PathVariable String lessonId,
            @Valid @RequestBody LearningResumeRequest request
    ) {
        return progressService.saveResume(authentication, lessonId, request);
    }

    @GetMapping("/dashboard")
    public ProfileProgressResponse dashboard(Authentication authentication) {
        return progressService.dashboard(authentication);
    }

    @GetMapping("/map")
    public ProgressMapResponse progressMap(
            Authentication authentication,
            @RequestParam int gradeNumber
    ) {
        return progressService.progressMap(authentication, gradeNumber);
    }
}
