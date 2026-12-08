package pl.matematykapodstawowka.curriculum;

import org.springframework.stereotype.Component;
import pl.matematykapodstawowka.account.persistence.UserAccountRepository;
import pl.matematykapodstawowka.curriculum.persistence.ExerciseEntity;
import pl.matematykapodstawowka.progress.persistence.ExerciseAttemptRepository;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

@Component
public class ExerciseSessionSelector {

    public static final int SESSION_SIZE = 10;
    private static final List<String> ADAPTIVE_DIFFICULTIES = List.of(
            "EASY", "EASY", "MEDIUM", "EASY", "MEDIUM",
            "MEDIUM", "HARD", "MEDIUM", "HARD", "HARD"
    );
    private static final Set<String> LIFE_REASONING_KINDS = Set.of("MODEL", "UNITS", "MULTISTEP", "DATA");
    private static final Set<String> SPECIAL_MODES = Set.of("LIFE", "ERROR");

    private final ExerciseAttemptRepository attemptRepository;
    private final UserAccountRepository userRepository;

    public ExerciseSessionSelector(
            ExerciseAttemptRepository attemptRepository,
            UserAccountRepository userRepository
    ) {
        this.attemptRepository = attemptRepository;
        this.userRepository = userRepository;
    }

    public List<ExerciseEntity> select(
            String lessonId,
            List<ExerciseEntity> published,
            String requestedMode,
            String sessionKey,
            String requestedExerciseId,
            String principal
    ) {
        String mode = normalizeMode(requestedMode);
        List<ExerciseEntity> candidates = published.stream()
                .filter(exercise -> matchesMode(exercise, mode))
                .toList();

        if (requestedExerciseId != null && !requestedExerciseId.isBlank()) {
            return candidates.stream()
                    .filter(exercise -> requestedExerciseId.equals(exercise.getId()))
                    .findFirst()
                    .map(List::of)
                    .orElseGet(List::of);
        }

        List<ExerciseEntity> authoredCandidates = candidates.stream()
                .filter(exercise -> exercise.getId().startsWith("practice-v2-"))
                .toList();
        if (authoredCandidates.size() >= SESSION_SIZE) {
            candidates = authoredCandidates;
        }

        String stableSessionKey = sessionKey == null || sessionKey.isBlank() ? "preview" : sessionKey.trim();
        RecentUsage recentUsage = recentUsage(principal, lessonId, published);
        Set<String> recentlyAttempted = recentUsage.exerciseIds();
        Comparator<ExerciseEntity> order = Comparator
                .comparingInt((ExerciseEntity exercise) -> recentlyAttempted.contains(exercise.getId()) ? 1 : 0)
                .thenComparingInt(exercise -> recentUsage.familyCounts().getOrDefault(structureFamily(exercise), 0))
                .thenComparingInt(exercise -> exercise.getStructureFamily() == null ? 1 : 0)
                .thenComparingLong(exercise -> stableHash(stableSessionKey + ":" + exercise.getId()));
        List<ExerciseEntity> ordered = candidates.stream().sorted(order).toList();

        List<ExerciseEntity> selected = new ArrayList<>();
        Set<String> selectedIds = new HashSet<>();
        Map<String, Integer> familyCounts = new HashMap<>();
        List<String> desiredDifficulties = mode.equals("ADAPTIVE")
                ? ADAPTIVE_DIFFICULTIES
                : SPECIAL_MODES.contains(mode)
                        ? java.util.Collections.nCopies(SESSION_SIZE, null)
                        : java.util.Collections.nCopies(SESSION_SIZE, mode);

        for (String difficulty : desiredDifficulties) {
            ExerciseEntity next = bestCandidate(ordered, difficulty, selected, selectedIds, familyCounts, true);
            if (next == null) {
                next = bestCandidate(ordered, null, selected, selectedIds, familyCounts, true);
            }
            if (next == null) {
                next = bestCandidate(ordered, difficulty, selected, selectedIds, familyCounts, false);
            }
            if (next == null) {
                next = bestCandidate(ordered, null, selected, selectedIds, familyCounts, false);
            }
            if (next == null) break;
            add(next, selected, selectedIds, familyCounts);
        }

        for (ExerciseEntity exercise : ordered) {
            if (selected.size() >= Math.min(SESSION_SIZE, candidates.size())) break;
            if (selectedIds.add(exercise.getId())) {
                selected.add(exercise);
            }
        }
        return List.copyOf(selected);
    }

