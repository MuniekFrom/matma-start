import { StatusBar } from "expo-status-bar";
import { useEffect, useMemo, useRef, useState } from "react";
import {
  ActivityIndicator, BackHandler, KeyboardAvoidingView, Linking, Platform, Pressable,
  ScrollView, Text, TextInput, View,
} from "react-native";
import { authApi, curriculumApi, friendlyError } from "./src/api";
import { styles } from "./src/styles";
import { Achievement, AnswerResult, AppRoute, Exercise, Grade, Lesson, LessonProgressItem, Topic } from "./src/types";
import { useRemote } from "./src/useRemote";
import { AuthProvider, useAuth } from "./src/AuthContext";
import { SafeAreaProvider, SafeAreaView } from "react-native-safe-area-context";
import { FeatureHub, LabScreen, MedalsScreen, MistakesScreen, PointsScreen, TodayScreen } from "./src/FeatureScreens";

const gradeColors = ["#3267E3", "#168D6B", "#EE7658", "#8F7CF6", "#E6A42C", "#2E9EFF", "#D45178", "#405477"];

function AppHeader({ canGoBack, onBack, onAccount, userLabel }: { canGoBack: boolean; onBack: () => void; onAccount: () => void; userLabel?: string }) {
  return <View style={styles.header}>
    {canGoBack ? <Pressable accessibilityRole="button" accessibilityLabel="Wróć" onPress={onBack} style={({ pressed }) => [styles.backButton, pressed && styles.pressed]}><Text style={styles.backIcon}>‹</Text></Pressable> : <View style={styles.backPlaceholder} />}
    <View style={styles.brand}><View style={styles.brandMark}><Text style={styles.brandMarkText}>M</Text></View><View><Text style={styles.brandName}>matmastart</Text><Text style={styles.brandCaption}>Uczysz się krok po kroku</Text></View></View>
    <Pressable accessibilityRole="button" accessibilityLabel={userLabel ? `Konto ${userLabel}` : "Zaloguj się"} onPress={onAccount} style={({ pressed }) => [styles.accountButton, pressed && styles.pressed]}><Text style={styles.accountButtonText}>{userLabel?.slice(0, 1).toUpperCase() ?? "○"}</Text></Pressable>
  </View>;
}

function PrimaryButton({ label, onPress, disabled = false, compact = false }: { label: string; onPress: () => void; disabled?: boolean; compact?: boolean }) {
  return <Pressable accessibilityRole="button" disabled={disabled} onPress={onPress} style={({ pressed }) => [styles.primaryButton, compact && styles.primaryButtonCompact, disabled && styles.buttonDisabled, pressed && !disabled && styles.pressed]}>
    <Text style={styles.primaryButtonText}>{label}</Text><Text style={styles.buttonArrow}>→</Text>
  </Pressable>;
}

function ScreenState({ loading, error, onRetry }: { loading: boolean; error: string; onRetry: () => void }) {
  if (loading) return <View style={styles.state}><ActivityIndicator size="large" color="#3267E3" /><Text style={styles.stateText}>Pobieram materiał…</Text></View>;
  return <View style={styles.errorCard}><Text style={styles.errorIcon}>!</Text><Text style={styles.errorTitle}>Nie udało się wczytać materiału</Text><Text style={styles.errorText}>{error}</Text><PrimaryButton label="Spróbuj ponownie" onPress={onRetry} compact /></View>;
}

