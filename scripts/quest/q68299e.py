# 68299 [Frieren: Beyond Journey's End] Frieren's Spell Collection - end
execfile("scripts/quest/_frieren.py")

GRIMOIRE_BOX = 4


def grimoire(text, first=False):
    sm.setSpeakerType(SPEAKER_BOX)
    sm.setParam(GRIMOIRE_BOX)
    sm.setColor(0)
    sm.setInnerOverrideSpeakerTemplateID(GRIMOIRE_END)
    if first:
        sm.sendNext(text)
    else:
        sm.sendSay(text)


grimoire("Let me tell you about Frieren's Spell Collection.", True)
grimoire("<Frieren's Spell Collection>\r\nThere are 3 types of mission.")
grimoire("<Frieren's Spell Collection>\r\n\r\n\r\nFirst, let me tell you about Adventure Journal missions.\r\nProgress in the Adventure Journal by defeating#b 1,000 enemies near your level#k every day, then clicking the #rComplete#k button.\r\nYou can choose to claim either one of a variety of rewards or a number #bAdventure Coins#k based on how many adventures you completed.\r\nYou can complete an adventure once per day, #rup to 5 times per week#k. This limit resets every #bThursday#k.\r\nComplete 20 adventures to earn the final reward.")
grimoire("<Frieren's Spell Collection>\r\n\r\n\r\nLet me tell you about Grimoire Collection missions next.\r\nThere are a total of #b6 grimoires#k to collect.\r\nDepending on the grimoire, you'll be tasked with missions involving progression, enhancement, or decoration. Grimoire Collection missions unlock based on progress in the Adventure Journal.\r\nComplete each mission for rewards.\r\nYou can view each grimoire mission by pressing the Grimoire button.\r\nOnce you've collected all grimoires, you can claim the final reward.")
grimoire("<Frieren's Spell Collection>\r\n\r\n\r\nLet me tell you about Defeat Mighty Foes missions next.\r\nIn Defeat Mighty Foes, you must defeat #ba total of 4 bosses#k.\r\nThe following are the bosses you must defeat. You will earn rewards for each.\r\n - Vellum (Chaos)\r\n - Lotus (Normal or Higher)\r\n - Guardian Angel Slime (Normal or Higher)\r\n - Lucid (Easy or Higher)")
sm.setSpeakerType(SPEAKER_BOX)
sm.setParam(GRIMOIRE_BOX)
sm.setColor(0)
sm.setInnerOverrideSpeakerTemplateID(GRIMOIRE_END)
sm.sendAskYesNo("Press the Help button in the event window or the guide quest to see event details.")
sm.completeQuest(parentID)
sm.dispose()
