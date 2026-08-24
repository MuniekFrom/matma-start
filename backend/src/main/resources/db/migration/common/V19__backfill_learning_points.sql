INSERT INTO point_events (user_id, event_type, event_key, points, title, description, created_at)
SELECT attempt.user_id, 'EXERCISE_CORRECT', attempt.exercise_id, 10,
       'Poprawna odpowiedź', 'Punktacja przeniesiona z dotychczasowej historii odpowiedzi.', MIN(attempt.created_at)
FROM exercise_attempts attempt
WHERE attempt.correct = TRUE
GROUP BY attempt.user_id, attempt.exercise_id;

INSERT INTO point_events (user_id, event_type, event_key, points, title, description, created_at)
SELECT progress.user_id, 'LESSON_COMPLETED', progress.lesson_id, 100,
       'Lekcja ukończona', 'Punktacja przeniesiona z dotychczasowego postępu lekcji.', progress.completed_at
FROM lesson_progress progress;

INSERT INTO point_events (user_id, event_type, event_key, points, title, description, created_at)
SELECT result.user_id, 'TEST_COMPLETED', result.topic_id, 80,
       'Test działowy ukończony', 'Punktacja przeniesiona z dotychczasowych wyników testów.', result.completed_at
FROM topic_results result;

INSERT INTO point_events (user_id, event_type, event_key, points, title, description, created_at)
SELECT result.user_id, 'TEST_MEDAL', CONCAT(result.topic_id, ':', result.medal),
       CASE result.medal WHEN 'BRONZE' THEN 60 WHEN 'SILVER' THEN 100 WHEN 'GOLD' THEN 160 END,
       CONCAT('Medal ', result.medal, ' za test'),
       'Punktacja przeniesiona z najlepszego dotychczasowego medalu.', result.completed_at
FROM topic_results result
WHERE result.medal IN ('BRONZE', 'SILVER', 'GOLD');

INSERT INTO point_events (user_id, event_type, event_key, points, title, description, created_at)
SELECT activity.user_id, 'DAILY_STUDY', CONCAT('', activity.activity_date), 20,
       'Dzień nauki', 'Punktacja przeniesiona z dotychczasowej aktywności dziennej.', activity.updated_at
FROM daily_learning_activity activity
WHERE activity.exercise_attempts > 0 OR activity.completed_lessons > 0 OR activity.completed_tests > 0;

INSERT INTO point_events (user_id, event_type, event_key, points, title, description, created_at)
SELECT mistake.user_id, 'MISTAKE_CORRECTED', CONCAT('', mistake.id), 40,
       'Błąd poprawiony', 'Punktacja przeniesiona z dotychczasowego Zeszytu błędów.', mistake.resolved_at
FROM mistake_notebook_entries mistake
WHERE mistake.resolved = TRUE AND mistake.resolved_at IS NOT NULL;