    static String structureFamily(ExerciseEntity exercise) {
        return exercise.getStructureFamily() != null ? exercise.getStructureFamily() : ExerciseSimilarity.structure(exercise.getQuestion());
    }

    private ExerciseEntity bestCandidate(
            List<ExerciseEntity> ordered,
            String difficulty,
            List<ExerciseEntity> selected,
            Set<String> selectedIds,
            Map<String, Integer> familyCounts,
            boolean strictDiversity
    ) {
        String previousFamily = selected.isEmpty() ? null : structureFamily(selected.getLast());
        for (ExerciseEntity candidate : ordered) {
            if (selectedIds.contains(candidate.getId())) continue;
            if (difficulty != null && !difficulty.equals(candidate.getDifficulty())) continue;
            String family = structureFamily(candidate);
            if (family.equals(previousFamily) || familyCounts.getOrDefault(family, 0) >= 2) {
                continue;
            }
            if (strictDiversity && selected.stream().anyMatch(previous ->
                    ExerciseSimilarity.similar(previous.getQuestion(), candidate.getQuestion()))) continue;
            return candidate;
        }
        return null;
    }

    private void add(
            ExerciseEntity exercise,
            List<ExerciseEntity> selected,
            Set<String> selectedIds,
            Map<String, Integer> familyCounts
    ) {
        selected.add(exercise);
        selectedIds.add(exercise.getId());
        familyCounts.merge(structureFamily(exercise), 1, Integer::sum);
    }

    private RecentUsage recentUsage(String principal, String lessonId, List<ExerciseEntity> published) {
        if (principal == null) return RecentUsage.empty();
        Map<String, String> familyByExerciseId = new HashMap<>();
        for (ExerciseEntity exercise : published) {
            familyByExerciseId.put(exercise.getId(), structureFamily(exercise));
        }
        return userRepository.findBySecurityPrincipal(principal)
                .map(user -> {
                    LinkedHashSet<String> ids = new LinkedHashSet<>();
                    Map<String, Integer> familyCounts = new HashMap<>();
                    attemptRepository.findLatestCandidatesForLesson(
                                    user.getId(), lessonId,
                                    pl.matematykapodstawowka.curriculum.persistence.ExerciseType.PRACTICE
                            ).stream()
                            .limit(30)
                            .forEach(attempt -> {
                                String exerciseId = attempt.getExerciseId();
                                ids.add(exerciseId);
                                String family = familyByExerciseId.get(exerciseId);
                                if (family != null) familyCounts.merge(family, 1, Integer::sum);
                            });
                    return new RecentUsage(Set.copyOf(ids), Map.copyOf(familyCounts));
                })
                .orElseGet(RecentUsage::empty);
    }

    private record RecentUsage(Set<String> exerciseIds, Map<String, Integer> familyCounts) {
        static RecentUsage empty() { return new RecentUsage(Set.of(), Map.of()); }
    }

    public static boolean matchesMode(ExerciseEntity exercise, String requestedMode) {
        String mode = normalizeMode(requestedMode);
        return switch (mode) {
            case "ADAPTIVE" -> true;
            case "LIFE" -> exercise.getReasoningKind() != null
                    && LIFE_REASONING_KINDS.contains(exercise.getReasoningKind());
            case "ERROR" -> "ERROR".equals(exercise.getReasoningKind());
            default -> mode.equals(exercise.getDifficulty());
        };
    }

    public static String normalizeMode(String mode) {
        if (mode == null) return "ADAPTIVE";
        String normalized = mode.trim().toUpperCase(Locale.ROOT);
        return Set.of("ADAPTIVE", "EASY", "MEDIUM", "HARD", "LIFE", "ERROR").contains(normalized)
                ? normalized
                : "ADAPTIVE";
    }

    private long stableHash(String value) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(value.getBytes(StandardCharsets.UTF_8));
            long result = 0;
            for (int index = 0; index < Long.BYTES; index++) {
                result = (result << 8) | (digest[index] & 0xffL);
            }
            return result;
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("Brak algorytmu SHA-256", exception);
        }
    }
}
