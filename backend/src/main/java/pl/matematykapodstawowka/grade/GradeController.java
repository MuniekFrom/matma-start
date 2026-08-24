package pl.matematykapodstawowka.grade;

import pl.matematykapodstawowka.curriculum.CurriculumService;
import pl.matematykapodstawowka.topic.TopicResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/grades")
public class GradeController {

    private final CurriculumService curriculumService;

    public GradeController(CurriculumService curriculumService) {
        this.curriculumService = curriculumService;
    }

    @GetMapping
    public List<GradeResponse> getAllGrades() {
        return curriculumService.getGrades();
    }

    @GetMapping("/{gradeNumber}/topics")
    public List<TopicResponse> getTopicsForGrade(@PathVariable int gradeNumber) {
        return curriculumService.getTopicsForGrade(gradeNumber);
    }
}