function HomeScreen({ onGrade, onFeature }: { onGrade: (gradeNumber: number) => void; onFeature: (name: "lab" | "mistakes" | "medals" | "points" | "today") => void }) {
  const { data, loading, error, reload } = useRemote((signal) => curriculumApi.grades(signal), []);
  const grades: Grade[] = data ?? Array.from({ length: 8 }, (_, index) => ({ number: index + 1, name: `Klasa ${index + 1}` }));
  return <ScrollView style={styles.screen} contentContainerStyle={styles.page} showsVerticalScrollIndicator={false}>
    <View style={styles.hero}>
      <Text style={styles.eyebrow}>MATEMATYKA • KLASY 1–8</Text>
      <Text style={styles.heroTitle}>Matematyka, którą wreszcie rozumiesz.</Text>
      <Text style={styles.heroText}>Krótkie wyjaśnienia, przykłady i ćwiczenia dopasowane do każdej lekcji.</Text>
      <View style={styles.heroFeatureRow}><View style={styles.heroFeature}><Text style={styles.heroFeatureIcon}>✓</Text><Text style={styles.heroFeatureText}>294 lekcje</Text></View><View style={styles.heroFeature}><Text style={styles.heroFeatureIcon}>✓</Text><Text style={styles.heroFeatureText}>40+ zadań na lekcję</Text></View></View>
    </View>
    <View style={styles.sectionHeading}><Text style={styles.sectionKicker}>WYBIERZ KLASĘ</Text><Text style={styles.sectionTitle}>Od czego dziś zaczynamy?</Text><Text style={styles.sectionLead}>W każdej klasie znajdziesz cały program podzielony na działy i małe kroki.</Text></View>
    {error ? <View style={styles.inlineNotice}><Text style={styles.inlineNoticeText}>{error} Pokazuję klasy zapisane w aplikacji.</Text><Pressable onPress={reload}><Text style={styles.inlineNoticeAction}>Odśwież</Text></Pressable></View> : null}
    {loading ? <ActivityIndicator color="#3267E3" style={styles.inlineLoader} /> : null}
    <View style={styles.gradeGrid}>{grades.map((grade, index) => <Pressable key={grade.number} onPress={() => onGrade(grade.number)} style={({ pressed }) => [styles.gradeCard, { borderTopColor: gradeColors[index] }, pressed && styles.cardPressed]}>
      <View style={[styles.gradeNumber, { backgroundColor: `${gradeColors[index]}18` }]}><Text style={[styles.gradeNumberText, { color: gradeColors[index] }]}>{grade.number}</Text></View><Text style={styles.gradeLabel}>Klasa {grade.number}</Text><Text style={styles.gradeAction}>Otwórz program  →</Text>
    </Pressable>)}</View>
    <FeatureHub onOpen={onFeature} />
    <View style={styles.promiseCard}><Text style={styles.promiseIcon}>◎</Text><View style={styles.flex}><Text style={styles.promiseTitle}>Ucz się we własnym tempie</Text><Text style={styles.promiseText}>Możesz wracać do lekcji i powtarzać ćwiczenia tyle razy, ile potrzebujesz.</Text></View></View>
  </ScrollView>;
}

function GradeScreen({ gradeNumber, onTopic }: { gradeNumber: number; onTopic: (topic: Topic) => void }) {
  const remote = useRemote((signal) => curriculumApi.topics(gradeNumber, signal), [gradeNumber]);
  const totals = useMemo(() => ({ lessons: remote.data?.reduce((sum, item) => sum + item.lessonCount, 0) ?? 0, exercises: remote.data?.reduce((sum, item) => sum + item.exerciseCount, 0) ?? 0 }), [remote.data]);
  return <ScrollView style={styles.screen} contentContainerStyle={styles.page} showsVerticalScrollIndicator={false}>
    <View style={styles.darkHero}><Text style={styles.darkEyebrow}>PROGRAM NAUKI</Text><View style={styles.gradeHeroRow}><View style={styles.largeGrade}><Text style={styles.largeGradeText}>{gradeNumber}</Text></View><View style={styles.flex}><Text style={styles.darkHeroTitle}>Matematyka{`\n`}klasa {gradeNumber}</Text><Text style={styles.darkHeroMeta}>{remote.data?.length ?? "–"} działów  •  {totals.lessons || "–"} lekcji</Text></View></View></View>
    <View style={styles.sectionHeading}><Text style={styles.sectionKicker}>SPIS TREŚCI</Text><Text style={styles.sectionTitle}>Wybierz dział</Text><Text style={styles.sectionLead}>Zacznij od początku albo przejdź do materiału, który chcesz teraz powtórzyć.</Text></View>
    {remote.loading || remote.error ? <ScreenState loading={remote.loading} error={remote.error} onRetry={remote.reload} /> : null}
    {remote.data?.map((topic, index) => <Pressable key={topic.id} onPress={() => onTopic(topic)} style={({ pressed }) => [styles.listCard, pressed && styles.cardPressed]}>
      <View style={styles.listIndex}><Text style={styles.listIndexText}>{String(index + 1).padStart(2, "0")}</Text></View><View style={styles.flex}><Text style={styles.cardTitle}>{topic.title}</Text><Text style={styles.cardText}>{topic.description}</Text><Text style={styles.cardMeta}>{topic.lessonCount} lekcji  •  {topic.exerciseCount} pytań testowych</Text></View><Text style={styles.chevron}>›</Text>
    </Pressable>)}
  </ScrollView>;
}

