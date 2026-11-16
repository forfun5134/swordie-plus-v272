-- A new Legion counted its presets twice (4 listed, 2 boards). The count follows the boards it has.
UPDATE unions u
    JOIN (SELECT unionid, COUNT(*) AS boards FROM unionboards GROUP BY unionid) b ON b.unionid = u.id
SET u.presets = b.boards
WHERE u.presets > b.boards;
