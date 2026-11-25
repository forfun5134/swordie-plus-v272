-- Class ears at character select for characters made before the server set them (KB2067). The character list draws
-- ears from the ear style, and Ark, Khali and Illium were saved with 0 (human). Ark and Khali get 3, Illium 2, as the
-- client's job table (272.1 0x1407f7c30) has them. Only rows still at 0 change, so this also resets anyone who chose
-- human ears with Carta's Pearl.
UPDATE avatarlook al
    JOIN avatardata ad ON ad.avatarlook = al.id
    JOIN characterstats cs ON cs.id = ad.characterstat
SET al.earstyle = 3
WHERE al.earstyle = 0
  AND (cs.job = 15001 OR cs.job BETWEEN 15500 AND 15599 OR cs.job = 15003 OR cs.job BETWEEN 15400 AND 15499);
UPDATE avatarlook al
    JOIN avatardata ad ON ad.avatarlook = al.id
    JOIN characterstats cs ON cs.id = ad.characterstat
SET al.earstyle = 2
WHERE al.earstyle = 0
  AND (cs.job = 15000 OR cs.job BETWEEN 15200 AND 15299);
