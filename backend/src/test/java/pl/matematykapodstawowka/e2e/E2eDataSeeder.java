package pl.matematykapodstawowka.e2e;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import pl.matematykapodstawowka.curriculum.persistence.ExerciseEntity;
import pl.matematykapodstawowka.curriculum.persistence.ExerciseRepository;
import pl.matematykapodstawowka.curriculum.persistence.ExerciseType;
import pl.matematykapodstawowka.curriculum.persistence.GradeEntity;
import pl.matematykapodstawowka.curriculum.persistence.GradeRepository;
import pl.matematykapodstawowka.curriculum.persistence.LessonEntity;
import pl.matematykapodstawowka.curriculum.persistence.LessonRepository;
import pl.matematykapodstawowka.curriculum.persistence.TopicEntity;
import pl.matematykapodstawowka.curriculum.persistence.TopicRepository;

import java.util.List;
import java.util.Set;
import java.util.stream.IntStream;

@Component
@Profile("e2e")
@Order(1)
public class E2eDataSeeder implements ApplicationRunner {

    private final GradeRepository gradeRepository;
    private final TopicRepository topicRepository;
    private final LessonRepository lessonRepository;
    private final ExerciseRepository exerciseRepository;

    public E2eDataSeeder(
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

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (topicRepository.count() > 0) {
            return;
        }

        List<GradeEntity> grades = gradeRepository.saveAll(
                IntStream.rangeClosed(1, 8)
                        .mapToObj(number -> new GradeEntity(number, "Klasa " + number))
                        .toList()
        );
        GradeEntity gradeFour = grades.stream()
                .filter(grade -> grade.getNumber() == 4)
                .findFirst()
                .orElseThrow();

        TopicEntity topic = topicRepository.save(new TopicEntity(
                "e2e-liczby-dzialania",
                gradeFour,
                1,
                "Liczby i działania",
                "Testowa ścieżka od lekcji do medalu."
        ));
        LessonEntity lesson = lessonRepository.save(new LessonEntity(
                "e2e-dodawanie",
                topic,
                1,
                "Dodawanie krok po kroku",
                "Ćwiczymy dodawanie liczb naturalnych i sprawdzamy wynik.",
                List.of(
                        "Zapisz liczby jedna pod drugą.",
                        "Dodaj jedności, a następnie dziesiątki.",
                        "Sprawdź wynik działaniem odwrotnym."
                ),
                List.of("23 + 14 = 37", "45 + 28 = 73")
        ));

        exerciseRepository.saveAll(List.of(
                practice("e2e-practice-1", topic, lesson, 1, "Oblicz 23 + 14.", "37"),
                practice("e2e-practice-2", topic, lesson, 2, "Oblicz 45 + 28.", "73"),
                test("e2e-test-1", topic, lesson, 1, "Oblicz 12 + 16.", "28"),
                test("e2e-test-2", topic, lesson, 2, "Oblicz 35 + 24.", "59"),
                test("e2e-test-3", topic, lesson, 3, "Oblicz 41 + 37.", "78"),
                test("e2e-test-4", topic, lesson, 4, "Oblicz 27 + 52.", "79"),
                test("e2e-test-5", topic, lesson, 5, "Oblicz 64 + 15.", "79"),
                test("e2e-test-6", topic, lesson, 6, "Oblicz 18 + 63.", "81"),
                test("e2e-test-7", topic, lesson, 7, "Oblicz 46 + 32.", "78"),
                test("e2e-test-8", topic, lesson, 8, "Oblicz 29 + 54.", "83")
        ));
    }

    private ExerciseEntity practice(
            String id,
            TopicEntity topic,
            LessonEntity lesson,
            int order,
            String question,
            String answer
    ) {
        return exercise(id, topic, lesson, order, ExerciseType.PRACTICE, question, answer);
    }

    private ExerciseEntity test(
            String id,
            TopicEntity topic,
            LessonEntity lesson,
            int order,
            String question,
            String answer
    ) {
        return exercise(id, topic, lesson, order, ExerciseType.TEST, question, answer);
    }

    private ExerciseEntity exercise(
            String id,
            TopicEntity topic,
            LessonEntity lesson,
            int order,
            ExerciseType type,
            String question,
            String answer
    ) {
        return new ExerciseEntity(
                id,
                topic,
                lesson,
                order,
                type,
                "Wpisz poprawny wynik.",
                question,
                order <= 3 ? "EASY" : order <= 6 ? "MEDIUM" : "HARD",
                "Dodaj najpierw jedności, potem dziesiątki.",
                Set.of(answer),
                question.replace("Oblicz ", "") + " = " + answer + "."
        );
    }
}
