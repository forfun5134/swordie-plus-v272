# 38857 [Heliseum] Velderoth the Traitor - end (Edea)
execfile("scripts/quest/_heliseum_nova.py")

edea("So, Velderoth fled? *sigh* It seems this isn't over just yet.")
edea("At the very least, it sounds like you managed to rough him enough to keep him away for a while. Meaning, it's time for the #rfinal battle#k.")
sm.completeQuest(parentID)
sm.giveExp(3684442)
sm.dispose()
