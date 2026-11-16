-- One Legion Artifact per world account in every world type (it was kept per character outside Heroic worlds).
-- Each account without one gets the level and EXP of its best character (highest level, then EXP), the most points
-- any of its characters held, its crystals, every special mission any character reached or claimed (claimed wins,
-- each counts once) and the boss clears the special missions check. Weekly progress starts over.
-- Accounts that already have an account Artifact are left alone, so running this again changes nothing.

INSERT INTO heroic_artifact_state(account_id, world_id, revision, level, exp, points, week_key, attendance_day, attendance, mob_count)
WITH records AS (
    SELECT a.id AS account_id, a.worldid AS world_id, CONCAT(CHAR(59 USING utf8mb4), q.qrvalue) AS qr
    FROM accounts a
    JOIN characters ch ON ch.accid = a.id AND ch.userid = a.userid
    JOIN quests q ON q.questmanager_id = ch.questmanager
    WHERE q.qrkey = 503392 AND q.qrvalue IS NOT NULL AND a.worldid IS NOT NULL
      AND NOT EXISTS (SELECT 1 FROM heroic_artifact_state h WHERE h.account_id = a.id)
), fields AS (
    SELECT account_id, world_id,
           SUBSTRING_INDEX(SUBSTRING_INDEX(qr, CONCAT(CHAR(59 USING utf8mb4), 'level='), -1), CHAR(59 USING utf8mb4), 1) AS level,
           SUBSTRING_INDEX(SUBSTRING_INDEX(qr, CONCAT(CHAR(59 USING utf8mb4), 'exp='), -1), CHAR(59 USING utf8mb4), 1) AS exp,
           SUBSTRING_INDEX(SUBSTRING_INDEX(qr, CONCAT(CHAR(59 USING utf8mb4), 'point='), -1), CHAR(59 USING utf8mb4), 1) AS points
    FROM records
), candidates AS (
    SELECT account_id, world_id,
           GREATEST(1, IF(level REGEXP '^[0-9]{1,9}$', CAST(level AS UNSIGNED), 1)) AS level,
           IF(exp REGEXP '^[0-9]{1,9}$', CAST(exp AS UNSIGNED), 0) AS exp,
           IF(points REGEXP '^[0-9]{1,9}$', CAST(points AS UNSIGNED), 0) AS points
    FROM fields
    UNION ALL
    SELECT a.id, a.worldid, 1, 0, 0
    FROM accounts a
    WHERE a.worldid IS NOT NULL
      AND EXISTS (SELECT 1 FROM union_artifacts u WHERE u.accid = a.id)
      AND NOT EXISTS (SELECT 1 FROM heroic_artifact_state h WHERE h.account_id = a.id)
), ranked AS (
    SELECT account_id, world_id, level, exp,
           MAX(points) OVER (PARTITION BY account_id) AS points,
           ROW_NUMBER() OVER (PARTITION BY account_id ORDER BY level DESC, exp DESC) AS place
    FROM candidates
)
SELECT account_id, world_id, 0, level, exp, points, 'merged', '', 0, 0
FROM ranked
WHERE place = 1;

INSERT IGNORE INTO heroic_artifact_crystals(account_id, crystal_id, level, skill1, skill2, skill3, expires_at)
SELECT u.accid, u.idx, GREATEST(1, u.level), u.skill1, u.skill2, u.skill3,
       COALESCE(UNIX_TIMESTAMP(u.expiration), 0) * 1000
FROM union_artifacts u
JOIN heroic_artifact_state h ON h.account_id = u.accid AND h.week_key = 'merged';

INSERT INTO heroic_artifact_progress(account_id, period_key, kind, progress_key, value)
WITH RECURSIVE positions(n) AS (
    SELECT 1 UNION ALL SELECT n + 1 FROM positions WHERE n < 100
), states AS (
    SELECT h.account_id,
           CASE q.qrkey WHEN 503135 THEN 0 WHEN 503136 THEN 100 WHEN 503137 THEN 200 WHEN 503138 THEN 300 ELSE 1000 END AS base,
           SUBSTRING_INDEX(SUBSTRING_INDEX(CONCAT(CHAR(59 USING utf8mb4), q.qrvalue), CONCAT(CHAR(59 USING utf8mb4), 'missionState='), -1),
                   CHAR(59 USING utf8mb4), 1) AS digits
    FROM heroic_artifact_state h
    JOIN accounts a ON a.id = h.account_id
    JOIN characters ch ON ch.accid = a.id AND ch.userid = a.userid
    JOIN quests q ON q.questmanager_id = ch.questmanager
    WHERE h.week_key = 'merged' AND q.qrkey IN (503135, 503136, 503137, 503138, 503383) AND q.qrvalue IS NOT NULL
)
SELECT s.account_id, 'LIFETIME', 'special', CAST(s.base + p.n - 1 AS CHAR) AS mission,
       MAX(CAST(SUBSTRING(s.digits, p.n, 1) AS UNSIGNED)) AS state
FROM states s
JOIN positions p ON p.n <= CHAR_LENGTH(s.digits)
WHERE SUBSTRING(s.digits, p.n, 1) IN ('1', '2')
GROUP BY s.account_id, mission
ON DUPLICATE KEY UPDATE value = GREATEST(heroic_artifact_progress.value, VALUES(value));

INSERT INTO heroic_artifact_progress(account_id, period_key, kind, progress_key, value)
WITH RECURSIVE positions(n) AS (
    SELECT 1 UNION ALL SELECT n + 1 FROM positions WHERE n < 100
), records AS (
    SELECT h.account_id, q.qrkey AS record_id, q.qrvalue AS qr
    FROM heroic_artifact_state h
    JOIN accounts a ON a.id = h.account_id
    JOIN characters ch ON ch.accid = a.id AND ch.userid = a.userid
    JOIN quests q ON q.questmanager_id = ch.questmanager
    WHERE h.week_key = 'merged' AND q.qrkey IN (39389, 39390, 39392, 65468, 65848) AND q.qrvalue IS NOT NULL
), pairs AS (
    SELECT r.account_id, r.record_id,
           SUBSTRING_INDEX(SUBSTRING_INDEX(r.qr, CHAR(59 USING utf8mb4), p.n), CHAR(59 USING utf8mb4), -1) AS pair
    FROM records r
    JOIN positions p ON p.n <= 1 + CHAR_LENGTH(r.qr) - CHAR_LENGTH(REPLACE(r.qr, CHAR(59 USING utf8mb4), ''))
)
SELECT account_id, 'LIFETIME', 'qrex', CONCAT(record_id, ':', SUBSTRING_INDEX(pair, '=', 1)) AS clear_key,
       MAX(CAST(SUBSTRING_INDEX(pair, '=', -1) AS UNSIGNED)) AS cleared
FROM pairs
WHERE pair REGEXP '^[0-9]{7}=[0-9]{1,9}$'
GROUP BY account_id, clear_key
ON DUPLICATE KEY UPDATE value = GREATEST(heroic_artifact_progress.value, VALUES(value));

UPDATE heroic_artifact_state SET week_key = '' WHERE week_key = 'merged';
