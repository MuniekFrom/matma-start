package pl.matematykapodstawowka.support;

import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import pl.matematykapodstawowka.curriculum.persistence.ExerciseEntity;
import pl.matematykapodstawowka.curriculum.persistence.ExerciseRepository;
import pl.matematykapodstawowka.curriculum.persistence.ExerciseType;

import java.util.List;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

public final class LearningTestSupport {

    private LearningTestSupport() {
    }

    public static int solveLessonCorrectly(
            MockMvc mockMvc,
            MockHttpSession session,
            ExerciseRepository repository,
            String lessonId,
            String difficultyMode
    ) throws Exception {
        List<ExerciseEntity> exercises = repository
                .findByLesson_IdAndExerciseTypeOrderBySortOrderAsc(lessonId, ExerciseType.PRACTICE)
                .stream()
                .filter(ExerciseEntity::isPublished)
                .filter(exercise -> difficultyMode.equals("ADAPTIVE")
                        || exercise.getDifficulty().equals(difficultyMode))
                .limit(10)
                .toList();
        for (ExerciseEntity exercise : exercises) {
            submitCorrectAnswer(mockMvc, session, exercise);
        }
        return exercises.size();
    }

    public static int solveTopicTestCorrectly(
            MockMvc mockMvc,
            MockHttpSession session,
            ExerciseRepository repository,
            String topicId
    ) throws Exception {
        List<ExerciseEntity> exercises = repository
                .findByTopic_IdAndExerciseTypeOrderBySortOrderAsc(topicId, ExerciseType.TEST)
                .stream()
                .filter(ExerciseEntity::isPublished)
                .toList();
        for (ExerciseEntity exercise : exercises) {
            submitCorrectAnswer(mockMvc, session, exercise);
        }
        return exercises.size();
    }

    private static void submitCorrectAnswer(
            MockMvc mockMvc,
            MockHttpSession session,
            ExerciseEntity exercise
    ) throws Exception {
        String answer = exercise.getAcceptedAnswers().iterator().next();
        mockMvc.perform(post("/api/exercises/{exerciseId}/check", exercise.getId())
                        .session(session)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "answer": "%s",
                                  "attemptNumber": 1,
                                  "hintUsed": false,
                                  "solutionRevealed": false
                                }
                                """.formatted(json(answer))))
                .andExpect(status().isOk());
    }

    private static String json(String value) {
        return value.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\r", "\\r")
                .replace("\n", "\\n");
    }
}
