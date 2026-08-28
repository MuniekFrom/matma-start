package pl.matematykapodstawowka.curriculum;

import pl.matematykapodstawowka.common.error.ResourceNotFoundException;
import pl.matematykapodstawowka.exercise.AnswerCheckResponse;
import pl.matematykapodstawowka.exercise.ExerciseResponse;
import pl.matematykapodstawowka.grade.GradeResponse;
import pl.matematykapodstawowka.lesson.LessonResponse;
import pl.matematykapodstawowka.topic.TopicResponse;
import pl.matematykapodstawowka.curriculum.persistence.ExerciseEntity;
import pl.matematykapodstawowka.curriculum.persistence.ExerciseRepository;
import pl.matematykapodstawowka.curriculum.persistence.ExerciseType;
import pl.matematykapodstawowka.curriculum.persistence.GradeRepository;
import pl.matematykapodstawowka.curriculum.persistence.LessonEnrichmentEntity;
import pl.matematykapodstawowka.curriculum.persistence.LessonEnrichmentRepository;
import pl.matematykapodstawowka.curriculum.persistence.LessonEntity;
import pl.matematykapodstawowka.curriculum.persistence.LessonRepository;
import pl.matematykapodstawowka.curriculum.persistence.TopicEntity;
import pl.matematykapodstawowka.curriculum.persistence.TopicRepository;
import pl.matematykapodstawowka.lesson.LessonKeyTermResponse;
import pl.matematykapodstawowka.lesson.LessonQuickCheckResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.math.BigInteger;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
@Transactional(readOnly = true)
public class CurriculumService {

    private static final Pattern MIXED_FRACTION_PATTERN = Pattern.compile("^([+-]?\\d+)\\s+(\\d+)\\s*/\\s*(\\d+)$");
    private static final Pattern SIMPLE_FRACTION_PATTERN = Pattern.compile("^([+-]?\\d+)\\s*/\\s*(\\d+)$");

    private final GradeRepository gradeRepository;
    private final TopicRepository topicRepository;
    private final LessonRepository lessonRepository;
    private final LessonEnrichmentRepository lessonEnrichmentRepository;
    private final ExerciseRepository exerciseRepository;
    private final ExerciseSessionSelector exerciseSessionSelector;
    private final RichLessonContentFactory richLessonContentFactory;
    private final List<TopicContent> seedTopics;

    public CurriculumService(
            GradeRepository gradeRepository,
            TopicRepository topicRepository,
            LessonRepository lessonRepository,
            LessonEnrichmentRepository lessonEnrichmentRepository,
            ExerciseRepository exerciseRepository,
            ExerciseSessionSelector exerciseSessionSelector,
            RichLessonContentFactory richLessonContentFactory
    ) {
        this.gradeRepository = gradeRepository;
        this.topicRepository = topicRepository;
        this.lessonRepository = lessonRepository;
        this.lessonEnrichmentRepository = lessonEnrichmentRepository;
        this.exerciseRepository = exerciseRepository;
        this.exerciseSessionSelector = exerciseSessionSelector;
        this.richLessonContentFactory = richLessonContentFactory;
        this.seedTopics = createExpandedTopics();
    }

    public List<GradeResponse> getGrades() {
        return gradeRepository.findAllByOrderByNumberAsc().stream()
                .map(grade -> new GradeResponse(grade.getNumber(), grade.getName()))
                .toList();
    }

    public List<TopicResponse> getTopicsForGrade(int gradeNumber) {
        if (!gradeRepository.existsById(gradeNumber)) {
            throw new ResourceNotFoundException("Nie znaleziono klasy: " + gradeNumber);
        }

        return topicRepository.findByGrade_NumberOrderBySortOrderAsc(gradeNumber).stream()
                .map(this::toTopicResponse)
                .toList();
    }

    public TopicResponse getTopic(String topicId) {
        return toTopicResponse(requireTopic(topicId));
    }

    public List<LessonResponse> getLessonsForTopic(String topicId) {
        requireTopic(topicId);
        return lessonRepository.findByTopic_IdOrderBySortOrderAsc(topicId).stream()
                .map(this::toLessonResponse)
                .toList();
    }

    public LessonResponse getLesson(String lessonId) {
        LessonEntity lesson = lessonRepository.findById(lessonId)
                .orElseThrow(() -> new ResourceNotFoundException("Nie znaleziono lekcji: " + lessonId));
        return toLessonResponse(lesson);
    }

    public List<ExerciseResponse> getExercisesForTopic(String topicId) {
        requireTopic(topicId);
        return exerciseRepository.findByTopic_IdAndExerciseTypeOrderBySortOrderAsc(topicId, ExerciseType.TEST).stream()
                .filter(ExerciseEntity::isPublished)
                .map(this::toExerciseResponse)
                .toList();
    }

    public List<ExerciseResponse> getExercisesForLesson(
            String lessonId,
            String mode,
            String sessionKey,
            String requestedExerciseId,
            String principal
    ) {
        if (!lessonRepository.existsById(lessonId)) {
            throw new ResourceNotFoundException("Nie znaleziono lekcji: " + lessonId);
        }
        List<ExerciseEntity> published = exerciseRepository
                .findByLesson_IdAndExerciseTypeOrderBySortOrderAsc(lessonId, ExerciseType.PRACTICE).stream()
                .filter(ExerciseEntity::isPublished)
                .toList();
        return exerciseSessionSelector.select(
                        lessonId, published, mode, sessionKey, requestedExerciseId, principal
                ).stream()
                .map(this::toExerciseResponse)
                .toList();
    }

    public List<ExerciseResponse> getExercisesForLesson(String lessonId) {
        return getExercisesForLesson(lessonId, "ADAPTIVE", "preview", null, null);
    }

    public AnswerCheckResponse checkAnswer(String exerciseId, String answer) {
        ExerciseEntity exercise = exerciseRepository.findById(exerciseId)
                .filter(ExerciseEntity::isPublished)
                .orElseThrow(() -> new ResourceNotFoundException("Nie znaleziono zadania: " + exerciseId));
        boolean correct = exercise.getAcceptedAnswers().stream()
                .anyMatch(acceptedAnswer -> answersAreEquivalent(answer, acceptedAnswer));

        return new AnswerCheckResponse(
                exercise.getId(),
                correct,
                correct ? "Brawo! Poprawna odpowiedź." : "Spróbuj jeszcze raz.",
                exercise.getExplanation()
        );
    }

    List<TopicContent> getSeedTopics() {
        return seedTopics;
    }

    private TopicEntity requireTopic(String topicId) {
        return topicRepository.findById(topicId)
                .orElseThrow(() -> new ResourceNotFoundException("Nie znaleziono działu: " + topicId));
    }

    private TopicResponse toTopicResponse(TopicEntity topic) {
        return new TopicResponse(
                topic.getId(),
                topic.getGradeNumber(),
                topic.getTitle(),
                topic.getDescription(),
                Math.toIntExact(lessonRepository.countByTopic_Id(topic.getId())),
                Math.toIntExact(exerciseRepository
                        .findByTopic_IdAndExerciseTypeOrderBySortOrderAsc(topic.getId(), ExerciseType.TEST)
                        .stream()
                        .filter(ExerciseEntity::isPublished)
                        .count())
        );
    }

    private LessonResponse toLessonResponse(LessonEntity lesson) {
        List<ExerciseEntity> practiceExercises = exerciseRepository
                .findByLesson_IdAndExerciseTypeOrderBySortOrderAsc(lesson.getId(), ExerciseType.PRACTICE)
                .stream().filter(ExerciseEntity::isPublished).toList();
        LessonEnrichmentEntity enrichment = lessonEnrichmentRepository.findById(lesson.getId())
                .orElseGet(() -> createTransientEnrichment(lesson));
        List<String> examples = new ArrayList<>(lesson.getExamples());
        for (ExerciseEntity exercise : practiceExercises) {
            if (examples.size() >= 3) {
                break;
            }
            examples.add(
                    "Zadanie: " + exercise.getQuestion()
                            + " Rozwiązanie krok po kroku: " + exercise.getExplanation()
            );
        }
        if (examples.size() < 3 && !lesson.getSteps().isEmpty()) {
            examples.add("Przykład zastosowania metody: " + String.join(" Następnie: ", lesson.getSteps()));
        }
        while (examples.size() < 3) {
            examples.add("Przykład kontrolny: przeczytaj dane, zastosuj poznaną regułę i sprawdź wynik odwrotnym działaniem.");
        }
        return new LessonResponse(
                lesson.getId(),
                lesson.getTopicId(),
                lesson.getTitle(),
                lesson.getIntroduction(),
                lesson.getSteps(),
                examples.getFirst(),
                examples,
                "Po tej lekcji potrafisz samodzielnie rozwiązywać zadania z tematu „" + lesson.getTitle() + "” i sprawdzać poprawność wyniku.",
                buildRememberNote(lesson),
                buildCommonMistake(lesson.getTitle()),
                enrichment.getPrerequisites(),
                enrichment.getConceptExplanation(),
                enrichment.getKeyTerms().stream()
                        .map(term -> new LessonKeyTermResponse(term.getTerm(), term.getDefinition()))
                        .toList(),
                enrichment.getRealLifeContext(),
                enrichment.getWhyItWorks(),
                new LessonQuickCheckResponse(
                        enrichment.getQuickCheckQuestion(),
                        enrichment.getQuickCheckAnswer()
                ),
                Math.min(ExerciseSessionSelector.SESSION_SIZE, practiceExercises.size())
        );
    }

    private LessonEnrichmentEntity createTransientEnrichment(LessonEntity lesson) {
        RichLessonContentFactory.GeneratedEnrichment content = richLessonContentFactory.create(lesson);
        return new LessonEnrichmentEntity(
                lesson.getId(),
                content.prerequisites(),
                content.conceptExplanation(),
                content.keyTerms(),
                content.realLifeContext(),
                content.whyItWorks(),
                content.quickCheckQuestion(),
                content.quickCheckAnswer()
        );
    }

    private String buildRememberNote(LessonEntity lesson) {
        List<String> steps = lesson.getSteps();
        if (steps.isEmpty()) {
            return "Najpierw rozpoznaj dane, potem wybierz właściwą regułę i na końcu sprawdź wynik.";
        }
        return "Najważniejszy krok: " + steps.getFirst()
                + " Na końcu zawsze sprawdź znak, jednostkę i sens otrzymanego wyniku.";
    }

    private String buildCommonMistake(String title) {
        String normalizedTitle = title.toLowerCase(Locale.ROOT);
        if (normalizedTitle.contains("ułam")) {
            return "Nie wykonuj działań na licznikach i mianownikach automatycznie. Najpierw sprawdź, czy mianowniki trzeba ujednolicić, a wynik skrócić.";
        }
        if (normalizedTitle.contains("procent")) {
            return "Nie zamieniaj procentu bezpośrednio na liczbę. Pamiętaj, że 1% oznacza jedną setną, czyli 0,01.";
        }
        if (normalizedTitle.contains("równan") || normalizedTitle.contains("wyraż") || normalizedTitle.contains("algebra")) {
            return "Wykonuj tę samą operację po obu stronach równania i bardzo uważnie pilnuj znaków minus.";
        }
        if (normalizedTitle.contains("pole") || normalizedTitle.contains("obwód") || normalizedTitle.contains("objęto") || normalizedTitle.contains("jednost")) {
            return "Nie mieszaj jednostek i nie zapominaj o jednostce wyniku: długość, pole i objętość mają inne oznaczenia.";
        }
        if (normalizedTitle.contains("kąt") || normalizedTitle.contains("figur") || normalizedTitle.contains("trójką") || normalizedTitle.contains("czworok") || normalizedTitle.contains("okrąg") || normalizedTitle.contains("koło")) {
            return "Nie opieraj odpowiedzi wyłącznie na wyglądzie rysunku. Zapisz znane własności figury i dopiero z nich wyciągnij wniosek.";
        }
        if (normalizedTitle.contains("potęg") || normalizedTitle.contains("pierwiast")) {
            return "Najpierw sprawdź podstawy i wykładniki. Wzory na potęgi można stosować tylko wtedy, gdy spełnione są ich warunki.";
        }
        if (normalizedTitle.contains("prędko") || normalizedTitle.contains("droga") || normalizedTitle.contains("czas")) {
            return "Przed obliczeniem ujednolić jednostki drogi i czasu. Dopiero później podstawiaj dane do wzoru.";
        }
        if (normalizedTitle.contains("wykres") || normalizedTitle.contains("statyst") || normalizedTitle.contains("dane")) {
            return "Zawsze przeczytaj tytuł, opisy osi, skalę i jednostkę. Jeden odstęp na wykresie nie zawsze oznacza jeden.";
        }
        return "Nie zaczynaj od przypadkowego działania. Najpierw nazwij dane, ustal kolejność kroków, a potem sprawdź wynik innym sposobem.";
    }

    private ExerciseResponse toExerciseResponse(ExerciseEntity exercise) {
        return new ExerciseResponse(
                exercise.getId(),
                exercise.getTopicId(),
                exercise.getLessonId(),
                exercise.getExerciseType().name(),
                exercise.getInstruction(),
                exercise.getQuestion(),
                exercise.getDifficulty(),
                exercise.getHint(),
                exercise.getAcceptedAnswers().stream().anyMatch(answer -> parseFraction(answer).isPresent())
                        ? "FRACTION"
                        : "TEXT"
        );
    }

    private boolean answersAreEquivalent(String submittedAnswer, String acceptedAnswer) {
        if (normalizeAnswer(submittedAnswer).equals(normalizeAnswer(acceptedAnswer))) {
            return true;
        }

        Optional<FractionValue> submittedFraction = parseFraction(submittedAnswer);
        Optional<FractionValue> acceptedFraction = parseFraction(acceptedAnswer);
        return submittedFraction.isPresent()
                && acceptedFraction.isPresent()
                && submittedFraction.get().isEquivalentTo(acceptedFraction.get());
    }

    private Optional<FractionValue> parseFraction(String answer) {
        String fractionText = answer.trim().toLowerCase(Locale.ROOT).replace('i', ' ');
        Matcher mixedMatcher = MIXED_FRACTION_PATTERN.matcher(fractionText);
        if (mixedMatcher.matches()) {
            BigInteger whole = new BigInteger(mixedMatcher.group(1));
            BigInteger numerator = new BigInteger(mixedMatcher.group(2));
            BigInteger denominator = new BigInteger(mixedMatcher.group(3));
            if (denominator.signum() == 0) {
                return Optional.empty();
            }
            BigInteger improperNumerator = whole.abs().multiply(denominator).add(numerator);
            if (whole.signum() < 0) {
                improperNumerator = improperNumerator.negate();
            }
            return Optional.of(new FractionValue(improperNumerator, denominator));
        }

        Matcher simpleMatcher = SIMPLE_FRACTION_PATTERN.matcher(fractionText);
        if (!simpleMatcher.matches()) {
            return Optional.empty();
        }
        BigInteger denominator = new BigInteger(simpleMatcher.group(2));
        if (denominator.signum() == 0) {
            return Optional.empty();
        }
        return Optional.of(new FractionValue(new BigInteger(simpleMatcher.group(1)), denominator));
    }

    private String normalizeAnswer(String answer) {
        return answer.trim()
                .toLowerCase(Locale.ROOT)
                .replace(',', '.')
                .replaceAll("\\s+", "");
    }

    private List<TopicContent> createExpandedTopics() {
        List<TopicContent> allTopics = new ArrayList<>(createTopics().stream()
                .filter(topic -> topic.gradeNumber() != 1
                        && topic.gradeNumber() != 2
                        && topic.gradeNumber() != 3
                        && topic.gradeNumber() != 5
                        && topic.gradeNumber() != 6
                        && topic.gradeNumber() != 7
                        && topic.gradeNumber() != 8)
                .toList());
        allTopics.addAll(createGradeOneTopics());
        allTopics.addAll(createGradeTwoTopics());
        allTopics.addAll(createGradeThreeTopics());
        allTopics.addAll(createGradeFourTopics());
        allTopics.addAll(createGradeFiveTopics());
        allTopics.addAll(createGradeSixTopics());
        allTopics.addAll(createGradeSevenTopics());
        allTopics.addAll(createGradeEightTopics());

        return allTopics.stream()
                .map(this::withAdditionalContent)
                .sorted(Comparator
                        .comparingInt(TopicContent::gradeNumber)
                        .thenComparingInt(this::topicOrder))
                .toList();
    }

    private TopicContent withAdditionalContent(TopicContent topic) {
        List<LessonContent> lessons = Stream.concat(
                topic.lessons().stream(),
                additionalLessonsFor(topic.id()).stream()
        ).toList();
        List<ExerciseContent> exercises = Stream.concat(
                topic.exercises().stream(),
                additionalExercisesFor(topic.id()).stream()
        ).toList();

        return new TopicContent(
                topic.id(), topic.gradeNumber(), topic.title(), topic.description(), lessons, exercises
        );
    }

    private int topicOrder(TopicContent topic) {
        if (topic.gradeNumber() == 1) {
            return switch (topic.id()) {
                case "g1-numbers-20" -> 1;
                case "g1-addition-subtraction" -> 2;
                case "g1-numbers-100" -> 3;
                case "g1-word-problems" -> 4;
                case "g1-equal-parts" -> 5;
                case "g1-measurements" -> 6;
                case "g1-time-money" -> 7;
                case "g1-geometry-space" -> 8;
                case "g1-data-patterns" -> 9;
                default -> 99;
            };
        }
        if (topic.gradeNumber() == 2) {
            return switch (topic.id()) {
                case "g2-numbers-100" -> 1;
                case "g2-addition-subtraction" -> 2;
                case "g2-multiplication-division" -> 3;
                case "g2-word-problems" -> 4;
                case "g2-fractions" -> 5;
                case "g2-measurements" -> 6;
                case "g2-time-money" -> 7;
                case "g2-geometry" -> 8;
                case "g2-data-patterns" -> 9;
                default -> 99;
            };
        }
        if (topic.gradeNumber() == 3) {
            return switch (topic.id()) {
                case "g3-numbers-1000" -> 1;
                case "g3-addition-subtraction" -> 2;
                case "g3-multiplication-division" -> 3;
                case "g3-word-problems" -> 4;
                case "g3-fractions" -> 5;
                case "g3-measurements" -> 6;
                case "g3-time-money" -> 7;
                case "g3-geometry" -> 8;
                case "g3-data-patterns" -> 9;
                default -> 99;
            };
        }
        if (topic.gradeNumber() == 4) {
            return switch (topic.id()) {
                case "g4-numbers-operations" -> 1;
                case "g4-number-systems" -> 2;
                case "g4-written-calculations" -> 3;
                case "g4-geometry" -> 4;
                case "g4-fractions" -> 5;
                case "g4-decimals" -> 6;
                case "g4-areas" -> 7;
                case "g4-solids" -> 8;
                default -> 99;
            };
        }
        if (topic.gradeNumber() == 5) {
            return switch (topic.id()) {
                case "g5-numbers-operations" -> 1;
                case "g5-natural-properties" -> 2;
                case "g5-common-fractions" -> 3;
                case "g5-plane-figures" -> 4;
                case "g5-decimal-fractions" -> 5;
                case "g5-areas" -> 6;
                case "g5-integers" -> 7;
                case "g5-volume" -> 8;
                default -> 99;
            };
        }
        if (topic.gradeNumber() == 6) {
            return switch (topic.id()) {
                case "g6-numbers-fractions" -> 1;
                case "g6-plane-figures" -> 2;
                case "g6-everyday-numbers" -> 3;
                case "g6-speed-distance-time" -> 4;
                case "g6-polygon-areas" -> 5;
                case "g6-percentages-full" -> 6;
                case "g6-signed-numbers" -> 7;
                case "g6-expressions-equations" -> 8;
                case "g6-solids" -> 9;
                default -> 99;
            };
        }
        if (topic.gradeNumber() == 7) {
            return switch (topic.id()) {
                case "g7-numbers-operations" -> 1;
                case "g7-percentages-full" -> 2;
                case "g7-geometry" -> 3;
                case "g7-algebraic-expressions" -> 4;
                case "g7-equations-full" -> 5;
                case "g7-powers-roots" -> 6;
                case "g7-prisms" -> 7;
                case "g7-statistics" -> 8;
                default -> 99;
            };
        }
        if (topic.gradeNumber() == 8) {
            return switch (topic.id()) {
                case "g8-numbers-operations" -> 1;
                case "g8-algebra-equations" -> 2;
                case "g8-plane-geometry" -> 3;
                case "g8-math-applications" -> 4;
                case "g8-prisms-pyramids" -> 5;
                case "g8-symmetry" -> 6;
                case "g8-circles" -> 7;
                case "g8-probability" -> 8;
                default -> 99;
            };
        }
        return 0;
    }

    private List<LessonContent> additionalLessonsFor(String topicId) {
        if (!topicId.equals("g4-fractions")) {
            return List.of();
        }
        return List.of(
                lesson(
                        "l4-mixed-numbers", "Liczby mieszane",
                        "Liczba mieszana składa się z części całkowitej i ułamka właściwego.",
                        "2 1/3 oznacza dwie całe jednostki i jeszcze jedną trzecią.",
                        "Rozpoznaj część całkowitą.", "Odczytaj licznik i mianownik ułamka.",
                        "Zapisz obie części obok siebie."
                ),
                lesson(
                        "l4-fraction-comparison", "Porównywanie ułamków",
                        "Ułamki o równych mianownikach porównujemy, patrząc na ich liczniki.",
                        "5/8 > 3/8, ponieważ pięć części ósmych to więcej niż trzy części ósme.",
                        "Sprawdź, czy mianowniki są równe.", "Porównaj liczniki.",
                        "Wstaw znak <, > albo =."
                ),
                lesson(
                        "l4-fraction-operations", "Dodawanie i odejmowanie ułamków",
                        "Przy jednakowych mianownikach dodajemy lub odejmujemy liczniki.",
                        "6/9 - 2/9 = 4/9.",
                        "Zostaw wspólny mianownik.", "Wykonaj działanie na licznikach.",
                        "Jeśli można, skróć otrzymany ułamek."
                )
        );
    }

    private List<ExerciseContent> additionalExercisesFor(String topicId) {
        return switch (topicId) {
            case "g1-addition-subtraction" -> List.of(
                    task("e1-add-9-8", "9 + 8 = ?", Set.of("17"), "Dolicz 8 do liczby 9.", "9 + 8 = 17."),
                    task("e1-sub-18-7", "18 - 7 = ?", Set.of("11"), "Odejmuj kolejno od 18.", "18 - 7 = 11."),
                    task("e1-missing-addend", "6 + ? = 15", Set.of("9"), "Oblicz 15 - 6.", "Brakującą liczbą jest 9.")
            );
            case "g2-multiplication-table" -> List.of(
                    task("e2-mul-9-4", "9 · 4 = ?", Set.of("36"), "Dodaj cztery dziewiątki.", "9 · 4 = 36."),
                    task("e2-mul-6-7", "6 · 7 = ?", Set.of("42"), "Skorzystaj z tabliczki mnożenia.", "6 · 7 = 42."),
                    task("e2-missing-factor", "5 · ? = 40", Set.of("8"), "Podziel 40 przez 5.", "Brakującym czynnikiem jest 8.")
            );
            case "g3-division" -> List.of(
                    task("e3-div-48-8", "48 : 8 = ?", Set.of("6"), "Jaka liczba razy 8 daje 48?", "48 : 8 = 6."),
                    task("e3-div-63-9", "63 : 9 = ?", Set.of("7"), "Przypomnij sobie mnożenie przez 9.", "63 : 9 = 7."),
                    task("e3-missing-divisor", "54 : ? = 6", Set.of("9"), "Podziel 54 przez wynik 6.", "Dzielnikiem jest 9.")
            );
            case "g4-fractions" -> List.of(
                    task("e4-fraction-compare", "Który ułamek jest większy: 3/8 czy 5/8?", Set.of("5/8"), "Mianowniki są równe, porównaj liczniki.", "5/8 jest większe od 3/8."),
                    task("e4-fraction-sub", "6/9 - 2/9 = ?", Set.of("4/9"), "Odejmij liczniki.", "6/9 - 2/9 = 4/9."),
                    task("e4-mixed-number", "Zapisz 2 całe i 1/3 jako liczbę mieszaną.", Set.of("2 1/3", "2i1/3"), "Połącz część całkowitą z ułamkiem.", "Otrzymujemy 2 1/3.")
            );
            case "g5-decimals" -> List.of(
                    task("e5-decimal-add-2", "12,35 + 4,2 = ?", Set.of("16.55"), "Ustaw przecinki w jednej kolumnie.", "12,35 + 4,20 = 16,55."),
                    task("e5-decimal-sub-2", "10 - 3,75 = ?", Set.of("6.25"), "Zapisz 10 jako 10,00.", "10,00 - 3,75 = 6,25."),
                    task("e5-decimal-compare", "Która liczba jest większa: 4,08 czy 4,8?", Set.of("4.8"), "Dopisz zero: 4,80.", "4,8 jest większe od 4,08.")
            );
            case "g6-percentages" -> List.of(
                    task("e6-percent-50-74", "Ile wynosi 50% z 74?", Set.of("37"), "50% to połowa.", "Połowa z 74 to 37."),
                    task("e6-percent-20-150", "Ile wynosi 20% ze 150?", Set.of("30"), "Oblicz najpierw 10%.", "10% ze 150 to 15, więc 20% to 30."),
                    task("e6-percent-price", "Cena 200 zł spadła o 10%. Ile wynosi nowa cena?", Set.of("180", "180zł", "180zl"), "Oblicz 10% z 200 i odejmij.", "10% z 200 zł to 20 zł, więc nowa cena to 180 zł.")
            );
            case "g7-equations" -> List.of(
                    task("e7-equation-minus", "x - 8 = 15. Ile wynosi x?", Set.of("23", "x=23"), "Dodaj 8 do obu stron.", "x = 15 + 8 = 23."),
                    task("e7-equation-div", "x/4 = 6. Ile wynosi x?", Set.of("24", "x=24"), "Pomnóż obie strony przez 4.", "x = 6 · 4 = 24."),
                    task("e7-equation-two-step", "2x + 3 = 13. Ile wynosi x?", Set.of("5", "x=5"), "Najpierw odejmij 3, potem podziel przez 2.", "2x = 10, więc x = 5.")
            );
            case "g8-pythagorean-theorem" -> List.of(
                    task("e8-pythagoras-6-8", "Przyprostokątne mają 6 i 8. Oblicz przeciwprostokątną.", Set.of("10"), "Oblicz √(6² + 8²).", "√100 = 10."),
                    task("e8-pythagoras-leg", "Przeciwprostokątna ma 13, a jedna przyprostokątna 5. Oblicz drugą.", Set.of("12"), "Oblicz √(13² - 5²).", "√144 = 12."),
                    task("e8-pythagoras-check", "Czy boki 8, 15 i 17 tworzą trójkąt prostokątny?", Set.of("tak"), "Sprawdź 8² + 15² i 17².", "64 + 225 = 289 = 17², więc tak.")
            );
            default -> List.of();
        };
    }

    private List<TopicContent> createGradeOneTopics() {
        return List.of(
                gradeOneNumbersToTwenty(),
                gradeOneAdditionAndSubtraction(),
                gradeOneNumbersToHundred(),
                gradeOneWordProblems(),
                gradeOneEqualParts(),
                gradeOneMeasurements(),
                gradeOneTimeAndMoney(),
                gradeOneGeometryAndSpace(),
                gradeOneDataAndPatterns()
        );
    }

    private TopicContent gradeOneNumbersToTwenty() {
        return new TopicContent(
                "g1-numbers-20", 1, "Liczby od 0 do 20",
                "Liczenie przedmiotów, poznawanie cyfr, porównywanie liczb oraz liczenie w przód i wstecz.",
                List.of(
                        lessonWithExamples("l1-counting-objects", "Liczymy przedmioty",
                                "Liczba mówi, ile jest przedmiotów. Każdy przedmiot liczymy tylko raz, dotykając go lub przesuwając podczas liczenia.",
                                List.of("🍎 🍎 🍎 to 3 jabłka.", "Pięć kredek oznaczamy liczbą 5.", "Pusty koszyk ma 0 przedmiotów."),
                                "Wskaż pierwszy przedmiot.", "Licz kolejno, nie pomijając żadnego.", "Ostatnia wypowiedziana liczba mówi, ile jest wszystkich przedmiotów."),
                        lessonWithExamples("l1-zero-and-numbers", "Zero i zapis liczb",
                                "Cyfra jest znakiem, którym zapisujemy liczbę. Zero, czyli 0, oznacza, że nie ma ani jednego elementu.",
                                List.of("0 balonów oznacza pusty zbiór.", "Liczbę siedem zapisujemy cyfrą 7.", "10 to jedna dziesiątka i zero jedności."),
                                "Policz elementy.", "Wybierz cyfrę oznaczającą ich liczbę.", "Napisz cyfrę od góry zgodnie z jej kształtem."),
                        lessonWithExamples("l1-compare-20", "Więcej, mniej i tyle samo",
                                "Porównujemy liczby znakami: > oznacza „więcej”, < oznacza „mniej”, a = oznacza „tyle samo”. Otwarta strona znaku jest zwrócona do większej liczby.",
                                List.of("8 > 5, bo osiem to więcej niż pięć.", "3 < 7.", "10 = 10."),
                                "Możesz ułożyć dwie grupy przedmiotów.", "Sprawdź, która grupa ma więcej.", "Wstaw znak <, > albo =."),
                        lessonWithExamples("l1-number-order", "Liczenie w przód i wstecz",
                                "Na osi liczbowej liczby rosną w prawo i maleją w lewo. Liczba następna jest o 1 większa, a poprzednia o 1 mniejsza.",
                                List.of("Po 6 jest 7.", "Przed 12 jest 11.", "Licząc wstecz: 5, 4, 3, 2, 1, 0."),
                                "Znajdź liczbę początkową.", "Przesuń się o jedno miejsce w odpowiednim kierunku.", "Odczytaj liczbę poprzednią lub następną." )
                ),
                List.of(
                        task("e1-num-1", "Ile elementów ma pusty zbiór?", Set.of("0", "zero"), "Nie ma w nim żadnego elementu.", "Pusty zbiór ma 0 elementów."),
                        task("e1-num-2", "Zapisz cyfrą liczbę dziewięć.", Set.of("9"), "To liczba po 8.", "Dziewięć zapisujemy cyfrą 9."),
                        task("e1-num-3", "Jaka liczba jest po 13?", Set.of("14"), "Dodaj 1.", "Po 13 jest 14."),
                        task("e1-num-4", "Jaka liczba jest przed 18?", Set.of("17"), "Odejmij 1.", "Przed 18 jest 17."),
                        task("e1-num-5", "Uzupełnij: 7, 8, 9, ?", Set.of("10"), "Liczymy dalej o 1.", "Po 9 jest 10."),
                        task("e1-num-6", "Wstaw znak <, > albo =: 6 ? 11", Set.of("<"), "6 jest mniejsze od 11.", "6 < 11."),
                        task("e1-num-7", "Która liczba jest największa: 4, 14 czy 9?", Set.of("14"), "Liczba 14 ma jedną dziesiątkę.", "Największa jest liczba 14."),
                        task("e1-num-8", "Policz wstecz: 4, 3, 2, ?. Jaka liczba jest następna?", Set.of("1"), "Każda liczba jest mniejsza o 1.", "Po 2, licząc wstecz, jest 1.")
                )
        );
    }

    private TopicContent gradeOneAdditionAndSubtraction() {
        return new TopicContent(
                "g1-addition-subtraction", 1, "Dodawanie i odejmowanie do 20",
                "Łączenie grup, zabieranie elementów, dopełnianie do 10 oraz poznawanie związku między działaniami.",
                List.of(
                        lessonWithExamples("l1-addition-meaning", "Co oznacza dodawanie?",
                                "Dodawanie łączy dwie grupy. Znak + czytamy „dodać”, a znak = mówi, że po obu stronach jest tyle samo.",
                                List.of("3 + 2 = 5: trzy klocki i dwa klocki to pięć.", "4 + 0 = 4.", "2 + 5 = 5 + 2 = 7."),
                                "Ułóż pierwszą grupę.", "Dołóż drugą grupę.", "Policz wszystkie elementy razem."),
                        lessonWithExamples("l1-subtraction-meaning", "Co oznacza odejmowanie?",
                                "Odejmowanie pokazuje, ile zostaje po zabraniu części elementów. Znak - czytamy „odjąć”.",
                                List.of("7 - 3 = 4: z siedmiu zabieramy trzy.", "5 - 0 = 5.", "8 - 8 = 0."),
                                "Ułóż tyle przedmiotów, ile mówi pierwsza liczba.", "Zabierz podaną liczbę przedmiotów.", "Policz, ile zostało."),
                        lessonWithExamples("l1-making-ten", "Dopełnianie do 10",
                                "Pełna dziesiątka pomaga dodawać liczby większe od 10. Rozkładamy drugą liczbę tak, aby najpierw otrzymać 10.",
                                List.of("8 + 5 = 8 + 2 + 3 = 13.", "9 + 4 = 9 + 1 + 3 = 13.", "7 + 6 = 7 + 3 + 3 = 13."),
                                "Sprawdź, ile brakuje do 10.", "Rozłóż dodawaną liczbę na potrzebną część i resztę.", "Utwórz 10 i dodaj resztę."),
                        lessonWithExamples("l1-inverse-actions", "Dodawanie i odejmowanie się łączą",
                                "Dodawanie i odejmowanie są działaniami odwrotnymi. Jeśli znamy sumę, odejmowanie pozwala znaleźć brakującą część.",
                                List.of("6 + 4 = 10, więc 10 - 4 = 6.", "3 + □ = 8, więc □ = 8 - 3 = 5.", "12 - □ = 7, więc □ = 5, bo 7 + 5 = 12."),
                                "Sprawdź, której liczby brakuje.", "Zamień dodawanie na odejmowanie albo odwrotnie.", "Wstaw odpowiedź i sprawdź działanie." )
                ),
                List.of(
                        task("e1-add-1", "5 + 3 = ?", Set.of("8"), "Dołóż 3 elementy do 5.", "5 + 3 = 8."),
                        task("e1-add-2", "7 + 6 = ?", Set.of("13"), "Do 10 brakuje 3, potem dodaj kolejne 3.", "7 + 3 + 3 = 13."),
                        task("e1-add-3", "9 + 8 = ?", Set.of("17"), "Najpierw utwórz 10.", "9 + 1 + 7 = 17."),
                        task("e1-add-4", "4 + 0 = ?", Set.of("4"), "Nie dokładamy żadnego elementu.", "4 + 0 = 4."),
                        task("e1-sub-1", "9 - 4 = ?", Set.of("5"), "Zabierz 4 elementy z 9.", "9 - 4 = 5."),
                        task("e1-sub-2", "15 - 7 = ?", Set.of("8"), "Odejmij 5 do 10, a potem jeszcze 2.", "15 - 5 - 2 = 8."),
                        task("e1-missing-1", "6 + □ = 11. Jaka liczba jest w okienku?", Set.of("5"), "Oblicz 11 - 6.", "Brakującą liczbą jest 5."),
                        task("e1-missing-2", "14 - □ = 9. Jaka liczba jest w okienku?", Set.of("5"), "Jaka liczba dodana do 9 daje 14?", "Brakującą liczbą jest 5.")
                )
        );
    }

    private TopicContent gradeOneNumbersToHundred() {
        return new TopicContent(
                "g1-numbers-100", 1, "Pełne dziesiątki i liczby do 100",
                "Budowanie dziesiątek, liczenie co 10, poznawanie liczb dwucyfrowych i proste działania na pełnych dziesiątkach.",
                List.of(
                        lessonWithExamples("l1-tens", "Co to jest dziesiątka?",
                                "Dziesięć pojedynczych elementów możemy związać w jedną dziesiątkę. Liczba 10 to 1 dziesiątka i 0 jedności.",
                                List.of("10 patyczków tworzy 1 dziesiątkę.", "20 to 2 dziesiątki.", "50 to 5 dziesiątek."),
                                "Policz elementy po 10.", "Każdą grupę nazwij jedną dziesiątką.", "Zapisz liczbę dziesiątek i dopisz zero."),
                        lessonWithExamples("l1-count-tens", "Liczenie co 10 do 100",
                                "Kolejne pełne dziesiątki powstają przez dodawanie 10. Po 90 jest 100, czyli dziesięć dziesiątek.",
                                List.of("10, 20, 30, 40.", "60 + 10 = 70.", "10 dziesiątek = 100."),
                                "Zacznij od podanej dziesiątki.", "Za każdym razem dodaj albo odejmij 10.", "Sprawdź cyfrę dziesiątek."),
                        lessonWithExamples("l1-two-digit-intro", "Dziesiątki i jedności",
                                "W liczbie dwucyfrowej pierwsza cyfra mówi, ile jest dziesiątek, a druga — ile jedności.",
                                List.of("24 = 2 dziesiątki i 4 jedności.", "31 = 30 + 1.", "4 dziesiątki i 7 jedności tworzą 47."),
                                "Odczytaj pierwszą cyfrę.", "Odczytaj drugą cyfrę.", "Rozłóż liczbę na pełną dziesiątkę i jedności."),
                        lessonWithExamples("l1-tens-actions", "Dodawanie i odejmowanie dziesiątek",
                                "Pełne dziesiątki dodajemy tak jak pojedyncze przedmioty, pamiętając, że każda grupa oznacza 10.",
                                List.of("20 + 30 = 50.", "70 - 20 = 50.", "40 + 10 = 50."),
                                "Policz grupy dziesiątek.", "Dodaj lub odejmij liczbę grup.", "Zapisz wynik jako pełną dziesiątkę." )
                ),
                List.of(
                        task("e1-tens-1", "Ile dziesiątek jest w liczbie 30?", Set.of("3", "trzy"), "30 to trzy grupy po 10.", "W liczbie 30 są 3 dziesiątki."),
                        task("e1-tens-2", "Uzupełnij: 20, 30, 40, ?", Set.of("50"), "Dodajemy po 10.", "Po 40 jest 50."),
                        task("e1-tens-3", "Jaka liczba jest po 90, gdy liczymy co 10?", Set.of("100"), "Dodaj 10.", "90 + 10 = 100."),
                        task("e1-tens-4", "Rozłóż liczbę 36 na dziesiątki i jedności.", Set.of("30+6"), "3 oznacza 30, a 6 oznacza jedności.", "36 = 30 + 6."),
                        task("e1-tens-5", "Jaka liczba ma 5 dziesiątek i 2 jedności?", Set.of("52"), "Najpierw zapisz 5, potem 2.", "To liczba 52."),
                        task("e1-tens-6", "20 + 40 = ?", Set.of("60"), "Dwie dziesiątki i cztery dziesiątki dają sześć.", "20 + 40 = 60."),
                        task("e1-tens-7", "80 - 30 = ?", Set.of("50"), "Osiem dziesiątek minus trzy dziesiątki.", "80 - 30 = 50."),
                        task("e1-tens-8", "Wstaw znak <, > albo =: 45 ? 54", Set.of("<"), "Porównaj cyfry dziesiątek.", "45 < 54.")
                )
        );
    }

    private TopicContent gradeOneWordProblems() {
        return new TopicContent(
                "g1-word-problems", 1, "Pierwsze zadania tekstowe",
                "Rozumienie krótkich historyjek, wybieranie dodawania lub odejmowania, korzystanie z rysunku i zapisywanie odpowiedzi.",
                List.of(
                        lessonWithExamples("l1-story-addition", "Gdy czegoś przybywa",
                                "Jeśli ktoś coś dostaje, coś przychodzi albo dokładamy przedmioty, zazwyczaj dodajemy.",
                                List.of("Mia ma 4 kredki i dostaje 3: 4 + 3 = 7.", "Na gałęzi siedzi 5 ptaków, przylatują 2: jest 7.", "W pudełku są 3 czerwone i 6 niebieskich klocków: razem 9."),
                                "Znajdź liczby w zadaniu.", "Sprawdź, czy czegoś przybywa lub łączymy grupy.", "Dodaj i zapisz odpowiedź z nazwą przedmiotów."),
                        lessonWithExamples("l1-story-subtraction", "Gdy czegoś ubywa",
                                "Jeśli coś zabieramy, zjadamy, oddajemy lub ktoś odchodzi, zazwyczaj odejmujemy.",
                                List.of("Było 8 ciastek, zjedzono 3: zostało 5.", "Na przystanku było 10 osób, 4 odjechały: zostało 6.", "Z 12 balonów pękły 2: zostało 10."),
                                "Znajdź liczbę początkową.", "Sprawdź, ile elementów ubywa.", "Odejmij i odpowiedz pełnym zdaniem."),
                        lessonWithExamples("l1-how-many-more", "O ile więcej lub mniej?",
                                "Aby sprawdzić, o ile jedna grupa jest większa od drugiej, łączymy elementy w pary. Niepołączone elementy pokazują różnicę.",
                                List.of("Ola ma 7, a Jan 5 jabłek: Ola ma o 2 więcej.", "Jest 9 kotów i 6 psów: kotów jest o 3 więcej.", "Różnica między 12 a 8 wynosi 4."),
                                "Ustal większą i mniejszą liczbę.", "Odejmij mniejszą liczbę od większej.", "Powiedz, o ile grupy się różnią."),
                        lessonWithExamples("l1-drawing-problem", "Rysunek pomaga rozwiązać zadanie",
                                "Kółka, kreski albo prosta oś liczbowa pomagają zobaczyć, co dzieje się w zadaniu.",
                                List.of("Narysuj 6 kropek i dorysuj 2: masz 8.", "Skreśl 4 z 11 kresek: zostaje 7.", "Skok z 5 o 3 pola w prawo kończy się na 8."),
                                "Zastąp każdy przedmiot kropką lub kreską.", "Dorysuj albo skreśl zgodnie z treścią.", "Policz wynik i porównaj z działaniem." )
                ),
                List.of(
                        task("e1-word-1", "Ania ma 6 naklejek i dostaje 5. Ile ma razem?", Set.of("11"), "Skoro dostaje, dodajemy.", "6 + 5 = 11 naklejek."),
                        task("e1-word-2", "Na stole było 9 jabłek. Zjedzono 4. Ile zostało?", Set.of("5"), "Odejmij zjedzone jabłka.", "9 - 4 = 5 jabłek."),
                        task("e1-word-3", "W pudełku są 7 zielonych i 8 żółtych klocków. Ile jest razem?", Set.of("15"), "Połącz obie grupy.", "7 + 8 = 15 klocków."),
                        task("e1-word-4", "W autobusie było 14 osób. Wysiadło 6. Ile zostało?", Set.of("8"), "Oblicz 14 - 6.", "Zostało 8 osób."),
                        task("e1-word-5", "Ola ma 12 kredek, a Jaś 9. O ile więcej ma Ola?", Set.of("3"), "Oblicz różnicę 12 - 9.", "Ola ma o 3 kredki więcej."),
                        task("e1-word-6", "Na półce było 8 książek. Dołożono kilka i jest 13. Ile dołożono?", Set.of("5"), "Oblicz 13 - 8.", "Dołożono 5 książek."),
                        task("e1-word-7", "W koszyku było 16 gruszek. Po zabraniu kilku zostało 10. Ile zabrano?", Set.of("6"), "Oblicz 16 - 10.", "Zabrano 6 gruszek."),
                        task("e1-word-8", "Zosia przeszła 4 kroki, a potem jeszcze 7. Ile kroków razem?", Set.of("11"), "Dodaj oba odcinki drogi.", "4 + 7 = 11 kroków.")
                )
        );
    }

    private TopicContent gradeOneEqualParts() {
        return new TopicContent(
                "g1-equal-parts", 1, "Połowa i równe części",
                "Dzielenie przedmiotów sprawiedliwie między osoby, rozpoznawanie połowy oraz czterech równych części.",
                List.of(
                        lessonWithExamples("l1-fair-sharing", "Dzielimy po równo",
                                "Dzielić po równo znaczy dać każdej osobie tyle samo. Rozdajemy przedmioty po jednym, aż wszystkie się skończą.",
                                List.of("6 klocków dla 2 dzieci to po 3 klocki.", "8 jabłek do 4 koszy to po 2 jabłka.", "5 cukierków nie da się podzielić po równo między 2 dzieci bez dzielenia cukierka."),
                                "Ustal liczbę osób lub grup.", "Rozdawaj każdej grupie po jednym przedmiocie.", "Sprawdź, czy każda grupa ma tyle samo."),
                        lessonWithExamples("l1-half", "Co to jest połowa?",
                                "Połowa to jedna z dwóch równych części całości. Dwie połowy złożone razem dają całość.",
                                List.of("Jabłko przecięte na 2 równe części daje dwie połowy.", "Połowa z 8 klocków to 4.", "Połowa z 10 zł to 5 zł."),
                                "Podziel całość na dwie równe części.", "Weź jedną z części.", "Sprawdź, czy dwie takie części odtworzą całość."),
                        lessonWithExamples("l1-four-parts", "Cztery równe części",
                                "Całość możemy podzielić także na cztery równe części. Jedna taka część nazywa się ćwiartką.",
                                List.of("Kartka złożona dwa razy może utworzyć 4 równe części.", "8 klocków podzielonych na 4 grupy daje po 2.", "Cztery ćwiartki tworzą całość."),
                                "Podziel całość najpierw na dwie połowy.", "Każdą połowę podziel jeszcze raz na pół.", "Sprawdź, czy powstały cztery równe części."),
                        lessonWithExamples("l1-half-practical", "Połowa w codziennych sytuacjach",
                                "Połowa pojawia się przy czasie, pieniądzach i dzieleniu jedzenia. Zawsze oznacza dwie równe części.",
                                List.of("Pół godziny to 30 minut.", "Pół tuzina, czyli połowa z 12, to 6.", "Połowa kanapki to jedna z dwóch równych części."),
                                "Znajdź całą liczbę lub przedmiot.", "Podziel na dwie równe części.", "Nazwij wartość jednej części." )
                ),
                List.of(
                        task("e1-parts-1", "6 klocków podzielono po równo między 2 dzieci. Ile dostało każde?", Set.of("3"), "Rozdaj klocki po jednym.", "Każde dziecko dostało 3 klocki."),
                        task("e1-parts-2", "10 cukierków podzielono po równo między 2 osoby. Ile dostała każda?", Set.of("5"), "Znajdź połowę z 10.", "Każda osoba dostała 5 cukierków."),
                        task("e1-parts-3", "Ile wynosi połowa z 8?", Set.of("4"), "Utwórz dwie równe grupy.", "Połowa z 8 to 4."),
                        task("e1-parts-4", "Ile wynosi połowa z 14?", Set.of("7"), "Dwie grupy po 7 dają 14.", "Połowa z 14 to 7."),
                        task("e1-parts-5", "Ile połówek tworzy całość?", Set.of("2", "dwie"), "Całość dzielimy na dwie części.", "Całość tworzą 2 połowy."),
                        task("e1-parts-6", "8 klocków podzielono na 4 równe grupy. Ile jest w każdej?", Set.of("2"), "Rozdziel po jednym do każdej grupy.", "W każdej grupie są 2 klocki."),
                        task("e1-parts-7", "Ile ćwiartek tworzy całość?", Set.of("4", "cztery"), "Ćwiartka to jedna z czterech części.", "Całość tworzą 4 ćwiartki."),
                        task("e1-parts-8", "Ile minut ma pół godziny?", Set.of("30", "30min"), "Godzina ma 60 minut.", "Pół godziny ma 30 minut.")
                )
        );
    }

    private TopicContent gradeOneMeasurements() {
        return new TopicContent(
                "g1-measurements", 1, "Długość, masa, pojemność i temperatura",
                "Porównywanie wielkości, pierwsze pomiary linijką oraz używanie centymetrów, kilogramów, litrów i stopni Celsjusza.",
                List.of(
                        lessonWithExamples("l1-long-short", "Długi, krótki, wysoki i niski",
                                "Przedmioty porównujemy według jednej cechy. Układamy ich początki w tym samym miejscu, aby uczciwie porównać długość.",
                                List.of("Ołówek 12 cm jest dłuższy od ołówka 8 cm.", "Wieża z 7 klocków jest wyższa od wieży z 4.", "Wstążki tej samej długości są równe."),
                                "Wybierz cechę do porównania.", "Ustaw początki przedmiotów obok siebie.", "Powiedz: dłuższy, krótszy albo równy."),
                        lessonWithExamples("l1-centimeter", "Mierzymy centymetrami",
                                "Linijka mierzy długość. Początek przedmiotu przykładamy do kreski 0, a wynik odczytujemy przy jego końcu.",
                                List.of("Odcinek od 0 do 5 ma 5 cm.", "Dwa odcinki po 3 cm mają razem 6 cm.", "Odcinek 7 cm jest o 2 cm dłuższy od 5 cm."),
                                "Przyłóż początek do zera.", "Sprawdź liczbę przy końcu przedmiotu.", "Zapisz wynik i dopisz cm."),
                        lessonWithExamples("l1-kilogram-liter", "Kilogramy i litry",
                                "Kilogram, czyli kg, opisuje masę. Litr, czyli l, opisuje pojemność płynu.",
                                List.of("Paczka mąki może ważyć 1 kg.", "Dwie torby po 2 kg ważą 4 kg.", "Dwa dzbanki po 1 l mieszczą 2 l."),
                                "Sprawdź, czy mówimy o masie, czy o płynie.", "Wybierz kg dla masy albo l dla pojemności.", "Wykonaj działanie i zachowaj jednostkę."),
                        lessonWithExamples("l1-temperature", "Ciepło, zimno i temperatura",
                                "Temperaturę odczytujemy w stopniach Celsjusza, oznaczanych °C. Większa liczba oznacza zwykle cieplej.",
                                List.of("15°C jest cieplejsze niż 8°C.", "Było 10°C, ociepliło się o 3°C: jest 13°C.", "Było 12°C, ochłodziło się o 5°C: jest 7°C."),
                                "Odczytaj obie temperatury.", "Sprawdź, czy zrobiło się cieplej, czy chłodniej.", "Dodaj lub odejmij i dopisz °C." )
                ),
                List.of(
                        task("e1-measure-1", "Który odcinek jest dłuższy: 9 cm czy 6 cm?", Set.of("9", "9cm"), "Porównaj liczby 9 i 6.", "Dłuższy jest odcinek 9 cm."),
                        task("e1-measure-2", "Odcinek zaczyna się przy 0 i kończy przy 7. Ile ma centymetrów?", Set.of("7", "7cm"), "Odczytaj liczbę przy końcu.", "Odcinek ma 7 cm."),
                        task("e1-measure-3", "O ile odcinek 10 cm jest dłuższy od 6 cm?", Set.of("4", "4cm"), "Oblicz 10 - 6.", "Jest dłuższy o 4 cm."),
                        task("e1-measure-4", "Torba waży 2 kg, a druga 3 kg. Ile ważą razem?", Set.of("5", "5kg"), "Dodaj masy.", "Razem ważą 5 kg."),
                        task("e1-measure-5", "Z 8 kg jabłek zużyto 3 kg. Ile zostało?", Set.of("5", "5kg"), "Odejmij zużytą masę.", "Zostało 5 kg."),
                        task("e1-measure-6", "Dwa dzbanki mają po 1 l wody. Ile litrów jest razem?", Set.of("2", "2l"), "Dodaj 1 l + 1 l.", "Razem są 2 l wody."),
                        task("e1-measure-7", "W naczyniu było 6 l soku. Wylano 2 l. Ile zostało?", Set.of("4", "4l"), "Oblicz 6 - 2.", "Zostały 4 l soku."),
                        task("e1-measure-8", "Było 9°C i zrobiło się cieplej o 4°C. Ile jest teraz?", Set.of("13", "13°c"), "Dodaj 4 do 9.", "Jest 13°C.")
                )
        );
    }

    private TopicContent gradeOneTimeAndMoney() {
        return new TopicContent(
                "g1-time-money", 1, "Zegar, kalendarz i pieniądze",
                "Pełne godziny, dni tygodnia, miesiące oraz rozpoznawanie monet i prostych cen.",
                List.of(
                        lessonWithExamples("l1-clock-full-hours", "Pełne godziny",
                                "Krótka wskazówka pokazuje godzinę, a długa minuty. O pełnej godzinie długa wskazówka jest na 12.",
                                List.of("Krótka na 3, długa na 12: jest 3:00.", "Godzinę po 7:00 jest 8:00.", "Dwie godziny po 10:00 jest 12:00."),
                                "Sprawdź, czy długa wskazówka jest na 12.", "Odczytaj liczbę wskazywaną przez krótką wskazówkę.", "Zapisz godzinę z :00."),
                        lessonWithExamples("l1-half-hour", "Pół godziny",
                                "Godzina ma 60 minut, a pół godziny 30 minut. O wpół do danej godziny długa wskazówka jest na 6.",
                                List.of("Pół godziny po 8:00 to 8:30.", "Od 9:30 do 10:00 mija 30 minut.", "Film od 16:00 przez pół godziny kończy się o 16:30."),
                                "Odczytaj godzinę początkową.", "Dodaj 30 minut.", "Sprawdź, czy przesuwasz się do połowy lub do pełnej godziny."),
                        lessonWithExamples("l1-calendar", "Dni tygodnia i miesiące",
                                "Tydzień ma 7 dni. Rok ma 12 miesięcy. Dni i miesiące zawsze występują w tej samej kolejności.",
                                List.of("Po poniedziałku jest wtorek.", "Dzień przed niedzielą to sobota.", "Po marcu jest kwiecień."),
                                "Nazwij dzień lub miesiąc początkowy.", "Przesuń się o jedno miejsce do przodu albo do tyłu.", "Sprawdź kolejność w kalendarzu."),
                        lessonWithExamples("l1-coins", "Monety, banknoty i zakupy",
                                "Ceny podajemy w złotych i groszach. 1 zł = 100 gr. Aby zapłacić, możemy połączyć kilka monet.",
                                List.of("Monety 2 zł i 1 zł dają razem 3 zł.", "Dwie monety po 5 zł dają 10 zł.", "Reszta z 10 zł po zakupie za 7 zł to 3 zł."),
                                "Odczytaj wartość każdej monety.", "Dodaj monety albo odejmij cenę od wpłaconej kwoty.", "Zapisz odpowiedź w złotych." )
                ),
                List.of(
                        task("e1-time-1", "Godzinę po 6:00 jest która godzina?", Set.of("7:00", "7.00", "7"), "Dodaj jedną godzinę.", "Godzinę po 6:00 jest 7:00."),
                        task("e1-time-2", "Dwie godziny po 9:00 jest która godzina?", Set.of("11:00", "11.00", "11"), "Przesuń czas o dwie godziny.", "Jest 11:00."),
                        task("e1-time-3", "Pół godziny to ile minut?", Set.of("30", "30min"), "Godzina ma 60 minut.", "Pół godziny ma 30 minut."),
                        task("e1-time-4", "Pół godziny po 14:00 jest która godzina?", Set.of("14:30", "14.30"), "Dodaj 30 minut.", "Jest 14:30."),
                        task("e1-cal-1", "Jaki dzień jest po czwartku?", Set.of("piątek", "piatek"), "Wymień dni tygodnia po kolei.", "Po czwartku jest piątek."),
                        task("e1-cal-2", "Jaki miesiąc jest po maju?", Set.of("czerwiec"), "Maj jest piątym miesiącem.", "Po maju jest czerwiec."),
                        task("e1-money-1", "Masz monety 5 zł, 2 zł i 1 zł. Ile masz razem?", Set.of("8", "8zł", "8zl"), "Dodaj wartości monet.", "5 + 2 + 1 = 8 zł."),
                        task("e1-money-2", "Płacisz 10 zł za rzecz kosztującą 6 zł. Ile dostaniesz reszty?", Set.of("4", "4zł", "4zl"), "Oblicz 10 - 6.", "Dostaniesz 4 zł reszty.")
                )
        );
    }

    private TopicContent gradeOneGeometryAndSpace() {
        return new TopicContent(
                "g1-geometry-space", 1, "Figury i położenie w przestrzeni",
                "Rozpoznawanie figur, kierunków, odcinków i symetrii oraz opisywanie położenia przedmiotów.",
                List.of(
                        lessonWithExamples("l1-directions", "Prawo, lewo, góra i dół",
                                "Kierunki pomagają opisać drogę i położenie. Prawa i lewa strona zależą od tego, w którą stronę patrzymy.",
                                List.of("Książka leży na prawo od piórnika.", "Strzałka ↑ wskazuje górę.", "Dwa pola w prawo od pola 3 prowadzą na pole 5."),
                                "Ustal, gdzie jest obserwator lub punkt startu.", "Wybierz kierunek.", "Przesuń się o podaną liczbę pól."),
                        lessonWithExamples("l1-basic-shapes", "Koło, trójkąt, prostokąt i kwadrat",
                                "Trójkąt ma 3 boki. Prostokąt i kwadrat mają 4 boki, ale w kwadracie wszystkie są równe. Koło nie ma boków ani rogów.",
                                List.of("Znak drogowy z 3 bokami ma kształt trójkąta.", "Kartka może mieć kształt prostokąta.", "Moneta ma kształt koła."),
                                "Policz boki i rogi.", "Sprawdź, czy wszystkie boki są równe.", "Nazwij figurę."),
                        lessonWithExamples("l1-segments", "Punkty i odcinki",
                                "Punkt oznacza miejsce. Odcinek jest prostą linią łączącą dwa punkty i ma dwa końce.",
                                List.of("Odcinek AB łączy punkty A i B.", "Dwa połączone odcinki mogą tworzyć łamaną.", "Odcinek długości 5 cm jest dłuższy od 3 cm."),
                                "Zaznacz dwa punkty.", "Połącz je prostą linią przy linijce.", "Jeśli trzeba, zmierz odcinek od zera."),
                        lessonWithExamples("l1-symmetry", "Dwie pasujące połowy",
                                "Figura symetryczna ma dwie części, które po złożeniu wzdłuż odpowiedniej linii dokładnie się pokrywają.",
                                List.of("Motyl ma podobne skrzydła po obu stronach ciała.", "Serce może mieć pionową oś symetrii.", "Krzywy, nierówny rysunek nie musi być symetryczny."),
                                "Wyobraź sobie linię złożenia.", "Porównaj kształt po obu stronach.", "Sprawdź, czy części nałożyłyby się na siebie." )
                ),
                List.of(
                        task("e1-geo-1", "Ile boków ma trójkąt?", Set.of("3", "trzy"), "Policz jego krawędzie.", "Trójkąt ma 3 boki."),
                        task("e1-geo-2", "Która figura nie ma boków: koło czy kwadrat?", Set.of("koło", "kolo"), "Kwadrat ma cztery boki.", "Koło nie ma boków."),
                        task("e1-geo-3", "Ile równych boków ma kwadrat?", Set.of("4", "cztery"), "Wszystkie boki kwadratu są równe.", "Kwadrat ma 4 równe boki."),
                        task("e1-geo-4", "Ile końców ma odcinek?", Set.of("2", "dwa"), "Odcinek łączy dwa punkty.", "Odcinek ma 2 końce."),
                        task("e1-geo-5", "Robot stoi na polu 4. Idzie 3 pola w prawo. Gdzie jest?", Set.of("7"), "Dodaj 3.", "Robot jest na polu 7."),
                        task("e1-geo-6", "Robot stoi na polu 9. Idzie 2 pola w lewo. Gdzie jest?", Set.of("7"), "Ruch w lewo oznacza odejmowanie.", "9 - 2 = 7."),
                        task("e1-geo-7", "Czy motyl z jednakowymi skrzydłami po obu stronach może być symetryczny?", Set.of("tak"), "Wyobraź sobie złożenie go wzdłuż ciała.", "Tak, jego skrzydła mogą się pokryć."),
                        task("e1-geo-8", "Która figura ma 4 równe boki: kwadrat czy prostokąt o bokach 5 cm i 3 cm?", Set.of("kwadrat"), "W kwadracie wszystkie boki są równe.", "Tą figurą jest kwadrat.")
                )
        );
    }

    private TopicContent gradeOneDataAndPatterns() {
        return new TopicContent(
                "g1-data-patterns", 1, "Zbiory, rytmy i zagadki",
                "Grupowanie przedmiotów, odczytywanie prostych danych, kontynuowanie wzorów i pierwsze zadania logiczne.",
                List.of(
                        lessonWithExamples("l1-sets", "Tworzymy zbiory",
                                "Zbiór to grupa elementów pasujących do ustalonej zasady, na przykład wszystkie czerwone klocki albo wszystkie koła.",
                                List.of("Czerwone kredki tworzą zbiór według koloru.", "Koła tworzą zbiór według kształtu.", "Liczby 2, 4, 6 tworzą zbiór liczb parzystych."),
                                "Wybierz cechę grupowania.", "Sprawdź każdy element.", "Włóż do zbioru tylko elementy spełniające zasadę."),
                        lessonWithExamples("l1-simple-data", "Liczymy dane w tabeli",
                                "Tabela lub obrazki pomagają uporządkować wyniki. Najpierw sprawdzamy, co oznacza każdy wiersz albo symbol.",
                                List.of("Ala ma 3 punkty, Olek 5 — więcej ma Olek.", "Dwa obrazki jabłek i trzy gruszek to razem 5 owoców.", "Największa z liczb 4, 7, 2 to 7."),
                                "Przeczytaj podpisy.", "Policz symbole lub odczytaj liczby.", "Porównaj albo dodaj dane zgodnie z pytaniem."),
                        lessonWithExamples("l1-patterns", "Rytmy i powtarzające się wzory",
                                "Rytm ma część, która powtarza się w tej samej kolejności. Może składać się z kolorów, figur, dźwięków lub liczb.",
                                List.of("Koło, kwadrat, koło, kwadrat — następne jest koło.", "Czerwony, czerwony, niebieski — wzór powtarza się co 3 elementy.", "2, 4, 6, 8 — dodajemy 2."),
                                "Znajdź najmniejszą powtarzającą się część.", "Powiedz regułę własnymi słowami.", "Dopisz kolejny element według reguły."),
                        lessonWithExamples("l1-logic", "Proste zagadki logiczne",
                                "Rozwiązując zagadkę, sprawdzamy każdą wskazówkę. Odpowiedź musi pasować do wszystkich warunków.",
                                List.of("Liczba większa od 5 i mniejsza od 7 to 6.", "Jeśli piłka nie jest czerwona, a może być tylko czerwona lub niebieska, jest niebieska.", "Z cyfr 2 i 8 większa liczba dwucyfrowa to 82."),
                                "Przeczytaj pierwszą wskazówkę.", "Usuń odpowiedzi, które nie pasują.", "Sprawdź pozostałą odpowiedź z każdą wskazówką." )
                ),
                List.of(
                        task("e1-data-1", "W tabeli Ala ma 4 punkty, a Olek 7. Kto ma więcej?", Set.of("Olek"), "Porównaj 4 i 7.", "Więcej punktów ma Olek."),
                        task("e1-data-2", "Są 3 czerwone i 5 niebieskich klocków. Ile jest razem?", Set.of("8"), "Dodaj obie grupy.", "3 + 5 = 8 klocków."),
                        task("e1-pattern-1", "Co jest dalej: koło, kwadrat, koło, kwadrat, ?", Set.of("koło", "kolo"), "Powtarzają się dwie figury.", "Następne jest koło."),
                        task("e1-pattern-2", "Uzupełnij: 2, 4, 6, ?", Set.of("8"), "Dodajemy po 2.", "6 + 2 = 8."),
                        task("e1-pattern-3", "Uzupełnij: 10, 9, 8, ?", Set.of("7"), "Odejmujemy po 1.", "Po 8 jest 7."),
                        task("e1-logic-1", "Jaka liczba jest większa od 8 i mniejsza od 10?", Set.of("9"), "Między 8 i 10 jest jedna liczba.", "Tą liczbą jest 9."),
                        task("e1-logic-2", "Ułóż większą liczbę dwucyfrową z cyfr 3 i 7, używając obu raz.", Set.of("73"), "Większą cyfrę ustaw jako pierwszą.", "Większa liczba to 73."),
                        task("e1-logic-3", "Mam liczbę większą od 12, mniejszą od 15 i parzystą. Jaka to liczba?", Set.of("14"), "Sprawdź liczby 13 i 14.", "Tą liczbą jest 14.")
                )
        );
    }

    private List<TopicContent> createGradeTwoTopics() {
        return List.of(
                gradeTwoNumbersToHundred(),
                gradeTwoAdditionAndSubtraction(),
                gradeTwoMultiplicationAndDivision(),
                gradeTwoWordProblems(),
                gradeTwoFractions(),
                gradeTwoMeasurements(),
                gradeTwoTimeAndMoney(),
                gradeTwoGeometry(),
                gradeTwoDataAndPatterns()
        );
    }

    private TopicContent gradeTwoNumbersToHundred() {
        return new TopicContent(
                "g2-numbers-100", 2, "Liczby do 100",
                "Liczenie, czytanie, zapisywanie i porównywanie liczb oraz poznawanie dziesiątek i jedności.",
                List.of(
                        lessonWithExamples("l2-tens-ones", "Dziesiątki i jedności",
                                "Liczba dwucyfrowa składa się z dziesiątek i jedności. W liczbie 47 cyfra 4 oznacza 4 dziesiątki, czyli 40, a cyfra 7 oznacza 7 jedności.",
                                List.of("47 = 40 + 7.", "60 = 6 dziesiątek i 0 jedności.", "3 dziesiątki i 8 jedności tworzą liczbę 38."),
                                "Spójrz na pierwszą cyfrę — mówi, ile jest dziesiątek.", "Druga cyfra mówi, ile jest jedności.", "Rozłóż liczbę na pełne dziesiątki i jedności."),
                        lessonWithExamples("l2-counting-steps", "Liczenie w przód i wstecz",
                                "Możemy liczyć co 1, co 2, co 5 lub co 10. Ważne jest odkrycie, o ile zmienia się każda następna liczba.",
                                List.of("34, 35, 36, 37 — liczymy co 1.", "20, 30, 40, 50 — liczymy co 10.", "42, 40, 38, 36 — liczymy wstecz co 2."),
                                "Porównaj dwie sąsiednie liczby.", "Ustal, ile dodajemy albo odejmujemy.", "Wykonuj ten sam krok dalej."),
                        lessonWithExamples("l2-compare-numbers", "Porównywanie liczb",
                                "Najpierw porównujemy dziesiątki. Gdy jest ich tyle samo, porównujemy jedności. Używamy znaków <, > i =.",
                                List.of("72 > 65, bo 7 dziesiątek jest więcej niż 6.", "43 < 48, bo dziesiątek jest tyle samo, ale 3 < 8.", "50 = 50."),
                                "Porównaj cyfry dziesiątek.", "Przy remisie porównaj jedności.", "Wstaw znak otwarty stroną do większej liczby."),
                        lessonWithExamples("l2-hundreds-intro", "Pełne setki i liczba 1000",
                                "Dziesięć dziesiątek tworzy jedną setkę. Liczymy pełnymi setkami: 100, 200, 300, aż do 1000.",
                                List.of("100 = 10 dziesiątek.", "Po 300 jest 400.", "10 setek = 1000."),
                                "Policz, ile jest pełnych setek.", "Każda kolejna setka jest większa o 100.", "Pamiętaj, że po 900 następuje 1000." )
                ),
                List.of(
                        task("e2-num-1", "Rozłóż liczbę 56 na dziesiątki i jedności.", Set.of("50+6"), "5 oznacza 50, a 6 oznacza 6.", "56 = 50 + 6."),
                        task("e2-num-2", "Jaka liczba ma 8 dziesiątek i 3 jedności?", Set.of("83"), "Zapisz najpierw cyfrę dziesiątek.", "To liczba 83."),
                        task("e2-num-3", "Zapisz cyframi: siedemdziesiąt cztery.", Set.of("74"), "To 7 dziesiątek i 4 jedności.", "Siedemdziesiąt cztery = 74."),
                        task("e2-num-4", "Uzupełnij: 46, 47, 48, ?", Set.of("49"), "Liczymy co 1.", "Po 48 jest 49."),
                        task("e2-num-5", "Uzupełnij: 20, 30, 40, ?", Set.of("50"), "Dodajemy po 10.", "40 + 10 = 50."),
                        task("e2-num-6", "Wstaw znak <, > albo =: 68 ? 86", Set.of("<"), "Porównaj cyfry dziesiątek.", "68 < 86."),
                        task("e2-num-7", "Która liczba jest największa: 39, 93 czy 59?", Set.of("93"), "Najwięcej dziesiątek ma 93.", "Największa jest liczba 93."),
                        task("e2-num-8", "Jaka pełna setka jest po 700?", Set.of("800"), "Dodaj 100.", "Po 700 jest 800.")
                )
        );
    }

    private TopicContent gradeTwoAdditionAndSubtraction() {
        return new TopicContent(
                "g2-addition-subtraction", 2, "Dodawanie i odejmowanie",
                "Działania do 100, przekraczanie progu dziesiątkowego, wygodne sposoby liczenia i brakujące liczby.",
                List.of(
                        lessonWithExamples("l2-add-without-crossing", "Dodawanie dziesiątek i jedności",
                                "Dodajemy osobno dziesiątki i jedności. Zaczynamy od łatwiejszej części.",
                                List.of("23 + 14 = 20 + 10 + 3 + 4 = 37.", "40 + 25 = 65.", "32 + 6 = 38."),
                                "Rozłóż liczby na dziesiątki i jedności.", "Dodaj dziesiątki, potem jedności.", "Połącz oba wyniki."),
                        lessonWithExamples("l2-add-crossing-ten", "Dodawanie z przekroczeniem dziesiątki",
                                "Najpierw dopełniamy pierwszą liczbę do pełnej dziesiątki, a potem dodajemy to, co zostało.",
                                List.of("28 + 7 = 28 + 2 + 5 = 35.", "46 + 8 = 46 + 4 + 4 = 54.", "37 + 25 = 37 + 20 + 3 + 2 = 62."),
                                "Sprawdź, ile brakuje do pełnej dziesiątki.", "Rozłóż dodawaną liczbę na dwie części.", "Dopełnij dziesiątkę i dodaj resztę."),
                        lessonWithExamples("l2-subtraction-100", "Odejmowanie do 100",
                                "Odejmowaną liczbę można rozłożyć. Przy przejściu przez dziesiątkę najpierw dochodzimy do pełnej dziesiątki.",
                                List.of("57 - 23 = 57 - 20 - 3 = 34.", "42 - 7 = 42 - 2 - 5 = 35.", "80 - 36 = 80 - 30 - 6 = 44."),
                                "Rozłóż liczbę odejmowaną.", "Odejmij dziesiątki lub dojdź do pełnej dziesiątki.", "Odejmij pozostałe jedności."),
                        lessonWithExamples("l2-inverse-missing", "Działania odwrotne i okienko",
                                "Dodawanie sprawdzamy odejmowaniem, a odejmowanie dodawaniem. Działanie odwrotne pomaga znaleźć liczbę w okienku.",
                                List.of("□ + 18 = 45, więc □ = 45 - 18 = 27.", "63 - □ = 20, więc □ = 63 - 20 = 43.", "Jeśli 36 + 27 = 63, to 63 - 27 = 36."),
                                "Ustal, której liczby brakuje.", "Wybierz działanie odwrotne.", "Wstaw odpowiedź do działania i sprawdź." )
                ),
                List.of(
                        task("e2-add-1", "24 + 13 = ?", Set.of("37"), "Dodaj 10, potem 3.", "24 + 13 = 37."),
                        task("e2-add-2", "50 + 28 = ?", Set.of("78"), "Dodaj pięć dziesiątek do 28.", "50 + 28 = 78."),
                        task("e2-add-3", "27 + 8 = ?", Set.of("35"), "Do 30 brakuje 3, potem dodaj 5.", "27 + 3 + 5 = 35."),
                        task("e2-add-4", "46 + 27 = ?", Set.of("73"), "Dodaj 20, potem 7.", "46 + 27 = 73."),
                        task("e2-sub-1", "68 - 25 = ?", Set.of("43"), "Odejmij 20, potem 5.", "68 - 25 = 43."),
                        task("e2-sub-2", "52 - 8 = ?", Set.of("44"), "Najpierw odejmij 2 do 50.", "52 - 2 - 6 = 44."),
                        task("e2-missing-1", "□ + 26 = 60. Jaka liczba jest w okienku?", Set.of("34"), "Oblicz 60 - 26.", "Brakująca liczba to 34."),
                        task("e2-missing-2", "75 - □ = 30. Jaka liczba jest w okienku?", Set.of("45"), "Oblicz 75 - 30.", "Brakująca liczba to 45.")
                )
        );
    }

    private TopicContent gradeTwoMultiplicationAndDivision() {
        return new TopicContent(
                "g2-multiplication-division", 2, "Pierwsze mnożenie i dzielenie",
                "Równe grupy, wielokrotne dodawanie, rozdzielanie po równo i najważniejsze wyniki tabliczki mnożenia.",
                List.of(
                        lessonWithExamples("l2-equal-groups", "Równe grupy i mnożenie",
                                "Mnożenie zastępuje dodawanie tej samej liczby wiele razy. Zapis 3 · 4 oznacza 3 grupy po 4 elementy.",
                                List.of("3 · 4 = 4 + 4 + 4 = 12.", "5 · 2 = 2 + 2 + 2 + 2 + 2 = 10.", "4 talerze po 3 jabłka to 4 · 3 = 12 jabłek."),
                                "Policz równe grupy.", "Sprawdź, ile elementów jest w jednej grupie.", "Pomnóż liczbę grup przez liczbę elementów."),
                        lessonWithExamples("l2-times-2-5-10", "Mnożenie przez 2, 5 i 10",
                                "Mnożenie przez 2 to podwajanie. Wyniki mnożenia przez 5 kończą się 0 lub 5, a przez 10 — zerem.",
                                List.of("7 · 2 = 14.", "6 · 5 = 30.", "8 · 10 = 80."),
                                "Rozpoznaj, przez jaką liczbę mnożysz.", "Użyj podwajania albo licz co 5 lub co 10.", "Sprawdź wynik przez dodawanie."),
                        lessonWithExamples("l2-division-sharing", "Dzielenie po równo",
                                "Dzielenie mówi, ile elementów dostanie każda grupa albo ile grup można utworzyć.",
                                List.of("12 cukierków dla 3 dzieci: 12 : 3 = 4.", "10 klocków w grupach po 2: 10 : 2 = 5 grup.", "20 : 5 = 4, bo 4 · 5 = 20."),
                                "Ustal, co rozdzielasz.", "Utwórz równe grupy.", "Policz elementy w grupie i sprawdź mnożeniem."),
                        lessonWithExamples("l2-mul-div-inverse", "Mnożenie i dzielenie są odwrotne",
                                "Z jednego mnożenia możemy ułożyć dwa dzielenia. To pomaga liczyć i uzupełniać okienka.",
                                List.of("3 · 6 = 18, więc 18 : 3 = 6 i 18 : 6 = 3.", "□ · 5 = 20, więc □ = 20 : 5 = 4.", "24 : □ = 6, więc □ = 4, bo 6 · 4 = 24."),
                                "Znajdź znany wynik mnożenia.", "Zamień mnożenie na dzielenie albo odwrotnie.", "Sprawdź, czy iloczyn wraca do liczby początkowej." )
                ),
                List.of(
                        task("e2-mul-1", "4 · 3 = ?", Set.of("12"), "Dodaj 3 cztery razy.", "4 · 3 = 12."),
                        task("e2-mul-2", "7 · 2 = ?", Set.of("14"), "Podwój liczbę 7.", "7 · 2 = 14."),
                        task("e2-mul-3", "6 · 5 = ?", Set.of("30"), "Licz po 5 sześć razy.", "6 · 5 = 30."),
                        task("e2-mul-4", "9 · 10 = ?", Set.of("90"), "Przy mnożeniu przez 10 dopisz zero.", "9 · 10 = 90."),
                        task("e2-div-1", "16 : 4 = ?", Set.of("4"), "Jaka liczba razy 4 daje 16?", "16 : 4 = 4."),
                        task("e2-div-2", "30 : 5 = ?", Set.of("6"), "Przypomnij sobie 6 · 5.", "30 : 5 = 6."),
                        task("e2-mul-missing", "□ · 4 = 20. Jaka liczba jest w okienku?", Set.of("5"), "Oblicz 20 : 4.", "Brakująca liczba to 5."),
                        task("e2-div-story", "18 kasztanów rozdzielono po równo między 3 dzieci. Ile dostało każde?", Set.of("6"), "Oblicz 18 : 3.", "Każde dziecko dostało 6 kasztanów.")
                )
        );
    }

    private TopicContent gradeTwoWordProblems() {
        return new TopicContent(
                "g2-word-problems", 2, "Zadania tekstowe",
                "Wyszukiwanie danych i pytania, dobieranie działania, zadania na dwa kroki i sprawdzanie odpowiedzi.",
                List.of(
                        lessonWithExamples("l2-problem-parts", "Dane, pytanie i rozwiązanie",
                                "Dane mówią, co wiemy. Pytanie mówi, czego szukamy. Na końcu zapisujemy działanie i odpowiedź z właściwą nazwą.",
                                List.of("Było 14 ptaków, przyleciało 6: 14 + 6 = 20 ptaków.", "Z 25 kredek zgubiono 7: 25 - 7 = 18 kredek.", "5 pudełek po 4 piłki: 5 · 4 = 20 piłek."),
                                "Podkreśl liczby i ważne informacje.", "Przeczytaj pytanie i wybierz działanie.", "Oblicz oraz odpowiedz pełnym zdaniem."),
                        lessonWithExamples("l2-more-less", "O ile więcej i o ile mniej",
                                "Pytania „o ile więcej?” i „o ile mniej?” oznaczają szukanie różnicy, czyli odejmowanie mniejszej liczby od większej.",
                                List.of("Ola ma 17, Jan 12 naklejek: Ola ma o 5 więcej.", "Na półce są 24 książki i 19 zeszytów: książek jest o 5 więcej.", "Różnica między 40 a 27 to 13."),
                                "Znajdź większą i mniejszą liczbę.", "Odejmij mniejszą od większej.", "Odpowiedz, o ile wyniki się różnią."),
                        lessonWithExamples("l2-two-step-story", "Zadania na dwa kroki",
                                "Czasem jedno działanie nie wystarczy. Wynik pierwszego kroku wykorzystujemy w drugim.",
                                List.of("Było 20 aut, przyjechało 8, odjechało 5: 20 + 8 - 5 = 23.", "3 kosze po 6 jabłek i 4 luzem: 3 · 6 + 4 = 22.", "30 ciastek rozdzielono na 5 talerzy i dołożono po 2: 30 : 5 + 2 = 8."),
                                "Ustal, co trzeba policzyć najpierw.", "Zapisz i wykonaj pierwsze działanie.", "Użyj wyniku w drugim działaniu."),
                        lessonWithExamples("l2-draw-check", "Rysunek i sprawdzanie wyniku",
                                "Rysunek, kreski lub kółka pomagają zobaczyć sytuację. Wynik powinien pasować do pytania i do wielkości podanych liczb.",
                                List.of("4 pary skarpet można narysować jako 4 grupy po 2: razem 8.", "18 klocków podzielonych na 3 grupy daje po 6.", "Jeśli czegoś przybyło, wynik 15 - 4 = 11 nie pasuje; trzeba dodać."),
                                "Narysuj przedmioty lub równe grupy.", "Dopasuj działanie do rysunku.", "Sprawdź, czy odpowiedź mówi dokładnie o tym, o co pytano." )
                ),
                List.of(
                        task("e2-word-1", "Kasia miała 28 naklejek i dostała 15. Ile ma teraz?", Set.of("43"), "Dodaj otrzymane naklejki.", "28 + 15 = 43 naklejki."),
                        task("e2-word-2", "Na drzewie było 36 ptaków. Odleciało 9. Ile zostało?", Set.of("27"), "Odejmij 9.", "36 - 9 = 27 ptaków."),
                        task("e2-word-3", "Maja ma 31 koralików, a Igor 24. O ile więcej ma Maja?", Set.of("7"), "Oblicz 31 - 24.", "Maja ma o 7 koralików więcej."),
                        task("e2-word-4", "5 półek ma po 6 książek. Ile książek jest razem?", Set.of("30"), "To 5 równych grup po 6.", "5 · 6 = 30 książek."),
                        task("e2-word-5", "20 jabłek rozdzielono do 4 koszy. Ile jest w każdym?", Set.of("5"), "Oblicz 20 : 4.", "W każdym koszu jest 5 jabłek."),
                        task("e2-word-6", "Było 25 dzieci, przyszło 7, a potem 4 wyszło. Ile zostało?", Set.of("28"), "Najpierw dodaj, potem odejmij.", "25 + 7 - 4 = 28 dzieci."),
                        task("e2-word-7", "4 paczki mają po 5 balonów, a 3 balony są osobno. Ile jest razem?", Set.of("23"), "Policz balony w paczkach i dodaj 3.", "4 · 5 + 3 = 23 balony."),
                        task("e2-word-8", "W pudełku było kilka kredek. Po dołożeniu 12 jest ich 40. Ile było wcześniej?", Set.of("28"), "Oblicz 40 - 12.", "Wcześniej było 28 kredek.")
                )
        );
    }

    private TopicContent gradeTwoFractions() {
        return new TopicContent(
                "g2-fractions", 2, "Połowy i ćwiartki",
                "Dzielenie całości i zbiorów na dwie lub cztery równe części oraz zapisy 1/2 i 1/4.",
                List.of(
                        lessonWithExamples("l2-equal-parts", "Równe części całości",
                                "Całość można podzielić na równe części. Części muszą mieć taką samą wielkość, inaczej nie są połowami ani ćwiartkami.",
                                List.of("Kanapka przecięta na 2 równe części daje dwie połowy.", "Kartka złożona na 4 równe części daje cztery ćwiartki.", "Dwa kawałki różnej wielkości nie są połowami."),
                                "Wskaż całość.", "Policz, na ile części ją podzielono.", "Sprawdź, czy wszystkie części są równe."),
                        lessonWithExamples("l2-half", "Połowa, czyli 1/2",
                                "Połowa to jedna z dwóch równych części. Zapisujemy ją 1/2: górna liczba 1 mówi, że bierzemy jedną część, a dolna 2, że całość podzielono na dwie.",
                                List.of("1/2 pizzy to jedna z dwóch równych części.", "1/2 z 10 klocków to 5.", "Dwie połowy tworzą jedną całość."),
                                "Podziel całość na 2 równe części.", "Weź jedną część.", "Aby znaleźć połowę liczby, podziel ją przez 2."),
                        lessonWithExamples("l2-quarter", "Ćwierć, czyli 1/4",
                                "Ćwierć to jedna z czterech równych części. Zapisujemy ją 1/4.",
                                List.of("1/4 czekolady to jedna z czterech równych części.", "1/4 z 12 klocków to 3.", "Cztery ćwiartki tworzą jedną całość."),
                                "Podziel całość na 4 równe części.", "Weź jedną część.", "Aby znaleźć ćwierć liczby, podziel ją przez 4."),
                        lessonWithExamples("l2-half-quarter-practical", "Połowy i ćwiartki w zadaniach",
                                "Połowę i ćwierć spotykamy przy dzieleniu przedmiotów, pieniędzy oraz czasu.",
                                List.of("Pół godziny to 30 minut.", "Ćwierć godziny to 15 minut.", "Połowa z 20 zł to 10 zł."),
                                "Rozpoznaj, czy szukasz jednej z dwóch, czy z czterech części.", "Podziel liczbę przez 2 albo 4.", "Dopisz właściwą jednostkę." )
                ),
                List.of(
                        task("e2-frac-1", "Jedna z dwóch równych części to jaki ułamek?", Set.of("1/2"), "Jedna część z dwóch.", "To ułamek 1/2."),
                        task("e2-frac-2", "Jedna z czterech równych części to jaki ułamek?", Set.of("1/4"), "Jedna część z czterech.", "To ułamek 1/4."),
                        task("e2-frac-3", "Ile wynosi połowa z 12?", Set.of("6"), "Podziel 12 przez 2.", "12 : 2 = 6."),
                        task("e2-frac-4", "Ile wynosi połowa z 18?", Set.of("9"), "Utwórz dwie równe grupy.", "18 : 2 = 9."),
                        task("e2-frac-5", "Ile wynosi ćwierć z 8?", Set.of("2"), "Podziel 8 przez 4.", "8 : 4 = 2."),
                        task("e2-frac-6", "Ile wynosi ćwierć z 20?", Set.of("5"), "Podziel 20 na cztery równe grupy.", "20 : 4 = 5."),
                        task("e2-frac-7", "Ile minut ma pół godziny?", Set.of("30", "30min"), "Godzina ma 60 minut.", "Połowa z 60 minut to 30 minut."),
                        task("e2-frac-8", "Ile ćwiartek tworzy jedną całość?", Set.of("4", "cztery"), "Całość dzielimy na cztery części.", "Jedną całość tworzą 4 ćwiartki.")
                )
        );
    }

    private TopicContent gradeTwoMeasurements() {
        return new TopicContent(
                "g2-measurements", 2, "Mierzenie długości, masy i pojemności",
                "Dobieranie jednostek, korzystanie z linijki oraz proste działania na centymetrach, metrach, kilogramach i litrach.",
                List.of(
                        lessonWithExamples("l2-length", "Centymetry i metry",
                                "Małe przedmioty mierzymy w centymetrach, a większe odległości w metrach. 1 m = 100 cm.",
                                List.of("Ołówek może mieć 15 cm.", "2 m = 200 cm.", "1 m 20 cm = 120 cm."),
                                "Wybierz pasującą jednostkę.", "Przyłóż zero linijki do początku przedmiotu.", "Odczytaj długość i dopisz cm albo m."),
                        lessonWithExamples("l2-compare-lengths", "Porównywanie długości",
                                "Przed porównaniem długości zapisujemy je w tej samej jednostce. Różnicę długości obliczamy odejmowaniem.",
                                List.of("80 cm < 1 m, bo 1 m = 100 cm.", "1 m 30 cm = 130 cm.", "Wstążka 90 cm jest o 20 cm dłuższa od wstążki 70 cm."),
                                "Zamień długości na tę samą jednostkę.", "Porównaj liczby lub oblicz różnicę.", "Zapisz wynik z jednostką."),
                        lessonWithExamples("l2-mass", "Kilogramy",
                                "Masę cięższych produktów podajemy w kilogramach. Porównujemy ją i wykonujemy działania tak jak na liczbach.",
                                List.of("Arbuz waży 4 kg, a melon 2 kg — arbuz jest o 2 kg cięższy.", "2 torby po 3 kg ważą razem 6 kg.", "Z 10 kg jabłek zużyto 4 kg, zostało 6 kg."),
                                "Odczytaj masy.", "Wybierz dodawanie, odejmowanie lub mnożenie.", "Dopisz kg do wyniku."),
                        lessonWithExamples("l2-capacity-temperature", "Litry i temperatura",
                                "Pojemność napojów podajemy w litrach. Temperaturę odczytujemy w stopniach Celsjusza, zapisywanych °C.",
                                List.of("Dwie butelki po 2 l mają razem 4 l.", "Z 8 l wody zużyto 3 l, zostało 5 l.", "Było 12°C, temperatura wzrosła o 4°C, więc jest 16°C."),
                                "Odczytaj liczbę i jednostkę.", "Ustal, czy ilość rośnie, czy maleje.", "Wykonaj działanie i zachowaj l albo °C." )
                ),
                List.of(
                        task("e2-measure-1", "3 m to ile centymetrów?", Set.of("300", "300cm"), "1 m = 100 cm.", "3 m = 300 cm."),
                        task("e2-measure-2", "1 m 40 cm to ile centymetrów?", Set.of("140", "140cm"), "1 m = 100 cm.", "100 cm + 40 cm = 140 cm."),
                        task("e2-measure-3", "O ile 75 cm jest dłuższe od 48 cm?", Set.of("27", "27cm"), "Oblicz 75 - 48.", "Różnica wynosi 27 cm."),
                        task("e2-measure-4", "Paczka waży 3 kg, a druga 5 kg. Ile ważą razem?", Set.of("8", "8kg"), "Dodaj obie masy.", "3 kg + 5 kg = 8 kg."),
                        task("e2-measure-5", "Z 12 kg ziemniaków zużyto 7 kg. Ile zostało?", Set.of("5", "5kg"), "Odejmij zużytą masę.", "12 kg - 7 kg = 5 kg."),
                        task("e2-measure-6", "Trzy dzbanki mają po 2 l soku. Ile litrów jest razem?", Set.of("6", "6l"), "Pomnóż 3 · 2.", "Razem jest 6 l soku."),
                        task("e2-measure-7", "W zbiorniku było 9 l wody. Wylano 4 l. Ile zostało?", Set.of("5", "5l"), "Oblicz 9 - 4.", "Zostało 5 l wody."),
                        task("e2-measure-8", "Było 11°C, a temperatura wzrosła o 6°C. Ile jest teraz?", Set.of("17", "17°c"), "Dodaj 6 do 11.", "Jest 17°C.")
                )
        );
    }

    private TopicContent gradeTwoTimeAndMoney() {
        return new TopicContent(
                "g2-time-money", 2, "Zegar, kalendarz i pieniądze",
                "Pełne godziny, minuty, dni i miesiące oraz proste zakupy i obliczanie reszty.",
                List.of(
                        lessonWithExamples("l2-clock", "Pełne godziny i minuty",
                                "Długa wskazówka pokazuje minuty, a krótka godziny. Godzina ma 60 minut, pół godziny 30 minut, a kwadrans 15 minut.",
                                List.of("7:00 to siódma rano.", "Pół godziny po 9:00 to 9:30.", "Kwadrans po 12:00 to 12:15."),
                                "Spójrz na krótką wskazówkę i odczytaj godzinę.", "Odczytaj minuty z długiej wskazówki.", "Zapisz czas w postaci godzina:minuty."),
                        lessonWithExamples("l2-time-passing", "Ile czasu minęło?",
                                "Czas liczymy od chwili rozpoczęcia do chwili zakończenia. Możemy przechodzić najpierw do pełnej godziny.",
                                List.of("Od 10:00 do 11:00 mija 1 godzina.", "Od 8:30 do 9:00 mija 30 minut.", "Od 14:45 do 15:15 mija 30 minut."),
                                "Zapisz czas początkowy.", "Przesuwaj się do pełnej godziny lub co kwadrans.", "Dodaj wszystkie odcinki czasu."),
                        lessonWithExamples("l2-calendar", "Dni tygodnia i miesiące",
                                "Tydzień ma 7 dni, a rok 12 miesięcy. Po niedzieli jest poniedziałek, a po grudniu zaczyna się styczeń nowego roku.",
                                List.of("Dwa dni po wtorku jest czwartek.", "2 tygodnie = 14 dni.", "Miesiąc po marcu to kwiecień."),
                                "Ustal dzień lub miesiąc początkowy.", "Przesuwaj się po kolei o podaną liczbę dni lub miesięcy.", "Sprawdź wynik w kalendarzu."),
                        lessonWithExamples("l2-money", "Złote, grosze i reszta",
                                "1 zł = 100 gr. Dodajemy ceny, a resztę obliczamy: wpłacona kwota minus cena.",
                                List.of("2 zł = 200 gr.", "4 zł + 3 zł = 7 zł.", "Reszta z 10 zł po zakupie za 6 zł to 4 zł."),
                                "Odczytaj cenę i wpłaconą kwotę.", "Dodaj ceny albo odejmij cenę od wpłaty.", "Zapisz wynik w złotych i groszach." )
                ),
                List.of(
                        task("e2-time-1", "Pół godziny to ile minut?", Set.of("30", "30min"), "Godzina ma 60 minut.", "Pół godziny to 30 minut."),
                        task("e2-time-2", "Kwadrans to ile minut?", Set.of("15", "15min"), "Godzinę dzielimy na cztery równe części.", "Kwadrans to 15 minut."),
                        task("e2-time-3", "Lekcja zaczęła się o 9:00 i trwała 45 minut. O której się skończyła?", Set.of("9:45", "9.45", "09:45"), "Dodaj 45 minut.", "Lekcja skończyła się o 9:45."),
                        task("e2-time-4", "Ile minut mija od 13:30 do 14:00?", Set.of("30", "30min"), "To połowa godziny.", "Mija 30 minut."),
                        task("e2-cal-1", "3 tygodnie to ile dni?", Set.of("21", "21dni"), "Tydzień ma 7 dni.", "3 · 7 = 21 dni."),
                        task("e2-cal-2", "Jaki dzień jest dwa dni po środzie?", Set.of("piątek", "piatek"), "Po środzie jest czwartek, potem piątek.", "Dwa dni po środzie jest piątek."),
                        task("e2-money-1", "5 zł to ile groszy?", Set.of("500", "500gr"), "1 zł = 100 gr.", "5 zł = 500 gr."),
                        task("e2-money-2", "Płacisz 20 zł za zabawkę kosztującą 13 zł. Ile otrzymasz reszty?", Set.of("7", "7zł", "7zl"), "Oblicz 20 - 13.", "Otrzymasz 7 zł reszty.")
                )
        );
    }

    private TopicContent gradeTwoGeometry() {
        return new TopicContent(
                "g2-geometry", 2, "Figury, odcinki i symetria",
                "Rozpoznawanie figur, mierzenie i rysowanie odcinków, tworzenie łamanych oraz zauważanie symetrii.",
                List.of(
                        lessonWithExamples("l2-shapes", "Koło, trójkąt, prostokąt i kwadrat",
                                "Trójkąt ma 3 boki. Prostokąt ma 4 boki i 4 proste rogi. Kwadrat jest prostokątem, którego wszystkie boki są równe. Koło nie ma boków.",
                                List.of("Figura z 3 bokami to trójkąt.", "Kwadrat ma 4 równe boki.", "Koło nie ma wierzchołków."),
                                "Policz boki i rogi.", "Sprawdź, czy boki są równe.", "Nazwij figurę według jej cech."),
                        lessonWithExamples("l2-segments-broken-lines", "Odcinki i łamane",
                                "Odcinek ma dwa końce i mierzalną długość. Łamana składa się z kilku połączonych odcinków.",
                                List.of("Odcinek AB może mieć 5 cm.", "Łamana z odcinków 2 cm i 4 cm ma długość 6 cm.", "Trzy połączone odcinki tworzą łamaną z trzech części."),
                                "Zaznacz oba końce odcinka.", "Zmierz każdą część od zera na linijce.", "Długość łamanej oblicz, dodając jej odcinki."),
                        lessonWithExamples("l2-simple-perimeter", "Droga dookoła figury",
                                "Długość drogi wzdłuż wszystkich boków figury nazywamy obwodem. Obliczamy go, dodając boki.",
                                List.of("Kwadrat o boku 2 cm: 2 + 2 + 2 + 2 = 8 cm.", "Prostokąt o bokach 4 cm i 2 cm ma obwód 12 cm.", "Trójkąt o bokach 3 cm, 3 cm, 4 cm ma obwód 10 cm."),
                                "Odczytaj długość każdego boku.", "Dodaj wszystkie boki.", "Dopisz cm lub m."),
                        lessonWithExamples("l2-symmetry-directions", "Symetria i kierunki",
                                "Figura jest symetryczna, gdy po złożeniu wzdłuż odpowiedniej linii obie części się pokrywają. Kierunki to między innymi prawo, lewo, góra i dół.",
                                List.of("Serce może mieć pionową oś symetrii.", "Kwadrat złożony pionowo tworzy dwie pasujące połowy.", "Dwa kroki w prawo i jeden w górę opisują drogę na kratkach."),
                                "Wyobraź sobie złożenie figury.", "Sprawdź, czy obie strony pasują.", "Przy drodze wykonuj polecenia kolejno." )
                ),
                List.of(
                        task("e2-geo-1", "Ile boków ma trójkąt?", Set.of("3", "trzy"), "Policz jego proste krawędzie.", "Trójkąt ma 3 boki."),
                        task("e2-geo-2", "Ile równych boków ma kwadrat?", Set.of("4", "cztery"), "W kwadracie wszystkie boki są równe.", "Kwadrat ma 4 równe boki."),
                        task("e2-geo-3", "Która figura nie ma boków: koło czy prostokąt?", Set.of("koło", "kolo"), "Prostokąt ma cztery boki.", "Koło nie ma boków."),
                        task("e2-geo-4", "Łamana ma odcinki długości 3 cm, 5 cm i 2 cm. Jaka jest jej długość?", Set.of("10", "10cm"), "Dodaj długości odcinków.", "3 + 5 + 2 = 10 cm."),
                        task("e2-geo-5", "Oblicz obwód kwadratu o boku 3 cm.", Set.of("12", "12cm"), "Dodaj cztery boki po 3 cm.", "3 + 3 + 3 + 3 = 12 cm."),
                        task("e2-geo-6", "Oblicz obwód prostokąta o bokach 5 cm i 2 cm.", Set.of("14", "14cm"), "Każdy bok występuje dwa razy.", "5 + 2 + 5 + 2 = 14 cm."),
                        task("e2-geo-7", "Ile końców ma odcinek?", Set.of("2", "dwa"), "Odcinek łączy dwa punkty.", "Odcinek ma 2 końce."),
                        task("e2-geo-8", "Robot stoi na polu 2 i idzie 4 pola w prawo. Na którym polu jest?", Set.of("6"), "Ruch w prawo zwiększa numer.", "2 + 4 = 6.")
                )
        );
    }

    private TopicContent gradeTwoDataAndPatterns() {
        return new TopicContent(
                "g2-data-patterns", 2, "Tabele, wzory i zagadki",
                "Odczytywanie prostych tabel, porządkowanie przedmiotów, odkrywanie rytmów i rozwiązywanie zagadek logicznych.",
                List.of(
                        lessonWithExamples("l2-classify", "Porządkowanie i klasyfikowanie",
                                "Przedmioty możemy grupować według jednej cechy, na przykład koloru, kształtu, wielkości albo liczby elementów.",
                                List.of("Czerwone klocki tworzą jedną grupę, niebieskie drugą.", "Trójkąty można oddzielić od figur z czterema bokami.", "Liczby 2, 4, 6, 8 są parzyste."),
                                "Wybierz jedną cechę.", "Sprawdź każdy przedmiot.", "Umieść go w pasującej grupie."),
                        lessonWithExamples("l2-tables", "Proste tabele",
                                "Tabela porządkuje informacje w wierszach i kolumnach. Nagłówki mówią, czego dotyczą liczby.",
                                List.of("Ala: 7 punktów, Olek: 9 — więcej ma Olek.", "3 czerwone i 4 niebieskie piłki to razem 7.", "Najmniejsza liczba w tabeli 8, 5, 11 to 5."),
                                "Przeczytaj nagłówki.", "Znajdź odpowiedni wiersz i kolumnę.", "Odczytaj liczbę i odpowiedz na pytanie."),
                        lessonWithExamples("l2-patterns", "Rytmy i ciągi",
                                "Rytm powtarza ten sam układ, a ciąg liczb zmienia się według jednej reguły.",
                                List.of("Koło, kwadrat, koło, kwadrat — następne jest koło.", "5, 10, 15, 20 — dodajemy 5.", "30, 28, 26, 24 — odejmujemy 2."),
                                "Porównaj kolejne elementy.", "Znajdź część lub działanie, które się powtarza.", "Zastosuj regułę do następnego miejsca."),
                        lessonWithExamples("l2-logic", "Zagadki i kodowanie",
                                "W zagadce korzystamy ze wszystkich wskazówek. Instrukcje kodowania wykonujemy po kolei, bez pomijania kroków.",
                                List.of("Liczba większa od 20, mniejsza od 30 i kończąca się 5 to 25.", "Z cyfr 4 i 7 większa liczba dwucyfrowa to 74.", "Start na 3, dwa kroki w prawo i jeden w lewo: koniec na 4."),
                                "Przeczytaj wszystkie warunki.", "Skreśl możliwości, które nie pasują.", "Sprawdź odpowiedź z każdą wskazówką." )
                ),
                List.of(
                        task("e2-data-1", "W tabeli: Ola 8 punktów, Jan 12, Ewa 10. Kto ma najwięcej?", Set.of("Jan"), "Porównaj 8, 12 i 10.", "Najwięcej, czyli 12 punktów, ma Jan."),
                        task("e2-data-2", "W koszu są 6 czerwonych i 5 zielonych jabłek. Ile jest razem?", Set.of("11"), "Dodaj obie grupy.", "6 + 5 = 11 jabłek."),
                        task("e2-pattern-1", "Uzupełnij: 10, 20, 30, ?", Set.of("40"), "Dodajemy po 10.", "30 + 10 = 40."),
                        task("e2-pattern-2", "Uzupełnij: 42, 40, 38, ?", Set.of("36"), "Odejmujemy po 2.", "38 - 2 = 36."),
                        task("e2-pattern-3", "Co jest dalej: koło, trójkąt, koło, trójkąt, ?", Set.of("koło", "kolo"), "Powtarzają się dwie figury.", "Następne jest koło."),
                        task("e2-logic-1", "Jaka liczba jest większa od 40, mniejsza od 50 i kończy się cyfrą 6?", Set.of("46"), "Szukaj wśród liczb 41–49.", "Tą liczbą jest 46."),
                        task("e2-logic-2", "Ułóż największą liczbę dwucyfrową z cyfr 3 i 8, używając obu raz.", Set.of("83"), "Większą cyfrę ustaw jako dziesiątki.", "Największa liczba to 83."),
                        task("e2-logic-3", "Robot stoi na polu 5. Idzie 3 pola w prawo i 1 w lewo. Gdzie kończy?", Set.of("7"), "Oblicz 5 + 3 - 1.", "Robot kończy na polu 7.")
                )
        );
    }

    private List<TopicContent> createGradeThreeTopics() {
        return List.of(
                gradeThreeNumbersToThousand(),
                gradeThreeAdditionAndSubtraction(),
                gradeThreeMultiplicationAndDivision(),
                gradeThreeWordProblems(),
                gradeThreeFractions(),
                gradeThreeMeasurements(),
                gradeThreeTimeAndMoney(),
                gradeThreeGeometry(),
                gradeThreeDataAndPatterns()
        );
    }

    private TopicContent gradeThreeNumbersToThousand() {
        return new TopicContent(
                "g3-numbers-1000", 3, "Liczby do 1000",
                "Czytanie, zapisywanie, porównywanie i porządkowanie liczb oraz rozumienie setek, dziesiątek i jedności.",
                List.of(
                        lessonWithExamples("l3-hundreds-tens-ones", "Setki, dziesiątki i jedności",
                                "Każda cyfra ma miejsce i wartość. W liczbie 374 cyfra 3 oznacza 3 setki, 7 oznacza 7 dziesiątek, a 4 oznacza 4 jedności.",
                                List.of("374 = 300 + 70 + 4.", "508 = 500 + 0 + 8.", "6 setek, 2 dziesiątki i 9 jedności tworzą liczbę 629."),
                                "Czytaj liczbę od lewej: setki, dziesiątki, jedności.", "Zapisz wartość każdej cyfry.", "Dodaj wartości, aby sprawdzić liczbę."),
                        lessonWithExamples("l3-read-write-numbers", "Czytanie i zapisywanie liczb",
                                "Nazwę liczby zamieniamy na cyfry, pilnując miejsca setek, dziesiątek i jedności. Brakującą pozycję zapisujemy zerem.",
                                List.of("czterysta trzydzieści dwa = 432.", "siedemset pięć = 705, bo brakuje dziesiątek.", "999 czytamy: dziewięćset dziewięćdziesiąt dziewięć."),
                                "Znajdź liczbę setek.", "Dopisz dziesiątki i jedności; użyj zera, jeśli ich brak.", "Przeczytaj zapis jeszcze raz i sprawdź."),
                        lessonWithExamples("l3-compare-order", "Porównywanie i porządkowanie",
                                "Najpierw porównujemy setki. Gdy są równe, porównujemy dziesiątki, a potem jedności.",
                                List.of("582 > 479, bo 5 setek jest większe niż 4 setki.", "631 < 638, bo setki i dziesiątki są równe, ale 1 < 8.", "205, 250, 502 to kolejność rosnąca."),
                                "Porównaj cyfry setek.", "Przy remisie porównaj dziesiątki, a następnie jedności.", "Wstaw znak <, > albo =."),
                        lessonWithExamples("l3-number-line-rounding", "Oś liczbowa i zaokrąglanie",
                                "Na osi liczby rosną w prawo. Zaokrąglając do dziesiątek, patrzymy na cyfrę jedności: 0–4 w dół, 5–9 w górę.",
                                List.of("Między 340 a 350 leży między innymi 346.", "243 zaokrąglone do dziesiątek to 240.", "278 zaokrąglone do dziesiątek to 280."),
                                "Odczytaj, o ile rośnie każda kreska osi.", "Przy zaokrąglaniu spójrz na cyfrę jedności.", "Wybierz bliższą pełną dziesiątkę.")
                ),
                List.of(
                        task("e3-num-1", "Rozłóż liczbę 684 na setki, dziesiątki i jedności.", Set.of("600+80+4"), "Cyfry oznaczają kolejno setki, dziesiątki i jedności.", "684 = 600 + 80 + 4."),
                        task("e3-num-2", "Jaka liczba ma 7 setek, 0 dziesiątek i 5 jedności?", Set.of("705"), "Brak dziesiątek zapisujemy zerem.", "To liczba 705."),
                        task("e3-num-3", "Zapisz cyframi: osiemset czterdzieści dwa.", Set.of("842"), "8 setek, 4 dziesiątki, 2 jedności.", "Osiemset czterdzieści dwa = 842."),
                        task("e3-num-4", "Wstaw znak <, > albo =: 609 ? 690", Set.of("<"), "Setki są równe, porównaj dziesiątki.", "609 < 690."),
                        task("e3-num-5", "Która liczba jest największa: 298, 829 czy 289?", Set.of("829"), "Porównaj setki.", "829 ma 8 setek, więc jest największa."),
                        task("e3-num-6", "Podaj liczbę o 1 większą od 999.", Set.of("1000"), "Dodaj jedną jedność.", "999 + 1 = 1000."),
                        task("e3-num-7", "Zaokrąglij 264 do pełnych dziesiątek.", Set.of("260"), "Cyfra jedności to 4, więc zaokrąglamy w dół.", "264 ≈ 260."),
                        task("e3-num-8", "Na osi kolejne punkty to 300, 350, 400, ?. Jaka liczba jest następna?", Set.of("450"), "Każdy krok zwiększa liczbę o 50.", "400 + 50 = 450.")
                )
        );
    }

    private TopicContent gradeThreeAdditionAndSubtraction() {
        return new TopicContent(
                "g3-addition-subtraction", 3, "Dodawanie i odejmowanie",
                "Rachunki pamięciowe i pisemne do 1000, działania odwrotne oraz sprawdzanie wyników.",
                List.of(
                        lessonWithExamples("l3-mental-addition", "Dodawanie w pamięci",
                                "Liczbę można rozłożyć na setki, dziesiątki i jedności, a następnie dodawać wygodnymi częściami.",
                                List.of("46 + 27 = 46 + 20 + 7 = 73.", "180 + 250 = 180 + 200 + 50 = 430.", "298 + 5 = 300 + 3 = 303."),
                                "Rozłóż drugą liczbę na wygodne składniki.", "Dodawaj kolejno setki, dziesiątki i jedności.", "Sprawdź, czy wynik ma sens."),
                        lessonWithExamples("l3-mental-subtraction", "Odejmowanie w pamięci",
                                "Przy odejmowaniu możemy odejmować po kawałku albo dojść od mniejszej liczby do większej.",
                                List.of("83 - 26 = 83 - 20 - 6 = 57.", "400 - 170 = 400 - 100 - 70 = 230.", "302 - 5 = 300 - 3 = 297."),
                                "Rozłóż liczbę odejmowaną.", "Odejmuj kolejno wygodne części.", "Sprawdź dodawaniem: różnica + odjemnik."),
                        lessonWithExamples("l3-column-calculations", "Dodawanie i odejmowanie w słupku",
                                "W słupku zapisujemy jedności pod jednościami, dziesiątki pod dziesiątkami i setki pod setkami. Liczymy od prawej strony.",
                                List.of("247 + 135 = 382.", "368 + 457 = 825; pamiętamy o przeniesieniu.", "703 - 286 = 417; pożyczamy z wyższego rzędu."),
                                "Ustaw cyfry w odpowiednich kolumnach.", "Licz od jedności i przenoś lub pożyczaj, gdy trzeba.", "Sprawdź wynik działaniem odwrotnym."),
                        lessonWithExamples("l3-missing-number", "Brakująca liczba i sprawdzanie",
                                "Dodawanie i odejmowanie są działaniami odwrotnymi. Dzięki temu możemy znaleźć liczbę ukrytą w okienku.",
                                List.of("□ + 35 = 80, więc □ = 80 - 35 = 45.", "92 - □ = 40, więc □ = 92 - 40 = 52.", "□ - 27 = 61, więc □ = 61 + 27 = 88."),
                                "Ustal, której liczby brakuje.", "Wybierz działanie odwrotne.", "Wstaw wynik do pierwszego działania i sprawdź." )
                ),
                List.of(
                        task("e3-add-1", "58 + 27 = ?", Set.of("85"), "Dodaj 20, potem 7.", "58 + 27 = 85."),
                        task("e3-add-2", "246 + 130 = ?", Set.of("376"), "Dodaj setkę, a potem 30.", "246 + 130 = 376."),
                        task("e3-add-3", "398 + 7 = ?", Set.of("405"), "Najpierw dojdź do 400.", "398 + 2 + 5 = 405."),
                        task("e3-sub-1", "94 - 38 = ?", Set.of("56"), "Odejmij 30, potem 8.", "94 - 38 = 56."),
                        task("e3-sub-2", "700 - 265 = ?", Set.of("435"), "Możesz wykonać odejmowanie w słupku.", "700 - 265 = 435."),
                        task("e3-add-4", "378 + 456 = ?", Set.of("834"), "Ustaw liczby w słupku.", "378 + 456 = 834."),
                        task("e3-missing-1", "□ + 46 = 120. Jaka liczba kryje się w okienku?", Set.of("74"), "Oblicz 120 - 46.", "120 - 46 = 74."),
                        task("e3-missing-2", "150 - □ = 85. Jaka liczba kryje się w okienku?", Set.of("65"), "Oblicz 150 - 85.", "Brakująca liczba to 65.")
                )
        );
    }

    private TopicContent gradeThreeMultiplicationAndDivision() {
        return new TopicContent(
                "g3-multiplication-division", 3, "Mnożenie i dzielenie",
                "Znaczenie mnożenia i dzielenia, tabliczka mnożenia, działania odwrotne oraz proste obliczenia z resztą.",
                List.of(
                        lessonWithExamples("l3-multiplication-meaning", "Co oznacza mnożenie?",
                                "Mnożenie jest krótkim zapisem dodawania jednakowych składników. Zapis 4 · 3 oznacza 4 grupy po 3 elementy.",
                                List.of("4 · 3 = 3 + 3 + 3 + 3 = 12.", "5 · 2 = 2 + 2 + 2 + 2 + 2 = 10.", "3 pudełka po 6 kredek to 3 · 6 = 18 kredek."),
                                "Policz równe grupy.", "Sprawdź, ile elementów ma jedna grupa.", "Pomnóż liczbę grup przez liczbę elementów."),
                        lessonWithExamples("l3-times-table-strategies", "Jak opanować tabliczkę mnożenia?",
                                "Korzystamy ze znanych wyników. Mnożenie przez 2 to podwajanie, przez 5 kończy się 0 lub 5, a przez 10 dopisuje zero.",
                                List.of("7 · 2 = 14, bo podwajamy 7.", "6 · 5 = 30.", "8 · 9 = 8 · 10 - 8 = 80 - 8 = 72."),
                                "Wybierz znany, bliski wynik.", "Dodaj albo odejmij brakującą grupę.", "Sprawdź, zamieniając kolejność czynników."),
                        lessonWithExamples("l3-division-meaning", "Co oznacza dzielenie?",
                                "Dzielenie rozdziela po równo albo odpowiada, ile równych grup można utworzyć. Jest działaniem odwrotnym do mnożenia.",
                                List.of("24 : 6 = 4, bo 4 · 6 = 24.", "15 cukierków dla 3 osób to 15 : 3 = 5 dla każdej.", "W 20 klockach mieszczą się 4 grupy po 5, więc 20 : 5 = 4."),
                                "Ustal, co dzielimy i na ile części.", "Znajdź odpowiedni wynik mnożenia.", "Sprawdź: iloraz · dzielnik = dzielna."),
                        lessonWithExamples("l3-division-remainder", "Dzielenie z resztą",
                                "Czasem nie da się rozdzielić wszystkiego po równo. Reszta musi być mniejsza od dzielnika.",
                                List.of("17 : 5 = 3 reszty 2, bo 3 · 5 + 2 = 17.", "22 : 4 = 5 reszty 2.", "30 : 7 = 4 reszty 2, bo 28 + 2 = 30."),
                                "Znajdź największą wielokrotność, która nie przekracza dzielnej.", "Odejmij ją od dzielnej.", "Sprawdź, czy reszta jest mniejsza od dzielnika." )
                ),
                List.of(
                        task("e3-mul-1", "7 · 8 = ?", Set.of("56"), "Możesz obliczyć 7 · 7 + 7.", "7 · 8 = 56."),
                        task("e3-mul-2", "9 · 6 = ?", Set.of("54"), "Oblicz 10 · 6 - 6.", "60 - 6 = 54."),
                        task("e3-mul-3", "4 pudełka mają po 9 piłek. Ile piłek jest razem?", Set.of("36"), "Pomnóż liczbę pudełek przez 9.", "4 · 9 = 36 piłek."),
                        task("e3-div-1", "48 : 8 = ?", Set.of("6"), "Jaka liczba razy 8 daje 48?", "48 : 8 = 6."),
                        task("e3-div-2", "63 : 9 = ?", Set.of("7"), "Przypomnij sobie 7 · 9.", "63 : 9 = 7."),
                        task("e3-div-3", "35 kredek rozdzielono po równo między 5 dzieci. Ile dostało każde?", Set.of("7"), "Oblicz 35 : 5.", "Każde dziecko dostało 7 kredek."),
                        task("e3-mul-missing", "6 · □ = 42. Jaka liczba jest w okienku?", Set.of("7"), "Podziel 42 przez 6.", "42 : 6 = 7."),
                        task("e3-div-rem", "Jaka jest reszta z dzielenia 23 przez 5?", Set.of("3"), "Najbliższa mniejsza wielokrotność 5 to 20.", "23 = 4 · 5 + 3, więc reszta wynosi 3.")
                )
        );
    }

    private TopicContent gradeThreeWordProblems() {
        return new TopicContent(
                "g3-word-problems", 3, "Zadania tekstowe i myślenie matematyczne",
                "Rozpoznawanie danych i pytania, wybieranie działania, układanie planu oraz sprawdzanie odpowiedzi.",
                List.of(
                        lessonWithExamples("l3-problem-data-question", "Dane, pytanie i odpowiedź",
                                "Najpierw ustalamy, co wiemy, a czego szukamy. Nie każda liczba w tekście musi być potrzebna.",
                                List.of("Ola ma 12 jabłek i dostała 5: pytamy o sumę, więc 12 + 5 = 17.", "Z 30 balonów pękło 8: pytamy, ile zostało, więc 30 - 8 = 22.", "Są 4 stoliki po 6 miejsc: 4 · 6 = 24 miejsca."),
                                "Podkreśl dane.", "Zakreśl pytanie i nazwij szukaną wielkość.", "Wybierz działanie i zapisz odpowiedź z jednostką."),
                        lessonWithExamples("l3-two-step-problems", "Zadania na dwa działania",
                                "W zadaniu wieloetapowym wynik pierwszego działania staje się daną do drugiego działania.",
                                List.of("Było 25 książek, dodano 12 i wypożyczono 9: 25 + 12 - 9 = 28.", "3 pudełka po 8 kredek i 5 luzem: 3 · 8 + 5 = 29.", "40 ciastek rozłożono na 5 talerzy, potem zjedzono po 2: 40 : 5 - 2 = 6."),
                                "Ustal, co trzeba obliczyć najpierw.", "Wykonaj pierwsze działanie i zapisz wynik pośredni.", "Użyj go w drugim działaniu i odpowiedz pełnym zdaniem."),
                        lessonWithExamples("l3-create-equation", "Od tekstu do działania z okienkiem",
                                "Nieznaną liczbę możemy oznaczyć okienkiem. Zdanie matematyczne powinno opisywać sytuację z zadania.",
                                List.of("Miałem □ zł, wydałem 12 zł i zostało 20 zł: □ - 12 = 20.", "Po dołożeniu 18 książek jest 50: □ + 18 = 50.", "Cukierki podzielono między 6 osób po 4: □ : 6 = 4."),
                                "Nazwij niewiadomą.", "Zapisz zależność między danymi.", "Rozwiąż działaniem odwrotnym i sprawdź."),
                        lessonWithExamples("l3-estimate-check", "Szacowanie i sprawdzanie sensu wyniku",
                                "Szacowanie daje wynik przybliżony i pomaga zauważyć pomyłkę. Zaokrąglamy liczby do wygodnych wartości.",
                                List.of("198 + 304 to około 200 + 300 = 500.", "61 · 5 to około 60 · 5 = 300.", "Jeśli 8 biletów kosztuje po 7 zł, wynik 560 zł nie ma sensu; powinno być 56 zł."),
                                "Zaokrąglij dane do wygodnych liczb.", "Oblicz wynik przybliżony.", "Porównaj z dokładnym wynikiem i oceń jego sens." )
                ),
                List.of(
                        task("e3-word-1", "W bibliotece były 234 książki. Dokupiono 85. Ile jest teraz?", Set.of("319"), "Dodaj liczbę nowych książek.", "234 + 85 = 319 książek."),
                        task("e3-word-2", "Autobus miał 52 pasażerów. Wysiadło 19. Ilu zostało?", Set.of("33"), "Odejmij 19 od 52.", "52 - 19 = 33 pasażerów."),
                        task("e3-word-3", "6 drużyn ma po 8 zawodników. Ilu zawodników jest razem?", Set.of("48"), "To 6 równych grup po 8.", "6 · 8 = 48 zawodników."),
                        task("e3-word-4", "72 naklejki rozdzielono po równo do 9 albumów. Ile trafiło do jednego?", Set.of("8"), "Oblicz 72 : 9.", "Do jednego albumu trafiło 8 naklejek."),
                        task("e3-word-5", "Było 45 bułek, dowieziono 28, a sprzedano 36. Ile zostało?", Set.of("37"), "Najpierw dodaj dostawę, potem odejmij sprzedaż.", "45 + 28 - 36 = 37 bułek."),
                        task("e3-word-6", "Mama kupiła 4 paczki po 6 jogurtów i 3 pojedyncze. Ile kupiła razem?", Set.of("27"), "Najpierw policz jogurty w paczkach.", "4 · 6 + 3 = 27 jogurtów."),
                        task("e3-word-7", "□ - 27 = 46. Jaka była liczba początkowa?", Set.of("73"), "Dodaj 27 do 46.", "46 + 27 = 73."),
                        task("e3-word-8", "Oszacuj 397 + 205, zaokrąglając do setek.", Set.of("600"), "397 ≈ 400, a 205 ≈ 200.", "400 + 200 = około 600.")
                )
        );
    }

    private TopicContent gradeThreeFractions() {
        return new TopicContent(
                "g3-fractions", 3, "Połowy, ćwiartki i ułamki",
                "Rozpoznawanie równych części całości oraz zapis prostych ułamków z wyraźnym licznikiem i mianownikiem.",
                List.of(
                        lessonWithExamples("l3-fraction-whole-parts", "Całość i równe części",
                                "Ułamek opisuje część całości podzielonej na równe części. Dolna liczba, czyli mianownik, mówi na ile części podzielono całość; górna, czyli licznik, ile części wybrano.",
                                List.of("1/2 to jedna z dwóch równych części.", "1/4 to jedna z czterech równych części.", "3/4 to trzy wybrane części z czterech równych części."),
                                "Sprawdź, czy wszystkie części są równe.", "Policz wszystkie części — to mianownik.", "Policz wybrane części — to licznik."),
                        lessonWithExamples("l3-halves-quarters", "Połowa i ćwierć liczby",
                                "Połowę liczby otrzymujemy, dzieląc ją przez 2. Ćwierć liczby otrzymujemy, dzieląc ją przez 4.",
                                List.of("1/2 z 18 to 18 : 2 = 9.", "1/4 z 20 to 20 : 4 = 5.", "3/4 z 12: jedna ćwiartka to 3, więc trzy ćwiartki to 9."),
                                "Spójrz na mianownik i podziel przez niego całość.", "Otrzymasz wartość jednej części.", "Jeśli licznik jest większy od 1, pomnóż przez licznik."),
                        lessonWithExamples("l3-fractions-set", "Ułamek zbioru przedmiotów",
                                "Całością może być także zbiór, na przykład 12 klocków. Dzielimy wszystkie przedmioty na równe grupy.",
                                List.of("1/3 z 12 klocków to 4 klocki.", "2/3 z 12: 12 : 3 = 4, potem 2 · 4 = 8.", "1/5 z 20 jabłek to 4 jabłka."),
                                "Policz wszystkie elementy zbioru.", "Podziel ich liczbę przez mianownik.", "Pomnóż wartość jednej części przez licznik."),
                        lessonWithExamples("l3-compare-simple-fractions", "Porównywanie prostych ułamków",
                                "Gdy dzielimy tę samą całość, spośród ułamków o tym samym mianowniku większy licznik oznacza większą część. Przy liczniku 1 mniejszy mianownik daje większy kawałek.",
                                List.of("3/4 > 1/4, bo wybrano więcej ćwiartek.", "1/2 > 1/4, bo połowa jest większa od ćwiartki.", "2/2 = 1 całość."),
                                "Upewnij się, że porównujesz części tej samej całości.", "Porównaj liczniki przy równych mianownikach.", "Możesz narysować prostokąt i zaznaczyć części." )
                ),
                List.of(
                        task("e3-frac-1", "Jedna z dwóch równych części to jaki ułamek?", Set.of("1/2"), "Licznik to 1, mianownik to 2.", "To ułamek 1/2."),
                        task("e3-frac-2", "Trzy z czterech równych części to jaki ułamek?", Set.of("3/4"), "Wybrano 3 części z 4.", "To ułamek 3/4."),
                        task("e3-frac-3", "Ile wynosi 1/2 z 16?", Set.of("8"), "Podziel 16 przez 2.", "16 : 2 = 8."),
                        task("e3-frac-4", "Ile wynosi 1/4 z 28?", Set.of("7"), "Podziel 28 przez 4.", "28 : 4 = 7."),
                        task("e3-frac-5", "Ile wynosi 3/4 z 20?", Set.of("15"), "Jedna ćwiartka to 5.", "20 : 4 = 5, a 3 · 5 = 15."),
                        task("e3-frac-6", "Ile wynosi 2/3 z 18?", Set.of("12"), "Najpierw oblicz jedną trzecią.", "18 : 3 = 6, a 2 · 6 = 12."),
                        task("e3-frac-7", "Który ułamek jest większy: 1/2 czy 1/4?", Set.of("1/2"), "Połowa jest większym kawałkiem niż ćwiartka.", "1/2 > 1/4."),
                        task("e3-frac-8", "Uzupełnij: 4/4 = ? całość.", Set.of("1", "jedna"), "Wybrano wszystkie cztery części.", "4/4 = 1 całość.")
                )
        );
    }

    private TopicContent gradeThreeMeasurements() {
        return new TopicContent(
                "g3-measurements", 3, "Długość, masa, pojemność i temperatura",
                "Dobieranie jednostek, wykonywanie prostych zamian i rozwiązywanie codziennych zadań pomiarowych.",
                List.of(
                        lessonWithExamples("l3-length-units", "Jednostki długości",
                                "Długość mierzymy w milimetrach, centymetrach, metrach i kilometrach. 10 mm = 1 cm, 100 cm = 1 m, 1000 m = 1 km.",
                                List.of("4 cm = 40 mm.", "3 m = 300 cm.", "2 km 300 m = 2300 m."),
                                "Wybierz jednostkę odpowiednią do przedmiotu.", "Zapisz potrzebną zależność jednostek.", "Pomnóż przy zamianie na mniejszą jednostkę lub podziel na większą."),
                        lessonWithExamples("l3-mass-units", "Jednostki masy",
                                "Masę podajemy najczęściej w gramach i kilogramach. 1 kg = 1000 g.",
                                List.of("2 kg = 2000 g.", "1 kg 250 g = 1250 g.", "1500 g = 1 kg 500 g."),
                                "Ustal, czy wynik ma być w gramach czy kilogramach.", "Skorzystaj z 1 kg = 1000 g.", "Dodaj lub odejmij masy w tych samych jednostkach."),
                        lessonWithExamples("l3-capacity-units", "Litry i mililitry",
                                "Pojemność płynów mierzymy w litrach i mililitrach. 1 l = 1000 ml, a pół litra = 500 ml.",
                                List.of("2 l = 2000 ml.", "1 l 250 ml = 1250 ml.", "Cztery kubki po 250 ml to 1000 ml = 1 l."),
                                "Zapisz wszystkie pojemności w tej samej jednostce.", "Wykonaj działanie.", "Jeśli potrzeba, zamień wynik z powrotem na litry i mililitry."),
                        lessonWithExamples("l3-temperature", "Odczytywanie temperatury",
                                "Temperaturę odczytujemy w stopniach Celsjusza (°C). Wzrost oznacza dodawanie stopni, a spadek — odejmowanie.",
                                List.of("Było 8°C, wzrosło o 5°C: jest 13°C.", "Było 6°C, spadło o 9°C: jest -3°C.", "Różnica między 2°C a 11°C wynosi 9°C."),
                                "Odczytaj temperaturę początkową.", "Ustal, czy temperatura rośnie, czy spada.", "Dodaj lub odejmij i zapisz °C." )
                ),
                List.of(
                        task("e3-measure-1", "5 cm to ile milimetrów?", Set.of("50", "50mm"), "1 cm = 10 mm.", "5 cm = 50 mm."),
                        task("e3-measure-2", "4 m to ile centymetrów?", Set.of("400", "400cm"), "1 m = 100 cm.", "4 m = 400 cm."),
                        task("e3-measure-3", "2 km 500 m to ile metrów?", Set.of("2500", "2500m"), "2 km = 2000 m.", "2000 m + 500 m = 2500 m."),
                        task("e3-measure-4", "3 kg to ile gramów?", Set.of("3000", "3000g"), "1 kg = 1000 g.", "3 kg = 3000 g."),
                        task("e3-measure-5", "1 kg 350 g to ile gramów?", Set.of("1350", "1350g"), "Zamień kilogram na 1000 g.", "1000 g + 350 g = 1350 g."),
                        task("e3-measure-6", "Pół litra to ile mililitrów?", Set.of("500", "500ml"), "1 l = 1000 ml.", "Połowa z 1000 ml to 500 ml."),
                        task("e3-measure-7", "Trzy butelki mają po 250 ml. Ile to razem mililitrów?", Set.of("750", "750ml"), "Pomnóż 3 · 250.", "3 · 250 ml = 750 ml."),
                        task("e3-measure-8", "Było 7°C, a temperatura spadła o 10°C. Ile jest teraz?", Set.of("-3", "-3°c"), "Odejmij 10 od 7.", "7°C - 10°C = -3°C.")
                )
        );
    }

    private TopicContent gradeThreeTimeAndMoney() {
        return new TopicContent(
                "g3-time-money", 3, "Czas, kalendarz i pieniądze",
                "Odczytywanie zegara i kalendarza, obliczenia zegarowe oraz zakupy z użyciem złotych i groszy.",
                List.of(
                        lessonWithExamples("l3-clock", "Godziny i minuty",
                                "Godzina ma 60 minut, pół godziny 30 minut, a kwadrans 15 minut. Na zegarze wskazówka krótka pokazuje godziny, długa — minuty.",
                                List.of("2 godziny = 120 minut.", "Od 14:20 do 15:05 mija 45 minut.", "Kwadrans po 8:00 to 8:15."),
                                "Odczytaj godzinę początkową i końcową.", "Policz pełne godziny, a potem minuty.", "Sprawdź wynik, przesuwając czas od początku."),
                        lessonWithExamples("l3-calendar", "Dni, tygodnie, miesiące i lata",
                                "Tydzień ma 7 dni, rok 12 miesięcy. Miesiące mają 30 lub 31 dni, a luty zwykle 28 dni.",
                                List.of("3 tygodnie = 21 dni.", "Dwa dni po poniedziałku jest środa.", "III oznacza marzec, bo I=1, II=2, III=3."),
                                "Ustal jednostkę czasu.", "Skorzystaj z kalendarza albo kolejności dni i miesięcy.", "Policz także dzień początkowy tylko wtedy, gdy zadanie o to prosi."),
                        lessonWithExamples("l3-roman-calendar", "Liczby rzymskie w kalendarzu",
                                "W klasie 3 wystarczą znaki I=1, V=5 i X=10. Mniejszy znak po większym dodajemy, a stojący przed większym odejmujemy.",
                                List.of("III = 1 + 1 + 1 = 3.", "IV = 5 - 1 = 4.", "XII = 10 + 1 + 1 = 12, czyli grudzień."),
                                "Zapamiętaj: I=1, V=5, X=10.", "Sprawdź, czy I stoi przed V lub X — wtedy je odejmij.", "W pozostałych prostych zapisach dodaj wartości."),
                        lessonWithExamples("l3-money", "Złote, grosze i zakupy",
                                "1 zł = 100 gr. Przed dodawaniem cen zamieniamy kwoty na tę samą postać. Reszta to wpłata minus cena.",
                                List.of("3 zł 50 gr = 350 gr.", "2 zł 40 gr + 1 zł 70 gr = 4 zł 10 gr.", "Reszta z 10 zł po zakupie za 6 zł 25 gr to 3 zł 75 gr."),
                                "Zapisz wszystkie kwoty w groszach albo ustaw złote i grosze osobno.", "Dodaj ceny lub odejmij je od wpłaty.", "Zapisz wynik jako zł i gr." )
                ),
                List.of(
                        task("e3-time-1", "2 godziny to ile minut?", Set.of("120", "120min"), "1 godzina = 60 minut.", "2 · 60 = 120 minut."),
                        task("e3-time-2", "Ile minut mija od 9:35 do 10:00?", Set.of("25", "25min"), "Policz minuty brakujące do pełnej godziny.", "Od 9:35 do 10:00 mija 25 minut."),
                        task("e3-time-3", "Film zaczął się o 16:10 i trwał 50 minut. O której się skończył?", Set.of("17:00", "17.00", "17"), "Do 17:00 brakuje dokładnie 50 minut.", "Film skończył się o 17:00."),
                        task("e3-cal-1", "4 tygodnie to ile dni?", Set.of("28", "28dni"), "Tydzień ma 7 dni.", "4 · 7 = 28 dni."),
                        task("e3-roman-1", "Jaki miesiąc oznacza liczba rzymska IX? Podaj numer miesiąca.", Set.of("9", "09"), "X=10, a I przed X oznacza odjęcie 1.", "IX = 10 - 1 = 9, czyli wrzesień."),
                        task("e3-money-1", "4 zł 25 gr to ile groszy?", Set.of("425", "425gr"), "4 zł = 400 gr.", "400 gr + 25 gr = 425 gr."),
                        task("e3-money-2", "2 zł 80 gr + 3 zł 50 gr = ?", Set.of("6.30", "6zł30gr", "6zl30gr"), "80 gr + 50 gr = 130 gr, czyli 1 zł 30 gr.", "Razem 6 zł 30 gr."),
                        task("e3-money-3", "Płacisz 20 zł za zakupy kosztujące 13 zł 40 gr. Ile reszty otrzymasz?", Set.of("6.60", "6zł60gr", "6zl60gr"), "Odejmij cenę od 20 zł.", "20 zł - 13 zł 40 gr = 6 zł 60 gr.")
                )
        );
    }

    private TopicContent gradeThreeGeometry() {
        return new TopicContent(
                "g3-geometry", 3, "Figury geometryczne i obwody",
                "Rozpoznawanie figur, rysowanie odcinków, mierzenie boków, obliczanie obwodów i zauważanie symetrii.",
                List.of(
                        lessonWithExamples("l3-basic-shapes", "Koło, trójkąt, prostokąt i kwadrat",
                                "Trójkąt ma 3 boki i 3 wierzchołki. Prostokąt ma 4 kąty proste i przeciwległe boki równe. Kwadrat ma dodatkowo wszystkie 4 boki równe. Koło nie ma boków ani wierzchołków.",
                                List.of("Figura z 3 bokami to trójkąt.", "Prostokąt o bokach 5 cm i 3 cm ma dwie pary równych boków.", "Każdy kwadrat jest prostokątem, ale nie każdy prostokąt jest kwadratem."),
                                "Policz boki i wierzchołki.", "Sprawdź, czy występują kąty proste i równe boki.", "Nazwij figurę według jej cech."),
                        lessonWithExamples("l3-segments", "Punkty, odcinki i mierzenie",
                                "Odcinek jest prostą częścią linii między dwoma punktami, na przykład A i B. Ma dwa końce i określoną długość.",
                                List.of("Odcinek AB długości 4 cm ma końce A i B.", "Dwa odcinki 3 cm i 5 cm mają razem 8 cm.", "Odcinek 7 cm jest o 2 cm dłuższy od odcinka 5 cm."),
                                "Przyłóż początek linijki oznaczony 0 do pierwszego końca.", "Odczytaj wartość przy drugim końcu.", "Zapisz długość z jednostką."),
                        lessonWithExamples("l3-perimeter", "Obwód figury",
                                "Obwód to długość drogi dookoła figury, czyli suma długości wszystkich jej boków.",
                                List.of("Trójkąt o bokach 3 cm, 4 cm i 5 cm ma obwód 12 cm.", "Prostokąt 6 cm na 3 cm: 6 + 3 + 6 + 3 = 18 cm.", "Kwadrat o boku 5 cm ma obwód 4 · 5 = 20 cm."),
                                "Odczytaj długości wszystkich boków.", "Dodaj je; równe boki możesz zastąpić mnożeniem.", "Dopisz jednostkę długości."),
                        lessonWithExamples("l3-symmetry", "Symetria",
                                "Oś symetrii dzieli figurę na dwie części, które po złożeniu dokładnie się pokrywają.",
                                List.of("Kwadrat ma 4 osie symetrii.", "Prostokąt, który nie jest kwadratem, ma 2 osie symetrii.", "Koło ma bardzo wiele osi symetrii przechodzących przez środek."),
                                "Wyobraź sobie złożenie figury wzdłuż linii.", "Sprawdź, czy brzegi obu części się pokryją.", "Policz wszystkie linie spełniające ten warunek." )
                ),
                List.of(
                        task("e3-geo-1", "Ile boków ma trójkąt?", Set.of("3", "trzy"), "Nazwa figury podpowiada liczbę boków.", "Trójkąt ma 3 boki."),
                        task("e3-geo-2", "Ile wierzchołków ma prostokąt?", Set.of("4", "cztery"), "Spójrz na jego cztery rogi.", "Prostokąt ma 4 wierzchołki."),
                        task("e3-geo-3", "Odcinek ma długość 9 cm, a drugi 4 cm. O ile pierwszy jest dłuższy?", Set.of("5", "5cm"), "Oblicz różnicę długości.", "9 cm - 4 cm = 5 cm."),
                        task("e3-geo-4", "Oblicz obwód trójkąta o bokach 4 cm, 5 cm i 6 cm.", Set.of("15", "15cm"), "Dodaj wszystkie boki.", "4 + 5 + 6 = 15 cm."),
                        task("e3-geo-5", "Oblicz obwód prostokąta o bokach 7 cm i 3 cm.", Set.of("20", "20cm"), "Każda długość występuje dwa razy.", "7 + 3 + 7 + 3 = 20 cm."),
                        task("e3-geo-6", "Oblicz obwód kwadratu o boku 6 cm.", Set.of("24", "24cm"), "Kwadrat ma 4 równe boki.", "4 · 6 cm = 24 cm."),
                        task("e3-geo-7", "Ile osi symetrii ma kwadrat?", Set.of("4", "cztery"), "Dwie przechodzą przez środki boków, dwie po przekątnych.", "Kwadrat ma 4 osie symetrii."),
                        task("e3-geo-8", "Która figura nie ma boków: koło czy trójkąt?", Set.of("koło", "kolo"), "Trójkąt ma trzy proste boki.", "Koło nie ma boków ani wierzchołków.")
                )
        );
    }

    private TopicContent gradeThreeDataAndPatterns() {
        return new TopicContent(
                "g3-data-patterns", 3, "Tabele, wykresy, wzory i logiczne myślenie",
                "Odczytywanie danych, układanie ich w tabelach, rozpoznawanie reguł oraz proste zadania logiczne i kodowanie.",
                List.of(
                        lessonWithExamples("l3-tables", "Odczytywanie tabel",
                                "Tabela porządkuje dane w wierszach i kolumnach. Zawsze sprawdzamy nagłówki, aby wiedzieć, co oznacza liczba.",
                                List.of("Poniedziałek: 5 książek, wtorek: 8 — we wtorek były 3 więcej.", "Ceny 4 zł, 6 zł i 9 zł dają razem 19 zł.", "Największa liczba w kolumnie 7, 12, 9 to 12."),
                                "Przeczytaj tytuł i nagłówki.", "Znajdź właściwy wiersz oraz kolumnę.", "Odczytaj dane i wykonaj potrzebne działanie."),
                        lessonWithExamples("l3-bar-charts", "Diagramy słupkowe",
                                "Wysokość słupka pokazuje wartość. Najpierw sprawdzamy, ile oznacza jedna kreska skali.",
                                List.of("Jeśli kreska oznacza 2 głosy, słupek do 4. kreski oznacza 8 głosów.", "Słupki 6 i 10 różnią się o 4.", "Suma słupków 3, 5 i 4 wynosi 12."),
                                "Odczytaj skalę osi.", "Dopasuj słupek do podpisu.", "Pomnóż liczbę odcinków przez wartość jednego odcinka."),
                        lessonWithExamples("l3-number-patterns", "Ciągi i reguły",
                                "Ciąg ma regułę mówiącą, jak powstaje kolejny element. Szukamy stałej różnicy, powtarzającego się działania albo wzoru figur.",
                                List.of("5, 10, 15, 20 — dodajemy 5.", "100, 90, 80, 70 — odejmujemy 10.", "2, 4, 8, 16 — każdą liczbę mnożymy przez 2."),
                                "Porównaj sąsiednie elementy.", "Nazwij działanie, które się powtarza.", "Zastosuj tę samą regułę do następnego elementu."),
                        lessonWithExamples("l3-coding-logic", "Kodowanie i zadania logiczne",
                                "Instrukcja krok po kroku prowadzi do wyniku. W zadaniach logicznych skreślamy możliwości sprzeczne z podanymi wskazówkami.",
                                List.of("Kod P2, G1 oznacza: dwa pola w prawo, jedno w górę.", "Jeśli Ania nie ma czerwonej kredki, a są tylko czerwona i niebieska, ma niebieską.", "Masz cyfry 2, 5, 8: największa trzycyfrowa liczba to 852."),
                                "Przeczytaj każdą instrukcję w kolejności.", "Zaznacz możliwości i usuń te, które nie pasują.", "Sprawdź, czy wynik spełnia wszystkie warunki." )
                ),
                List.of(
                        task("e3-data-1", "W tabeli są wyniki: Ala 12, Bartek 9, Celina 15. Kto ma najwięcej punktów?", Set.of("Celina"), "Porównaj trzy liczby.", "15 jest największe, więc najwięcej ma Celina."),
                        task("e3-data-2", "W poniedziałek przeczytano 8 stron, we wtorek 13. O ile więcej we wtorek?", Set.of("5"), "Oblicz różnicę.", "13 - 8 = 5 stron."),
                        task("e3-data-3", "Jedna kreska wykresu oznacza 5 osób. Słupek ma 4 kreski. Ile osób oznacza?", Set.of("20"), "Pomnóż 4 · 5.", "Słupek oznacza 20 osób."),
                        task("e3-pattern-1", "Uzupełnij ciąg: 120, 140, 160, ?", Set.of("180"), "Liczby rosną o 20.", "160 + 20 = 180."),
                        task("e3-pattern-2", "Uzupełnij ciąg: 81, 72, 63, ?", Set.of("54"), "Każda kolejna liczba jest mniejsza o 9.", "63 - 9 = 54."),
                        task("e3-pattern-3", "Uzupełnij ciąg: 3, 6, 12, 24, ?", Set.of("48"), "Każdą liczbę mnożymy przez 2.", "24 · 2 = 48."),
                        task("e3-logic-1", "Ułóż największą liczbę trzycyfrową z cyfr 3, 7 i 1, używając każdej raz.", Set.of("731"), "Największą cyfrę postaw na miejscu setek.", "Kolejność malejąca daje 731."),
                        task("e3-logic-2", "Robot stoi na polu 4. Idzie 3 pola w prawo, potem 2 w lewo. Na którym polu kończy?", Set.of("5"), "Oblicz 4 + 3 - 2.", "Robot kończy na polu 5.")
                )
        );
    }

    private List<TopicContent> createGradeFourTopics() {
        return List.of(
                new TopicContent(
                        "g4-numbers-operations", 4, "Liczby i działania",
                        "Rachunki pamięciowe, kolejność wykonywania działań, oś liczbowa i zadania tekstowe.",
                        List.of(
                                lesson("l4-mental-add-sub", "Dodawanie i odejmowanie w pamięci", "Wygodne grupowanie liczb pozwala liczyć szybciej bez zapisywania działania pisemnego.", "48 + 27 = 48 + 20 + 7 = 75.", "Rozbij drugą liczbę na dziesiątki i jedności.", "Dodaj lub odejmij dziesiątki.", "Na końcu uwzględnij jedności."),
                                lesson("l4-mental-mul-div", "Mnożenie i dzielenie w pamięci", "W mnożeniu można rozkładać liczby na łatwiejsze składniki.", "6 · 14 = 6 · 10 + 6 · 4 = 84.", "Rozłóż liczbę na wygodne składniki.", "Wykonaj prostsze mnożenia.", "Dodaj otrzymane wyniki."),
                                lesson("l4-operation-order", "Kolejność wykonywania działań", "Nawiasy, mnożenie i dzielenie mają pierwszeństwo przed dodawaniem i odejmowaniem.", "3 + 4 · 5 = 3 + 20 = 23.", "Najpierw oblicz nawiasy.", "Potem wykonaj mnożenie i dzielenie.", "Na końcu dodawaj i odejmuj."),
                                lesson("l4-number-line", "Oś liczbowa", "Położenie liczby na osi pokazuje jej wartość i odległość od innych liczb.", "Liczba 7 leży o 3 jednostki na prawo od liczby 4.", "Odczytaj kierunek wzrostu liczb.", "Sprawdź wartość jednej podziałki.", "Zaznacz lub odczytaj właściwy punkt.")
                        ),
                        List.of(
                                task("e4-num-1", "48 + 27 = ?", Set.of("75"), "Dodaj najpierw 20, potem 7.", "48 + 27 = 75."),
                                task("e4-num-2", "93 - 48 = ?", Set.of("45"), "Odejmij 40, a następnie 8.", "93 - 48 = 45."),
                                task("e4-num-3", "6 · 14 = ?", Set.of("84"), "Rozłóż 14 na 10 + 4.", "6 · 14 = 84."),
                                task("e4-num-4", "3 + 4 · 5 = ?", Set.of("23"), "Najpierw wykonaj mnożenie.", "4 · 5 = 20, a 3 + 20 = 23."),
                                task("e4-num-5", "Jaka liczba leży 6 jednostek na prawo od 11?", Set.of("17"), "Dodaj 6.", "11 + 6 = 17.")
                        )
                ),
                new TopicContent(
                        "g4-number-systems", 4, "Systemy zapisywania liczb",
                        "System dziesiątkowy, duże liczby, znaki rzymskie oraz jednostki długości i masy.",
                        List.of(
                                lesson("l4-decimal-system", "System dziesiątkowy", "Wartość cyfry zależy od miejsca, które zajmuje w liczbie.", "W liczbie 4 582 cyfra 5 oznacza pięć setek.", "Podziel liczbę na klasy i rzędy.", "Nazwij wartość każdej cyfry.", "Zapisz liczbę jako sumę składników."),
                                lesson("l4-large-numbers", "Porównywanie dużych liczb", "Najpierw porównujemy liczbę cyfr, a potem cyfry od lewej strony.", "52 090 > 51 999.", "Policz cyfry w obu liczbach.", "Jeśli jest ich tyle samo, porównuj od lewej.", "Wstaw odpowiedni znak."),
                                lesson("l4-roman-numerals", "Znaki rzymskie", "Najpierw zapamiętaj wartości znaków: I=1, V=5, X=10, L=50, C=100, D=500 i M=1000.", "XIV = X + IV = 10 + (5-1) = 14.", "Zapamiętaj ściągę: I=1, V=5, X=10, L=50, C=100, D=500, M=1000.", "Gdy mniejszy lub równy znak stoi po większym, dodaj wartości: VI=5+1=6, XV=10+5=15.", "Gdy mniejszy znak stoi przed większym, odejmij go: IV=4, IX=9, XL=40, XC=90, CD=400, CM=900."),
                                lesson("l4-units", "Jednostki długości i masy", "Jednostki zamieniamy, korzystając z zależności między nimi.", "3 km = 3000 m, a 2 kg = 2000 g.", "Wybierz potrzebną zależność jednostek.", "Pomnóż lub podziel przez właściwą liczbę.", "Dopisz jednostkę do wyniku.")
                        ),
                        List.of(
                                task("e4-sys-1", "Jaka jest wartość cyfry 7 w liczbie 27 415?", Set.of("7000", "7tysięcy", "7tys"), "Cyfra 7 stoi w rzędzie tysięcy.", "Jej wartość to 7000."),
                                task("e4-sys-2", "Która liczba jest większa: 45 099 czy 45 909?", Set.of("45909", "45 909"), "Porównuj cyfry od lewej.", "45 909 jest większe."),
                                task("e4-sys-3", "Zapisz liczbę 14 znakami rzymskimi.", Set.of("xiv"), "10 to X, a 4 to IV.", "14 zapisujemy jako XIV."),
                                task("e4-sys-4", "3 km to ile metrów?", Set.of("3000", "3000m"), "1 km = 1000 m.", "3 km = 3000 m."),
                                task("e4-sys-5", "2 kg 300 g to ile gramów?", Set.of("2300", "2300g"), "2 kg = 2000 g.", "2000 g + 300 g = 2300 g.")
                        )
                ),
                new TopicContent(
                        "g4-written-calculations", 4, "Działania pisemne",
                        "Dodawanie, odejmowanie, mnożenie i dzielenie sposobem pisemnym.",
                        List.of(
                                lesson("l4-written-add-sub", "Dodawanie i odejmowanie pisemne", "Cyfry zapisujemy w kolumnach zgodnie z ich rzędami.", "347 + 286 = 633.", "Ustaw jedności pod jednościami.", "Licz od prawej strony.", "Pamiętaj o przenoszeniu i pożyczaniu."),
                                lesson("l4-written-multiply", "Mnożenie pisemne", "Iloczyny cząstkowe zapisujemy jeden pod drugim, pilnując przesunięcia rzędów.", "124 · 23 = 2852.", "Pomnóż przez cyfrę jedności.", "Pomnóż przez cyfrę dziesiątek z przesunięciem.", "Dodaj iloczyny cząstkowe."),
                                lesson("l4-written-division", "Dzielenie pisemne", "Dzielimy kolejne części dzielnej i zapisujemy cyfry ilorazu.", "936 : 3 = 312.", "Wybierz pierwszą część dzielnej większą od dzielnika.", "Podziel, pomnóż i odejmij.", "Sprowadź kolejną cyfrę."),
                                lesson("l4-check-calculations", "Sprawdzanie wyniku", "Działanie odwrotne pomaga wykryć pomyłkę.", "Jeśli 936 : 3 = 312, to 312 · 3 = 936.", "Nazwij działanie odwrotne.", "Wykonaj sprawdzenie.", "Porównaj otrzymaną liczbę z danymi.")
                        ),
                        List.of(
                                task("e4-written-1", "347 + 286 = ?", Set.of("633"), "Zapisz liczby w kolumnach.", "347 + 286 = 633."),
                                task("e4-written-2", "802 - 457 = ?", Set.of("345"), "Pamiętaj o pożyczaniu.", "802 - 457 = 345."),
                                task("e4-written-3", "124 · 23 = ?", Set.of("2852"), "Oblicz dwa iloczyny cząstkowe.", "124 · 23 = 2852."),
                                task("e4-written-4", "936 : 3 = ?", Set.of("312"), "Dziel kolejno setki, dziesiątki i jedności.", "936 : 3 = 312."),
                                task("e4-written-5", "1250 : 25 = ?", Set.of("50"), "Sprawdź, ile razy 25 mieści się w 125.", "1250 : 25 = 50.")
                        )
                ),
                new TopicContent(
                        "g4-geometry", 4, "Figury geometryczne",
                        "Proste, odcinki, kąty, wielokąty, koła oraz skala.",
                        List.of(
                                lesson("l4-lines-segments", "Prosta, półprosta i odcinek", "Odcinek ma dwa końce, półprosta jeden, a prosta nie ma końców.", "Odcinek AB łączy punkty A i B.", "Rozpoznaj zaznaczone końce.", "Nazwij figurę.", "Zapisz jej oznaczenie literami."),
                                lesson("l4-parallel-perpendicular", "Proste równoległe i prostopadłe", "Proste równoległe się nie przecinają, a prostopadłe tworzą kąt prosty.", "Boki prostokąta leżą na parach prostych równoległych i prostopadłych.", "Sprawdź punkt przecięcia.", "Zmierz lub rozpoznaj kąt.", "Użyj symbolu ∥ albo ⟂."),
                                lesson("l4-angles-polygons", "Kąty i wielokąty", "Kąty mogą być ostre, proste lub rozwarte, a wielokąty klasyfikujemy liczbą boków.", "Trójkąt ma 3 boki, a pięciokąt ma 5 boków.", "Policz boki figury.", "Rozpoznaj rodzaj kątów.", "Nazwij wielokąt."),
                                lesson("l4-rectangles-circles-scale", "Prostokąty, koła i skala", "Obwód to suma długości boków, a skala opisuje pomniejszenie lub powiększenie.", "Prostokąt 4 cm × 3 cm ma obwód 14 cm.", "Odczytaj potrzebne długości.", "Wybierz wzór lub zależność skali.", "Oblicz i zapisz jednostkę.")
                        ),
                        List.of(
                                task("e4-geo-1", "Ile końców ma półprosta?", Set.of("1", "jeden"), "Półprosta zaczyna się w punkcie i biegnie dalej.", "Półprosta ma jeden koniec."),
                                task("e4-geo-2", "Jaki kąt tworzą proste prostopadłe? Podaj liczbę stopni.", Set.of("90", "90°"), "Kąt prosty ma stałą miarę.", "Proste prostopadłe tworzą kąt 90°."),
                                task("e4-geo-3", "Ile boków ma sześciokąt?", Set.of("6", "sześć"), "Nazwa wskazuje liczbę boków.", "Sześciokąt ma 6 boków."),
                                task("e4-geo-4", "Oblicz obwód prostokąta o bokach 4 cm i 3 cm.", Set.of("14", "14cm"), "Dodaj długości wszystkich czterech boków.", "2 · 4 + 2 · 3 = 14 cm."),
                                task("e4-geo-5", "Na planie w skali 1:100 odcinek ma 5 cm. Ile ma w rzeczywistości w metrach?", Set.of("5", "5m"), "5 cm · 100 = 500 cm.", "500 cm = 5 m.")
                        )
                ),
                new TopicContent(
                        "g4-decimals", 4, "Ułamki dziesiętne",
                        "Ułamki o mianownikach 10, 100 i 1000, porównywanie oraz działania.",
                        List.of(
                                lesson("l4-decimal-notation", "Zapisywanie ułamków dziesiętnych", "Przecinek oddziela część całkowitą od części dziesiętnej.", "37/100 = 0,37.", "Sprawdź mianownik ułamka.", "Ustal liczbę miejsc po przecinku.", "Uzupełnij brakujące zera."),
                                lesson("l4-decimal-compare", "Porównywanie ułamków dziesiętnych", "Można dopisać zera, aby liczby miały tyle samo miejsc po przecinku.", "0,8 = 0,80 > 0,75.", "Porównaj części całkowite.", "Dopisz zera po przecinku.", "Porównuj kolejne cyfry."),
                                lesson("l4-decimal-add-sub", "Dodawanie i odejmowanie", "Przecinki muszą znaleźć się dokładnie jeden pod drugim.", "2,45 + 1,3 = 2,45 + 1,30 = 3,75.", "Ustaw przecinki w jednej kolumnie.", "Dopisz zera.", "Wykonaj działanie jak na liczbach naturalnych."),
                                lesson("l4-decimal-different-forms", "Różne zapisy tej samej liczby", "Zera na końcu części dziesiętnej nie zmieniają wartości liczby.", "1,5 = 1,50 = 1,500.", "Odczytaj część całkowitą.", "Porównaj cyfry po przecinku.", "Usuń lub dopisz końcowe zera.")
                        ),
                        List.of(
                                task("e4-dec-1", "Zapisz 37/100 jako ułamek dziesiętny.", Set.of("0.37"), "Setne zajmują dwa miejsca po przecinku.", "37/100 = 0,37."),
                                task("e4-dec-2", "Która liczba jest większa: 0,8 czy 0,75?", Set.of("0.8"), "Zapisz 0,8 jako 0,80.", "0,80 > 0,75."),
                                task("e4-dec-3", "2,45 + 1,3 = ?", Set.of("3.75"), "Dopisz zero: 1,30.", "2,45 + 1,30 = 3,75."),
                                task("e4-dec-4", "5 - 2,68 = ?", Set.of("2.32"), "Zapisz 5 jako 5,00.", "5,00 - 2,68 = 2,32."),
                                task("e4-dec-5", "Czy 1,5 i 1,50 są równe?", Set.of("tak"), "Końcowe zero nie zmienia wartości.", "Tak, 1,5 = 1,50.")
                        )
                ),
                new TopicContent(
                        "g4-areas", 4, "Pola figur",
                        "Pole prostokąta i kwadratu oraz zamiana jednostek pola.",
                        List.of(
                                lesson("l4-area-meaning", "Co to jest pole figury?", "Pole opisuje wielkość powierzchni zajmowanej przez figurę.", "Figura pokrywająca 12 kwadratów jednostkowych ma pole 12 jednostek kwadratowych.", "Wybierz jednostkę kwadratową.", "Policz pełne kwadraty.", "Zapisz wynik z jednostką²."),
                                lesson("l4-rectangle-area", "Pole prostokąta i kwadratu", "Pole prostokąta obliczamy, mnożąc długości sąsiednich boków.", "Prostokąt 6 cm × 4 cm ma pole 24 cm².", "Odczytaj długość i szerokość.", "Pomnóż obie wartości.", "Dopisz jednostkę kwadratową."),
                                lesson("l4-area-units", "Jednostki pola", "Przy zamianie jednostek pola trzeba uwzględnić, że obie długości zmieniają jednostkę.", "1 m² = 10 000 cm².", "Zapisz zależność jednostek długości.", "Podnieś przelicznik do kwadratu.", "Pomnóż lub podziel wartość pola.")
                        ),
                        List.of(
                                task("e4-area-1", "Pole prostokąta o bokach 6 cm i 4 cm wynosi?", Set.of("24", "24cm2", "24cm²"), "Pomnóż długości boków.", "6 · 4 = 24 cm²."),
                                task("e4-area-2", "Pole kwadratu o boku 7 cm wynosi?", Set.of("49", "49cm2", "49cm²"), "Pomnóż bok przez siebie.", "7 · 7 = 49 cm²."),
                                task("e4-area-3", "Prostokąt ma pole 30 cm² i bok 5 cm. Ile ma drugi bok?", Set.of("6", "6cm"), "Podziel pole przez znany bok.", "30 : 5 = 6 cm."),
                                task("e4-area-4", "1 m² to ile cm²?", Set.of("10000", "10000cm2", "10000cm²"), "1 m = 100 cm, więc pomnóż 100 · 100.", "1 m² = 10 000 cm²."),
                                task("e4-area-5", "Pole prostokąta 8 m × 3 m wynosi?", Set.of("24", "24m2", "24m²"), "Pomnóż 8 przez 3.", "8 · 3 = 24 m².")
                        )
                ),
                new TopicContent(
                        "g4-solids", 4, "Prostopadłościany i sześciany",
                        "Elementy brył, siatki oraz pole powierzchni prostopadłościanu.",
                        List.of(
                                lesson("l4-cuboid-elements", "Opis prostopadłościanu", "Prostopadłościan ma ściany, krawędzie i wierzchołki.", "Ma 6 ścian, 12 krawędzi i 8 wierzchołków.", "Obejrzyj trzy pary przeciwległych ścian.", "Policz krawędzie spotykające się w wierzchołkach.", "Zapamiętaj podstawowe liczby elementów."),
                                lesson("l4-cuboid-nets", "Siatki prostopadłościanów", "Siatka powstaje po rozłożeniu powierzchni bryły na płaszczyźnie.", "Sześcian można rozłożyć na sześć jednakowych kwadratów.", "Policz wszystkie ściany siatki.", "Sprawdź połączenia krawędzi.", "Wyobraź sobie składanie bryły."),
                                lesson("l4-surface-area", "Pole powierzchni", "Pole powierzchni jest sumą pól wszystkich ścian bryły.", "Sześcian o krawędzi 3 cm ma pole 6 · 9 = 54 cm².", "Oblicz pola rodzajów ścian.", "Uwzględnij liczbę każdej pary ścian.", "Dodaj wyniki i dopisz jednostkę².")
                        ),
                        List.of(
                                task("e4-solid-1", "Ile ścian ma sześcian?", Set.of("6", "sześć"), "Każda ściana jest kwadratem.", "Sześcian ma 6 ścian."),
                                task("e4-solid-2", "Ile krawędzi ma prostopadłościan?", Set.of("12", "dwanaście"), "Policz krawędzie górne, dolne i pionowe.", "Prostopadłościan ma 12 krawędzi."),
                                task("e4-solid-3", "Ile wierzchołków ma prostopadłościan?", Set.of("8", "osiem"), "Ma po cztery na górze i na dole.", "Prostopadłościan ma 8 wierzchołków."),
                                task("e4-solid-4", "Pole powierzchni sześcianu o krawędzi 3 cm wynosi?", Set.of("54", "54cm2", "54cm²"), "Oblicz pole jednej ściany i pomnóż przez 6.", "6 · 3² = 54 cm²."),
                                task("e4-solid-5", "Z ilu kwadratów składa się siatka sześcianu?", Set.of("6", "sześć"), "Każdy kwadrat to jedna ściana.", "Siatka ma 6 kwadratów.")
                        )
                )
        );
    }

    private List<TopicContent> createGradeFiveTopics() {
        return List.of(
                new TopicContent(
                        "g5-numbers-operations", 5, "Liczby i działania",
                        "Zapisywanie i porównywanie liczb, rachunki pamięciowe, kolejność działań oraz działania pisemne.",
                        List.of(
                                lessonWithExamples("l5-number-notation", "Zapisywanie i porównywanie liczb", "W dużych liczbach porównujemy najpierw liczbę cyfr, a następnie cyfry od lewej strony.", List.of("Porównaj 48 205 i 48 250: liczba cyfr jest taka sama → pierwsza różnica to 0 < 5 → 48 205 < 48 250.", "Zapisz 307 042 jako sumę: 300 000 + 7 000 + 40 + 2.", "Zaokrąglij 67 849 do tysięcy: cyfra setek to 8 → zaokrąglamy w górę → 68 000."), "Policz cyfry i porównuj od lewej.", "Przy zaokrąglaniu znajdź wskazany rząd.", "Sprawdź cyfrę stojącą bezpośrednio po jego prawej stronie."),
                                lessonWithExamples("l5-mental-add-sub", "Dodawanie i odejmowanie w pamięci", "Rozbijanie liczb i dopełnianie do pełnych dziesiątek przyspiesza obliczenia.", List.of("398 + 47 = 400 + 45 = 445. Dodaliśmy 2 za dużo, więc odjęliśmy je od 47.", "725 - 198 = 725 - 200 + 2 = 527.", "165 + 238 = 165 + 200 + 30 + 8 = 403."), "Poszukaj liczby bliskiej pełnej dziesiątce lub setce.", "Wykonaj łatwiejsze działanie.", "Skoryguj wynik o dodaną lub odjętą różnicę."),
                                lessonWithExamples("l5-mental-mul-div", "Mnożenie i dzielenie w pamięci", "Korzystamy z rozdzielności mnożenia względem dodawania i rozkładamy liczby na wygodne części.", List.of("24 · 6 = (20 + 4) · 6 = 120 + 24 = 144.", "360 : 8 = 320 : 8 + 40 : 8 = 40 + 5 = 45.", "25 · 16 = 100 · 4 = 400, bo cztery razy 25 daje 100."), "Rozłóż trudniejszą liczbę na wygodne składniki.", "Oblicz każdy fragment oddzielnie.", "Połącz wyniki i sprawdź szacowaniem."),
                                lessonWithExamples("l5-operation-order", "Kolejność działań, potęgi i nawiasy", "Najpierw liczymy nawiasy i potęgi, potem mnożenie z dzieleniem, a na końcu dodawanie z odejmowaniem.", List.of("6 + 3 · 4 = 6 + 12 = 18.", "(18 - 6) : 3 = 12 : 3 = 4.", "2³ + 5 · 2 = 8 + 10 = 18."), "Zaznacz nawiasy i potęgi.", "Wykonuj mnożenie i dzielenie od lewej do prawej.", "Na końcu wykonaj dodawanie i odejmowanie."),
                                lessonWithExamples("l5-written-operations", "Działania pisemne", "W działaniach pisemnych pilnujemy rzędów cyfr i wykonujemy obliczenia od prawej strony.", List.of("4 586 + 2 749: jedności 6 + 9 = 15, zapisujemy 5 i przenosimy 1 → wynik 7 335.", "7 002 - 3 568: pożyczamy przez kolumny zer → wynik 3 434.", "236 · 14 = 236 · 4 + 236 · 10 = 944 + 2 360 = 3 304."), "Ustaw cyfry tych samych rzędów w kolumnach.", "Zapisuj przeniesienia lub pożyczki.", "Sprawdź wynik działaniem odwrotnym albo oszacowaniem.")
                        ),
                        List.of(
                                task("e5-num-1", "Porównaj liczby: 305 090 ? 305 900. Wpisz <, > lub =.", Set.of("<"), "Pierwsza różna cyfra znajduje się w rzędzie setek.", "305 090 < 305 900."),
                                task("e5-num-2", "Zaokrąglij 47 650 do tysięcy.", Set.of("48000", "48 000"), "Spójrz na cyfrę setek.", "Cyfra setek to 6, więc otrzymujemy 48 000."),
                                task("e5-num-3", "398 + 76 = ?", Set.of("474"), "Policz 400 + 74.", "398 + 76 = 474."),
                                task("e5-num-4", "900 - 487 = ?", Set.of("413"), "Oblicz 900 - 500 + 13.", "900 - 487 = 413."),
                                task("e5-num-5", "32 · 7 = ?", Set.of("224"), "Rozłóż 32 na 30 + 2.", "30 · 7 + 2 · 7 = 224."),
                                task("e5-num-6", "420 : 7 = ?", Set.of("60"), "Jaka liczba razy 7 daje 420?", "420 : 7 = 60."),
                                task("e5-num-7", "5 + 3 · (8 - 4) = ?", Set.of("17"), "Najpierw nawias, potem mnożenie.", "5 + 3 · 4 = 5 + 12 = 17."),
                                task("e5-num-8", "Oblicz pisemnie: 2 408 · 6.", Set.of("14448", "14 448"), "Mnożymy od cyfry jedności.", "2 408 · 6 = 14 448.")
                        )
                ),
                new TopicContent(
                        "g5-natural-properties", 5, "Własności liczb naturalnych",
                        "Wielokrotności, dzielniki, cechy podzielności, liczby pierwsze oraz NWD i NWW.",
                        List.of(
                                lessonWithExamples("l5-multiples", "Wielokrotności", "Wielokrotności liczby otrzymujemy, mnożąc ją kolejno przez 0, 1, 2, 3 i dalsze liczby naturalne.", List.of("Wielokrotności 6: 0, 6, 12, 18, 24, 30...", "Najmniejsza wspólna dodatnia wielokrotność 4 i 6 to 12.", "Czy 45 jest wielokrotnością 9? 45 : 9 = 5 bez reszty → tak."), "Pomnóż liczbę przez kolejne liczby naturalne.", "Szukając wspólnej wielokrotności, wypisz dwa ciągi.", "Sprawdź dzieleniem bez reszty."),
                                lessonWithExamples("l5-divisors", "Dzielniki", "Dzielnik liczby dzieli ją bez reszty; najłatwiej szukać par czynników.", List.of("Dzielniki 12: pary 1·12, 2·6, 3·4 → 1, 2, 3, 4, 6, 12.", "Dzielniki 18: 1, 2, 3, 6, 9, 18.", "Czy 7 jest dzielnikiem 42? 42 : 7 = 6 → tak."), "Zacznij od 1 i samej liczby.", "Szukaj par liczb, których iloczyn daje badaną liczbę.", "Zapisz dzielniki rosnąco, bez powtórzeń."),
                                lessonWithExamples("l5-divisibility", "Cechy podzielności", "Cechy podzielności pozwalają rozpoznać dzielenie przez 2, 3, 5, 9 i 10 bez wykonywania dzielenia.", List.of("2 748 dzieli się przez 2, bo kończy się cyfrą parzystą 8.", "3 465 dzieli się przez 3 i 9, bo suma cyfr 3+4+6+5=18.", "12 350 dzieli się przez 5 i 10, bo kończy się zerem."), "Sprawdź ostatnią cyfrę dla 2, 5 i 10.", "Dodaj cyfry liczby dla 3 i 9.", "Nazwij wszystkie pasujące cechy."),
                                lessonWithExamples("l5-prime-numbers", "Liczby pierwsze i złożone", "Liczba pierwsza ma dokładnie dwa dzielniki: 1 i samą siebie; liczba złożona ma ich więcej.", List.of("17 ma dzielniki 1 i 17 → jest pierwsza.", "21 ma dzielniki 1, 3, 7, 21 → jest złożona.", "1 nie jest ani pierwsza, ani złożona, bo ma tylko jeden dzielnik."), "Sprawdź dzielniki od 2 do pierwiastka z liczby.", "Jeśli znajdziesz dodatkowy dzielnik, liczba jest złożona.", "Pamiętaj o szczególnym przypadku liczby 1."),
                                lessonWithExamples("l5-factorization-nwd-nww", "Rozkład na czynniki pierwsze, NWD i NWW", "Rozkładamy liczby na iloczyn liczb pierwszych, a potem wybieramy wspólne lub wszystkie czynniki.", List.of("24 = 2·2·2·3 = 2³·3.", "NWD(18, 24): 18=2·3², 24=2³·3 → wspólne 2·3=6.", "NWW(6, 8): 6=2·3, 8=2³ → bierzemy 2³·3=24."), "Dziel liczbę kolejno przez najmniejsze liczby pierwsze.", "Dla NWD wybierz wspólne czynniki z mniejszymi wykładnikami.", "Dla NWW wybierz wszystkie czynniki z większymi wykładnikami.")
                        ),
                        List.of(
                                task("e5-prop-1", "Podaj najmniejszą dodatnią wielokrotność wspólną liczb 6 i 8.", Set.of("24"), "Wypisz wielokrotności obu liczb.", "NWW(6, 8) = 24."),
                                task("e5-prop-2", "Ile dodatnich dzielników ma liczba 18?", Set.of("6"), "Wypisz: 1, 2, 3, 6, 9, 18.", "Liczba 18 ma 6 dodatnich dzielników."),
                                task("e5-prop-3", "Czy 4 572 dzieli się przez 3?", Set.of("tak"), "Dodaj cyfry tej liczby.", "4+5+7+2=18, więc liczba dzieli się przez 3."),
                                task("e5-prop-4", "Czy 91 jest liczbą pierwszą?", Set.of("nie"), "Sprawdź dzielenie przez 7.", "91 = 7 · 13, więc jest liczbą złożoną."),
                                task("e5-prop-5", "Rozłóż 36 na czynniki pierwsze. Zapisz jako iloczyn.", Set.of("2·2·3·3", "2*2*3*3", "2^2·3^2", "2^2*3^2"), "Dziel kolejno przez 2 i 3.", "36 = 2 · 2 · 3 · 3."),
                                task("e5-prop-6", "Oblicz NWD(20, 30).", Set.of("10"), "Wypisz wspólne dzielniki.", "Największy wspólny dzielnik to 10."),
                                task("e5-prop-7", "Oblicz NWW(9, 12).", Set.of("36"), "Szukaj pierwszej wspólnej wielokrotności.", "Najmniejsza wspólna wielokrotność to 36."),
                                task("e5-prop-8", "Jaka najmniejsza liczba jest podzielna jednocześnie przez 4, 5 i 6?", Set.of("60"), "Oblicz NWW tych liczb.", "NWW(4, 5, 6) = 60.")
                        )
                ),
                new TopicContent(
                        "g5-common-fractions", 5, "Ułamki zwykłe",
                        "Liczby mieszane, skracanie i rozszerzanie oraz wszystkie podstawowe działania na ułamkach.",
                        List.of(
                                lessonWithExamples("l5-mixed-fractions", "Ułamki niewłaściwe i liczby mieszane", "Każdą liczbę mieszaną można zamienić na ułamek niewłaściwy i odwrotnie.", List.of("2 1/3 = (2·3+1)/3 = 7/3.", "11/4: 11 : 4 = 2 reszty 3 → 2 3/4.", "3 5/6 = (18+5)/6 = 23/6."), "Pomnóż część całkowitą przez mianownik.", "Dodaj licznik i zachowaj mianownik.", "Przy zamianie odwrotnej wykonaj dzielenie z resztą."),
                                lessonWithExamples("l5-fraction-quotient-line", "Ułamek jako iloraz i punkt na osi", "Kreska ułamkowa oznacza dzielenie, a położenie ułamka na osi zależy od podziału jednostki.", List.of("3/4 = 3 : 4 = 0,75.", "Na osi między 0 i 1 dzielimy odcinek na 5 części; drugi punkt to 2/5.", "7/4 = 1 3/4, więc leży między 1 i 2."), "Odczytaj licznik jako dzielną, a mianownik jako dzielnik.", "Podziel jednostkę osi zgodnie z mianownikiem.", "Odlicz tyle części, ile wskazuje licznik."),
                                lessonWithExamples("l5-simplify-expand", "Skracanie i rozszerzanie ułamków", "Wartość ułamka nie zmienia się, gdy licznik i mianownik pomnożymy albo podzielimy przez tę samą liczbę.", List.of("12/18 : 6 = 2/3.", "3/5 · 4/4 = 12/20.", "15/25 : 5 = 3/5; dalej skrócić już nie można."), "Znajdź wspólny dzielnik licznika i mianownika.", "Podziel oba przez tę samą liczbę.", "Sprawdź, czy wynik jest nieskracalny."),
                                lessonWithExamples("l5-compare-fractions", "Porównywanie ułamków", "Ułamki sprowadzamy do wspólnego mianownika albo porównujemy je przez mnożenie na krzyż.", List.of("3/4 i 5/8: 3/4=6/8 → 6/8>5/8.", "2/3 i 3/5: 2·5=10, 3·3=9 → 2/3>3/5.", "1 2/7 < 1 5/7, bo części całkowite są równe, a 2<5."), "Porównaj najpierw części całkowite.", "Znajdź wspólny mianownik lub pomnóż na krzyż.", "Wstaw znak i sprawdź sens wyniku."),
                                lessonWithExamples("l5-add-sub-fractions", "Dodawanie i odejmowanie ułamków", "Przed dodawaniem lub odejmowaniem ułamki muszą mieć wspólny mianownik.", List.of("2/3 + 1/6 = 4/6 + 1/6 = 5/6.", "7/8 - 1/4 = 7/8 - 2/8 = 5/8.", "2 1/5 + 1 3/5 = 3 4/5."), "Znajdź najmniejszy wspólny mianownik.", "Rozszerz ułamki i wykonaj działanie na licznikach.", "Skróć wynik lub wyłącz całości."),
                                lessonWithExamples("l5-mul-div-fractions", "Mnożenie i dzielenie ułamków", "Przy mnożeniu mnożymy liczniki i mianowniki, a dzielenie zamieniamy na mnożenie przez odwrotność.", List.of("2/3 · 9/10 = 18/30 = 3/5.", "3/4 : 2/5 = 3/4 · 5/2 = 15/8 = 1 7/8.", "2 1/2 · 4 = 5/2 · 4/1 = 10."), "Zamień liczby mieszane na ułamki niewłaściwe.", "Przy dzieleniu odwróć drugi ułamek.", "Skracaj przed mnożeniem, a wynik uporządkuj.")
                        ),
                        List.of(
                                task("e5-frac-1", "Zamień 3 2/5 na ułamek niewłaściwy.", Set.of("17/5"), "Oblicz 3 · 5 + 2.", "3 2/5 = 17/5."),
                                task("e5-frac-2", "Zamień 14/3 na liczbę mieszaną.", Set.of("4 2/3", "4i2/3"), "Wykonaj 14 : 3 z resztą.", "14/3 = 4 2/3."),
                                task("e5-frac-3", "Skróć ułamek 24/36.", Set.of("2/3"), "Podziel licznik i mianownik przez 12.", "24/36 = 2/3."),
                                task("e5-frac-4", "Który ułamek jest większy: 5/6 czy 7/9?", Set.of("5/6"), "Sprowadź do mianownika 18.", "5/6=15/18, a 7/9=14/18, więc większy jest 5/6."),
                                task("e5-frac-5", "2/5 + 3/10 = ?", Set.of("7/10"), "2/5 rozszerz do 4/10.", "4/10 + 3/10 = 7/10."),
                                task("e5-frac-6", "5/6 - 1/4 = ?", Set.of("7/12"), "Wspólny mianownik to 12.", "10/12 - 3/12 = 7/12."),
                                task("e5-frac-7", "3/7 · 14/9 = ?", Set.of("2/3"), "Skróć 14 z 7 oraz 3 z 9.", "3/7 · 14/9 = 2/3."),
                                task("e5-frac-8", "4/5 : 2/3 = ?", Set.of("6/5", "1 1/5", "1i1/5"), "Pomnóż przez 3/2.", "4/5 · 3/2 = 12/10 = 6/5 = 1 1/5.")
                        )
                ),
                new TopicContent(
                        "g5-plane-figures", 5, "Figury na płaszczyźnie",
                        "Proste, kąty, trójkąty, czworokąty, wielokąty oraz oś symetrii.",
                        List.of(
                                lessonWithExamples("l5-lines-angles", "Proste, półproste, odcinki i kąty", "Rozpoznajemy położenie prostych i mierzymy kąty kątomierzem.", List.of("Proste przecinające się pod kątem 90° są prostopadłe.", "Kąt 38° jest ostry, 90° prosty, a 125° rozwarty.", "Kąty przyległe 65° i x tworzą 180° → x=115°."), "Rozpoznaj ramiona i wierzchołek kąta.", "Przyłóż środek kątomierza do wierzchołka.", "Odczytaj właściwą skalę i sklasyfikuj kąt."),
                                lessonWithExamples("l5-triangles", "Trójkąty i suma kątów", "Trójkąty klasyfikujemy według boków i kątów, a suma ich kątów wynosi 180°.", List.of("Kąty 50° i 60° → trzeci: 180°-110°=70°.", "Boki 5, 5, 8 tworzą trójkąt równoramienny.", "Kąty 30°, 60°, 90° tworzą trójkąt prostokątny."), "Sprawdź długości boków i miary kątów.", "Użyj sumy 180° do obliczenia brakującego kąta.", "Nadaj trójkątowi właściwą nazwę."),
                                lessonWithExamples("l5-quadrilaterals", "Prostokąty, równoległoboki, romby i trapezy", "Czworokąty rozpoznajemy po bokach równoległych, równych bokach i kątach.", List.of("Prostokąt ma cztery kąty proste i dwie pary boków równoległych.", "Romb ma cztery równe boki, ale nie musi mieć kątów prostych.", "Trapez ma co najmniej jedną parę boków równoległych."), "Policz pary boków równoległych.", "Sprawdź równość boków i kąty proste.", "Wybierz najbardziej dokładną nazwę figury."),
                                lessonWithExamples("l5-polygons", "Wielokąty i obwody", "Obwód wielokąta to suma długości wszystkich jego boków.", List.of("Pięciokąt foremny o boku 4 cm: obwód 5·4=20 cm.", "Trójkąt o bokach 6, 7, 9 cm: obwód 22 cm.", "Prostokąt 8 cm × 3 cm: obwód 2·8+2·3=22 cm."), "Wypisz długości wszystkich boków.", "Zastosuj skrócony wzór dla figur foremnych lub prostokątów.", "Dodaj jednostkę długości."),
                                lessonWithExamples("l5-angle-sums", "Kąty w figurach", "Znane własności kątów pozwalają obliczać brakujące miary bez rysowania ich na nowo.", List.of("Kąty w trójkącie: 72°+48°+x=180° → x=60°.", "Kąty przy jednej prostej: 137°+x=180° → x=43°.", "Pełny obrót: 110°+95°+x=360° → x=155°."), "Rozpoznaj, jaką sumę tworzą kąty.", "Dodaj znane miary.", "Odejmij ich sumę od 180° albo 360°."),
                                lessonWithExamples("l5-symmetry", "Oś symetrii", "Oś symetrii dzieli figurę na dwie części, które po złożeniu dokładnie się pokrywają.", List.of("Kwadrat ma 4 osie symetrii.", "Prostokąt niebędący kwadratem ma 2 osie symetrii.", "Trójkąt równoboczny ma 3 osie symetrii."), "Wyobraź sobie złożenie figury wzdłuż prostej.", "Sprawdź, czy odpowiadające punkty się pokryją.", "Policz wszystkie różne osie." )
                        ),
                        List.of(
                                task("e5-geo-1", "Jak nazywa się kąt o mierze 45°?", Set.of("ostry", "kątostry"), "Jest mniejszy niż 90°.", "To kąt ostry."),
                                task("e5-geo-2", "Kąt przyległy do kąta 128° ma ile stopni?", Set.of("52", "52°"), "Kąty przyległe dają 180°.", "180° - 128° = 52°."),
                                task("e5-geo-3", "W trójkącie dwa kąty mają 35° i 75°. Oblicz trzeci.", Set.of("70", "70°"), "Suma kątów trójkąta to 180°.", "180° - 35° - 75° = 70°."),
                                task("e5-geo-4", "Jak nazywa się trójkąt o bokach 6 cm, 6 cm i 4 cm?", Set.of("równoramienny", "trojkatrownoramienny", "trójkątrównoramienny"), "Dwa boki są równe.", "To trójkąt równoramienny."),
                                task("e5-geo-5", "Oblicz obwód prostokąta 9 cm × 4 cm.", Set.of("26", "26cm"), "Użyj 2a + 2b.", "2·9 + 2·4 = 26 cm."),
                                task("e5-geo-6", "Ile par boków równoległych ma równoległobok?", Set.of("2", "dwie"), "Spójrz na boki przeciwległe.", "Równoległobok ma 2 pary boków równoległych."),
                                task("e5-geo-7", "Ile osi symetrii ma kwadrat?", Set.of("4", "cztery"), "Dwie przechodzą przez środki boków, dwie po przekątnych.", "Kwadrat ma 4 osie symetrii."),
                                task("e5-geo-8", "Oblicz obwód sześciokąta foremnego o boku 5 cm.", Set.of("30", "30cm"), "Pomnóż długość boku przez 6.", "6 · 5 cm = 30 cm.")
                        )
                ),
                new TopicContent(
                        "g5-decimal-fractions", 5, "Ułamki dziesiętne",
                        "Zapisywanie, porównywanie, szacowanie i wykonywanie działań na ułamkach dziesiętnych.",
                        List.of(
                                lessonWithExamples("l5-decimal-notation-compare", "Zapisywanie i porównywanie ułamków dziesiętnych", "Przecinek oddziela część całkowitą, a zera na końcu nie zmieniają wartości liczby.", List.of("37/100 = 0,37.", "4,8 = 4,80 > 4,08.", "0,405 < 0,45, bo 0,405 < 0,450."), "Porównaj części całkowite.", "Dopisz zera, aby wyrównać liczbę miejsc.", "Porównuj cyfry po przecinku od lewej."),
                                lessonWithExamples("l5-decimal-units", "Różne sposoby zapisu długości i masy", "Ułamki dziesiętne wygodnie opisują części metra, kilograma i innych jednostek.", List.of("2 m 35 cm = 2,35 m.", "1,7 kg = 1 kg 700 g.", "450 cm = 4,5 m."), "Zapisz zależność między jednostkami.", "Zamień mniejszą jednostkę na część większej.", "Ustaw przecinek w odpowiednim miejscu."),
                                lessonWithExamples("l5-decimal-add-sub", "Dodawanie i odejmowanie ułamków dziesiętnych", "Przecinki ustawiamy w jednej kolumnie, a brakujące miejsca uzupełniamy zerami.", List.of("12,45 + 3,7 = 12,45 + 3,70 = 16,15.", "20 - 6,38 = 20,00 - 6,38 = 13,62.", "4,006 + 0,94 = 4,006 + 0,940 = 4,946."), "Ustaw przecinki jeden pod drugim.", "Dopisz potrzebne zera.", "Wykonaj działanie kolumnami i przepisz przecinek."),
                                lessonWithExamples("l5-decimal-powers-ten", "Mnożenie i dzielenie przez 10, 100 i 1000", "Przesuwamy przecinek o tyle miejsc, ile zer ma liczba 10, 100 lub 1000.", List.of("3,47 · 10 = 34,7.", "58,2 : 100 = 0,582.", "0,009 · 1000 = 9."), "Ustal kierunek przesunięcia przecinka.", "Policz zera w mnożniku lub dzielniku.", "Uzupełnij brakujące miejsca zerami."),
                                lessonWithExamples("l5-decimal-multiplication", "Mnożenie ułamków dziesiętnych", "Mnożymy jak liczby naturalne, a potem wstawiamy przecinek zgodnie z liczbą miejsc dziesiętnych.", List.of("2,4 · 3 = 7,2.", "1,25 · 4 = 5,00 = 5.", "0,6 · 0,7: 6·7=42 i dwa miejsca po przecinku → 0,42."), "Na chwilę pomiń przecinki.", "Pomnóż liczby naturalne.", "Policz wszystkie miejsca po przecinku i wstaw przecinek w wyniku."),
                                lessonWithExamples("l5-decimal-division-estimation", "Dzielenie i szacowanie wyników", "Przy dzieleniu przez liczbę naturalną dzielimy kolumnami, a szacowanie pomaga ocenić wynik.", List.of("8,4 : 4 = 2,1.", "12,6 : 3 = 4,2.", "19,8 · 3 ≈ 20 · 3 = 60; dokładnie 59,4, więc wynik jest rozsądny."), "Najpierw oszacuj spodziewany wynik.", "W dzieleniu ustaw przecinek wyniku nad przecinkiem dzielnej.", "Porównaj dokładny wynik z oszacowaniem." )
                        ),
                        List.of(
                                task("e5-dec-1", "Zapisz 7/100 jako ułamek dziesiętny.", Set.of("0.07"), "Setne zajmują drugie miejsce po przecinku.", "7/100 = 0,07."),
                                task("e5-dec-2", "Która liczba jest większa: 3,09 czy 3,9?", Set.of("3.9"), "Zapisz 3,9 jako 3,90.", "3,9 jest większe."),
                                task("e5-dec-3", "2 m 8 cm to ile metrów?", Set.of("2.08", "2.08m"), "8 cm = 0,08 m.", "2 m 8 cm = 2,08 m."),
                                task("e5-dec-4", "14,75 + 6,8 = ?", Set.of("21.55"), "Dopisz zero: 6,80.", "14,75 + 6,80 = 21,55."),
                                task("e5-dec-5", "30 - 12,46 = ?", Set.of("17.54"), "Zapisz 30 jako 30,00.", "30,00 - 12,46 = 17,54."),
                                task("e5-dec-6", "0,375 · 100 = ?", Set.of("37.5"), "Przesuń przecinek o dwa miejsca w prawo.", "0,375 · 100 = 37,5."),
                                task("e5-dec-7", "2,5 · 1,2 = ?", Set.of("3", "3.0"), "Pomnóż 25 · 12 i wstaw dwa miejsca po przecinku.", "2,5 · 1,2 = 3."),
                                task("e5-dec-8", "18,9 : 7 = ?", Set.of("2.7"), "189 : 7 = 27, potem uwzględnij przecinek.", "18,9 : 7 = 2,7.")
                        )
                ),
                new TopicContent(
                        "g5-areas", 5, "Pola figur",
                        "Jednostki pola oraz pola prostokątów, równoległoboków, rombów, trójkątów i trapezów.",
                        List.of(
                                lessonWithExamples("l5-area-units", "Jednostki pola", "Jednostki pola zmieniają się kwadratowo, dlatego przelicznik długości podnosimy do kwadratu.", List.of("1 m² = 100 dm², bo 1 m = 10 dm i 10²=100.", "3 m² = 30 000 cm².", "2 500 cm² = 25 dm²."), "Zapisz przelicznik jednostek długości.", "Podnieś go do kwadratu.", "Pomnóż lub podziel wartość pola."),
                                lessonWithExamples("l5-rectangle-square-area", "Pole prostokąta i kwadratu", "Pole prostokąta to a·b, a pole kwadratu to a².", List.of("Prostokąt 8 cm × 5 cm: P=8·5=40 cm².", "Kwadrat o boku 7 m: P=7²=49 m².", "Prostokąt ma pole 54 cm² i bok 6 cm → drugi bok 54:6=9 cm."), "Ujednolić jednostki długości.", "Wybierz P=a·b albo P=a².", "Zapisz jednostkę kwadratową."),
                                lessonWithExamples("l5-parallelogram-rhombus-area", "Pole równoległoboku i rombu", "Pole równoległoboku obliczamy jako bok razy wysokość opuszczoną na ten bok.", List.of("Równoległobok: a=9 cm, h=4 cm → P=36 cm².", "Romb: bok 6 m, wysokość 5 m → P=30 m².", "Pole 48 cm² i podstawa 8 cm → wysokość 48:8=6 cm."), "Wybierz podstawę i odpowiadającą jej wysokość.", "Pomnóż a·h.", "Nie używaj ukośnego boku zamiast wysokości."),
                                lessonWithExamples("l5-triangle-trapezoid-area", "Pole trójkąta i trapezu", "Pole trójkąta to połowa iloczynu podstawy i wysokości, a trapezu — połowa iloczynu sumy podstaw i wysokości.", List.of("Trójkąt: a=10 cm, h=6 cm → P=10·6:2=30 cm².", "Trapez: a=8, b=4, h=5 → P=(8+4)·5:2=30 cm².", "Trójkąt ma P=24 cm² i a=8 cm → h=2P:a=48:8=6 cm."), "Odczytaj podstawę lub obie podstawy i wysokość.", "Podstaw do właściwego wzoru.", "Najpierw uprość mnożenie i dzielenie przez 2."),
                                lessonWithExamples("l5-composite-areas", "Pola wielokątów i figur złożonych", "Figurę złożoną dzielimy na prostsze części albo odejmujemy wycięty fragment.", List.of("Kształt z prostokątów o polach 24 cm² i 15 cm² → razem 39 cm².", "Kwadrat 10×10 z wyciętym prostokątem 3×4 → 100-12=88 cm².", "Prostokąt 12×6 podzielony na dwa trójkąty przekątną → każdy ma 36 cm²."), "Narysuj linie pomocnicze.", "Oblicz pola prostych części.", "Dodaj części lub odejmij otwór i sprawdź jednostki." )
                        ),
                        List.of(
                                task("e5-area-1", "2 m² to ile dm²?", Set.of("200", "200dm2", "200dm²"), "1 m² = 100 dm².", "2 m² = 200 dm²."),
                                task("e5-area-2", "Pole prostokąta 12 cm × 7 cm wynosi?", Set.of("84", "84cm2", "84cm²"), "Pomnóż długości boków.", "12 · 7 = 84 cm²."),
                                task("e5-area-3", "Pole kwadratu o boku 9 m wynosi?", Set.of("81", "81m2", "81m²"), "Oblicz 9².", "9² = 81 m²."),
                                task("e5-area-4", "Pole równoległoboku o podstawie 11 cm i wysokości 5 cm wynosi?", Set.of("55", "55cm2", "55cm²"), "Użyj P=a·h.", "11 · 5 = 55 cm²."),
                                task("e5-area-5", "Pole trójkąta o podstawie 14 cm i wysokości 8 cm wynosi?", Set.of("56", "56cm2", "56cm²"), "Iloczyn podziel przez 2.", "14 · 8 : 2 = 56 cm²."),
                                task("e5-area-6", "Pole trapezu o podstawach 6 cm i 10 cm oraz wysokości 4 cm wynosi?", Set.of("32", "32cm2", "32cm²"), "Dodaj podstawy, pomnóż przez wysokość i podziel przez 2.", "(6+10)·4:2 = 32 cm²."),
                                task("e5-area-7", "Prostokąt ma pole 72 cm² i bok 8 cm. Oblicz drugi bok.", Set.of("9", "9cm"), "Podziel pole przez znany bok.", "72 : 8 = 9 cm."),
                                task("e5-area-8", "Kwadrat 8 cm × 8 cm ma wycięty prostokąt 2 cm × 5 cm. Jakie pole zostało?", Set.of("54", "54cm2", "54cm²"), "Odejmij pole wycięcia od pola kwadratu.", "64 - 10 = 54 cm².")
                        )
                ),
                new TopicContent(
                        "g5-integers", 5, "Liczby całkowite",
                        "Liczby ujemne na osi, porównywanie oraz podstawowe działania na liczbach całkowitych.",
                        List.of(
                                lessonWithExamples("l5-negative-number-line", "Liczby ujemne i oś liczbowa", "Liczby ujemne leżą na lewo od zera, a liczby przeciwne mają taką samą odległość od zera.", List.of("Liczbą przeciwną do 7 jest -7.", "Odległość -5 od zera wynosi 5.", "Temperatura spadła z 2°C o 6°C → 2-6=-4°C."), "Znajdź zero i kierunek wzrostu osi.", "Liczby ujemne zaznaczaj po lewej stronie.", "Odległość zapisuj jako liczbę nieujemną."),
                                lessonWithExamples("l5-compare-integers", "Porównywanie liczb całkowitych", "Na osi większa jest liczba leżąca bardziej na prawo.", List.of("-3 > -8, bo -3 leży bliżej zera.", "0 > -12.", "-15 < 4."), "Wyobraź sobie położenie liczb na osi.", "Każda liczba dodatnia jest większa od ujemnej.", "Wśród ujemnych większa jest ta bliższa zeru."),
                                lessonWithExamples("l5-add-sub-integers", "Dodawanie i odejmowanie liczb całkowitych", "Dodawanie liczby ujemnej oznacza ruch w lewo, a odejmowanie ujemnej — ruch w prawo.", List.of("-4 + 7 = 3.", "5 + (-9) = -4.", "-3 - (-8) = -3 + 8 = 5."), "Zamień odejmowanie na dodawanie liczby przeciwnej.", "Przy różnych znakach odejmij wartości bezwzględne.", "Zachowaj znak liczby o większej wartości bezwzględnej."),
                                lessonWithExamples("l5-mul-div-integers", "Mnożenie i dzielenie liczb całkowitych", "Jednakowe znaki dają wynik dodatni, a różne znaki — ujemny.", List.of("(-4)·6 = -24.", "(-5)·(-3) = 15.", "42:(-7) = -6."), "Ustal znak wyniku.", "Wykonaj działanie na wartościach bezwzględnych.", "Połącz znak z obliczoną wartością." )
                        ),
                        List.of(
                                task("e5-int-1", "Podaj liczbę przeciwną do -12.", Set.of("12"), "Liczby przeciwne mają różne znaki.", "Liczbą przeciwną jest 12."),
                                task("e5-int-2", "Która liczba jest większa: -6 czy -2?", Set.of("-2"), "Większa leży bliżej zera.", "-2 > -6."),
                                task("e5-int-3", "-7 + 10 = ?", Set.of("3"), "Przesuń się o 10 w prawo.", "-7 + 10 = 3."),
                                task("e5-int-4", "4 + (-11) = ?", Set.of("-7"), "To samo co 4 - 11.", "4 + (-11) = -7."),
                                task("e5-int-5", "-5 - 8 = ?", Set.of("-13"), "Od -5 idź o 8 w lewo.", "-5 - 8 = -13."),
                                task("e5-int-6", "-9 - (-4) = ?", Set.of("-5"), "Odejmowanie liczby ujemnej zamień na dodawanie.", "-9 + 4 = -5."),
                                task("e5-int-7", "(-6) · (-7) = ?", Set.of("42"), "Dwa minusy dają plus.", "(-6) · (-7) = 42."),
                                task("e5-int-8", "56 : (-8) = ?", Set.of("-7"), "Różne znaki dają wynik ujemny.", "56 : (-8) = -7.")
                        )
                ),
                new TopicContent(
                        "g5-volume", 5, "Objętość figur",
                        "Jednostki objętości, objętość prostopadłościanu i sześcianu oraz litry i mililitry.",
                        List.of(
                                lessonWithExamples("l5-volume-units", "Jednostki objętości", "Objętość mierzymy sześcianami jednostkowymi; przelicznik długości podnosimy do trzeciej potęgi.", List.of("1 dm³ = 1000 cm³, bo 10³=1000.", "3 dm³ = 3000 cm³.", "5000 cm³ = 5 dm³."), "Zapisz przelicznik jednostek długości.", "Podnieś go do trzeciej potęgi.", "Pomnóż lub podziel objętość."),
                                lessonWithExamples("l5-cuboid-volume", "Objętość prostopadłościanu", "Objętość prostopadłościanu obliczamy jako długość razy szerokość razy wysokość.", List.of("4 cm × 3 cm × 5 cm → V=4·3·5=60 cm³.", "Podstawa ma 20 cm², wysokość 6 cm → V=20·6=120 cm³.", "V=96 cm³, boki podstawy 4 i 6 cm → wysokość 96:(4·6)=4 cm."), "Ujednolić jednostki wszystkich krawędzi.", "Pomnóż trzy wymiary albo pole podstawy przez wysokość.", "Dopisz jednostkę sześcienną."),
                                lessonWithExamples("l5-cube-volume", "Objętość sześcianu", "W sześcianie wszystkie krawędzie są równe, dlatego V=a³.", List.of("a=4 cm → V=4³=64 cm³.", "a=10 dm → V=1000 dm³.", "Sześcian z 27 kostek jednostkowych ma krawędź 3 i objętość 27."), "Odczytaj długość jednej krawędzi.", "Pomnóż ją trzy razy przez siebie.", "Sprawdź jednostkę sześcienną."),
                                lessonWithExamples("l5-liters", "Litry i mililitry", "Jeden litr odpowiada jednemu decymetrowi sześciennemu, a mililitr — centymetrowi sześciennemu.", List.of("2 l = 2 dm³.", "750 ml = 750 cm³ = 0,75 l.", "Akwarium 5 dm × 4 dm × 3 dm ma 60 dm³, czyli 60 l."), "Zapamiętaj 1 l = 1 dm³ i 1 ml = 1 cm³.", "Najpierw oblicz objętość w odpowiedniej jednostce.", "Zamień wynik na litry lub mililitry." )
                        ),
                        List.of(
                                task("e5-vol-1", "2 dm³ to ile cm³?", Set.of("2000", "2000cm3", "2000cm³"), "1 dm³ = 1000 cm³.", "2 dm³ = 2000 cm³."),
                                task("e5-vol-2", "Objętość prostopadłościanu 6 cm × 4 cm × 3 cm wynosi?", Set.of("72", "72cm3", "72cm³"), "Pomnóż trzy wymiary.", "6 · 4 · 3 = 72 cm³."),
                                task("e5-vol-3", "Objętość sześcianu o krawędzi 5 cm wynosi?", Set.of("125", "125cm3", "125cm³"), "Oblicz 5³.", "5³ = 125 cm³."),
                                task("e5-vol-4", "Prostopadłościan ma pole podstawy 18 cm² i wysokość 7 cm. Oblicz objętość.", Set.of("126", "126cm3", "126cm³"), "Pomnóż pole podstawy przez wysokość.", "18 · 7 = 126 cm³."),
                                task("e5-vol-5", "3 litry to ile dm³?", Set.of("3", "3dm3", "3dm³"), "1 l = 1 dm³.", "3 l = 3 dm³."),
                                task("e5-vol-6", "1500 ml to ile litrów?", Set.of("1.5", "1.5l"), "1000 ml = 1 l.", "1500 ml = 1,5 l."),
                                task("e5-vol-7", "Akwarium 5 dm × 2 dm × 4 dm mieści ile litrów?", Set.of("40", "40l"), "Wynik w dm³ jest równy liczbie litrów.", "5 · 2 · 4 = 40 dm³ = 40 l."),
                                task("e5-vol-8", "Objętość prostopadłościanu to 120 cm³, a podstawa ma 24 cm². Oblicz wysokość.", Set.of("5", "5cm"), "Podziel objętość przez pole podstawy.", "120 : 24 = 5 cm.")
                        )
                )
        );
    }

    private List<TopicContent> createGradeSixTopics() {
        return List.of(
                gradeSixNumbersAndFractions(),
                gradeSixPlaneFigures(),
                gradeSixEverydayNumbers(),
                gradeSixSpeedDistanceTime(),
                gradeSixPolygonAreas(),
                gradeSixPercentages(),
                gradeSixSignedNumbers(),
                gradeSixExpressionsAndEquations(),
                gradeSixSolids()
        );
    }

    private TopicContent gradeSixNumbersAndFractions() {
        return new TopicContent(
                "g6-numbers-fractions", 6, "Liczby naturalne i ułamki",
                "Rachunki pamięciowe i pisemne, potęgi, ułamki zwykłe i dziesiętne oraz rozwinięcia dziesiętne.",
                List.of(
                        lessonWithExamples("l6-mental-calculations", "Rachunki pamięciowe i potęgi", "Wykorzystujemy prawa działań, wygodne grupowanie oraz zapis potęgowy.", List.of("48·25 = 12·(4·25) = 12·100 = 1200.", "2⁵ = 2·2·2·2·2 = 32.", "720:18 = 720:(2·9) = 360:9 = 40."), "Rozłóż liczby na wygodne czynniki.", "Zachowaj poprawną kolejność działań.", "Sprawdź wynik za pomocą szacowania lub działania odwrotnego."),
                        lessonWithExamples("l6-decimal-written", "Działania pisemne na ułamkach dziesiętnych", "Przy dodawaniu i odejmowaniu wyrównujemy przecinki, a w mnożeniu liczymy miejsca dziesiętne.", List.of("14,75+8,6 = 14,75+8,60 = 23,35.", "30-12,48 = 30,00-12,48 = 17,52.", "2,4·1,5: 24·15=360 i dwa miejsca po przecinku → 3,60=3,6."), "Ustaw przecinki i uzupełnij brakujące zera.", "Wykonaj działanie jak na liczbach naturalnych.", "Wstaw przecinek i sprawdź rząd wielkości wyniku."),
                        lessonWithExamples("l6-common-fraction-operations", "Działania na ułamkach zwykłych", "Ułamki dodajemy po sprowadzeniu do wspólnego mianownika, mnożymy wprost, a dzielenie zamieniamy na mnożenie przez odwrotność.", List.of("3/4+5/6 = 9/12+10/12 = 19/12 = 1 7/12.", "7/8-1/3 = 21/24-8/24 = 13/24.", "2/5:3/10 = 2/5·10/3 = 4/3 = 1 1/3."), "Zamień liczby mieszane na ułamki niewłaściwe.", "Wybierz regułę odpowiednią dla działania.", "Skróć wynik i w razie potrzeby wyłącz całości."),
                        lessonWithExamples("l6-decimal-expansions", "Ułamki zwykłe i rozwinięcia dziesiętne", "Ułamek zwykły zamieniamy na dziesiętny przez dzielenie licznika przez mianownik; rozwinięcie może być skończone albo okresowe.", List.of("3/8 = 3:8 = 0,375 — rozwinięcie skończone.", "1/3 = 0,(3), bo cyfra 3 powtarza się bez końca.", "7/12 = 0,58(3): po cyfrach 58 powtarza się 3."), "Wykonaj dzielenie pisemne licznika przez mianownik.", "Obserwuj, czy reszta staje się zerem lub zaczyna się powtarzać.", "Zapisz okres w nawiasie i sprawdź przybliżenie." )
                ),
                List.of(
                        task("e6-num-1", "Oblicz 36 · 25.", Set.of("900"), "Cztery razy 25 daje 100.", "36·25 = 9·100 = 900."),
                        task("e6-num-2", "Oblicz 3⁴.", Set.of("81"), "Pomnóż cztery trójki.", "3⁴ = 81."),
                        task("e6-num-3", "12,45 + 7,8 = ?", Set.of("20.25"), "Zapisz 7,8 jako 7,80.", "12,45+7,80 = 20,25."),
                        task("e6-num-4", "5,6 · 0,4 = ?", Set.of("2.24"), "Najpierw oblicz 56·4.", "56·4=224, a po wstawieniu dwóch miejsc otrzymujemy 2,24."),
                        task("e6-num-5", "2/3 + 5/12 = ?", Set.of("13/12", "1 1/12", "1i1/12"), "Wspólny mianownik to 12.", "8/12+5/12=13/12=1 1/12."),
                        task("e6-num-6", "7/9 · 3/14 = ?", Set.of("1/6"), "Skróć 7 z 14 oraz 3 z 9.", "7/9·3/14 = 1/6."),
                        task("e6-num-7", "5/6 : 10/9 = ?", Set.of("3/4"), "Pomnóż przez odwrotność 9/10.", "5/6·9/10 = 3/4."),
                        task("e6-num-8", "Zapisz 2/3 jako rozwinięcie okresowe.", Set.of("0.(6)", "0,（6）", "0,(6)"), "Wykonaj 2:3.", "2/3 = 0,(6).")
                )
        );
    }

    private TopicContent gradeSixPlaneFigures() {
        return new TopicContent(
                "g6-plane-figures", 6, "Figury na płaszczyźnie",
                "Proste i odcinki, okręgi i koła, trójkąty, czworokąty, wielokąty oraz kąty w figurach.",
                List.of(
                        lessonWithExamples("l6-lines-circles", "Proste, odcinki, okręgi i koła", "Rozpoznajemy wzajemne położenie prostych oraz elementy okręgu i koła.", List.of("Proste a i b przecinają się pod kątem 90° → a ⟂ b.", "Okrąg ma promień 4 cm → średnica d=2r=8 cm.", "Koło obejmuje okrąg i całe jego wnętrze, a okrąg jest tylko brzegiem."), "Sprawdź liczbę punktów wspólnych prostych.", "W okręgu wskaż środek, promień, średnicę i cięciwę.", "Pamiętaj o zależności d=2r."),
                        lessonWithExamples("l6-triangles", "Trójkąty", "Warunek trójkąta i suma kątów pozwalają sprawdzić, czy figura istnieje i obliczyć brakujące dane.", List.of("Boki 4, 6, 9 tworzą trójkąt, bo 4+6>9.", "Kąty 42° i 68° → trzeci 180°-110°=70°.", "Trójkąt o bokach 7, 7, 10 jest równoramienny."), "Sprawdź, czy suma dwóch krótszych boków jest większa od trzeciego.", "Do obliczania kąta użyj sumy 180°.", "Sklasyfikuj trójkąt według boków i kątów."),
                        lessonWithExamples("l6-quadrilaterals-polygons", "Czworokąty i inne wielokąty", "Wielokąty opisujemy liczbą boków, przekątnymi, równoległością i miarami kątów.", List.of("Suma kątów czworokąta wynosi 360°.", "Pięciokąt ma 5 boków i 5 wierzchołków.", "Równoległobok ma dwie pary boków równoległych, a kąty przeciwległe są równe."), "Policz boki i wierzchołki.", "Rozpoznaj pary boków równoległych oraz równe boki.", "Wykorzystaj sumę kątów właściwą dla figury."),
                        lessonWithExamples("l6-angles-in-figures", "Kąty w trójkątach i czworokątach", "Korzystamy z sum kątów, kątów przyległych i własności figur.", List.of("Trójkąt równoramienny ma kąt przy wierzchołku 40° → każdy kąt przy podstawie (180°-40°):2=70°.", "W równoległoboku jeden kąt ma 65° → sąsiedni 115°, bo razem dają 180°.", "W czworokącie kąty 80°, 95°, 110° i x → x=360°-285°=75°."), "Nazwij figurę i zapisz jej własność.", "Ułóż równanie z sumy kątów.", "Oblicz niewiadomą i sprawdź sumę." )
                ),
                List.of(
                        task("e6-geo-1", "Promień okręgu ma 6 cm. Ile wynosi średnica?", Set.of("12", "12cm"), "Średnica to dwa promienie.", "d=2·6=12 cm."),
                        task("e6-geo-2", "Czy boki 3 cm, 4 cm i 8 cm mogą tworzyć trójkąt?", Set.of("nie"), "Dodaj dwa krótsze boki.", "3+4<8, więc taki trójkąt nie istnieje."),
                        task("e6-geo-3", "Dwa kąty trójkąta mają 48° i 77°. Oblicz trzeci.", Set.of("55", "55°"), "Odejmij ich sumę od 180°.", "180°-48°-77°=55°."),
                        task("e6-geo-4", "Ile wynosi suma kątów wewnętrznych czworokąta?", Set.of("360", "360°"), "Podziel go przekątną na dwa trójkąty.", "2·180°=360°."),
                        task("e6-geo-5", "Jak nazywa się czworokąt mający dwie pary boków równoległych?", Set.of("równoległobok", "rownoleglobok"), "Nazwa wynika z równoległości boków.", "To równoległobok."),
                        task("e6-geo-6", "W równoległoboku kąt ma 72°. Ile ma kąt sąsiedni?", Set.of("108", "108°"), "Kąty sąsiednie sumują się do 180°.", "180°-72°=108°."),
                        task("e6-geo-7", "Ile boków ma ośmiokąt?", Set.of("8", "osiem"), "Odpowiedź zawiera się w nazwie.", "Ośmiokąt ma 8 boków."),
                        task("e6-geo-8", "Trójkąt równoramienny ma kąt przy wierzchołku 50°. Ile ma każdy kąt przy podstawie?", Set.of("65", "65°"), "Pozostałe 130° podziel na dwa.", "(180°-50°):2=65°.")
                )
        );
    }

    private TopicContent gradeSixEverydayNumbers() {
        return new TopicContent(
                "g6-everyday-numbers", 6, "Liczby na co dzień",
                "Kalendarz i czas, jednostki, skala, zaokrąglanie, kalkulator oraz odczytywanie tabel i wykresów.",
                List.of(
                        lessonWithExamples("l6-calendar-time", "Kalendarz i czas", "Zadania z czasem rozwiązujemy przez zamianę na wspólną jednostkę i uważne uwzględnienie przekroczenia godziny lub doby.", List.of("Od 8:45 do 11:20: 15 min do 9:00 + 2 h + 20 min = 2 h 35 min.", "2 h 18 min = 138 min.", "Rok 2028 jest przestępny, bo dzieli się przez 4 i nie jest rokiem pełnych setek."), "Zapisz początek i koniec zdarzenia.", "Zamień czas na minuty albo licz etapami.", "Zamień wynik z powrotem na godziny i minuty."),
                        lessonWithExamples("l6-units-scale", "Jednostki długości, masy i skala", "Przed obliczeniami sprowadzamy wielkości do tych samych jednostek; skala mówi, ile razy zmniejszono rzeczywistość.", List.of("3,5 km = 3500 m.", "2 kg 75 g = 2075 g.", "Skala 1:50 000: 4 cm na mapie to 4·50 000 cm=2 km."), "Zapisz zależność między jednostkami.", "Pomnóż lub podziel przez właściwy przelicznik.", "W zadaniu ze skalą na końcu wybierz wygodną jednostkę rzeczywistą."),
                        lessonWithExamples("l6-rounding-calculator", "Zaokrąglanie liczb i kalkulator", "Zaokrąglanie daje wartość przybliżoną, a kalkulator wymaga zapisania poprawnego działania i oceny wyniku.", List.of("38 649 do tysięcy ≈ 39 000.", "7,846 do części setnych ≈ 7,85.", "199·51 szacujemy jako 200·50=10 000; dokładny wynik 10 149 jest rozsądny."), "Znajdź cyfrę na zaokrąglanym miejscu.", "Sprawdź cyfrę po prawej: 0–4 zostaw, 5–9 zwiększ.", "Przed użyciem kalkulatora oszacuj wynik."),
                        lessonWithExamples("l6-tables-charts", "Odczytywanie informacji, tabel i wykresów", "Najpierw rozpoznajemy tytuł, legendę, opisy osi i jednostki, a dopiero potem wykonujemy obliczenia.", List.of("Wykres pokazuje 12 uczniów w poniedziałek i 18 we wtorek → wzrost o 6.", "W tabeli ceny 3 zeszytów po 4,50 zł → razem 13,50 zł.", "Na wykresie 25 z 100 osób wybrało rower → jedna czwarta badanych."), "Przeczytaj tytuł, legendę i jednostki.", "Odczytaj dokładne wartości z właściwego wiersza lub osi.", "Porównaj, dodaj albo oblicz różnicę zgodnie z pytaniem." )
                ),
                List.of(
                        task("e6-life-1", "Ile minut trwa czas od 13:35 do 15:10?", Set.of("95", "95min"), "Do 14:00 jest 25 minut, potem 70 minut.", "Łącznie 95 minut."),
                        task("e6-life-2", "3 godziny i 25 minut to ile minut?", Set.of("205", "205min"), "3 godziny to 180 minut.", "180+25=205 minut."),
                        task("e6-life-3", "4,2 km to ile metrów?", Set.of("4200", "4200m"), "Pomnóż przez 1000.", "4,2 km=4200 m."),
                        task("e6-life-4", "2 kg 350 g to ile gramów?", Set.of("2350", "2350g"), "2 kg to 2000 g.", "2000+350=2350 g."),
                        task("e6-life-5", "W skali 1:100 000 odległość na mapie wynosi 3 cm. Ile to kilometrów?", Set.of("3", "3km"), "1 cm odpowiada 1 km.", "3 cm odpowiada 3 km."),
                        task("e6-life-6", "Zaokrąglij 56 499 do tysięcy.", Set.of("56000", "56 000"), "Cyfra setek to 4.", "Otrzymujemy 56 000."),
                        task("e6-life-7", "Zaokrąglij 8,376 do części setnych.", Set.of("8.38"), "Spójrz na cyfrę tysięcznych.", "Cyfra 6 podnosi setne: 8,38."),
                        task("e6-life-8", "Tabela podaje sprzedaż: 18, 24 i 31 sztuk. Ile sprzedano razem?", Set.of("73"), "Dodaj trzy wartości.", "18+24+31=73.")
                )
        );
    }

    private TopicContent gradeSixSpeedDistanceTime() {
        return new TopicContent(
                "g6-speed-distance-time", 6, "Prędkość, droga, czas",
                "Obliczanie drogi, prędkości i czasu, zamiana jednostek oraz zadania tekstowe o ruchu.",
                List.of(
                        lessonWithExamples("l6-distance", "Droga", "Drogę obliczamy, mnożąc prędkość przez czas: s=v·t.", List.of("Samochód jedzie 70 km/h przez 3 h → s=70·3=210 km.", "Rowerzysta jedzie 18 km/h przez 30 min=0,5 h → s=18·0,5=9 km.", "Piechur idzie 5 km/h przez 1 h 24 min=1,4 h → s=5·1,4=7 km."), "Zapisz prędkość i czas.", "Zamień czas na jednostkę zgodną z prędkością.", "Pomnóż v·t i dopisz jednostkę drogi."),
                        lessonWithExamples("l6-speed", "Prędkość", "Prędkość to droga podzielona przez czas: v=s:t.", List.of("150 km w 3 h → v=150:3=50 km/h.", "12 km w 40 min=2/3 h → v=12:(2/3)=18 km/h.", "400 m w 80 s → v=400:80=5 m/s."), "Odczytaj drogę i czas.", "Ujednolić ich jednostki.", "Podziel drogę przez czas i zapisz jednostkę prędkości."),
                        lessonWithExamples("l6-time", "Czas", "Czas ruchu obliczamy, dzieląc drogę przez prędkość: t=s:v.", List.of("240 km przy 80 km/h → t=240:80=3 h.", "15 km przy 20 km/h → t=0,75 h=45 min.", "900 m przy 3 m/s → t=900:3=300 s=5 min."), "Zapisz drogę i prędkość w zgodnych jednostkach.", "Podziel s:v.", "Zamień wynik dziesiętny na godziny i minuty, jeśli trzeba."),
                        lessonWithExamples("l6-motion-problems", "Zadania o ruchu", "W zadaniach wieloetapowych zapisujemy osobno dane każdego uczestnika lub etapu.", List.of("Dwa auta jadą naprzeciw siebie 60 i 80 km/h przez 2 h → zbliżą się o (60+80)·2=280 km.", "Rowerzysta jechał 2 h po 15 km/h i 1 h po 12 km/h → droga 30+12=42 km.", "Pociąg ma przejechać 300 km; po 2 h z prędkością 90 km/h zostało 300-180=120 km."), "Narysuj prosty schemat trasy.", "Oblicz drogę każdego etapu oddzielnie.", "Dodaj lub odejmij drogi zgodnie z kierunkiem ruchu." )
                ),
                List.of(
                        task("e6-motion-1", "Samochód jedzie 65 km/h przez 4 h. Jaką pokona drogę?", Set.of("260", "260km"), "Użyj s=v·t.", "65·4=260 km."),
                        task("e6-motion-2", "Rowerzysta jedzie 16 km/h przez 45 minut. Jaką pokona drogę?", Set.of("12", "12km"), "45 minut to 0,75 godziny.", "16·0,75=12 km."),
                        task("e6-motion-3", "Biegacz pokonał 24 km w 3 h. Jaka była jego prędkość?", Set.of("8", "8km/h", "8kmh"), "Użyj v=s:t.", "24:3=8 km/h."),
                        task("e6-motion-4", "Pojazd przejechał 180 km w 2,5 h. Oblicz prędkość.", Set.of("72", "72km/h", "72kmh"), "Podziel drogę przez czas.", "180:2,5=72 km/h."),
                        task("e6-motion-5", "Ile czasu trwa podróż 210 km z prędkością 70 km/h?", Set.of("3", "3h", "3godziny"), "Użyj t=s:v.", "210:70=3 h."),
                        task("e6-motion-6", "Ile minut potrzeba na 15 km przy prędkości 20 km/h?", Set.of("45", "45min"), "15:20=0,75 godziny.", "0,75 h=45 min."),
                        task("e6-motion-7", "Dwa auta jadą naprzeciw siebie z prędkościami 50 i 70 km/h. O ile zbliżą się w 3 h?", Set.of("360", "360km"), "Dodaj prędkości.", "(50+70)·3=360 km."),
                        task("e6-motion-8", "Piechur przeszedł 6 km w 1,5 h. Oblicz jego prędkość.", Set.of("4", "4km/h", "4kmh"), "Podziel 6 przez 1,5.", "6:1,5=4 km/h.")
                )
        );
    }

    private TopicContent gradeSixPolygonAreas() {
        return new TopicContent(
                "g6-polygon-areas", 6, "Pola wielokątów",
                "Pola prostokąta, równoległoboku, rombu, trójkąta, trapezu oraz figur złożonych.",
                List.of(
                        lessonWithExamples("l6-rectangle-area", "Pole prostokąta i kwadratu", "Pole prostokąta to iloczyn boków, a kwadratu — kwadrat długości boku.", List.of("Prostokąt 12 cm×7 cm → P=84 cm².", "Kwadrat o boku 8 m → P=8²=64 m².", "P=96 cm² i bok 12 cm → drugi bok 96:12=8 cm."), "Ujednolić jednostki boków.", "Użyj P=a·b albo P=a².", "Zapisz wynik w jednostkach kwadratowych."),
                        lessonWithExamples("l6-parallelogram-rhombus-area", "Pole równoległoboku i rombu", "Pole równoległoboku i rombu obliczamy jako a·h, gdzie wysokość jest prostopadła do wybranej podstawy.", List.of("a=9 cm, h=6 cm → P=54 cm².", "Romb: a=7 m, h=4 m → P=28 m².", "P=45 cm², a=9 cm → h=45:9=5 cm."), "Wskaż podstawę i odpowiadającą jej wysokość.", "Pomnóż a·h.", "Nie myl wysokości z ukośnym bokiem."),
                        lessonWithExamples("l6-triangle-area", "Pole trójkąta", "Pole trójkąta jest połową iloczynu podstawy i wysokości: P=a·h:2.", List.of("a=10 cm, h=7 cm → P=35 cm².", "Trójkąt prostokątny o przyprostokątnych 6 i 8 cm → P=6·8:2=24 cm².", "P=30 cm², a=12 cm → h=2P:a=60:12=5 cm."), "Wybierz podstawę i prostopadłą wysokość.", "Pomnóż je i podziel przez 2.", "Przy szukaniu wysokości użyj h=2P:a."),
                        lessonWithExamples("l6-trapezoid-area", "Pole trapezu", "Pole trapezu to połowa iloczynu sumy podstaw i wysokości: P=(a+b)·h:2.", List.of("a=8, b=4, h=5 cm → P=12·5:2=30 cm².", "a=13, b=7, h=6 m → P=20·6:2=60 m².", "P=48 cm², a+b=16 cm → h=2P:(a+b)=96:16=6 cm."), "Odczytaj dwie równoległe podstawy.", "Dodaj podstawy, pomnóż przez wysokość i podziel przez 2.", "Sprawdź, czy użyta wysokość jest prostopadła."),
                        lessonWithExamples("l6-composite-polygons", "Pola figur złożonych", "Figurę złożoną rozcinamy na znane wielokąty albo odejmujemy brakujący fragment.", List.of("Prostokąt 10×8 z wyciętym kwadratem 3×3 → 80-9=71 cm².", "Figura z prostokąta 6×4 i trójkąta a=6, h=3 → 24+9=33 cm².", "Równoległobok 12×5 przecięty przekątną → każdy trójkąt ma 60:2=30 cm²."), "Narysuj linie pomocnicze.", "Oblicz pola wszystkich prostych części.", "Dodaj pola części lub odejmij wycięcie." )
                ),
                List.of(
                        task("e6-area-1", "Oblicz pole prostokąta 15 cm × 6 cm.", Set.of("90", "90cm2", "90cm²"), "Pomnóż długości boków.", "15·6=90 cm²."),
                        task("e6-area-2", "Kwadrat ma bok 11 m. Oblicz pole.", Set.of("121", "121m2", "121m²"), "Oblicz 11².", "P=121 m²."),
                        task("e6-area-3", "Równoległobok ma podstawę 13 cm i wysokość 4 cm. Oblicz pole.", Set.of("52", "52cm2", "52cm²"), "Użyj P=a·h.", "13·4=52 cm²."),
                        task("e6-area-4", "Trójkąt ma podstawę 16 cm i wysokość 9 cm. Oblicz pole.", Set.of("72", "72cm2", "72cm²"), "Iloczyn podziel przez 2.", "16·9:2=72 cm²."),
                        task("e6-area-5", "Trapez ma podstawy 5 cm i 11 cm oraz wysokość 7 cm. Oblicz pole.", Set.of("56", "56cm2", "56cm²"), "Użyj (a+b)·h:2.", "(5+11)·7:2=56 cm²."),
                        task("e6-area-6", "Trójkąt ma pole 42 cm² i podstawę 12 cm. Oblicz wysokość.", Set.of("7", "7cm"), "Użyj h=2P:a.", "84:12=7 cm."),
                        task("e6-area-7", "Prostokąt ma pole 108 cm² i bok 9 cm. Oblicz drugi bok.", Set.of("12", "12cm"), "Podziel pole przez znany bok.", "108:9=12 cm."),
                        task("e6-area-8", "Z kwadratu 10 cm × 10 cm wycięto prostokąt 2 cm × 8 cm. Jakie pole zostało?", Set.of("84", "84cm2", "84cm²"), "Odejmij pole wycięcia.", "100-16=84 cm².")
                )
        );
    }

    private TopicContent gradeSixPercentages() {
        return new TopicContent(
                "g6-percentages-full", 6, "Procenty",
                "Procent jako część całości, diagramy procentowe, obliczanie procentu, podwyżki, obniżki i obliczanie całości.",
                List.of(
                        lessonWithExamples("l6-percent-meaning", "Procenty i ułamki", "Procent oznacza setną część całości; zamieniamy go na ułamek lub liczbę dziesiętną.", List.of("25%=25/100=1/4=0,25.", "0,6=60/100=60%.", "3/5=0,6=60%."), "Zapisz procent jako ułamek o mianowniku 100.", "Skróć ułamek lub wykonaj dzielenie.", "Przesuń przecinek o dwa miejsca przy zamianie procentów i liczb dziesiętnych."),
                        lessonWithExamples("l6-what-percent", "Jaki to procent?", "Aby ustalić procent, dzielimy część przez całość i mnożymy przez 100%.", List.of("15 z 60 → 15:60·100%=25%.", "18 poprawnych z 20 → 18:20·100%=90%.", "12 dziewcząt w klasie 30-osobowej → 12:30·100%=40%."), "Wskaż część i całość.", "Oblicz część:całość.", "Pomnóż przez 100% i oceń wynik."),
                        lessonWithExamples("l6-percent-diagrams", "Diagramy procentowe", "Cały diagram odpowiada 100%, a wycinek pokazuje udział wybranej kategorii.", List.of("Wykres kołowy: 25% odpowiada kątowi 0,25·360°=90°.", "40% z 200 ankietowanych to 0,4·200=80 osób.", "Na diagramie 35% i 45% są znane → pozostała część 100%-80%=20%."), "Sprawdź, co oznacza całość diagramu.", "Odczytaj procent albo oblicz brak do 100%.", "Zamień procent na liczbę osób lub kąt, jeśli wymaga tego pytanie."),
                        lessonWithExamples("l6-percent-of-number", "Obliczanie procentu liczby", "Procent liczby obliczamy, mnożąc liczbę przez procent zapisany dziesiętnie lub jako ułamek.", List.of("15% z 240 = 0,15·240=36.", "35% z 80 = 35/100·80=28.", "2,5% z 400 = 0,025·400=10."), "Zamień procent na ułamek lub liczbę dziesiętną.", "Pomnóż przez daną liczbę.", "Sprawdź, czy część jest odpowiednio mniejsza od całości."),
                        lessonWithExamples("l6-increases-base", "Podwyżki, obniżki i obliczanie całości", "Najpierw obliczamy wartość zmiany; gdy znamy część procentową, całość otrzymujemy przez dzielenie.", List.of("Cena 200 zł po obniżce 15%: obniżka 30 zł → nowa cena 170 zł.", "Pensja 3000 zł po podwyżce 8%: wzrost 240 zł → 3240 zł.", "45 to 30% liczby x: 0,3x=45 → x=150."), "Rozpoznaj, czy szukasz części, nowej wartości czy całości.", "Oblicz procentową zmianę lub ułóż równanie.", "Dodaj przy podwyżce, odejmij przy obniżce i sprawdź wynik." )
                ),
                List.of(
                        task("e6-pct-1", "Zamień 3/4 na procent.", Set.of("75", "75%"), "3:4=0,75.", "3/4=75%."),
                        task("e6-pct-2", "Zamień 35% na nieskracalny ułamek zwykły.", Set.of("7/20"), "Skróć 35/100 przez 5.", "35%=7/20."),
                        task("e6-pct-3", "Jaki procent liczby 80 stanowi 20?", Set.of("25", "25%"), "Oblicz 20:80·100%.", "20 stanowi 25% z 80."),
                        task("e6-pct-4", "Oblicz 18% z 250.", Set.of("45"), "0,18·250.", "18% z 250 to 45."),
                        task("e6-pct-5", "W ankiecie 40% ze 150 osób wybrało odpowiedź A. Ile to osób?", Set.of("60"), "Oblicz 0,4·150.", "To 60 osób."),
                        task("e6-pct-6", "Cena 300 zł została obniżona o 20%. Jaka jest nowa cena?", Set.of("240", "240zł", "240zl"), "Obniżka to 60 zł.", "300-60=240 zł."),
                        task("e6-pct-7", "Cena 500 zł wzrosła o 12%. Jaka jest nowa cena?", Set.of("560", "560zł", "560zl"), "12% z 500 to 60.", "500+60=560 zł."),
                        task("e6-pct-8", "Liczba 36 stanowi 30% pewnej liczby. Oblicz tę liczbę.", Set.of("120"), "Podziel 36 przez 0,3.", "36:0,3=120.")
                )
        );
    }

    private TopicContent gradeSixSignedNumbers() {
        return new TopicContent(
                "g6-signed-numbers", 6, "Liczby dodatnie i liczby ujemne",
                "Porównywanie oraz dodawanie, odejmowanie, mnożenie i dzielenie liczb ze znakami.",
                List.of(
                        lessonWithExamples("l6-signed-compare", "Porównywanie liczb dodatnich i ujemnych", "Na osi liczbowej większa liczba leży bardziej na prawo, a wartość bezwzględna oznacza odległość od zera.", List.of("-4>-9, bo -4 leży bliżej zera.", "|-7|=7, bo odległość -7 od zera wynosi 7.", "-12<0<5."), "Umieść liczby w wyobraźni na osi.", "Wśród ujemnych większa jest liczba bliższa zeru.", "Wartość bezwzględną zapisuj bez znaku minus."),
                        lessonWithExamples("l6-signed-add-sub", "Dodawanie i odejmowanie", "Przy różnych znakach odejmujemy wartości bezwzględne, a odejmowanie zamieniamy na dodawanie liczby przeciwnej.", List.of("-8+13 = 13-8 = 5.", "6+(-15)=-(15-6)=-9.", "-7-(-11)=-7+11=4."), "Zamień odejmowanie na dodawanie liczby przeciwnej.", "Porównaj wartości bezwzględne.", "Wykonaj działanie i nadaj znak liczby o większej wartości bezwzględnej."),
                        lessonWithExamples("l6-signed-mul-div", "Mnożenie i dzielenie", "Iloczyn lub iloraz liczb o jednakowych znakach jest dodatni, a o różnych znakach — ujemny.", List.of("(-6)·4=-24.", "(-8)·(-5)=40.", "63:(-9)=-7."), "Ustal znaki obu liczb.", "Wybierz znak wyniku według reguły znaków.", "Wykonaj działanie na wartościach bezwzględnych."),
                        lessonWithExamples("l6-signed-applications", "Liczby ze znakami w zadaniach", "Liczby dodatnie i ujemne opisują temperatury, piętra, zyski, straty oraz zmiany poziomu.", List.of("Temperatura -3°C wzrosła o 8°C → -3+8=5°C.", "Nurek był na -12 m i wynurzył się o 7 m → -12+7=-5 m.", "Saldo -45 zł po wpłacie 70 zł → -45+70=25 zł."), "Ustal, co oznacza zero w zadaniu.", "Wzrost zapisz jako dodawanie, a spadek jako odejmowanie.", "Sprawdź, czy znak odpowiedzi pasuje do sytuacji." )
                ),
                List.of(
                        task("e6-sign-1", "Która liczba jest większa: -7 czy -3?", Set.of("-3"), "Większa leży bliżej zera.", "-3>-7."),
                        task("e6-sign-2", "Oblicz |-15|.", Set.of("15"), "To odległość od zera.", "|-15|=15."),
                        task("e6-sign-3", "-9 + 14 = ?", Set.of("5"), "Odejmij 9 od 14.", "-9+14=5."),
                        task("e6-sign-4", "7 - 19 = ?", Set.of("-12"), "Wynik będzie ujemny.", "7-19=-12."),
                        task("e6-sign-5", "-6 - (-10) = ?", Set.of("4"), "Zamień na -6+10.", "-6-(-10)=4."),
                        task("e6-sign-6", "(-7) · 8 = ?", Set.of("-56"), "Różne znaki dają minus.", "(-7)·8=-56."),
                        task("e6-sign-7", "(-9) · (-6) = ?", Set.of("54"), "Dwa minusy dają plus.", "(-9)·(-6)=54."),
                        task("e6-sign-8", "Temperatura wynosiła -4°C i spadła o 7°C. Ile wynosi teraz?", Set.of("-11", "-11°c", "-11c"), "Oblicz -4-7.", "Temperatura wynosi -11°C.")
                )
        );
    }

    private TopicContent gradeSixExpressionsAndEquations() {
        return new TopicContent(
                "g6-expressions-equations", 6, "Wyrażenia algebraiczne i równania",
                "Zapisywanie i upraszczanie wyrażeń, obliczanie ich wartości, budowanie oraz rozwiązywanie równań.",
                List.of(
                        lessonWithExamples("l6-write-expressions", "Zapisywanie wyrażeń algebraicznych", "Litera zastępuje nieznaną lub zmienną liczbę, a opis słowny tłumaczymy na działania.", List.of("Liczba o 7 większa od x → x+7.", "Trzykrotność liczby a pomniejszona o 5 → 3a-5.", "Połowa sumy x i 8 → (x+8):2."), "Wskaż wielkość niewiadomą i oznacz ją literą.", "Rozpoznaj słowa oznaczające działania.", "Zapisz nawiasy, gdy działanie dotyczy całej sumy lub różnicy."),
                        lessonWithExamples("l6-value-simplify", "Obliczanie wartości i upraszczanie wyrażeń", "Podstawiamy wartość za literę, a wyrazy podobne łączymy, dodając ich współczynniki.", List.of("Dla x=4: 3x+2=3·4+2=14.", "5a+2a-3 = 7a-3.", "2(x+5) dla x=3 → 2·8=16."), "Podstaw liczbę w miejsce każdej litery.", "Zachowaj nawiasy i kolejność działań.", "Łącz tylko wyrazy zawierające te same litery w tych samych potęgach."),
                        lessonWithExamples("l6-write-equations", "Zapisywanie równań", "Równanie zapisuje równość dwóch wyrażeń i pozwala znaleźć nieznaną wartość.", List.of("Liczba zwiększona o 8 daje 21 → x+8=21.", "Trzy jednakowe bilety kosztują 45 zł → 3x=45.", "Po odjęciu 6 od połowy liczby otrzymano 10 → x/2-6=10."), "Oznacz szukaną wartość literą.", "Przetłumacz obie strony zdania na wyrażenia.", "Połącz je znakiem równości."),
                        lessonWithExamples("l6-solve-equations", "Rozwiązywanie równań", "Wykonujemy działania odwrotne po obu stronach, aż niewiadoma zostanie sama.", List.of("x+9=23 → x=23-9=14.", "4x=36 → x=36:4=9.", "2x-5=17 → 2x=22 → x=11."), "Usuń dodawanie lub odejmowanie działaniem odwrotnym.", "Usuń mnożenie albo dzielenie.", "Sprawdź wynik przez podstawienie do równania."),
                        lessonWithExamples("l6-equation-word-problems", "Zadania tekstowe z równaniami", "Treść zadania zamieniamy na równanie, rozwiązujemy je i odpowiadamy pełnym zdaniem.", List.of("Liczba i jej podwojenie dają 36: x+2x=36 → 3x=36 → x=12.", "Po wydaniu 18 zł zostało 42 zł: x-18=42 → x=60 zł.", "Prostokąt ma obwód 30 cm i boki x oraz 5 cm: 2x+10=30 → x=10 cm."), "Wybierz niewiadomą i zapisz, co oznacza.", "Ułóż równanie ze wszystkich danych.", "Rozwiąż, sprawdź warunki i sformułuj odpowiedź." )
                ),
                List.of(
                        task("e6-alg-1", "Zapisz wyrażenie: liczba x zwiększona o 12.", Set.of("x+12", "12+x"), "Zwiększona oznacza dodawanie.", "Wyrażenie to x+12."),
                        task("e6-alg-2", "Dla x=5 oblicz 4x-3.", Set.of("17"), "Podstaw 5 za x.", "4·5-3=17."),
                        task("e6-alg-3", "Uprość 6a+3a-4.", Set.of("9a-4"), "Dodaj współczynniki przy a.", "6a+3a-4=9a-4."),
                        task("e6-alg-4", "Rozwiąż x+13=29.", Set.of("16", "x=16"), "Odejmij 13 od obu stron.", "x=16."),
                        task("e6-alg-5", "Rozwiąż 5x=45.", Set.of("9", "x=9"), "Podziel przez 5.", "x=9."),
                        task("e6-alg-6", "Rozwiąż x/4=7.", Set.of("28", "x=28"), "Pomnóż przez 4.", "x=28."),
                        task("e6-alg-7", "Rozwiąż 3x+5=26.", Set.of("7", "x=7"), "Najpierw odejmij 5.", "3x=21, więc x=7."),
                        task("e6-alg-8", "Pewna liczba pomniejszona o 17 daje 25. Oblicz tę liczbę.", Set.of("42", "x=42"), "Ułóż x-17=25.", "x=25+17=42.")
                )
        );
    }

    private TopicContent gradeSixSolids() {
        return new TopicContent(
                "g6-solids", 6, "Figury przestrzenne",
                "Prostopadłościany, graniastosłupy proste, siatki, pola powierzchni, objętość i jednostki objętości.",
                List.of(
                        lessonWithExamples("l6-prisms", "Prostopadłościany i graniastosłupy proste", "Graniastosłup ma dwie przystające podstawy, a ściany boczne graniastosłupa prostego są prostokątami.", List.of("Prostopadłościan ma 6 ścian, 12 krawędzi i 8 wierzchołków.", "Graniastosłup trójkątny ma 5 ścian: 2 trójkąty i 3 prostokąty.", "Graniastosłup o podstawie pięciokąta ma 10 wierzchołków i 15 krawędzi."), "Rozpoznaj wielokąt w podstawie.", "Policz dwie podstawy i ściany boczne.", "Dla podstawy n-kątnej użyj: 2n wierzchołków i 3n krawędzi."),
                        lessonWithExamples("l6-prism-nets", "Siatki graniastosłupów", "Siatka pokazuje wszystkie ściany bryły rozłożone na płaszczyźnie i sposób ich połączenia.", List.of("Siatka sześcianu składa się z 6 jednakowych kwadratów.", "Siatka graniastosłupa trójkątnego ma 2 trójkąty i 3 prostokąty.", "W siatce prostopadłościanu każda z trzech par prostokątów ma równe wymiary."), "Policz ściany i porównaj z typem bryły.", "Sprawdź pary równych krawędzi.", "Wyobraź sobie składanie bez nakładania się ścian."),
                        lessonWithExamples("l6-surface-area", "Pole powierzchni graniastosłupa", "Pole powierzchni całkowitej to suma pól dwóch podstaw i wszystkich ścian bocznych.", List.of("Sześcian a=4 cm → Pc=6·4²=96 cm².", "Prostopadłościan 2×3×5 cm → Pc=2·(6+15+10)=62 cm².", "Graniastosłup ma pole podstawy 12 cm² i pole boczne 40 cm² → Pc=2·12+40=64 cm²."), "Oblicz pole jednej podstawy.", "Oblicz sumę pól ścian bocznych.", "Dodaj dwie podstawy: Pc=2Pp+Pb."),
                        lessonWithExamples("l6-volume-units", "Jednostki objętości", "Przy zamianie jednostek objętości przelicznik długości podnosimy do trzeciej potęgi.", List.of("1 dm³=1000 cm³.", "2,5 m³=2500 dm³.", "7500 cm³=7,5 dm³=7,5 l."), "Zapisz zależność jednostek długości.", "Podnieś przelicznik do trzeciej potęgi.", "Pomnóż lub podziel i połącz dm³ z litrami, gdy potrzeba."),
                        lessonWithExamples("l6-prism-volume", "Objętość graniastosłupa", "Objętość graniastosłupa obliczamy jako pole podstawy razy wysokość: V=Pp·H.", List.of("Prostopadłościan 4×3×8 cm → V=4·3·8=96 cm³.", "Pp=15 cm², H=7 cm → V=105 cm³.", "V=180 cm³, Pp=30 cm² → H=180:30=6 cm."), "Oblicz lub odczytaj pole podstawy.", "Pomnóż je przez wysokość bryły.", "Dopisz jednostkę sześcienną i sprawdź sens wyniku." )
                ),
                List.of(
                        task("e6-solid-1", "Ile ścian ma graniastosłup trójkątny?", Set.of("5", "pięć", "piec"), "Ma dwie podstawy i trzy ściany boczne.", "Ma 5 ścian."),
                        task("e6-solid-2", "Ile wierzchołków ma graniastosłup pięciokątny?", Set.of("10", "dziesięć", "dziesiec"), "Ma po 5 wierzchołków w każdej podstawie.", "Ma 10 wierzchołków."),
                        task("e6-solid-3", "Oblicz pole powierzchni sześcianu o krawędzi 3 cm.", Set.of("54", "54cm2", "54cm²"), "Ma 6 ścian po 9 cm².", "6·3²=54 cm²."),
                        task("e6-solid-4", "Oblicz pole powierzchni prostopadłościanu 2 cm × 4 cm × 5 cm.", Set.of("76", "76cm2", "76cm²"), "Użyj 2(ab+ac+bc).", "2·(8+10+20)=76 cm²."),
                        task("e6-solid-5", "3 dm³ to ile cm³?", Set.of("3000", "3000cm3", "3000cm³"), "1 dm³=1000 cm³.", "3 dm³=3000 cm³."),
                        task("e6-solid-6", "Prostopadłościan ma wymiary 6 cm × 5 cm × 4 cm. Oblicz objętość.", Set.of("120", "120cm3", "120cm³"), "Pomnóż trzy wymiary.", "6·5·4=120 cm³."),
                        task("e6-solid-7", "Graniastosłup ma pole podstawy 24 cm² i wysokość 9 cm. Oblicz objętość.", Set.of("216", "216cm3", "216cm³"), "Użyj V=Pp·H.", "24·9=216 cm³."),
                        task("e6-solid-8", "Akwarium ma objętość 45 dm³. Ile to litrów?", Set.of("45", "45l"), "1 dm³=1 l.", "45 dm³=45 l.")
                )
        );
    }

    private List<TopicContent> createGradeSevenTopics() {
        return List.of(
                gradeSevenNumbersAndOperations(),
                gradeSevenPercentages(),
                gradeSevenGeometry(),
                gradeSevenAlgebraicExpressions(),
                gradeSevenEquations(),
                gradeSevenPowersAndRoots(),
                gradeSevenPrisms(),
                gradeSevenStatistics()
        );
    }

    private TopicContent gradeSevenNumbersAndOperations() {
        return new TopicContent(
                "g7-numbers-operations", 7, "Liczby i działania",
                "Liczby wymierne, rozwinięcia dziesiętne, zaokrąglanie, działania na liczbach ze znakami i odległość na osi.",
                List.of(
                        lessonWithExamples("l7-rational-numbers", "Liczby wymierne", "Liczby wymierne można zapisać jako iloraz dwóch liczb całkowitych, przy czym mianownik nie może być zerem.", List.of("-3/4 jest liczbą wymierną, bo jest ilorazem -3 i 4.", "2,5=25/10=5/2.", "-1 2/3 = -5/3."), "Rozpoznaj liczbę całkowitą, ułamek lub liczbę dziesiętną.", "Zapisz ją w postaci ułamka zwykłego.", "Skróć ułamek i sprawdź znak."),
                        lessonWithExamples("l7-decimal-expansions-rounding", "Rozwinięcia dziesiętne i zaokrąglanie", "Rozwinięcie liczby wymiernej jest skończone albo okresowe, a zaokrąglenie zależy od pierwszej odrzucanej cyfry.", List.of("5/8=0,625 — rozwinięcie skończone.", "2/11=0,(18) — okres 18.", "7,386 do części setnych ≈ 7,39."), "Wykonaj dzielenie licznika przez mianownik.", "Zaznacz powtarzający się okres albo miejsce zaokrąglenia.", "Sprawdź pierwszą odrzucaną cyfrę."),
                        lessonWithExamples("l7-add-sub-signed", "Dodawanie i odejmowanie liczb dodatnich i ujemnych", "Przy różnych znakach odejmujemy wartości bezwzględne, a odejmowanie zmieniamy na dodawanie liczby przeciwnej.", List.of("-7+12=5.", "4,5+(-8,2)=-3,7.", "-3/4-(-5/6)=-3/4+5/6=-9/12+10/12=1/12."), "Zamień odejmowanie na dodawanie liczby przeciwnej.", "Sprowadź ułamki do wspólnego mianownika.", "Ustal znak na podstawie większej wartości bezwzględnej."),
                        lessonWithExamples("l7-mul-div-signed", "Mnożenie i dzielenie liczb ze znakami", "Jednakowe znaki dają wynik dodatni, a różne — ujemny; wartości bezwzględne liczymy zwykłym sposobem.", List.of("(-6)·(-4)=24.", "-3,5·2=-7.", "(-5/8):(15/16)=-5/8·16/15=-2/3."), "Ustal znak wyniku.", "Wykonaj mnożenie lub zamień dzielenie ułamków na mnożenie przez odwrotność.", "Skróć wynik i sprawdź jego znak."),
                        lessonWithExamples("l7-arithmetic-axis", "Wyrażenia arytmetyczne i odległość na osi", "W złożonych wyrażeniach zachowujemy kolejność działań, a odległość liczb a i b to |a-b|.", List.of("-2+3·(-4)=-2-12=-14.", "Odległość -5 i 3: |-5-3|=|-8|=8.", "2-[3-(-4)]=2-7=-5."), "Najpierw oblicz nawiasy, potęgi, mnożenie i dzielenie.", "Przy odległości odejmij współrzędne i weź wartość bezwzględną.", "Sprawdź wynik na osi liczbowej." )
                ),
                List.of(
                        task("e7-num-1", "Zapisz 1,75 jako nieskracalny ułamek zwykły.", Set.of("7/4", "1 3/4", "1i3/4"), "1,75=175/100.", "175/100=7/4=1 3/4."),
                        task("e7-num-2", "Zapisz 5/6 jako rozwinięcie okresowe.", Set.of("0.8(3)", "0,8(3)"), "Wykonaj 5:6.", "5/6=0,8(3)."),
                        task("e7-num-3", "Zaokrąglij 12,468 do części setnych.", Set.of("12.47"), "Spójrz na cyfrę tysięcznych.", "Cyfra 8 podnosi setne: 12,47."),
                        task("e7-num-4", "-8,4 + 13,7 = ?", Set.of("5.3"), "Odejmij wartości bezwzględne.", "13,7-8,4=5,3."),
                        task("e7-num-5", "-5/6 + 1/4 = ?", Set.of("-7/12"), "Wspólny mianownik to 12.", "-10/12+3/12=-7/12."),
                        task("e7-num-6", "(-7/9) · (3/14) = ?", Set.of("-1/6"), "Skróć przed mnożeniem.", "(-7/9)·(3/14)=-1/6."),
                        task("e7-num-7", "Oblicz -3 + 2 · (-5).", Set.of("-13"), "Najpierw mnożenie.", "-3-10=-13."),
                        task("e7-num-8", "Jaka jest odległość liczb -7 i 5 na osi?", Set.of("12"), "Oblicz |-7-5|.", "Odległość wynosi 12.")
                )
        );
    }

    private TopicContent gradeSevenPercentages() {
        return new TopicContent(
                "g7-percentages-full", 7, "Procenty",
                "Procenty i ułamki, diagramy, obliczanie procentu, podwyżki, obniżki, całość oraz punkty procentowe.",
                List.of(
                        lessonWithExamples("l7-percent-fractions", "Procenty i ułamki", "Procent oznacza setną część całości i można go zamieniać na ułamek albo liczbę dziesiętną.", List.of("12,5%=0,125=1/8.", "7/20=0,35=35%.", "1,4=140%."), "Podziel procent przez 100 przy zamianie na liczbę.", "Zapisz liczbę jako ułamek o mianowniku 100.", "Skróć ułamek lub pomnóż liczbę przez 100%."),
                        lessonWithExamples("l7-percent-diagrams", "Diagramy procentowe", "Na diagramie kołowym 100% odpowiada 360°, a na słupkowym wysokość pokazuje udział kategorii.", List.of("30% koła → 0,3·360°=108°.", "W grupie 240 osób 15% to 0,15·240=36 osób.", "Kategorie 42%, 33% i x → x=100%-75%=25%."), "Ustal, co jest całością równą 100%.", "Odczytaj lub oblicz brakujący udział.", "Zamień procent na kąt lub liczbę elementów."),
                        lessonWithExamples("l7-percent-part", "Jaki to procent i procent danej liczby", "Udział procentowy to część podzielona przez całość, a procent liczby obliczamy przez mnożenie.", List.of("18 z 72 → 18:72·100%=25%.", "14% z 350 = 0,14·350=49.", "2,5% z 800 = 0,025·800=20."), "Rozpoznaj, czy szukasz procentu czy części.", "Dla udziału wykonaj część:całość·100%.", "Dla części pomnóż całość przez zapis dziesiętny procentu."),
                        lessonWithExamples("l7-increases-decreases", "Podwyżki i obniżki", "Nową wartość możemy obliczyć przez zmianę procentową albo od razu przez odpowiedni mnożnik.", List.of("Cena 250 zł po obniżce 12%: 250·0,88=220 zł.", "Kwota 800 zł po podwyżce 5%: 800·1,05=840 zł.", "Cena 150 zł obniżona o 20%, a potem podwyższona o 20%: 150·0,8·1,2=144 zł, nie 150 zł."), "Zamień zmianę na mnożnik 1±p.", "Pomnóż wartość początkową.", "Przy kilku zmianach stosuj mnożniki kolejno."),
                        lessonWithExamples("l7-percent-base-points", "Obliczanie całości i punkty procentowe", "Gdy znamy procentową część, dzielimy ją przez zapis dziesiętny procentu; punkty procentowe opisują różnicę dwóch procentów.", List.of("42 to 35% liczby x → x=42:0,35=120.", "Frekwencja wzrosła z 60% do 72% → o 12 punktów procentowych.", "Wzrost z 60% do 72% względem wartości początkowej to 12:60·100%=20%."), "Ułóż równanie p·x=część.", "Podziel część przez p.", "Odróżniaj różnicę procentów od procentowej zmiany." )
                ),
                List.of(
                        task("e7-pct-1", "Zamień 3/8 na procent.", Set.of("37.5", "37.5%"), "3:8=0,375.", "3/8=37,5%."),
                        task("e7-pct-2", "Zamień 45% na nieskracalny ułamek.", Set.of("9/20"), "Skróć 45/100.", "45%=9/20."),
                        task("e7-pct-3", "Jaki procent liczby 120 stanowi 30?", Set.of("25", "25%"), "30:120·100%.", "To 25%."),
                        task("e7-pct-4", "Oblicz 16% z 450.", Set.of("72"), "0,16·450.", "16% z 450 to 72."),
                        task("e7-pct-5", "Cena 400 zł spadła o 15%. Jaka jest nowa cena?", Set.of("340", "340zł", "340zl"), "Pomnóż przez 0,85.", "400·0,85=340 zł."),
                        task("e7-pct-6", "Kwota 600 zł wzrosła o 8%. Jaka jest nowa kwota?", Set.of("648", "648zł", "648zl"), "Pomnóż przez 1,08.", "600·1,08=648 zł."),
                        task("e7-pct-7", "Liczba 54 stanowi 45% pewnej liczby. Oblicz tę liczbę.", Set.of("120"), "Podziel 54 przez 0,45.", "54:0,45=120."),
                        task("e7-pct-8", "Wynik wzrósł z 48% do 63%. O ile punktów procentowych?", Set.of("15", "15pp", "15p.p."), "Odejmij procenty.", "Wzrost wynosi 15 punktów procentowych.")
                )
        );
    }

    private TopicContent gradeSevenGeometry() {
        return new TopicContent(
                "g7-geometry", 7, "Figury geometryczne",
                "Proste, kąty, trójkąty, przystawanie, czworokąty, wielokąty foremne, pola i układ współrzędnych.",
                List.of(
                        lessonWithExamples("l7-lines-angles", "Proste, odcinki i kąty", "Korzystamy z własności kątów wierzchołkowych, przyległych oraz utworzonych przez proste równoległe.", List.of("Kąt przyległy do 128° ma 180°-128°=52°.", "Kąty wierzchołkowe są równe, więc naprzeciw 74° leży 74°.", "Przy prostych równoległych kąty naprzemianległe mają równe miary."), "Rozpoznaj rodzaj pary kątów.", "Zastosuj równość albo sumę 180°.", "Sprawdź, czy proste są równoległe."),
                        lessonWithExamples("l7-triangles-congruence", "Trójkąty i przystawanie", "Trójkąty są przystające, gdy mają odpowiednio równe boki i kąty zgodnie z cechami BBB, BKB lub KBK.", List.of("Boki 3, 4, 5 i 3, 4, 5 → trójkąty przystają z cechy BBB.", "Dwa boki 6 i 8 oraz kąt między nimi 50° → cecha BKB.", "W trójkącie równoramiennym kąt wierzchołkowy 36° → kąty przy podstawie po 72°."), "Ustal odpowiadające sobie elementy.", "Sprawdź jedną z cech przystawania.", "Przenieś równość pozostałych boków i kątów."),
                        lessonWithExamples("l7-quadrilaterals", "Czworokąty", "Klasyfikujemy czworokąty według boków równoległych, równych boków, kątów i przekątnych.", List.of("Prostokąt ma równe przekątne przecinające się w połowie.", "Romb ma prostopadłe przekątne dzielące kąty.", "W równoległoboku kąt 68° → sąsiedni 112°, a przeciwległy 68°."), "Rozpoznaj pary boków równoległych.", "Sprawdź własności przekątnych i kątów.", "Wykorzystaj sumę kątów czworokąta 360°."),
                        lessonWithExamples("l7-regular-polygons-areas", "Wielokąty foremne i pola", "Wielokąt foremny ma równe boki i kąty, a jego pole często obliczamy przez podział na prostsze figury.", List.of("Sześciokąt foremny dzielimy na 6 trójkątów równobocznych.", "Pole trójkąta a=12 cm, h=7 cm → 42 cm².", "Pole trapezu a=9, b=5, h=4 cm → (9+5)·4:2=28 cm²."), "Podziel wielokąt na trójkąty lub czworokąty.", "Oblicz pola części właściwymi wzorami.", "Dodaj pola i sprawdź jednostki."),
                        lessonWithExamples("l7-coordinate-system", "Układ współrzędnych", "Punkt opisujemy parą (x,y), a długość poziomego lub pionowego odcinka obliczamy z różnicy współrzędnych.", List.of("Punkt A=(-3,4) leży w II ćwiartce.", "A=(2,1), B=(2,7) → AB=|7-1|=6.", "Odbicie punktu (5,-2) względem osi OY to (-5,-2)."), "Odczytaj najpierw x, potem y.", "Dla pionowego lub poziomego odcinka odejmij różniące się współrzędne.", "Przy odbiciu zmień znak odpowiedniej współrzędnej." )
                ),
                List.of(
                        task("e7-geo-1", "Kąt przyległy do 143° ma ile stopni?", Set.of("37", "37°"), "Odejmij od 180°.", "180°-143°=37°."),
                        task("e7-geo-2", "Trójkąt równoramienny ma kąt przy wierzchołku 44°. Oblicz kąt przy podstawie.", Set.of("68", "68°"), "Pozostałe 136° podziel na dwa.", "Każdy ma 68°."),
                        task("e7-geo-3", "Która cecha przystawania dotyczy trzech równych par boków?", Set.of("bbb"), "B oznacza bok.", "Jest to cecha BBB."),
                        task("e7-geo-4", "W równoległoboku jeden kąt ma 73°. Ile ma kąt sąsiedni?", Set.of("107", "107°"), "Kąty sąsiednie sumują się do 180°.", "180°-73°=107°."),
                        task("e7-geo-5", "Oblicz pole trójkąta o podstawie 18 cm i wysokości 7 cm.", Set.of("63", "63cm2", "63cm²"), "Użyj a·h:2.", "18·7:2=63 cm²."),
                        task("e7-geo-6", "Oblicz pole trapezu o podstawach 8 cm i 14 cm oraz wysokości 5 cm.", Set.of("55", "55cm2", "55cm²"), "Dodaj podstawy, pomnóż przez wysokość i podziel przez 2.", "(8+14)·5:2=55 cm²."),
                        task("e7-geo-7", "W której ćwiartce leży punkt (-4,-3)?", Set.of("iii", "3", "trzeciej"), "Obie współrzędne są ujemne.", "Punkt leży w III ćwiartce."),
                        task("e7-geo-8", "Punkty A=(3,-2) i B=(3,6). Oblicz długość AB.", Set.of("8"), "Odejmij współrzędne y.", "|6-(-2)|=8.")
                )
        );
    }

    private TopicContent gradeSevenAlgebraicExpressions() {
        return new TopicContent(
                "g7-algebraic-expressions", 7, "Wyrażenia algebraiczne",
                "Budowanie wyrażeń, obliczanie wartości, jednomiany, sumy algebraiczne i mnożenie wyrażeń.",
                List.of(
                        lessonWithExamples("l7-expression-purpose", "Do czego służą wyrażenia algebraiczne?", "Wyrażenie algebraiczne opisuje zależność za pomocą liczb, liter i działań.", List.of("Obwód prostokąta o bokach a i b: 2a+2b.", "Koszt x biletów po 12 zł: 12x.", "Liczba o 5 mniejsza od podwojonej liczby n: 2n-5."), "Oznacz zmienną literą.", "Przetłumacz zależności słowne na działania.", "Użyj nawiasów, gdy działanie dotyczy całego wyrażenia."),
                        lessonWithExamples("l7-expression-values", "Wartości liczbowe wyrażeń", "Wartość wyrażenia obliczamy po podstawieniu liczb za wszystkie zmienne.", List.of("Dla x=-2: 3x+7=3·(-2)+7=1.", "Dla a=4, b=5: 2a+b=8+5=13.", "Dla x=3: 2(x²-1)=2·(9-1)=16."), "Podstaw wartości w nawiasach.", "Zachowaj kolejność działań.", "Sprawdź znak przy liczbach ujemnych."),
                        lessonWithExamples("l7-monomials", "Jednomiany", "Jednomian jest iloczynem liczby i zmiennych; porządkujemy go, mnożąc współczynniki i zapisując litery alfabetycznie.", List.of("3x·4y=12xy.", "(-2a)·5a=-10a².", "6x²y i -3x²y są wyrazami podobnymi."), "Pomnóż współczynniki liczbowe.", "Połącz jednakowe zmienne, dodając wykładniki.", "Uporządkuj litery i określ, czy jednomiany są podobne."),
                        lessonWithExamples("l7-algebraic-sums", "Sumy algebraiczne: redukcja, dodawanie i odejmowanie", "Łączymy wyrazy podobne, czyli mające identyczną część literową.", List.of("5x+3x-2=8x-2.", "(4a-3)+(2a+7)=6a+4.", "(7x+5)-(3x-2)=7x+5-3x+2=4x+7."), "Usuń nawiasy, zmieniając znaki po minusie.", "Zgrupuj wyrazy podobne.", "Dodaj ich współczynniki i pozostaw część literową."),
                        lessonWithExamples("l7-multiply-sums", "Mnożenie sum algebraicznych", "Jednomian mnożymy przez każdy wyraz sumy, stosując prawo rozdzielności.", List.of("3(x+4)=3x+12.", "-2(3a-5)=-6a+10.", "x(2x+7)=2x²+7x."), "Pomnóż czynnik przed nawiasem przez każdy wyraz.", "Pilnuj znaków i potęg.", "Uporządkuj wynik i zredukuj wyrazy podobne." )
                ),
                List.of(
                        task("e7-alg-1", "Zapisz wyrażenie: potrojona liczba x zwiększona o 8.", Set.of("3x+8"), "Potrojona oznacza 3x.", "Wyrażenie to 3x+8."),
                        task("e7-alg-2", "Dla x=-3 oblicz 4x+5.", Set.of("-7"), "Podstaw -3 w nawiasie.", "4·(-3)+5=-7."),
                        task("e7-alg-3", "Uprość iloczyn 3x · (-4y).", Set.of("-12xy"), "Pomnóż współczynniki.", "3x·(-4y)=-12xy."),
                        task("e7-alg-4", "Zredukuj 7a+2a-5.", Set.of("9a-5"), "Połącz wyrazy z a.", "7a+2a-5=9a-5."),
                        task("e7-alg-5", "Uprość (5x+3)+(2x-8).", Set.of("7x-5"), "Usuń nawiasy i zredukuj.", "7x-5."),
                        task("e7-alg-6", "Uprość (9a-4)-(3a+2).", Set.of("6a-6"), "Zmień znaki w drugim nawiasie.", "9a-4-3a-2=6a-6."),
                        task("e7-alg-7", "Wymnóż 4(x-3).", Set.of("4x-12"), "Pomnóż oba wyrazy przez 4.", "4x-12."),
                        task("e7-alg-8", "Wymnóż -3(2a-5).", Set.of("-6a+15"), "Uważaj na iloczyn dwóch minusów.", "-6a+15.")
                )
        );
    }

    private TopicContent gradeSevenEquations() {
        return new TopicContent(
                "g7-equations-full", 7, "Równania",
                "Znaczenie równania, liczby spełniające równanie, rozwiązywanie, zadania tekstowe i przekształcanie wzorów.",
                List.of(
                        lessonWithExamples("l7-equation-meaning", "Do czego służą równania?", "Równanie mówi, że dwa wyrażenia mają tę samą wartość, a rozwiązanie jest liczbą spełniającą tę równość.", List.of("x+4=11 opisuje liczbę, która po zwiększeniu o 4 daje 11.", "Dla x=7 równanie x+4=11 jest prawdziwe.", "Dla x=6 otrzymujemy 10≠11, więc 6 nie jest rozwiązaniem."), "Nazwij lewą i prawą stronę.", "Podstaw badaną liczbę.", "Porównaj wartości obu stron."),
                        lessonWithExamples("l7-solve-linear-equations", "Rozwiązywanie równań", "Do obu stron wykonujemy te same działania, aż niewiadoma zostanie sama.", List.of("x-8=15 → x=23.", "5x=35 → x=7.", "3x+4=25 → 3x=21 → x=7."), "Usuń wyraz bez x działaniem odwrotnym.", "Podziel przez współczynnik przy x.", "Sprawdź rozwiązanie przez podstawienie."),
                        lessonWithExamples("l7-equations-both-sides", "Równania z niewiadomą po obu stronach", "Przenosimy wyrazy z niewiadomą na jedną stronę, a liczby na drugą.", List.of("5x-3=2x+12 → 3x=15 → x=5.", "4(x-2)=12 → 4x-8=12 → x=5.", "2x+7=3-x → 3x=-4 → x=-4/3."), "Usuń nawiasy.", "Zbierz wyrazy z x po jednej stronie.", "Zbierz liczby po drugiej i podziel przez współczynnik."),
                        lessonWithExamples("l7-equation-word-problems", "Zadania tekstowe i procentowe", "Wybieramy niewiadomą, budujemy równanie z treści i interpretujemy wynik.", List.of("Liczba i jej trzykrotność dają 52: x+3x=52 → x=13.", "Po obniżce 20% cena wynosi 160 zł: 0,8x=160 → x=200 zł.", "Bok prostokąta jest o 3 cm dłuższy od drugiego, obwód 30 cm: 2x+2(x+3)=30 → x=6 cm."), "Zapisz, co oznacza x.", "Przetłumacz wszystkie warunki na równanie.", "Rozwiąż, sprawdź warunki i odpowiedz zdaniem."),
                        lessonWithExamples("l7-transform-formulas", "Przekształcanie wzorów", "Aby wyznaczyć wskazaną wielkość, stosujemy działania odwrotne po obu stronach wzoru.", List.of("v=s/t → s=v·t.", "P=a·h/2 → h=2P/a.", "C=2a+2b → a=(C-2b)/2."), "Wskaż literę, którą chcesz wyznaczyć.", "Usuń działania wykonywane na niej w odwrotnej kolejności.", "Sprawdź przez ponowne podstawienie do wzoru." )
                ),
                List.of(
                        task("e7-eq-1", "Czy x=4 spełnia równanie 3x+1=13?", Set.of("tak"), "Podstaw 4.", "3·4+1=13, więc tak."),
                        task("e7-eq-2", "Rozwiąż x-11=24.", Set.of("35", "x=35"), "Dodaj 11.", "x=35."),
                        task("e7-eq-3", "Rozwiąż 6x=54.", Set.of("9", "x=9"), "Podziel przez 6.", "x=9."),
                        task("e7-eq-4", "Rozwiąż 4x+7=31.", Set.of("6", "x=6"), "Odejmij 7, potem podziel przez 4.", "4x=24, więc x=6."),
                        task("e7-eq-5", "Rozwiąż 7x-5=3x+19.", Set.of("6", "x=6"), "Przenieś 3x na lewo.", "4x=24, więc x=6."),
                        task("e7-eq-6", "Rozwiąż 3(x-2)=15.", Set.of("7", "x=7"), "Podziel przez 3 albo usuń nawias.", "x-2=5, więc x=7."),
                        task("e7-eq-7", "Po obniżce o 25% cena wynosi 150 zł. Jaka była cena początkowa?", Set.of("200", "200zł", "200zl"), "Ułóż 0,75x=150.", "x=200 zł."),
                        task("e7-eq-8", "Ze wzoru P=a·h/2 wyznacz h.", Set.of("h=2p/a", "2p/a"), "Pomnóż przez 2 i podziel przez a.", "h=2P/a.")
                )
        );
    }

    private TopicContent gradeSevenPowersAndRoots() {
        return new TopicContent(
                "g7-powers-roots", 7, "Potęgi i pierwiastki",
                "Potęgi o wykładniku naturalnym, prawa działań na potęgach, notacja wykładnicza oraz pierwiastki.",
                List.of(
                        lessonWithExamples("l7-natural-powers", "Potęga o wykładniku naturalnym", "Potęga aⁿ oznacza iloczyn n jednakowych czynników a.", List.of("3⁴=3·3·3·3=81.", "(-2)⁵=-32, bo liczba czynników ujemnych jest nieparzysta.", "(-2)⁴=16, bo liczba czynników ujemnych jest parzysta."), "Wskaż podstawę i wykładnik.", "Zapisz odpowiednią liczbę czynników.", "Ustal znak przed mnożeniem."),
                        lessonWithExamples("l7-power-products-quotients", "Iloczyn i iloraz potęg o tej samej podstawie", "Przy mnożeniu dodajemy wykładniki, a przy dzieleniu odejmujemy.", List.of("2³·2⁵=2⁸=256.", "7⁶:7²=7⁴=2401.", "x⁴·x³:x²=x⁵."), "Sprawdź, czy podstawy są jednakowe.", "Dodaj wykładniki przy mnożeniu albo odejmij przy dzieleniu.", "Oblicz wartość tylko wtedy, gdy jest potrzebna."),
                        lessonWithExamples("l7-power-of-power", "Potęga potęgi, iloczynu i ilorazu", "Przy potęgowaniu potęgi mnożymy wykładniki, a potęgę iloczynu rozdzielamy na czynniki.", List.of("(2³)⁴=2¹².", "(3·5)²=3²·5²=225.", "(6/7)³=6³/7³=216/343."), "Rozpoznaj zewnętrzny wykładnik.", "Pomnóż wykładniki albo rozdziel potęgę.", "Zachowaj nawias przy ujemnej podstawie."),
                        lessonWithExamples("l7-scientific-notation", "Notacja wykładnicza", "Duże i małe liczby zapisujemy jako a·10ⁿ, gdzie 1≤a<10.", List.of("4 500 000=4,5·10⁶.", "0,00072=7,2·10⁻⁴.", "3·10⁵ · 2·10³ = 6·10⁸."), "Przesuń przecinek tak, aby przed nim została jedna niezerowa cyfra.", "Policz przesunięcia i ustal znak wykładnika.", "Przy działaniach osobno licz współczynniki i potęgi dziesięciu."),
                        lessonWithExamples("l7-square-roots", "Pierwiastki i działania na pierwiastkach", "Pierwiastek kwadratowy z liczby nieujemnej jest liczbą, której kwadrat daje liczbę pod pierwiastkiem.", List.of("√81=9, bo 9²=81.", "√(36·4)=√144=12.", "√50=√(25·2)=5√2."), "Szukaj największego kwadratu będącego czynnikiem liczby.", "Rozłóż liczbę pod pierwiastkiem.", "Wyłącz pełny kwadrat przed znak pierwiastka." )
                ),
                List.of(
                        task("e7-pow-1", "Oblicz 2⁶.", Set.of("64"), "Pomnóż sześć dwójek.", "2⁶=64."),
                        task("e7-pow-2", "Oblicz (-3)⁴.", Set.of("81"), "Parzysty wykładnik daje wynik dodatni.", "(-3)⁴=81."),
                        task("e7-pow-3", "Uprość 5³·5⁴. Zapisz jako potęgę.", Set.of("5^7", "5⁷"), "Dodaj wykładniki.", "5³·5⁴=5⁷."),
                        task("e7-pow-4", "Uprość 7⁸:7⁵. Zapisz jako potęgę.", Set.of("7^3", "7³"), "Odejmij wykładniki.", "7⁸:7⁵=7³."),
                        task("e7-pow-5", "Uprość (3²)⁴. Zapisz jako potęgę.", Set.of("3^8", "3⁸"), "Pomnóż wykładniki.", "(3²)⁴=3⁸."),
                        task("e7-pow-6", "Zapisz 6 200 000 w notacji wykładniczej.", Set.of("6.2·10^6", "6.2*10^6", "6,2·10⁶"), "Przesuń przecinek o 6 miejsc.", "6 200 000=6,2·10⁶."),
                        task("e7-pow-7", "Oblicz √144.", Set.of("12"), "Jaka liczba do kwadratu daje 144?", "√144=12."),
                        task("e7-pow-8", "Uprość √72.", Set.of("6√2", "6sqrt2"), "72=36·2.", "√72=6√2.")
                )
        );
    }

    private TopicContent gradeSevenPrisms() {
        return new TopicContent(
                "g7-prisms", 7, "Graniastosłupy",
                "Przykłady i własności graniastosłupów, siatki, pola powierzchni, jednostki objętości i objętość.",
                List.of(
                        lessonWithExamples("l7-prism-properties", "Przykłady graniastosłupów", "Graniastosłup ma dwie przystające i równoległe podstawy, a ściany boczne łączą odpowiadające boki.", List.of("Graniastosłup trójkątny ma 5 ścian, 9 krawędzi i 6 wierzchołków.", "Graniastosłup sześciokątny ma 8 ścian, 18 krawędzi i 12 wierzchołków.", "Sześcian jest szczególnym graniastosłupem prawidłowym czworokątnym."), "Rozpoznaj n-kąt w podstawie.", "Użyj zależności: n+2 ściany, 3n krawędzi i 2n wierzchołków.", "Sprawdź równoległość podstaw."),
                        lessonWithExamples("l7-prism-nets-area", "Siatki i pole powierzchni", "Siatka zawiera dwie podstawy oraz prostokątne ściany boczne, a pole całkowite to Pc=2Pp+Pb.", List.of("Prostopadłościan 3×4×5 cm → Pc=2·(12+15+20)=94 cm².", "Graniastosłup ma Pp=18 cm² i Pb=70 cm² → Pc=106 cm².", "Sześcian a=6 cm → Pc=6·36=216 cm²."), "Oblicz pole jednej podstawy.", "Zsumuj pola ścian bocznych.", "Dodaj dwie podstawy i pole boczne."),
                        lessonWithExamples("l7-volume-units", "Jednostki objętości", "Przy zamianie jednostek objętości przelicznik długości podnosimy do trzeciej potęgi.", List.of("1 m³=1000 dm³.", "4,2 dm³=4200 cm³.", "750 cm³=0,75 dm³=0,75 l."), "Zapisz przelicznik długości.", "Podnieś go do trzeciej potęgi.", "Pomnóż lub podziel, pamiętając że 1 dm³=1 l."),
                        lessonWithExamples("l7-prism-volume", "Objętość graniastosłupa", "Objętość każdego graniastosłupa obliczamy jako V=Pp·H.", List.of("Pp=24 cm², H=7 cm → V=168 cm³.", "Graniastosłup o podstawie trójkąta a=8, h=5 cm i H=10 cm → Pp=20 cm², V=200 cm³.", "V=360 cm³ i Pp=45 cm² → H=8 cm."), "Oblicz pole podstawy.", "Pomnóż je przez wysokość graniastosłupa.", "Przy szukaniu brakującej wielkości przekształć V=Pp·H." )
                ),
                List.of(
                        task("e7-prism-1", "Ile krawędzi ma graniastosłup pięciokątny?", Set.of("15", "piętnaście", "pietnascie"), "Użyj 3n.", "Ma 15 krawędzi."),
                        task("e7-prism-2", "Ile wierzchołków ma graniastosłup ośmiokątny?", Set.of("16", "szesnaście", "szesnascie"), "Użyj 2n.", "Ma 16 wierzchołków."),
                        task("e7-prism-3", "Oblicz pole powierzchni sześcianu o krawędzi 5 cm.", Set.of("150", "150cm2", "150cm²"), "Użyj 6a².", "6·25=150 cm²."),
                        task("e7-prism-4", "Graniastosłup ma pole podstawy 20 cm² i pole boczne 84 cm². Oblicz pole całkowite.", Set.of("124", "124cm2", "124cm²"), "Pc=2Pp+Pb.", "40+84=124 cm²."),
                        task("e7-prism-5", "2,5 dm³ to ile cm³?", Set.of("2500", "2500cm3", "2500cm³"), "Pomnóż przez 1000.", "2,5 dm³=2500 cm³."),
                        task("e7-prism-6", "Graniastosłup ma pole podstawy 32 cm² i wysokość 9 cm. Oblicz objętość.", Set.of("288", "288cm3", "288cm³"), "Użyj V=Pp·H.", "32·9=288 cm³."),
                        task("e7-prism-7", "Podstawa graniastosłupa jest trójkątem o podstawie 10 cm i wysokości 6 cm. Wysokość bryły to 8 cm. Oblicz objętość.", Set.of("240", "240cm3", "240cm³"), "Najpierw pole trójkąta.", "Pp=30 cm², więc V=30·8=240 cm³."),
                        task("e7-prism-8", "Objętość wynosi 420 cm³, a pole podstawy 35 cm². Oblicz wysokość.", Set.of("12", "12cm"), "Podziel V przez Pp.", "420:35=12 cm.")
                )
        );
    }

    private TopicContent gradeSevenStatistics() {
        return new TopicContent(
                "g7-statistics", 7, "Statystyka",
                "Odczytywanie, zbieranie i opracowywanie danych, średnia arytmetyczna oraz zdarzenia losowe.",
                List.of(
                        lessonWithExamples("l7-read-statistics", "Odczytywanie danych statystycznych", "Tabele i wykresy analizujemy przez tytuł, legendę, jednostki, skalę oraz porównanie wartości.", List.of("Sprzedaż 12, 18, 15 sztuk → razem 45.", "Wartość wzrosła z 40 do 52 → wzrost o 12, czyli 30% wartości początkowej.", "Na wykresie 24 z 80 osób wybrało A → 30%."), "Przeczytaj tytuł, legendę i skalę.", "Odczytaj dokładne wartości.", "Wykonaj wymagane porównanie, sumę lub procent."),
                        lessonWithExamples("l7-arithmetic-mean", "Średnia arytmetyczna", "Średnia to suma wszystkich wartości podzielona przez ich liczbę.", List.of("Oceny 3,4,5,4 → średnia (3+4+5+4):4=4.", "Temperatury 12,15,18 → średnia 45:3=15°C.", "Średnia pięciu liczb wynosi 8 → ich suma to 5·8=40."), "Dodaj wszystkie wartości.", "Policz liczbę obserwacji.", "Podziel sumę przez liczbę obserwacji i sprawdź jednostkę."),
                        lessonWithExamples("l7-collect-data", "Zbieranie i opracowywanie danych", "Dane porządkujemy, liczymy częstości i przedstawiamy w tabeli albo na odpowiednim wykresie.", List.of("Dane 2,3,2,5,3,2 → liczba 2 występuje 3 razy.", "W grupie 20 osób 8 wybrało autobus → częstość 8/20=40%.", "Zmiany w czasie najlepiej pokazuje wykres liniowy, a udziały całości — kołowy."), "Określ badaną cechę i zbierz dane.", "Uporządkuj je oraz policz częstości.", "Dobierz tabelę lub wykres do rodzaju informacji."),
                        lessonWithExamples("l7-random-events", "Zdarzenia losowe", "Prawdopodobieństwo w prostych doświadczeniach to liczba wyników sprzyjających podzielona przez liczbę wszystkich jednakowo możliwych wyników.", List.of("Rzut monetą: P(orzeł)=1/2.", "Rzut kostką: P(liczba parzysta)=3/6=1/2.", "W worku 3 czerwone i 7 niebieskich kul: P(czerwona)=3/10."), "Wypisz wszystkie możliwe wyniki.", "Policz wyniki sprzyjające.", "Zapisz iloraz i skróć ułamek." )
                ),
                List.of(
                        task("e7-stat-1", "Dane to 7, 9, 6, 8. Oblicz ich sumę.", Set.of("30"), "Dodaj cztery liczby.", "Suma wynosi 30."),
                        task("e7-stat-2", "Oblicz średnią liczb 4, 7, 9 i 12.", Set.of("8"), "Suma to 32, podziel przez 4.", "Średnia wynosi 8."),
                        task("e7-stat-3", "Średnia pięciu liczb wynosi 14. Jaka jest ich suma?", Set.of("70"), "Pomnóż średnią przez liczbę danych.", "5·14=70."),
                        task("e7-stat-4", "Wśród danych 2, 4, 2, 5, 2, 4 ile razy występuje liczba 2?", Set.of("3", "trzy"), "Policz wystąpienia.", "Liczba 2 występuje 3 razy."),
                        task("e7-stat-5", "18 z 60 ankietowanych wybrało rower. Jaki to procent?", Set.of("30", "30%"), "18:60·100%.", "To 30%."),
                        task("e7-stat-6", "Jakie jest prawdopodobieństwo wyrzucenia 6 na zwykłej kostce?", Set.of("1/6"), "Jeden wynik sprzyjający z sześciu.", "P=1/6."),
                        task("e7-stat-7", "Jakie jest prawdopodobieństwo wyrzucenia liczby większej od 4 na kostce?", Set.of("1/3", "2/6"), "Sprzyjają wyniki 5 i 6.", "2/6=1/3."),
                        task("e7-stat-8", "W pudełku są 4 białe i 6 czarnych kul. Jakie jest prawdopodobieństwo wylosowania białej?", Set.of("2/5", "4/10"), "Cztery sprzyjające wyniki z dziesięciu.", "4/10=2/5." )
                )
        );
    }

    private List<TopicContent> createGradeEightTopics() {
        return List.of(
                gradeEightNumbersAndOperations(),
                gradeEightAlgebraAndEquations(),
                gradeEightPlaneGeometry(),
                gradeEightMathApplications(),
                gradeEightPrismsAndPyramids(),
                gradeEightSymmetry(),
                gradeEightCircles(),
                gradeEightProbability()
        );
    }

    private TopicContent gradeEightNumbersAndOperations() {
        return new TopicContent(
                "g8-numbers-operations", 8, "Liczby i działania",
                "System rzymski, własności liczb naturalnych, porównywanie liczb oraz działania na potęgach i pierwiastkach.",
                List.of(
                        lessonWithExamples("l8-roman-system", "System rzymski", "Podstawowa ściąga: I=1, V=5, X=10, L=50, C=100, D=500 i M=1000. Te wartości trzeba znać przed odczytywaniem liczb.", List.of("VIII = V + I + I + I = 5+1+1+1 = 8. Znaki po większym dodajemy.", "XIV = X + IV = 10 + (5-1) = 14. Para IV oznacza 4.", "MCMXCIV = M + CM + XC + IV = 1000+900+90+4 = 1994."), "Zapamiętaj wartości: I=1, V=5, X=10, L=50, C=100, D=500, M=1000.", "Dodawaj, gdy mniejszy znak jest po większym: VI=6, XV=15, LX=60. Znaki I, X, C i M można zwykle powtórzyć najwyżej trzy razy.", "Odejmuj tylko w parach: IV=4, IX=9, XL=40, XC=90, CD=400 i CM=900. Potem dodaj wszystkie części."),
                        lessonWithExamples("l8-natural-properties", "Własności liczb naturalnych", "Cechy podzielności, rozkład na czynniki pierwsze oraz NWD i NWW pomagają badać liczby.", List.of("756 dzieli się przez 9, bo 7+5+6=18.", "180=2²·3²·5.", "NWD(84,126)=42, a NWW(12,18)=36."), "Sprawdź cechy podzielności.", "Rozłóż liczby na czynniki pierwsze.", "Dla NWD wybierz wspólne czynniki, a dla NWW wszystkie potrzebne czynniki."),
                        lessonWithExamples("l8-compare-numbers", "Porównywanie i przybliżanie liczb", "Porównujemy liczby po sprowadzeniu ich do wygodnej postaci, a zaokrąglenie kontrolujemy pierwszą odrzucaną cyfrą.", List.of("√50 jest między 7 i 8, bo 49<50<64.", "3/7≈0,4286, więc do części setnych 0,43.", "2√3≈2·1,732=3,464."), "Zamień liczby na wspólną postać dziesiętną albo oszacuj pierwiastek.", "Porównaj wartości lub ich kwadraty.", "Przy zaokrąglaniu sprawdź pierwszą odrzucaną cyfrę."),
                        lessonWithExamples("l8-number-operations", "Działania na liczbach", "W złożonych działaniach stosujemy kolejność działań, prawa znaków i dokładny zapis ułamków.", List.of("-3/4+5/6=-9/12+10/12=1/12.", "2-[3-2·(-4)]=2-(3+8)=-9.", "1 1/2:3/5 = 3/2·5/3 = 5/2 = 2 1/2."), "Oblicz nawiasy i potęgi.", "Sprowadź ułamki do wspólnego mianownika lub użyj odwrotności.", "Skróć wynik i sprawdź znak."),
                        lessonWithExamples("l8-powers-roots-operations", "Działania na potęgach i pierwiastkach", "Stosujemy prawa potęg i wyłączamy pełne kwadraty spod pierwiastka.", List.of("2⁵·2³:2⁴=2⁴=16.", "√108=√(36·3)=6√3.", "3√2+5√2-√2=7√2."), "Połącz potęgi o tej samej podstawie.", "Rozłóż liczbę pod pierwiastkiem na pełny kwadrat i pozostały czynnik.", "Dodawaj tylko jednakowe pierwiastki." )
                ),
                List.of(
                        task("e8-num-1", "Zapisz liczbę 49 znakami rzymskimi.", Set.of("xlix"), "40 to XL, a 9 to IX.", "49=XLIX."),
                        task("e8-num-2", "Odczytaj liczbę rzymską MCDL.", Set.of("1450", "1 450"), "M=1000, CD=400, L=50.", "MCDL=1450."),
                        task("e8-num-3", "Rozłóż 72 na czynniki pierwsze.", Set.of("2^3·3^2", "2³·3²", "2*2*2*3*3"), "Dziel kolejno przez 2 i 3.", "72=2³·3²."),
                        task("e8-num-4", "Oblicz NWD(48, 72).", Set.of("24"), "Wypisz wspólne czynniki pierwsze.", "NWD=24."),
                        task("e8-num-5", "Oblicz -5/6 + 3/4.", Set.of("-1/12"), "Wspólny mianownik to 12.", "-10/12+9/12=-1/12."),
                        task("e8-num-6", "Oblicz 2³ · 2⁵ : 2⁴.", Set.of("16", "2^4", "2⁴"), "Dodaj i odejmij wykładniki.", "2^(3+5-4)=2⁴=16."),
                        task("e8-num-7", "Uprość √75.", Set.of("5√3", "5sqrt3"), "75=25·3.", "√75=5√3."),
                        task("e8-num-8", "Uprość 4√2 + 3√2 - √2.", Set.of("6√2", "6sqrt2"), "Dodaj współczynniki.", "Wynik to 6√2.")
                )
        );
    }

    private TopicContent gradeEightAlgebraAndEquations() {
        return new TopicContent(
                "g8-algebra-equations", 8, "Wyrażenia algebraiczne i równania",
                "Przekształcenia algebraiczne, równania, proporcje i wielkości wprost proporcjonalne.",
                List.of(
                        lessonWithExamples("l8-algebra-transformations", "Przekształcenia algebraiczne", "Usuwamy nawiasy, redukujemy wyrazy podobne oraz mnożymy sumy algebraiczne.", List.of("3(2x-5)-2(x+1)=6x-15-2x-2=4x-17.", "(x+3)(x-2)=x²+x-6.", "5a²b·(-2ab³)=-10a³b⁴."), "Usuń nawiasy zgodnie z prawem rozdzielności.", "Pomnóż każdy wyraz przez każdy wyraz.", "Zredukuj wyrazy podobne i uporządkuj potęgi."),
                        lessonWithExamples("l8-equations", "Równania", "Rozwiązujemy równania liniowe, usuwając nawiasy i mianowniki oraz wykonując te same działania po obu stronach.", List.of("4x-7=21 → 4x=28 → x=7.", "3(x-2)=2x+5 → 3x-6=2x+5 → x=11.", "x/3+1/2=5/6 → 2x+3=5 → x=1."), "Usuń nawiasy lub pomnóż równanie przez wspólny mianownik.", "Zbierz wyrazy z x po jednej stronie.", "Podziel przez współczynnik i sprawdź rozwiązanie."),
                        lessonWithExamples("l8-proportions", "Proporcje", "W proporcji iloczyn wyrazów skrajnych jest równy iloczynowi wyrazów środkowych.", List.of("x/5=6/15 → 15x=30 → x=2.", "3:4=9:x → 3x=36 → x=12.", "Skala 1:25 000 i 8 cm na mapie → 8·25 000 cm=2 km."), "Zapisz proporcję w tej samej kolejności wielkości.", "Pomnóż na krzyż.", "Rozwiąż powstałe równanie i sprawdź jednostkę."),
                        lessonWithExamples("l8-direct-proportion", "Wielkości wprost proporcjonalne", "Dwie wielkości są wprost proporcjonalne, gdy ich iloraz jest stały: y=kx.", List.of("3 kg kosztują 24 zł → k=8 zł/kg, więc 5 kg kosztuje 40 zł.", "Droga przy stałej prędkości 60 km/h: s=60t.", "y=2,5x; dla x=8 otrzymujemy y=20."), "Oblicz stały współczynnik k=y/x.", "Zapisz zależność y=kx.", "Podstaw daną wartość i oblicz brakującą." )
                ),
                List.of(
                        task("e8-alg-1", "Uprość 5x-3+2x+8.", Set.of("7x+5"), "Połącz wyrazy podobne.", "Wynik to 7x+5."),
                        task("e8-alg-2", "Wymnóż 4(2x-3).", Set.of("8x-12"), "Pomnóż oba wyrazy przez 4.", "4(2x-3)=8x-12."),
                        task("e8-alg-3", "Uprość (x+4)(x-2).", Set.of("x^2+2x-8", "x²+2x-8"), "Pomnóż każdy wyraz przez każdy.", "x²-2x+4x-8=x²+2x-8."),
                        task("e8-alg-4", "Rozwiąż 5x-9=26.", Set.of("7", "x=7"), "Dodaj 9 i podziel przez 5.", "x=7."),
                        task("e8-alg-5", "Rozwiąż 4(x-3)=2x+10.", Set.of("11", "x=11"), "Usuń nawias i zbierz x.", "4x-12=2x+10, więc x=11."),
                        task("e8-alg-6", "Rozwiąż proporcję x/6=5/15.", Set.of("2", "x=2"), "Pomnóż na krzyż.", "15x=30, więc x=2."),
                        task("e8-alg-7", "4 zeszyty kosztują 18 zł. Ile kosztuje 10 zeszytów?", Set.of("45", "45zł", "45zl"), "Jeden kosztuje 4,50 zł.", "10·4,50=45 zł."),
                        task("e8-alg-8", "Dla y=3x oblicz y, gdy x=-4.", Set.of("-12"), "Podstaw -4.", "y=3·(-4)=-12.")
                )
        );
    }

    private TopicContent gradeEightPlaneGeometry() {
        return new TopicContent(
                "g8-plane-geometry", 8, "Figury geometryczne na płaszczyźnie",
                "Trójkąty i czworokąty, twierdzenie Pitagorasa, trójkąty szczególne, układ współrzędnych i dowodzenie.",
                List.of(
                        lessonWithExamples("l8-triangles-quadrilaterals", "Trójkąty i czworokąty", "Wykorzystujemy własności kątów, boków, przekątnych oraz przystawania i podobieństwa figur.", List.of("Trójkąt równoramienny z kątem wierzchołkowym 40° ma kąty przy podstawie po 70°.", "W równoległoboku kąt 65° ma sąsiedni 115°.", "Przekątne prostokąta są równe i przecinają się w połowie."), "Rozpoznaj typ figury.", "Zapisz właściwości boków, kątów i przekątnych.", "Ułóż równanie z sumy kątów lub równych odcinków."),
                        lessonWithExamples("l8-pythagorean-theorem-full", "Twierdzenie Pitagorasa", "W trójkącie prostokątnym a²+b²=c², gdzie c jest przeciwprostokątną.", List.of("a=6, b=8 → c=√(36+64)=10.", "c=13, a=5 → b=√(169-25)=12.", "Boki 9, 12, 15: 81+144=225=15², więc trójkąt jest prostokątny."), "Wskaż przeciwprostokątną naprzeciw kąta prostego.", "Zapisz a²+b²=c² i podstaw dane.", "Oblicz pierwiastek oraz sprawdź długość."),
                        lessonWithExamples("l8-pythagoras-applications", "Zastosowania twierdzenia Pitagorasa", "Twierdzenie stosujemy do przekątnych, wysokości i odległości w figurach.", List.of("Przekątna prostokąta 5×12 cm: d=√(25+144)=13 cm.", "Drabina 10 m oparta 6 m od ściany: wysokość √(100-36)=8 m.", "Odległość punktów (1,2) i (4,6): √(3²+4²)=5."), "Narysuj trójkąt prostokątny w sytuacji.", "Oznacz znane i szukane boki.", "Zastosuj twierdzenie i odpowiedz z jednostką."),
                        lessonWithExamples("l8-square-diagonal-height", "Przekątna kwadratu i wysokość trójkąta równobocznego", "Ze szczególnych trójkątów otrzymujemy wzory d=a√2 oraz h=a√3/2.", List.of("Kwadrat a=5 cm → d=5√2 cm.", "Przekątna kwadratu 8√2 cm → a=8 cm.", "Trójkąt równoboczny a=6 cm → h=3√3 cm."), "Podziel figurę na trójkąty prostokątne.", "Zastosuj odpowiedni wzór szczególny.", "Uprość pierwiastek i zachowaj dokładną postać."),
                        lessonWithExamples("l8-special-triangles", "Trójkąty 45°–45°–90° i 30°–60°–90°", "W pierwszym boki mają proporcje 1:1:√2, a w drugim 1:√3:2.", List.of("Przyprostokątna 7 w trójkącie 45°–45°–90° → przeciwprostokątna 7√2.", "Przeciwprostokątna 10 w trójkącie 30°–60°–90° → krótsza przyprostokątna 5.", "Krótsza przyprostokątna 4 → dłuższa 4√3, przeciwprostokątna 8."), "Rozpoznaj kąty trójkąta.", "Zapisz właściwą proporcję boków.", "Pomnóż wspólny współczynnik i sprawdź najdłuższy bok."),
                        lessonWithExamples("l8-coordinate-proofs", "Odcinki w układzie współrzędnych i dowodzenie", "Współrzędne pozwalają obliczać długości i środki odcinków, a dowód opiera się na logicznym ciągu uzasadnień.", List.of("A=(-2,1), B=(4,1) → AB=6.", "Środek A=(2,-1), B=(8,5) to S=(5,2).", "Jeśli przekątne czworokąta przecinają się w połowie, to czworokąt jest równoległobokiem."), "Zapisz dane i tezę.", "Wybierz własność, wzór lub kryterium.", "Uzasadnij każdy krok i zakończ wnioskiem." )
                ),
                List.of(
                        task("e8-geo-1", "Trójkąt równoramienny ma kąt przy wierzchołku 34°. Oblicz kąt przy podstawie.", Set.of("73", "73°"), "Pozostałe 146° podziel na dwa.", "Kąt ma 73°."),
                        task("e8-geo-2", "Przyprostokątne mają 9 cm i 12 cm. Oblicz przeciwprostokątną.", Set.of("15", "15cm"), "Oblicz √(9²+12²).", "c=15 cm."),
                        task("e8-geo-3", "Przeciwprostokątna ma 17 cm, a przyprostokątna 8 cm. Oblicz drugą.", Set.of("15", "15cm"), "Oblicz √(17²-8²).", "Druga ma 15 cm."),
                        task("e8-geo-4", "Oblicz przekątną prostokąta 7 cm × 24 cm.", Set.of("25", "25cm"), "Użyj twierdzenia Pitagorasa.", "d=√625=25 cm."),
                        task("e8-geo-5", "Kwadrat ma bok 6 cm. Podaj długość przekątnej.", Set.of("6√2", "6sqrt2", "6√2cm"), "Użyj d=a√2.", "d=6√2 cm."),
                        task("e8-geo-6", "Trójkąt równoboczny ma bok 8 cm. Podaj wysokość.", Set.of("4√3", "4sqrt3", "4√3cm"), "Użyj h=a√3/2.", "h=4√3 cm."),
                        task("e8-geo-7", "Punkty A=(-3,2) i B=(5,2). Oblicz AB.", Set.of("8"), "Odejmij współrzędne x.", "AB=8."),
                        task("e8-geo-8", "Podaj środek odcinka o końcach A=(2,4), B=(8,10).", Set.of("(5,7)", "5,7"), "Uśrednij osobno współrzędne.", "Środek to (5,7).")
                )
        );
    }

    private TopicContent gradeEightMathApplications() {
        return new TopicContent(
                "g8-math-applications", 8, "Zastosowania matematyki",
                "Obliczenia procentowe, lokaty bankowe, podatki, diagramy, podział proporcjonalny i praktyczne wykresy.",
                List.of(
                        lessonWithExamples("l8-percent-applications", "Obliczenia procentowe", "Zmiany procentowe opisujemy mnożnikami, a wartość początkową odzyskujemy przez dzielenie.", List.of("Cena 320 zł po obniżce 15%: 320·0,85=272 zł.", "Kwota 500 zł po dwóch podwyżkach 10%: 500·1,1²=605 zł.", "Po obniżce 20% cena wynosi 240 zł → początkowo 240:0,8=300 zł."), "Rozpoznaj wartość początkową, zmianę i wartość końcową.", "Zastosuj mnożnik 1±p.", "Przy kilku zmianach mnożniki stosuj kolejno."),
                        lessonWithExamples("l8-banking", "Zmiana o dany procent i lokaty bankowe", "Odsetki obliczamy od kapitału, a przy kapitalizacji każda kolejna zmiana dotyczy nowej kwoty.", List.of("Lokata 4000 zł na 5% rocznie → odsetki brutto 200 zł.", "Kapitał 2000 zł przez 2 lata po 4% rocznie → 2000·1,04²=2163,20 zł.", "Wartość spadła z 250 do 225 → spadek 25/250·100%=10%."), "Zamień procent na zapis dziesiętny.", "W prostych odsetkach pomnóż kapitał przez procent.", "Przy kapitalizacji użyj kolejnych mnożników."),
                        lessonWithExamples("l8-taxes", "VAT i inne podatki", "Cena brutto zawiera podatek VAT, a cena netto jest podstawą jego naliczenia.", List.of("Netto 200 zł, VAT 23% → brutto 200·1,23=246 zł.", "Brutto 369 zł przy VAT 23% → netto 369:1,23=300 zł.", "Podatek 12% od 5000 zł podstawy → 600 zł."), "Ustal, czy dana cena jest netto czy brutto.", "Do netto dodaj VAT przez mnożnik 1+p.", "Aby odzyskać netto, podziel brutto przez 1+p."),
                        lessonWithExamples("l8-diagrams-graphs", "Czytanie diagramów i wykresów", "Odczytujemy tytuł, legendę, skalę i jednostki, a następnie obliczamy różnice, udziały lub trendy.", List.of("Sprzedaż wzrosła z 80 do 100 → o 20, czyli 25% wartości początkowej.", "Na diagramie 35% z 240 osób → 84 osoby.", "Wykres funkcji y=2x przechodzi przez punkty (0,0), (1,2), (3,6)."), "Sprawdź opisy osi, legendę i jednostki.", "Odczytaj wartości z właściwych punktów.", "Oblicz różnicę, procent albo zależność."),
                        lessonWithExamples("l8-proportional-division", "Podział proporcjonalny", "Całość dzielimy według podanego stosunku, obliczając najpierw wartość jednej części.", List.of("600 zł w stosunku 2:3 → 5 części, jedna 120 zł → 240 zł i 360 zł.", "Odcinek 42 cm w stosunku 1:2:4 → 7 części po 6 cm → 6, 12, 24 cm.", "Nagroda 900 zł proporcjonalnie do 3 i 2 punktów → 540 zł i 360 zł."), "Dodaj liczby w stosunku.", "Podziel całość przez liczbę wszystkich części.", "Pomnóż wartość części przez każdy składnik stosunku." )
                ),
                List.of(
                        task("e8-app-1", "Cena 480 zł spadła o 25%. Jaka jest nowa cena?", Set.of("360", "360zł", "360zl"), "Pomnóż przez 0,75.", "480·0,75=360 zł."),
                        task("e8-app-2", "Po podwyżce o 20% cena wynosi 600 zł. Jaka była wcześniej?", Set.of("500", "500zł", "500zl"), "Podziel przez 1,2.", "600:1,2=500 zł."),
                        task("e8-app-3", "Lokata 3000 zł ma oprocentowanie 6% rocznie. Ile wynoszą odsetki brutto po roku?", Set.of("180", "180zł", "180zl"), "Oblicz 6% z 3000.", "Odsetki to 180 zł."),
                        task("e8-app-4", "Cena netto to 400 zł, VAT 23%. Oblicz cenę brutto.", Set.of("492", "492zł", "492zl"), "Pomnóż przez 1,23.", "Cena brutto to 492 zł."),
                        task("e8-app-5", "Cena brutto to 246 zł przy VAT 23%. Oblicz cenę netto.", Set.of("200", "200zł", "200zl"), "Podziel przez 1,23.", "Cena netto to 200 zł."),
                        task("e8-app-6", "40% z 350 ankietowanych wybrało A. Ile to osób?", Set.of("140"), "Pomnóż 0,4·350.", "To 140 osób."),
                        task("e8-app-7", "Podziel 560 w stosunku 3:5. Podaj mniejszą część.", Set.of("210"), "Osiem części, każda po 70.", "Mniejsza część to 3·70=210."),
                        task("e8-app-8", "Wartość wzrosła z 120 do 150. O ile procent?", Set.of("25", "25%"), "Przyrost 30 podziel przez 120.", "Wzrost wynosi 25%.")
                )
        );
    }

    private TopicContent gradeEightPrismsAndPyramids() {
        return new TopicContent(
                "g8-prisms-pyramids", 8, "Graniastosłupy i ostrosłupy",
                "Pola powierzchni i objętości graniastosłupów, przekroje, rodzaje ostrosłupów, siatki i objętość ostrosłupa.",
                List.of(
                        lessonWithExamples("l8-prism-area-volume", "Pole powierzchni i objętość graniastosłupa", "Dla graniastosłupa Pc=2Pp+Pb oraz V=Pp·H.", List.of("Pp=24 cm², Pb=80 cm² → Pc=128 cm².", "Pp=35 cm², H=9 cm → V=315 cm³.", "V=480 cm³ i H=12 cm → Pp=40 cm²."), "Oblicz pole podstawy.", "Dla pola dodaj dwie podstawy i ściany boczne.", "Dla objętości pomnóż Pp·H."),
                        lessonWithExamples("l8-prism-sections", "Odcinki i przekroje w graniastosłupach", "Przekroje i przekątne bryły często tworzą trójkąty prostokątne.", List.of("Przekątna ściany 6×8 cm ma 10 cm.", "Przekątna prostopadłościanu 3×4×12: d=√(9+16+144)=13.", "Przekrój równoległy do podstawy graniastosłupa ma taki sam kształt i pole jak podstawa."), "Narysuj przekrój lub odcinek w odpowiedniej płaszczyźnie.", "Znajdź trójkąt prostokątny.", "Zastosuj twierdzenie Pitagorasa etapami."),
                        lessonWithExamples("l8-pyramid-types", "Rodzaje ostrosłupów", "Ostrosłup ma jedną podstawę i trójkątne ściany boczne spotykające się w wierzchołku.", List.of("Ostrosłup czworokątny ma 5 ścian, 8 krawędzi i 5 wierzchołków.", "Ostrosłup o podstawie sześciokąta ma 7 ścian i 12 krawędzi.", "W ostrosłupie prawidłowym podstawa jest wielokątem foremnym, a spodek wysokości leży w jej środku."), "Rozpoznaj n-kąt w podstawie.", "Użyj: n+1 ścian, 2n krawędzi i n+1 wierzchołków.", "Sprawdź, czy podstawa jest foremna."),
                        lessonWithExamples("l8-pyramid-nets-area", "Siatki ostrosłupów i pole powierzchni", "Siatka składa się z podstawy i trójkątnych ścian bocznych, a Pc=Pp+Pb.", List.of("Podstawa ma 36 cm², cztery ściany po 15 cm² → Pc=96 cm².", "Ostrosłup prawidłowy trójkątny ma w siatce 4 trójkąty.", "Kwadrat a=6 cm i ściany o wysokości 5 cm → Pb=4·(6·5/2)=60 cm², Pc=96 cm²."), "Narysuj podstawę i wszystkie ściany boczne.", "Oblicz ich pola jako trójkątów.", "Dodaj pole podstawy i pole boczne."),
                        lessonWithExamples("l8-pyramid-volume", "Objętość ostrosłupa", "Objętość ostrosłupa jest równa jednej trzeciej iloczynu pola podstawy i wysokości: V=Pp·H/3.", List.of("Pp=30 cm², H=9 cm → V=90 cm³.", "Kwadrat a=6 cm, H=10 cm → V=36·10/3=120 cm³.", "V=140 cm³, Pp=35 cm² → H=3V/Pp=12 cm."), "Oblicz pole podstawy.", "Pomnóż przez wysokość prostopadłą do podstawy.", "Podziel przez 3 i dopisz jednostkę sześcienną." )
                ),
                List.of(
                        task("e8-solid-1", "Graniastosłup ma pole podstawy 28 cm² i wysokość 10 cm. Oblicz objętość.", Set.of("280", "280cm3", "280cm³"), "V=Pp·H.", "V=280 cm³."),
                        task("e8-solid-2", "Graniastosłup ma Pp=20 cm² i Pb=72 cm². Oblicz Pc.", Set.of("112", "112cm2", "112cm²"), "Pc=2Pp+Pb.", "Pc=112 cm²."),
                        task("e8-solid-3", "Oblicz przekątną prostopadłościanu 3 cm × 4 cm × 12 cm.", Set.of("13", "13cm"), "Użyj d=√(a²+b²+c²).", "d=13 cm."),
                        task("e8-solid-4", "Ile krawędzi ma ostrosłup pięciokątny?", Set.of("10", "dziesięć", "dziesiec"), "Użyj 2n.", "Ma 10 krawędzi."),
                        task("e8-solid-5", "Ile ścian ma ostrosłup sześciokątny?", Set.of("7", "siedem"), "Jedna podstawa i sześć ścian bocznych.", "Ma 7 ścian."),
                        task("e8-solid-6", "Ostrosłup ma Pp=45 cm² i H=8 cm. Oblicz objętość.", Set.of("120", "120cm3", "120cm³"), "Podziel Pp·H przez 3.", "V=120 cm³."),
                        task("e8-solid-7", "Ostrosłup o kwadratowej podstawie a=9 cm ma H=4 cm. Oblicz objętość.", Set.of("108", "108cm3", "108cm³"), "Pp=81 cm².", "81·4/3=108 cm³."),
                        task("e8-solid-8", "Objętość ostrosłupa to 200 cm³, a Pp=50 cm². Oblicz wysokość.", Set.of("12", "12cm"), "H=3V/Pp.", "H=12 cm.")
                )
        );
    }

    private TopicContent gradeEightSymmetry() {
        return new TopicContent(
                "g8-symmetry", 8, "Symetrie",
                "Symetria względem prostej i punktu, osie symetrii, symetralna odcinka, dwusieczna kąta i środek symetrii.",
                List.of(
                        lessonWithExamples("l8-line-symmetry", "Symetria względem prostej", "Punkty symetryczne względem prostej leżą po przeciwnych stronach w równej odległości, a odcinek je łączący jest prostopadły do osi.", List.of("Odbicie (3,2) względem osi OY to (-3,2).", "Odbicie (-4,5) względem osi OX to (-4,-5).", "Punkt leżący na osi symetrii pozostaje na miejscu."), "Poprowadź prostopadłą od punktu do osi.", "Odmierz tę samą odległość po drugiej stronie.", "Sprawdź, czy oś jest symetralną odcinka łączącego punkty."),
                        lessonWithExamples("l8-figure-axes", "Osie symetrii figury", "Oś symetrii dzieli figurę na części nakładające się po odbiciu.", List.of("Kwadrat ma 4 osie symetrii.", "Prostokąt niebędący kwadratem ma 2 osie.", "Trójkąt równoboczny ma 3 osie, a różnoboczny nie ma żadnej."), "Wyobraź sobie złożenie figury.", "Sprawdź wszystkie kierunki przechodzące przez jej środek.", "Policz tylko osie dające dokładne pokrycie."),
                        lessonWithExamples("l8-bisectors", "Symetralna odcinka i dwusieczna kąta", "Symetralna jest prostopadła do odcinka i przechodzi przez jego środek, a dwusieczna dzieli kąt na połowy.", List.of("Odcinek 10 cm → symetralna przechodzi 5 cm od każdego końca.", "Kąt 74° podzielony dwusieczną daje po 37°.", "Punkt na symetralnej jest równo oddalony od obu końców odcinka."), "Dla odcinka wyznacz jego środek i prostopadłą.", "Dla kąta podziel jego miarę przez 2.", "Wykorzystaj równość odległości."),
                        lessonWithExamples("l8-point-symmetry", "Symetria względem punktu", "Punkt S jest środkiem odcinka AA′, gdy A i A′ są symetryczne względem S.", List.of("Odbicie A=(2,5) względem początku układu to A′=(-2,-5).", "Względem S=(1,2), punkt A=(4,6) ma obraz A′=(-2,-2).", "Środek A=(-3,1), A′=(5,7) to S=(1,4)."), "Połącz punkt z jego obrazem.", "Wyznacz środek tego odcinka.", "W układzie użyj A′=(2Sx-Ax, 2Sy-Ay)."),
                        lessonWithExamples("l8-center-symmetry", "Środek symetrii figury", "Figura ma środek symetrii, jeśli obrót o 180° wokół tego punktu nakłada figurę na siebie.", List.of("Równoległobok ma środek symetrii w punkcie przecięcia przekątnych.", "Okrąg ma środek symetrii w swoim środku.", "Trójkąt nie ma środka symetrii."), "Znajdź punkt kandydat na środek.", "Wyobraź sobie obrót figury o 180°.", "Sprawdź pary odpowiadających wierzchołków." )
                ),
                List.of(
                        task("e8-sym-1", "Odbij punkt (5,-2) względem osi OY.", Set.of("(-5,-2)", "-5,-2"), "Zmień znak współrzędnej x.", "Obraz to (-5,-2)."),
                        task("e8-sym-2", "Odbij punkt (-3,7) względem osi OX.", Set.of("(-3,-7)", "-3,-7"), "Zmień znak współrzędnej y.", "Obraz to (-3,-7)."),
                        task("e8-sym-3", "Ile osi symetrii ma prostokąt niebędący kwadratem?", Set.of("2", "dwie"), "Przechodzą przez środki przeciwległych boków.", "Ma 2 osie."),
                        task("e8-sym-4", "Ile osi symetrii ma sześciokąt foremny?", Set.of("6", "sześć", "szesc"), "Trzy przez wierzchołki i trzy przez boki.", "Ma 6 osi."),
                        task("e8-sym-5", "Dwusieczna kąta 86° dzieli go na kąty po ile stopni?", Set.of("43", "43°"), "Podziel przez 2.", "Każdy ma 43°."),
                        task("e8-sym-6", "Odbij punkt (4,-6) względem początku układu.", Set.of("(-4,6)", "-4,6"), "Zmień znaki obu współrzędnych.", "Obraz to (-4,6)."),
                        task("e8-sym-7", "Podaj środek symetrii punktów A=(2,3), A′=(8,9).", Set.of("(5,6)", "5,6"), "Uśrednij współrzędne.", "Środek to (5,6)."),
                        task("e8-sym-8", "Czy trójkąt równoboczny ma środek symetrii?", Set.of("nie"), "Sprawdź obrót o 180°.", "Nie ma środka symetrii.")
                )
        );
    }

    private TopicContent gradeEightCircles() {
        return new TopicContent(
                "g8-circles", 8, "Koła i okręgi",
                "Styczna do okręgu, wzajemne położenie okręgów, liczba π, długość okręgu i pole koła.",
                List.of(
                        lessonWithExamples("l8-circle-tangent", "Styczna do okręgu", "Styczna ma dokładnie jeden punkt wspólny z okręgiem i jest prostopadła do promienia poprowadzonego do punktu styczności.", List.of("Promień OT do punktu styczności T tworzy ze styczną kąt 90°.", "Odległość środka od stycznej jest równa promieniowi.", "Dwie styczne poprowadzone z jednego punktu zewnętrznego mają równe długości."), "Wskaż punkt styczności.", "Połącz go ze środkiem okręgu.", "Zastosuj prostopadłość lub równość odcinków stycznych."),
                        lessonWithExamples("l8-circle-positions", "Wzajemne położenie dwóch okręgów", "Porównujemy odległość d środków z sumą i różnicą promieni.", List.of("r₁=3, r₂=5, d=8 → styczne zewnętrznie.", "r₁=6, r₂=2, d=3<4 → jeden okrąg leży wewnątrz drugiego bez punktów wspólnych.", "r₁=4, r₂=5, d=6 → dwa punkty wspólne, bo 1<6<9."), "Oblicz r₁+r₂ oraz |r₁-r₂|.", "Porównaj z odległością d.", "Określ liczbę punktów wspólnych."),
                        lessonWithExamples("l8-circumference-pi", "Liczba π i długość okręgu", "Stosunek obwodu okręgu do jego średnicy jest równy π, dlatego L=2πr=πd.", List.of("r=5 cm → L=10π cm≈31,4 cm.", "d=12 m → L=12π m.", "L=18π cm → r=9 cm."), "Odczytaj promień lub średnicę.", "Wybierz L=2πr albo L=πd.", "Podaj wynik dokładny z π lub przybliżony zgodnie z poleceniem."),
                        lessonWithExamples("l8-circle-area", "Pole koła", "Pole koła o promieniu r wynosi P=πr².", List.of("r=4 cm → P=16π cm².", "d=10 m → r=5 m, więc P=25π m².", "P=49π cm² → r=7 cm."), "Wyznacz promień.", "Podnieś go do kwadratu i pomnóż przez π.", "Dopisz jednostkę kwadratową." )
                ),
                List.of(
                        task("e8-circle-1", "Jaki kąt tworzy promień ze styczną w punkcie styczności?", Set.of("90", "90°", "prosty"), "Są prostopadłe.", "Kąt ma 90°."),
                        task("e8-circle-2", "Okręgi mają promienie 4 i 7, a odległość środków 11. Jak są położone?", Set.of("stycznezewnętrznie", "styczne zewnętrznie"), "4+7=11.", "Są styczne zewnętrznie."),
                        task("e8-circle-3", "Oblicz długość okręgu o promieniu 6 cm. Podaj wynik z π.", Set.of("12π", "12pi", "12πcm"), "L=2πr.", "L=12π cm."),
                        task("e8-circle-4", "Oblicz długość okręgu o średnicy 9 m. Podaj wynik z π.", Set.of("9π", "9pi", "9πm"), "L=πd.", "L=9π m."),
                        task("e8-circle-5", "Oblicz pole koła o promieniu 5 cm. Podaj wynik z π.", Set.of("25π", "25pi", "25πcm2", "25πcm²"), "P=πr².", "P=25π cm²."),
                        task("e8-circle-6", "Koło ma średnicę 14 cm. Oblicz pole z π.", Set.of("49π", "49pi", "49πcm2", "49πcm²"), "Promień to 7 cm.", "P=49π cm²."),
                        task("e8-circle-7", "Długość okręgu wynosi 20π cm. Oblicz promień.", Set.of("10", "10cm"), "2πr=20π.", "r=10 cm."),
                        task("e8-circle-8", "Pole koła wynosi 64π cm². Oblicz promień.", Set.of("8", "8cm"), "r²=64.", "r=8 cm.")
                )
        );
    }

    private TopicContent gradeEightProbability() {
        return new TopicContent(
                "g8-probability", 8, "Rachunek prawdopodobieństwa",
                "Zbiory wyników, zdarzenia losowe oraz prawdopodobieństwo doświadczeń jedno- i wieloetapowych.",
                List.of(
                        lessonWithExamples("l8-outcomes-events", "Ile jest możliwości?", "Wyniki doświadczenia wypisujemy systematycznie, korzystając z tabeli, drzewa albo reguły mnożenia.", List.of("2 koszulki i 3 pary spodni → 2·3=6 zestawów.", "Dwucyfrowe kody z cyfr 1,2,3 bez powtórzeń → 3·2=6 kodów.", "Dwa rzuty monetą → OO, OR, RO, RR, czyli 4 wyniki."), "Rozbij wybór na kolejne etapy.", "Policz możliwości na każdym etapie.", "Pomnóż liczby możliwości lub wypisz drzewo."),
                        lessonWithExamples("l8-basic-probability", "Obliczanie prawdopodobieństwa", "Dla jednakowo możliwych wyników P(A)=liczba wyników sprzyjających/liczba wszystkich wyników.", List.of("Kostka: P(liczba parzysta)=3/6=1/2.", "Talia liczb 1–10: P(liczba pierwsza)=4/10=2/5.", "Worek 3 czerwone i 5 niebieskich kul: P(czerwona)=3/8."), "Wypisz przestrzeń wszystkich wyników.", "Policz wyniki spełniające warunek.", "Zapisz iloraz i skróć ułamek."),
                        lessonWithExamples("l8-multistage-probability", "Prawdopodobieństwo w kilku etapach", "Wyniki wieloetapowe przedstawiamy na drzewie, a prawdopodobieństwa kolejnych niezależnych etapów mnożymy.", List.of("Dwa rzuty monetą: P(dwa orły)=1/2·1/2=1/4.", "Dwa rzuty kostką: P(suma 7)=6/36=1/6.", "Losowanie cyfry 1–3 i litery A–B: P(2B)=1/3·1/2=1/6."), "Narysuj drzewo lub tabelę wyników.", "Policz wszystkie jednakowo możliwe pary.", "Dodaj prawdopodobieństwa sprzyjających gałęzi albo policz ich udział." )
                ),
                List.of(
                        task("e8-prob-1", "Ile wyników ma doświadczenie polegające na dwóch rzutach monetą?", Set.of("4", "cztery"), "Każdy rzut ma 2 wyniki.", "2·2=4."),
                        task("e8-prob-2", "Masz 3 koszulki i 4 pary spodni. Ile zestawów możesz utworzyć?", Set.of("12"), "Użyj reguły mnożenia.", "3·4=12."),
                        task("e8-prob-3", "Jakie jest prawdopodobieństwo wyrzucenia liczby nieparzystej na kostce?", Set.of("1/2", "3/6"), "Sprzyjają 1,3,5.", "P=3/6=1/2."),
                        task("e8-prob-4", "Jakie jest prawdopodobieństwo wyrzucenia liczby większej od 4 na kostce?", Set.of("1/3", "2/6"), "Sprzyjają 5 i 6.", "P=2/6=1/3."),
                        task("e8-prob-5", "W worku są 2 białe i 6 czarnych kul. Prawdopodobieństwo białej?", Set.of("1/4", "2/8"), "Dwie z ośmiu.", "P=2/8=1/4."),
                        task("e8-prob-6", "Dwa razy rzucamy monetą. Prawdopodobieństwo dwóch reszek?", Set.of("1/4"), "Jedna z czterech par wyników.", "P=1/4."),
                        task("e8-prob-7", "Rzucamy dwiema kostkami. Ile jest wszystkich par wyników?", Set.of("36"), "Każda kostka ma 6 wyników.", "6·6=36."),
                        task("e8-prob-8", "Rzucamy dwiema kostkami. Prawdopodobieństwo sumy 12?", Set.of("1/36"), "Tylko para (6,6).", "P=1/36." )
                )
        );
    }

    private LessonContent lesson(
            String id,
            String title,
            String introduction,
            String example,
            String... steps
    ) {
        return new LessonContent(id, title, introduction, List.of(steps), List.of(example));
    }

    private LessonContent lessonWithExamples(
            String id,
            String title,
            String introduction,
            List<String> examples,
            String... steps
    ) {
        return new LessonContent(id, title, introduction, List.of(steps), examples);
    }

    private ExerciseContent task(
            String id,
            String question,
            Set<String> acceptedAnswers,
            String hint,
            String explanation
    ) {
        return new ExerciseContent(
                id, "Rozwiąż zadanie.", question, "MEDIUM", hint, acceptedAnswers, explanation
        );
    }

    private List<TopicContent> createTopics() {
        return List.of(
                new TopicContent(
                        "g1-addition-subtraction",
                        1,
                        "Dodawanie i odejmowanie",
                        "Liczenie oraz wykonywanie prostych działań w zakresie do 20.",
                        List.of(new LessonContent(
                                "l1-addition-within-20",
                                "Dodawanie i odejmowanie do 20",
                                "Dodawanie łączy liczby, a odejmowanie pokazuje, ile zostaje.",
                                List.of(
                                        "Przeczytaj uważnie działanie.",
                                        "Policz elementy lub wykonaj działanie w pamięci.",
                                        "Sprawdź wynik działaniem odwrotnym."
                                ),
                                "7 + 5 = 12, ponieważ po dodaniu pięciu do siedmiu otrzymujemy dwanaście."
                        )),
                        List.of(
                                new ExerciseContent(
                                        "e1-add-7-5", "Oblicz sumę.", "7 + 5 = ?", "EASY",
                                        "Zacznij od 7 i dolicz 5.", Set.of("12"),
                                        "7 + 5 = 12."
                                ),
                                new ExerciseContent(
                                        "e1-sub-14-6", "Oblicz różnicę.", "14 - 6 = ?", "EASY",
                                        "Cofnij się o 6 od liczby 14.", Set.of("8"),
                                        "14 - 6 = 8."
                                )
                        )
                ),
                new TopicContent(
                        "g2-multiplication-table",
                        2,
                        "Tabliczka mnożenia",
                        "Mnożenie jako szybki sposób wielokrotnego dodawania tej samej liczby.",
                        List.of(new LessonContent(
                                "l2-multiplication-basics",
                                "Na czym polega mnożenie?",
                                "Mnożenie zastępuje wielokrotne dodawanie jednakowych składników.",
                                List.of(
                                        "Odczytaj liczbę równych grup.",
                                        "Sprawdź, ile elementów znajduje się w jednej grupie.",
                                        "Pomnóż liczbę grup przez liczbę elementów."
                                ),
                                "4 · 3 oznacza cztery grupy po trzy elementy, czyli 3 + 3 + 3 + 3 = 12."
                        )),
                        List.of(
                                new ExerciseContent(
                                        "e2-mul-4-6", "Wykonaj mnożenie.", "4 · 6 = ?", "EASY",
                                        "Dodaj liczbę 6 cztery razy.", Set.of("24"),
                                        "4 · 6 = 24."
                                ),
                                new ExerciseContent(
                                        "e2-mul-7-8", "Wykonaj mnożenie.", "7 · 8 = ?", "MEDIUM",
                                        "Przypomnij sobie tabliczkę mnożenia przez 7.", Set.of("56"),
                                        "7 · 8 = 56."
                                )
                        )
                ),
                new TopicContent(
                        "g3-division",
                        3,
                        "Dzielenie",
                        "Dzielenie liczb naturalnych i sprawdzanie wyniku za pomocą mnożenia.",
                        List.of(new LessonContent(
                                "l3-division-basics",
                                "Dzielenie na równe części",
                                "Dzielenie mówi, ile równych grup można utworzyć albo ile elementów ma każda grupa.",
                                List.of(
                                        "Odczytaj dzielną i dzielnik.",
                                        "Znajdź liczbę, która pomnożona przez dzielnik daje dzielną.",
                                        "Sprawdź wynik przez mnożenie."
                                ),
                                "24 : 6 = 4, ponieważ 4 · 6 = 24."
                        )),
                        List.of(
                                new ExerciseContent(
                                        "e3-div-24-6", "Wykonaj dzielenie.", "24 : 6 = ?", "EASY",
                                        "Jaka liczba pomnożona przez 6 daje 24?", Set.of("4"),
                                        "24 : 6 = 4, bo 4 · 6 = 24."
                                ),
                                new ExerciseContent(
                                        "e3-div-35-5", "Wykonaj dzielenie.", "35 : 5 = ?", "EASY",
                                        "Jaka liczba pomnożona przez 5 daje 35?", Set.of("7"),
                                        "35 : 5 = 7, bo 7 · 5 = 35."
                                )
                        )
                ),
                new TopicContent(
                        "g4-fractions",
                        4,
                        "Ułamki zwykłe",
                        "Rozumienie licznika, mianownika oraz wykonywanie prostych działań na ułamkach.",
                        List.of(new LessonContent(
                                "l4-fractions-basics",
                                "Czym jest ułamek?",
                                "Ułamek opisuje część całości podzielonej na równe części.",
                                List.of(
                                        "Mianownik mówi, na ile równych części podzielono całość.",
                                        "Licznik mówi, ile takich części wybrano.",
                                        "Zapisz licznik nad kreską ułamkową, a mianownik pod kreską."
                                ),
                                "W ułamku 3/4 liczba 4 oznacza cztery równe części, a 3 oznacza trzy wybrane części."
                        )),
                        List.of(
                                new ExerciseContent(
                                        "e4-fraction-half", "Zapisz odpowiedź jako ułamek.",
                                        "Jedna z dwóch równych części to jaki ułamek?", "EASY",
                                        "Licznik to 1, a mianownik to 2.", Set.of("1/2", "0.5"),
                                        "Jedna z dwóch równych części to 1/2."
                                ),
                                new ExerciseContent(
                                        "e4-fraction-add", "Dodaj ułamki o równych mianownikach.",
                                        "2/7 + 3/7 = ?", "MEDIUM",
                                        "Dodaj liczniki, a mianownik pozostaw bez zmian.", Set.of("5/7"),
                                        "2/7 + 3/7 = 5/7."
                                )
                        )
                ),
                new TopicContent(
                        "g5-decimals",
                        5,
                        "Ułamki dziesiętne",
                        "Zapisywanie, porównywanie i wykonywanie działań na liczbach dziesiętnych.",
                        List.of(new LessonContent(
                                "l5-decimal-addition",
                                "Dodawanie liczb dziesiętnych",
                                "Przy dodawaniu liczb dziesiętnych przecinki zapisujemy jeden pod drugim.",
                                List.of(
                                        "Zapisz liczby tak, aby przecinki znalazły się w jednej kolumnie.",
                                        "W razie potrzeby dopisz zera na końcu części dziesiętnej.",
                                        "Dodawaj kolumnami tak jak liczby naturalne."
                                ),
                                "3,5 + 1,2 = 4,7."
                        )),
                        List.of(
                                new ExerciseContent(
                                        "e5-decimal-add", "Oblicz.", "3,5 + 1,2 = ?", "EASY",
                                        "Ustaw przecinki jeden pod drugim.", Set.of("4.7"),
                                        "3,5 + 1,2 = 4,7."
                                ),
                                new ExerciseContent(
                                        "e5-decimal-sub", "Oblicz.", "8,4 - 2,9 = ?", "MEDIUM",
                                        "Odejmuj cyfry w tych samych rzędach.", Set.of("5.5"),
                                        "8,4 - 2,9 = 5,5."
                                )
                        )
                ),
                new TopicContent(
                        "g6-percentages",
                        6,
                        "Procenty",
                        "Obliczanie procentu danej liczby i rozwiązywanie prostych zadań procentowych.",
                        List.of(new LessonContent(
                                "l6-percentage-of-number",
                                "Jak obliczyć procent liczby?",
                                "Procent oznacza setną część całości. Aby obliczyć procent liczby, zamieniamy go na ułamek lub liczbę dziesiętną.",
                                List.of(
                                        "Zamień procent na ułamek o mianowniku 100.",
                                        "Pomnóż otrzymany ułamek przez daną liczbę.",
                                        "Uprość obliczenia i zapisz wynik."
                                ),
                                "25% z 80 to 25/100 · 80 = 20."
                        )),
                        List.of(
                                new ExerciseContent(
                                        "e6-percent-25-80", "Oblicz procent liczby.", "Ile wynosi 25% z 80?", "EASY",
                                        "25% to jedna czwarta.", Set.of("20"),
                                        "25% z 80 = 0,25 · 80 = 20."
                                ),
                                new ExerciseContent(
                                        "e6-percent-10-350", "Oblicz procent liczby.", "Ile wynosi 10% z 350?", "EASY",
                                        "Aby znaleźć 10%, podziel liczbę przez 10.", Set.of("35"),
                                        "10% z 350 = 350 : 10 = 35."
                                )
                        )
                ),
                new TopicContent(
                        "g7-equations",
                        7,
                        "Równania",
                        "Rozwiązywanie prostych równań z jedną niewiadomą.",
                        List.of(new LessonContent(
                                "l7-equations-basics",
                                "Równania pierwszego stopnia",
                                "Rozwiązaniem równania jest liczba, która po podstawieniu za niewiadomą daje prawdziwą równość.",
                                List.of(
                                        "Wykonaj działanie odwrotne po obu stronach równania.",
                                        "Doprowadź do pozostawienia niewiadomej po jednej stronie.",
                                        "Sprawdź wynik przez podstawienie."
                                ),
                                "x + 5 = 12, więc odejmujemy 5 po obu stronach i otrzymujemy x = 7."
                        )),
                        List.of(
                                new ExerciseContent(
                                        "e7-equation-x-plus-5", "Rozwiąż równanie.",
                                        "x + 5 = 12. Ile wynosi x?", "EASY",
                                        "Odejmij 5 od obu stron równania.", Set.of("7", "x=7"),
                                        "x + 5 = 12, więc x = 12 - 5 = 7."
                                ),
                                new ExerciseContent(
                                        "e7-equation-3x", "Rozwiąż równanie.",
                                        "3x = 18. Ile wynosi x?", "EASY",
                                        "Podziel obie strony równania przez 3.", Set.of("6", "x=6"),
                                        "3x = 18, więc x = 18 : 3 = 6."
                                )
                        )
                ),
                new TopicContent(
                        "g8-pythagorean-theorem",
                        8,
                        "Twierdzenie Pitagorasa",
                        "Obliczanie długości boków trójkąta prostokątnego.",
                        List.of(new LessonContent(
                                "l8-pythagorean-theorem",
                                "Jak stosować twierdzenie Pitagorasa?",
                                "W trójkącie prostokątnym suma kwadratów długości przyprostokątnych jest równa kwadratowi długości przeciwprostokątnej.",
                                List.of(
                                        "Wskaż przyprostokątne a i b oraz przeciwprostokątną c.",
                                        "Zapisz równanie a² + b² = c².",
                                        "Podstaw dane i oblicz brakującą długość."
                                ),
                                "Dla boków 3 i 4: c² = 3² + 4² = 9 + 16 = 25, więc c = 5."
                        )),
                        List.of(
                                new ExerciseContent(
                                        "e8-pythagoras-3-4", "Oblicz przeciwprostokątną.",
                                        "Przyprostokątne mają długości 3 i 4. Ile wynosi przeciwprostokątna?", "EASY",
                                        "Oblicz pierwiastek z 3² + 4².", Set.of("5"),
                                        "c² = 3² + 4² = 25, dlatego c = 5."
                                ),
                                new ExerciseContent(
                                        "e8-pythagoras-5-12", "Oblicz przeciwprostokątną.",
                                        "Przyprostokątne mają długości 5 i 12. Ile wynosi przeciwprostokątna?", "MEDIUM",
                                        "Oblicz pierwiastek z 5² + 12².", Set.of("13"),
                                        "c² = 5² + 12² = 25 + 144 = 169, dlatego c = 13."
                                )
                        )
                )
        );
    }

    record TopicContent(
            String id,
            int gradeNumber,
            String title,
            String description,
            List<LessonContent> lessons,
            List<ExerciseContent> exercises
    ) {
    }

    record LessonContent(
            String id,
            String title,
            String introduction,
            List<String> steps,
            List<String> examples
    ) {
        private LessonContent(
                String id,
                String title,
                String introduction,
                List<String> steps,
                String example
        ) {
            this(id, title, introduction, steps, List.of(example));
        }
    }

    record ExerciseContent(
            String id,
            String instruction,
            String question,
            String difficulty,
            String hint,
            Set<String> acceptedAnswers,
            String explanation
    ) {
    }

    private record LessonEntry(String topicId, LessonContent lesson) {
    }

    private record ExerciseEntry(String topicId, ExerciseContent exercise) {
    }

    private record FractionValue(BigInteger numerator, BigInteger denominator) {
        private boolean isEquivalentTo(FractionValue other) {
            return numerator.multiply(other.denominator())
                    .equals(other.numerator().multiply(denominator));
        }
    }
}
