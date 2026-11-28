# Momijigaoka (874000004), the army assembled: Princess Sakuno's speech before the march (65520 The Princess's Speech)
execfile("scripts/quest/_asura.py")

if not sm.hasQuest(THE_PRINCESSS_SPEECH):
    sm.warp(SAKUNOS_CAMP)
    sm.dispose()

sm.lockInGameUI(True, False)  # direction mode first, or the client never answers the delays (black screen)
sm.blind(True, 255, 0, 0, 0, 0)
# the soldiers and Ayame are in the map data. Sakuno addresses them from the platform at y -165 (x 822 to 1223).
sakuno = sm.sendNpcController(SAKUNO, 1020, -165, True)
sm.showNpcSpecialActionByObjectId(sakuno, "summon", 0)
sm.sendDelay(1200)
sm.blind(False, 0, 0, 0, 0, 1000)
sm.sendDelay(1400)

say(SAKUNO, "Today, the #bSengoku Warriors#k will march for #rFort Asura#k!", True)
say(SAKUNO, "We face a foe that is strong, dangerous, and persistent until the bitter end.")
say(SAKUNO, "It is my hope that each and every one of you will return from this fight, but in battle nothing is certain...")
say(SAKUNO, "Even so... We are the Sengoku Warriors--the Warriors of Dawn. Do not fear the darkness ahead!")
say(SAKUNO, "When day gives way to night, it does not mean the light is extinguished,")
say(SAKUNO, "When the morning comes, the sun will always rise. Such is the will of the heavens.")
say(SAKUNO, "We Warriors of the Dawn are a reminder of that eternal cycle!")
say(SAKUNO, "#eWe are the rising sun that brings forth the new dawn!#n")

sm.completeQuest(THE_PRINCESSS_SPEECH)
sm.blind(True, 255, 0, 0, 0, 600)
sm.sendDelay(900)
sm.sendNpcController(sakuno, False)
# the warp ends the scene (endSceneOnFieldLeave): unlocking first shows the UI over the black before the map fade
sm.warp(ODA_SCENE)  # Nobunaga hears of the march (enter_874000006), then back to the camp
sm.dispose()
