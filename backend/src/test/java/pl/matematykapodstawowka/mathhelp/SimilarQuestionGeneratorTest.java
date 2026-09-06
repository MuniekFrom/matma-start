package pl.matematykapodstawowka.mathhelp;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class SimilarQuestionGeneratorTest {
    private final MathProblemSolver solver = new MathProblemSolver();
    private final MathHelpSafetyValidator validator = new MathHelpSafetyValidator();
    private final SimilarQuestionGenerator generator = new SimilarQuestionGenerator(solver, validator);

    @Test
    void createsThreeDistinctVerifiedVariants() {
        List<String> questions = generator.generate(
                "Ile to 20% z liczby 50?", "PROCENTY", "Procent liczby", "Ile to 30% z liczby 70?"
        );

        assertThat(questions).hasSize(3).doesNotHaveDuplicates();
        assertThat(questions).allSatisfy(question ->
                assertThat(validator.verify(question, solver.solve(question)).supported()).isTrue());
    }

    @Test
    void usesSafeFallbacksForClockQuestions() {
        List<String> questions = generator.generate(
                "Zajęcia trwały od 08:35 do 10:05. Ile czasu trwały?", "CZAS", "Czas trwania",
                "Zajęcia trwały od 09:20 do 11:05. Ile czasu trwały?"
        );

        assertThat(questions).hasSize(3).allMatch(question -> question.contains(":"));
    }
}