function TopicScreen({ topic, onLesson }: { topic: Topic; onLesson: (lesson: Lesson) => void }) {
  const remote = useRemote((signal) => curriculumApi.lessons(topic.id, signal), [topic.id]);
  return <ScrollView style={styles.screen} contentContainerStyle={styles.page} showsVerticalScrollIndicator={false}>
    <View style={styles.darkHero}><Text style={styles.darkEyebrow}>KLASA {topic.gradeNumber} • DZIAŁ</Text><Text style={styles.darkHeroTitle}>{topic.title}</Text><Text style={styles.darkHeroText}>{topic.description}</Text><View style={styles.statsRow}><View style={styles.stat}><Text style={styles.statNumber}>{topic.lessonCount}</Text><Text style={styles.statLabel}>lekcji</Text></View><View style={styles.stat}><Text style={styles.statNumber}>{topic.exerciseCount}</Text><Text style={styles.statLabel}>zadań w teście</Text></View></View></View>
    <View style={styles.sectionHeading}><Text style={styles.sectionKicker}>LEKCJE KROK PO KROKU</Text><Text style={styles.sectionTitle}>Wybierz lekcję</Text></View>
    {remote.loading || remote.error ? <ScreenState loading={remote.loading} error={remote.error} onRetry={remote.reload} /> : null}
    {remote.data?.map((lesson, index) => <Pressable key={lesson.id} onPress={() => onLesson(lesson)} style={({ pressed }) => [styles.lessonCard, pressed && styles.cardPressed]}>
      <View style={styles.lessonTop}><View style={styles.listIndex}><Text style={styles.listIndexText}>{index + 1}</Text></View><Text style={styles.lessonTag}>{lesson.exerciseCount} w sesji • 40+ w banku</Text></View><Text style={styles.cardTitle}>{lesson.title}</Text><Text style={styles.cardText} numberOfLines={3}>{lesson.introduction}</Text><View style={styles.cardFooter}><Text style={styles.gradeAction}>Otwórz lekcję</Text><Text style={styles.chevron}>›</Text></View>
    </Pressable>)}
  </ScrollView>;
}

function ContentBlock({ eyebrow, title, children, tone = "plain" }: { eyebrow: string; title: string; children: React.ReactNode; tone?: "plain" | "blue" | "mint" | "orange" }) {
  return <View style={[styles.contentBlock, tone === "blue" && styles.blockBlue, tone === "mint" && styles.blockMint, tone === "orange" && styles.blockOrange]}><Text style={styles.contentEyebrow}>{eyebrow}</Text><Text style={styles.contentTitle}>{title}</Text>{children}</View>;
}

function LessonScreen({ lessonId, topicTitle, onPractice }: { lessonId: string; topicTitle: string; onPractice: (lesson: Lesson) => void }) {
  const remote = useRemote((signal) => curriculumApi.lesson(lessonId, signal), [lessonId]);
  if (remote.loading || remote.error || !remote.data) return <ScrollView style={styles.screen} contentContainerStyle={styles.page}><ScreenState loading={remote.loading} error={remote.error} onRetry={remote.reload} /></ScrollView>;
  const lesson = remote.data;
  return <ScrollView style={styles.screen} contentContainerStyle={styles.page} showsVerticalScrollIndicator={false}>
    <View style={styles.darkHero}><Text style={styles.darkEyebrow}>{topicTitle}</Text><Text style={styles.darkHeroTitle}>{lesson.title}</Text><Text style={styles.darkHeroText}>{lesson.introduction}</Text></View>
    <ContentBlock eyebrow="CEL LEKCJI" title="Po tej lekcji potrafisz" tone="blue"><Text style={styles.bodyText}>{lesson.goal}</Text></ContentBlock>
    <ContentBlock eyebrow="ZROZUM TEMAT" title="O co tutaj chodzi?"><Text style={styles.bodyText}>{lesson.conceptExplanation}</Text></ContentBlock>
    <ContentBlock eyebrow="METODA" title="Krok po kroku">{lesson.steps.map((step, index) => <View key={`${index}-${step}`} style={styles.stepRow}><View style={styles.stepNumber}><Text style={styles.stepNumberText}>{index + 1}</Text></View><Text style={styles.stepText}>{step}</Text></View>)}</ContentBlock>
    <ContentBlock eyebrow="PRZYKŁAD" title={lesson.example} tone="mint">{lesson.examples.slice(1).map((item) => <Text key={item} style={styles.exampleText}>• {item}</Text>)}</ContentBlock>
    {lesson.keyTerms.length ? <ContentBlock eyebrow="SŁOWNICZEK" title="Ważne pojęcia">{lesson.keyTerms.map((item) => <View key={item.term} style={styles.termRow}><Text style={styles.termTitle}>{item.term}</Text><Text style={styles.bodyText}>{item.definition}</Text></View>)}</ContentBlock> : null}
    <ContentBlock eyebrow="ZAPAMIĘTAJ" title="Najważniejsza zasada" tone="blue"><Text style={styles.bodyText}>{lesson.remember}</Text></ContentBlock>
    <ContentBlock eyebrow="UWAŻAJ" title="Częsty błąd" tone="orange"><Text style={styles.bodyText}>{lesson.commonMistake}</Text></ContentBlock>
    <View style={styles.practiceCta}><Text style={styles.practiceCtaKicker}>CZAS NA PRAKTYKĘ</Text><Text style={styles.practiceCtaTitle}>{lesson.exerciseCount} zadań w jednej sesji</Text><Text style={styles.practiceCtaText}>Kolejne zestawy wybieramy z banku co najmniej 40 wariantów. Po każdej odpowiedzi od razu dostaniesz wynik i wyjaśnienie.</Text><PrimaryButton label="Rozpocznij ćwiczenia" onPress={() => onPractice(lesson)} /></View>
  </ScrollView>;
}

