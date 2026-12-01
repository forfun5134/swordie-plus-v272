-- Older Home shopping trips kept their quest-ex details in the ordinary quest value.
-- Keep the original deadline and reward, including for a trip already awaiting collection.
UPDATE quests
SET status = CASE WHEN CONCAT(';', qrValue, ';') LIKE '%;t=_%' THEN 1 ELSE 0 END,
    qrValueEx = qrValue,
    qrValue = ''
WHERE QRKey = 500778
  AND status IN (0, 1)
  AND COALESCE(qrValueEx, '') = ''
  AND CONCAT(';', qrValue, ';') LIKE '%;reward=_%'
  AND CONCAT(';', qrValue, ';') LIKE '%;last=_%';
