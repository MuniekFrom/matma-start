package pl.matematykapodstawowka.dailychallenge;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pl.matematykapodstawowka.account.AccountService;
import pl.matematykapodstawowka.account.persistence.UserAccountEntity;
import pl.matematykapodstawowka.account.persistence.UserAccountRepository;
import pl.matematykapodstawowka.common.error.ConflictException;
import pl.matematykapodstawowka.curriculum.CurriculumService;
import pl.matematykapodstawowka.curriculum.persistence.ExerciseRepository;
import pl.matematykapodstawowka.progress.ProgressService;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
@Service
public class DailyChallengeService {
    private static final ZoneId ZONE = ZoneId.of("Europe/Warsaw");
    private final AccountService accounts;
    private final UserAccountRepository users;
    private final DailyChallengeRepository challenges;
    private final ExerciseRepository exercises;
    private final CurriculumService curriculum;
    private final ProgressService progress;
    private final Clock clock;
    public DailyChallengeService(AccountService accounts, UserAccountRepository users,
            DailyChallengeRepository challenges, ExerciseRepository exercises, CurriculumService curriculum,
            ProgressService progress, @Qualifier("dailyChallengeClock") Clock clock) {
        this.accounts = accounts; this.users = users; this.challenges = challenges;
        this.exercises = exercises; this.curriculum = curriculum; this.progress = progress; this.clock = clock;
    }
    @Transactional
    public DailyChallengeResponse today(Authentication authentication) {
        UserAccountEntity user = lockedUser(authentication);
        LocalDate date = LocalDate.now(clock.withZone(ZONE));
        return response(user, date, assignment(user, date));
    }
    @Transactional
    public Submission submit(Authentication authentication, DailyChallengeRequest request) {
        UserAccountEntity user = lockedUser(authentication);
        LocalDate date = LocalDate.now(clock.withZone(ZONE));
        if (!date.equals(request.date())) throw new ConflictException("Rozpoczął się nowy dzień. Odśwież zadanie i spróbuj ponownie.");
        DailyChallengeEntity challenge = assignment(user, date);
        if (challenge == null || !challenge.getExercise().getId().equals(request.exerciseId()))
            throw new ConflictException("Zadanie dnia zmieniło się. Odśwież stronę.");
        if (challenge.isCompleted()) return new Submission(response(user, date, challenge), true, "Ten dzień jest już zaliczony.");
        var checked = curriculum.checkAnswer(challenge.getExercise().getId(), request.answer());
        challenge.recordAnswer(checked.correct());
        challenges.saveAndFlush(challenge);
        progress.recordExerciseAttempt(authentication, challenge.getExercise().getId(), request.answer(),
                checked.correct(), challenge.getAttempts(), request.hintUsed(), false);
        return new Submission(response(user, date, challenge), checked.correct(), checked.correct()
                ? "Brawo! Dzisiejsze zadanie zaliczone. Wróć jutro po kolejne."
                : "Jeszcze nie. Spróbuj ponownie — błąd nie odbiera szansy na zaliczenie dnia.");
    }
    private UserAccountEntity lockedUser(Authentication authentication) {
        Long userId = accounts.requireCurrentUser(authentication).getId();
        return users.lockForDailyChallenge(userId).orElseThrow();
    }
    private DailyChallengeEntity assignment(UserAccountEntity user, LocalDate date) {
        DailyChallengeEntity existing = challenges.findByUser_IdAndChallengeDate(user.getId(), date).orElse(null);
        if (existing != null && existing.isCompleted()) return existing;
        if (user.getGradeNumber() == null) return null;
        if (existing != null && existing.getGradeNumber() == user.getGradeNumber()
                && existing.getExercise().isPublished()) return existing;
        List<String> candidates = exercises.dailyChallengeCandidates(user.getGradeNumber());
        if (candidates.isEmpty()) return null;
        int index = Math.floorMod(date.toEpochDay(), candidates.size());
        String previous = challenges.findByUser_IdAndChallengeDate(user.getId(), date.minusDays(1))
                .map(item -> item.getExercise().getId()).orElse(null);
        if (candidates.size() > 1 && candidates.get(index).equals(previous)) index = (index + 1) % candidates.size();
        var exercise = exercises.findById(candidates.get(index)).orElseThrow();
        if (existing == null) existing = new DailyChallengeEntity(user, date, exercise);
        else existing.replaceExercise(exercise);
        return challenges.saveAndFlush(existing);
    }
    private DailyChallengeResponse response(UserAccountEntity user, LocalDate date, DailyChallengeEntity challenge) {
        List<LocalDate> dates = challenges.completedDates(user.getId());
        var streak = DailyChallengeStreak.from(dates, date);
        var exercise = challenge == null ? null : challenge.getExercise();
        boolean completed = challenge != null && challenge.isCompleted();
        return new DailyChallengeResponse(date, date.plusDays(1).atStartOfDay(ZONE).toInstant(),
                challenge == null ? user.getGradeNumber() : challenge.getGradeNumber(),
                challenge == null && user.getGradeNumber() == null, completed, streak.current(), streak.best(),
                dates.stream().filter(day -> !day.isBefore(date.minusDays(6)) && !day.isAfter(date)).toList(),
                exercise == null ? null : new DailyChallengeResponse.Task(exercise.getId(), exercise.getLessonId(),
                        exercise.getLesson().getTitle(), exercise.getInstruction(), exercise.getQuestion(),
                        exercise.getHint(), exercise.getDifficulty()),
                completed ? exercise.getExplanation() : null);
    }
    public record Submission(DailyChallengeResponse challenge, boolean correct, String message) {}
}