function LoggedInAccount() {
  const { user, logout } = useAuth();
  const remote = useRemote(() => authApi.dashboard(), [user?.id]);
  const [loggingOut, setLoggingOut] = useState(false), [logoutError, setLogoutError] = useState("");
  if (!user) return null;
  return <ScrollView style={styles.screen} contentContainerStyle={styles.accountPage} showsVerticalScrollIndicator={false}>
    <View style={styles.profileHero}><View style={styles.profileAvatar}><Text style={styles.profileAvatarText}>{user.nickname.slice(0, 1).toUpperCase()}</Text></View><Text style={styles.profileHello}>Cześć, {user.nickname}!</Text><Text style={styles.profileEmail}>{user.email}</Text><View style={styles.syncBadge}><Text style={styles.syncBadgeText}>✓  Postępy są synchronizowane</Text></View></View>
    {remote.loading || remote.error ? <ScreenState loading={remote.loading} error={remote.error} onRetry={remote.reload} /> : null}
    {remote.data ? <><Text style={styles.accountSectionTitle}>Twoje wyniki</Text><View style={styles.metricGrid}>
      <View style={styles.metricCard}><Text style={styles.metricNumber}>{remote.data.completedLessons}</Text><Text style={styles.metricLabel}>ukończone lekcje</Text></View>
      <View style={styles.metricCard}><Text style={styles.metricNumber}>{remote.data.exerciseAttempts}</Text><Text style={styles.metricLabel}>rozwiązane zadania</Text></View>
      <View style={styles.metricCard}><Text style={styles.metricNumber}>{remote.data.correctAttempts}</Text><Text style={styles.metricLabel}>poprawne odpowiedzi</Text></View>
      <View style={styles.metricCard}><Text style={styles.metricNumber}>{remote.data.streak.currentStreak}</Text><Text style={styles.metricLabel}>dni bieżącej serii</Text></View>
    </View>
    {remote.data.resume ? <View style={styles.resumeCard}><Text style={styles.contentEyebrow}>OSTATNIA LEKCJA</Text><Text style={styles.resumeTitle}>{remote.data.resume.lessonTitle}</Text><Text style={styles.cardText}>Zadanie {remote.data.resume.exerciseNumber} z {remote.data.resume.totalExercises}</Text></View> : null}
    {remote.data.recentLessons.length ? <><Text style={styles.accountSectionTitle}>Ostatnie lekcje</Text>{remote.data.recentLessons.slice(0, 4).map((lesson) => <View key={lesson.lessonId} style={styles.recentRow}><View style={styles.recentScore}><Text style={styles.recentScoreText}>{lesson.bestScorePercent}%</Text></View><View style={styles.flex}><Text style={styles.recentTitle}>{lesson.lessonTitle}</Text><Text style={styles.cardText}>{lesson.sessionsCompleted} ukończonych sesji</Text></View></View>)}</> : null}</> : null}
    {logoutError ? <Text style={styles.submitError}>{logoutError}</Text> : null}
    <Pressable disabled={loggingOut} onPress={async () => { setLoggingOut(true); setLogoutError(""); try { await logout(); } catch (reason) { setLogoutError(friendlyError(reason)); } finally { setLoggingOut(false); } }} style={styles.logoutButton}><Text style={styles.logoutButtonText}>{loggingOut ? "Wylogowuję…" : "Wyloguj się"}</Text></Pressable>
  </ScrollView>;
}

