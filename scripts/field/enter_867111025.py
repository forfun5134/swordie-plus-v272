# Ellin Forest treetop (867111025) - Tears of a Dragon (59721), scene 4 of 4: back from the flashback, Zen tells what
# he saw and joins the detectives. Lines as in the GMS playthrough (Jaqdaw, "Stellar Detective 4", 4:07 to 4:41),
# including the two Zen lines about the fur trail that 59723's end script used to play. Clears the quest.
execfile("scripts/quest/_stellar.py")

TEARS_OF_A_DRAGON = 59721
LAI = 9400064
CLEAR_EXP = 181300

if not sm.hasQuest(TEARS_OF_A_DRAGON):
    sm.dispose()
openScene()
sm.blind(True, 255, 0, 0, 0, 0)
jett = actor(JETT, -460, 190)
haku = actor(HAKU, -430, 190)
kanna = actor(KANNA, -400, 183)
hayato = actor(HAYATO, -370, 183)
hero = actor(CHASE, -330, 179)
zen = actor(ZEN, -300, 179)
sm.blind(False, 0, 0, 0, 0, SCENE_FADE_IN_MS)
sm.sendDelay(SCENE_FADE_IN_MS)
scene(LAI, "(Kidnapping a tiger? I guess these guys are no pushovers.)", True)
scene(ZEN, "I wasn't able to protect her...")
scene(ZEN, "I've been searching for any trace of Lingling since then. But the other day, I saw someone dressed like THE THIEF WHO TOOK HER!")
scene(JETT, "You saw the thief? Can you describe him?")
scene(ZEN, "He was wearing a mask and a robe. He clearly wanted to keep his identity a secret.")
scene(JETT, "Hmm... that sounds an awful lot like what some of the members of PULSAR wear.")
scene(CHASE, "Then PULSAR did snatch Lingling! Those evil tiger-snatchers!")
scene(CHASE, "I have a brilliant idea! Mr. Zen, will you join us to stop PULSAR?")
scene(KANNA, "That's not a half-bad idea. The more people we have on our team, the better our chances of taking down PULSAR!")
scene(ZEN, "Hmm... If there's a chance they took Lingling, I have to try.")
scene(ZEN, "You're detectives, right? I saw someone dressed like the thief, and so followed them from the shadows.")
scene(ZEN, "I found fur belonging to Lingling, and the trail only grows as you enter the forest.")
scene(JETT, "Where is this place?")
scene(ZEN, "The forest nearby.")
scene(HAYATO, "Shall we go then? Tracking the tiger's fur may lead us to PULSAR.")
sm.sendDelay(SCENE_BEAT_MS)
sm.completeQuestNoCheck(TEARS_OF_A_DRAGON)
sm.setQuestEx(CASE_PROGRESS, str(TEARS_OF_A_DRAGON - 59699), "1")
sm.showClearStageExpWindow(CLEAR_EXP)
closeScene([jett, haku, kanna, hayato, hero, zen])