function AccountScreen() {
  const { user, loading, login, verifyAdminCode } = useAuth();
  const [identifier, setIdentifier] = useState(""), [password, setPassword] = useState(""), [code, setCode] = useState("");
  const [challengeId, setChallengeId] = useState<string | null>(null), [maskedEmail, setMaskedEmail] = useState<string | null>(null);
  const [submitting, setSubmitting] = useState(false), [error, setError] = useState("");
  if (loading) return <View style={styles.state}><ActivityIndicator size="large" color="#3267E3" /><Text style={styles.stateText}>Sprawdzam konto…</Text></View>;
  if (user) return <LoggedInAccount />;
  const submit = async () => {
    if (!identifier.trim() || !password || submitting) return;
    setSubmitting(true); setError("");
    try { const result = await login(identifier.trim(), password); if (result.requiresAdminCode) { setChallengeId(result.challengeId); setMaskedEmail(result.maskedEmail); setPassword(""); } }
    catch (reason) { setError(friendlyError(reason)); } finally { setSubmitting(false); }
  };
  const submitCode = async () => {
    if (!challengeId || code.length !== 6 || submitting) return;
    setSubmitting(true); setError("");
    try { await verifyAdminCode(challengeId, code); } catch (reason) { setError(friendlyError(reason)); } finally { setSubmitting(false); }
  };
  return <KeyboardAvoidingView style={styles.flex} behavior={Platform.OS === "ios" ? "padding" : undefined}><ScrollView style={styles.screen} contentContainerStyle={styles.accountPage} keyboardShouldPersistTaps="handled">
    <View style={styles.loginIntro}><Text style={styles.sectionKicker}>TWOJA NAUKA W JEDNYM MIEJSCU</Text><Text style={styles.loginTitle}>{challengeId ? "Potwierdź logowanie" : "Wróć dokładnie tam, gdzie skończyłeś."}</Text><Text style={styles.sectionLead}>{challengeId ? `Kod wysłaliśmy na ${maskedEmail ?? "adres konta"}.` : "Po zalogowaniu zapisujemy próby, ukończone lekcje, punkty i najlepsze wyniki na telefonie oraz komputerze."}</Text></View>
    <View style={styles.loginCard}>{challengeId ? <>
      <Text style={styles.inputLabel}>Sześciocyfrowy kod</Text><TextInput accessibilityLabel="Kod logowania" keyboardType="number-pad" maxLength={6} onChangeText={(value) => setCode(value.replace(/\D/g, ""))} placeholder="000000" placeholderTextColor="#98A3B3" style={[styles.answerInput, styles.codeInput]} value={code} />
      {error ? <Text style={styles.submitError}>{error}</Text> : null}<PrimaryButton label={submitting ? "Sprawdzam…" : "Potwierdź kod"} onPress={submitCode} disabled={submitting || code.length !== 6} />
      <Pressable onPress={() => { setChallengeId(null); setCode(""); setError(""); }}><Text style={styles.textButton}>Wróć do logowania hasłem</Text></Pressable>
    </> : <>
      <Text style={styles.inputLabel}>E-mail lub nick</Text><TextInput accessibilityLabel="E-mail lub nick" autoCapitalize="none" autoComplete="username" onChangeText={setIdentifier} placeholder="Twój e-mail lub nick" placeholderTextColor="#98A3B3" style={styles.answerInput} value={identifier} />
      <Text style={styles.inputLabel}>Hasło</Text><TextInput accessibilityLabel="Hasło" autoComplete="current-password" onChangeText={setPassword} onSubmitEditing={submit} placeholder="Twoje hasło" placeholderTextColor="#98A3B3" secureTextEntry style={styles.answerInput} value={password} />
      {error ? <Text style={styles.submitError}>{error}</Text> : null}<PrimaryButton label={submitting ? "Loguję…" : "Zaloguj się"} onPress={submit} disabled={submitting || !identifier.trim() || !password} />
      <Pressable onPress={() => Linking.openURL("https://matmastart.pl/nie-pamietam-hasla")}><Text style={styles.textButton}>Nie pamiętam hasła</Text></Pressable>
    </>}</View>
    <Pressable onPress={() => Linking.openURL("https://matmastart.pl/rejestracja")} style={styles.registerCard}><Text style={styles.registerTitle}>Nie masz jeszcze konta?</Text><Text style={styles.registerAction}>Utwórz je bezpłatnie  →</Text></Pressable>
  </ScrollView></KeyboardAvoidingView>;
}
function PracticeScreen({ lessonId, lessonTitle, exerciseId, onDone, onAccount }: { lessonId: string; lessonTitle: string; exerciseId?: string; onDone: () => void; onAccount: () => void }) {
  const { user } = useAuth();
  const [round, setRound] = useState(1);
  const session = useMemo(() => `ios-${Date.now()}-${round}-${Math.random().toString(36).slice(2)}`, [lessonId, round]);
  const remote = useRemote((signal) => curriculumApi.exercises(lessonId, session, signal, exerciseId), [lessonId, session, exerciseId]);
  const [index, setIndex] = useState(0), [answer, setAnswer] = useState(""), [feedback, setFeedback] = useState<AnswerResult | null>(null);
  const [hintVisible, setHintVisible] = useState(false), [attempt, setAttempt] = useState(1), [checking, setChecking] = useState(false), [submitError, setSubmitError] = useState("");
  const [correctIds, setCorrectIds] = useState<Set<string>>(new Set()), [firstTryIds, setFirstTryIds] = useState<Set<string>>(new Set()), [assistedIds, setAssistedIds] = useState<Set<string>>(new Set());
  const [finished, setFinished] = useState(false), [saving, setSaving] = useState(false), [saveError, setSaveError] = useState(""), [completion, setCompletion] = useState<LessonProgressItem | null>(null);
  const [medalAward, setMedalAward] = useState<Achievement | null>(null);
  const earnedAchievementIds = useRef<Set<string>>(new Set()), achievementBaseline = useRef<Promise<void> | null>(null);
  const scrollRef = useRef<ScrollView>(null), exercise = remote.data?.[index];

  useEffect(() => { setAnswer(""); setFeedback(null); setHintVisible(false); setAttempt(1); setSubmitError(""); setMedalAward(null); scrollRef.current?.scrollTo({ y: 0, animated: true }); }, [index]);
  useEffect(() => {
    if (!user) { earnedAchievementIds.current = new Set(); achievementBaseline.current = null; return; }
    const baseline = authApi.achievements().then((collection) => { earnedAchievementIds.current = new Set(collection.achievements.filter((item) => item.earned).map((item) => item.id)); }).catch(() => undefined);
    achievementBaseline.current = baseline;
  }, [user?.id]);

  const submit = async () => {
    if (!exercise || !answer.trim() || checking) return;
    setChecking(true); setSubmitError("");
    try {
      if (user) await achievementBaseline.current;
      const result = await curriculumApi.checkAnswer(exercise.id, answer.trim(), attempt, hintVisible);
      setFeedback(result);
      if (result.correct) {
        setCorrectIds((current) => new Set(current).add(exercise.id));
        if (attempt === 1 && !hintVisible) setFirstTryIds((current) => new Set(current).add(exercise.id));
        else setAssistedIds((current) => new Set(current).add(exercise.id));
        if (user) {
          try {
            const collection = await authApi.achievements();
            const earned = collection.achievements.filter((item) => item.earned);
            const unlocked = earned.find((item) => !earnedAchievementIds.current.has(item.id));
            earnedAchievementIds.current = new Set(earned.map((item) => item.id));
            if (unlocked) setMedalAward(unlocked);
          } catch { /* Odpowiedź jest zapisana; brak odświeżenia medali nie blokuje ćwiczenia. */ }
        }
      } else setAttempt((value) => value + 1);
    } catch (reason) { setSubmitError(friendlyError(reason)); } finally { setChecking(false); }
  };

  const startAnotherSet = () => {
    setIndex(0); setAnswer(""); setFeedback(null); setHintVisible(false); setAttempt(1);
    setCorrectIds(new Set()); setFirstTryIds(new Set()); setAssistedIds(new Set());
    setFinished(false); setSaving(false); setSaveError(""); setCompletion(null); setMedalAward(null);
    setRound((value) => value + 1);
  };
  const syncCompletion = async () => {
    if (!user || !remote.data) return;
    setSaving(true); setSaveError("");
    try {
      const saved = await curriculumApi.completeLesson(lessonId, {
        totalExercises: remote.data.length, correctAnswers: correctIds.size,
        firstTryAnswers: firstTryIds.size, assistedAnswers: assistedIds.size,
        exerciseIds: remote.data.map((item) => item.id),
      });
      setCompletion(saved);
    } catch (reason) { setSaveError(friendlyError(reason)); } finally { setSaving(false); }
  };

  const next = async () => {
    if (!remote.data) return;
    if (index < remote.data.length - 1) {
      const nextIndex = index + 1;
      if (user && !exerciseId) curriculumApi.saveResume(lessonId, remote.data[nextIndex], nextIndex + 1, remote.data.length).catch(() => undefined);
      setIndex(nextIndex);
    } else {
      if (user && !exerciseId) await syncCompletion();
      setFinished(true);
    }
  };

  if (remote.loading || remote.error || !remote.data) return <ScrollView style={styles.screen} contentContainerStyle={styles.page}><ScreenState loading={remote.loading} error={remote.error} onRetry={remote.reload} /></ScrollView>;
  if (finished) {
    const percent = remote.data.length ? Math.round(correctIds.size / remote.data.length * 100) : 0;
    return <ScrollView style={styles.screen} contentContainerStyle={styles.finishScreen}>
      <View style={styles.finishMedal}><Text style={styles.finishMedalText}>{percent >= 80 ? "★" : "✓"}</Text></View><Text style={styles.finishKicker}>SESJA ZAKOŃCZONA</Text><Text style={styles.finishTitle}>Dobra robota!</Text><Text style={styles.finishScore}>{correctIds.size} / {remote.data.length}</Text><Text style={styles.finishText}>Poprawne odpowiedzi • {percent}%</Text>
      {user && completion ? <View style={styles.savedBox}><Text style={styles.savedTitle}>✓  Zapisano na koncie</Text><Text style={styles.savedText}>Najlepszy wynik: {completion.bestScorePercent}%{completion.reward ? `  •  +${completion.reward.pointsAwarded} pkt` : ""}</Text></View> : null}
      {user && saveError ? <View style={styles.syncError}><Text style={styles.submitError}>{saveError}</Text><PrimaryButton label={saving ? "Zapisuję…" : "Ponów synchronizację"} onPress={syncCompletion} disabled={saving} compact /></View> : null}
      {!user ? <View style={styles.loginPrompt}><Text style={styles.loginPromptTitle}>Chcesz zachować ten wynik?</Text><Text style={styles.cardText}>Zaloguj się, aby postępy były widoczne również na komputerze.</Text><PrimaryButton label="Zaloguj się" onPress={onAccount} compact /></View> : null}
      {!exerciseId ? <PrimaryButton label="Kolejny zestaw 10 zadań" onPress={startAnotherSet} /> : null}
      <Pressable onPress={onDone}><Text style={styles.textButton}>Wróć do lekcji</Text></Pressable>
    </ScrollView>;
  }
  if (!exercise) return <View style={styles.state}><Text style={styles.errorTitle}>Ta lekcja nie ma jeszcze ćwiczeń.</Text><PrimaryButton label="Wróć do lekcji" onPress={onDone} compact /></View>;
  const progress = (index + 1) / remote.data.length * 100;
  const difficulty = exercise.difficulty === "EASY" ? "Łatwe" : exercise.difficulty === "MEDIUM" ? "Średnie" : "Trudne";
  return <KeyboardAvoidingView style={styles.flex} behavior={Platform.OS === "ios" ? "padding" : undefined} keyboardVerticalOffset={88}><ScrollView ref={scrollRef} style={styles.screen} contentContainerStyle={styles.practicePage} keyboardShouldPersistTaps="handled" showsVerticalScrollIndicator={false}>
    <Text style={styles.practiceLesson} numberOfLines={1}>{lessonTitle}</Text><View style={styles.progressHeader}><Text style={styles.progressLabel}>Zadanie {index + 1} z {remote.data.length}</Text><Text style={styles.progressPercent}>{Math.round(progress)}%</Text></View><View style={styles.progressTrack}><View style={[styles.progressFill, { width: `${progress}%` }]} /></View>
    <View style={styles.taskMedalRow}>{remote.data.map((item, itemIndex) => <View key={item.id} style={[styles.taskMedal, correctIds.has(item.id) && styles.taskMedalEarned, itemIndex === index && styles.taskMedalCurrent]}><Text style={[styles.taskMedalText, correctIds.has(item.id) && styles.taskMedalTextEarned]}>{correctIds.has(item.id) ? "★" : itemIndex + 1}</Text></View>)}</View>
    {medalAward ? <View style={styles.achievementToast}><Text style={styles.achievementToastIcon}>{medalAward.icon}</Text><View style={styles.flex}><Text style={styles.achievementToastTitle}>Nowy medal: {medalAward.title}</Text><Text style={styles.achievementToastText}>{medalAward.description}</Text></View></View> : null}
    <View style={styles.exerciseCard}><View style={styles.exerciseMeta}><Text style={styles.difficulty}>{difficulty}</Text><Text style={styles.exerciseType}>{exercise.answerType === "FRACTION" ? "UŁAMEK" : "ODPOWIEDŹ"}</Text></View><Text style={styles.exerciseInstruction}>{exercise.instruction}</Text><Text style={styles.exerciseQuestion}>{exercise.question}</Text>
      {hintVisible ? <View style={styles.hintBox}><Text style={styles.hintTitle}>Podpowiedź</Text><Text style={styles.hintText}>{exercise.hint}</Text></View> : <Pressable onPress={() => setHintVisible(true)} style={styles.hintButton}><Text style={styles.hintButtonText}>💡  Pokaż podpowiedź</Text></Pressable>}
      <Text style={styles.inputLabel}>{exercise.answerType === "FRACTION" ? "Wpisz ułamek, np. 1 2/3" : "Twoja odpowiedź"}</Text><TextInput accessibilityLabel="Twoja odpowiedź" autoCapitalize="none" autoCorrect={false} editable={!checking && !feedback?.correct} onChangeText={(value) => { setAnswer(value); if (feedback && !feedback.correct) setFeedback(null); }} onSubmitEditing={submit} placeholder="Wpisz tutaj…" placeholderTextColor="#98A3B3" returnKeyType="done" style={[styles.answerInput, feedback?.correct && styles.answerInputCorrect]} value={answer} />
      {submitError ? <Text style={styles.submitError}>{submitError}</Text> : null}{feedback ? <View style={[styles.feedbackBox, feedback.correct ? styles.feedbackCorrect : styles.feedbackWrong]}><Text style={styles.feedbackTitle}>{feedback.correct ? "✓  Poprawna odpowiedź" : "Spróbuj jeszcze raz"}</Text><Text style={styles.feedbackText}>{feedback.message}</Text>{feedback.explanation ? <Text style={styles.feedbackExplanation}>{feedback.explanation}</Text> : null}</View> : null}
      {feedback?.correct ? <PrimaryButton label={index === remote.data.length - 1 ? (saving ? "Zapisuję…" : "Zobacz wynik") : "Następne zadanie"} onPress={next} disabled={saving} /> : <PrimaryButton label={checking ? "Sprawdzam…" : "Sprawdź odpowiedź"} onPress={submit} disabled={!answer.trim() || checking} />}
    </View>
  </ScrollView></KeyboardAvoidingView>;
}

function AppContent() {
  const { user } = useAuth();
  const [routes, setRoutes] = useState<AppRoute[]>([{ name: "home" }]), route = routes[routes.length - 1];
  const push = (next: AppRoute) => setRoutes((current) => [...current, next]);
  const back = () => setRoutes((current) => current.length > 1 ? current.slice(0, -1) : current);
  const openAccount = () => { if (route.name !== "account") push({ name: "account" }); };
  useEffect(() => { const subscription = BackHandler.addEventListener("hardwareBackPress", () => { if (routes.length <= 1) return false; back(); return true; }); return () => subscription.remove(); }, [routes.length]);
  return <SafeAreaView style={styles.app}><StatusBar style="dark" /><AppHeader canGoBack={routes.length > 1} onBack={back} onAccount={openAccount} userLabel={user?.nickname} />
    {route.name === "home" && <HomeScreen onGrade={(gradeNumber) => push({ name: "grade", gradeNumber })} onFeature={(name) => push({ name } as AppRoute)} />}
    {route.name === "grade" && <GradeScreen gradeNumber={route.gradeNumber} onTopic={(topic) => push({ name: "topic", topic })} />}
    {route.name === "topic" && <TopicScreen topic={route.topic} onLesson={(lesson) => push({ name: "lesson", lessonId: lesson.id, topicTitle: route.topic.title })} />}
    {route.name === "lesson" && <LessonScreen lessonId={route.lessonId} topicTitle={route.topicTitle} onPractice={(lesson) => push({ name: "practice", lessonId: lesson.id, lessonTitle: lesson.title })} />}
    {route.name === "practice" && <PracticeScreen lessonId={route.lessonId} lessonTitle={route.lessonTitle} exerciseId={route.exerciseId} onDone={back} onAccount={openAccount} />}
    {route.name === "account" && <AccountScreen />}
    {route.name === "lab" && <LabScreen />}
    {route.name === "mistakes" && <MistakesScreen onAccount={openAccount} onPractice={(lessonId, lessonTitle, requestedExerciseId) => push({ name: "practice", lessonId, lessonTitle, exerciseId: requestedExerciseId })} />}
    {route.name === "medals" && <MedalsScreen onAccount={openAccount} />}
    {route.name === "points" && <PointsScreen onAccount={openAccount} />}
    {route.name === "today" && <TodayScreen onAccount={openAccount} onPractice={(lessonId, lessonTitle, requestedExerciseId) => push({ name: "practice", lessonId, lessonTitle, exerciseId: requestedExerciseId })} />}
  </SafeAreaView>;
}

export default function App() { return <SafeAreaProvider><AuthProvider><AppContent /></AuthProvider></SafeAreaProvider>; }









