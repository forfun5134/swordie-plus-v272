# [Guild Castle] Alone in the Charred Ruins (66651) - the Maple Administrator's offer to a guild master, then the faint voice
execfile("scripts/quest/_guild_castle.py")
QUEST = 66651
STORY = 66704
ADMINISTRATOR = 9010000
FAINT_VOICE = 9401593
OFFER_BOX = 4
BOX = 37
BOX_FLIP = 57
SCENE = 870001003

guild = chr.getGuild()
if guild is None or not guild.isGuildMaster(chr):
    sm.dispose()

sm.setSpeakerType(3)
sm.setParam(OFFER_BOX)
sm.setInnerOverrideSpeakerTemplateID(ADMINISTRATOR)
if not sm.sendAskYesNo("Hello, Mapler!\r\nDo you need a space dedicated to your guild, " + guild.getName() + "?\r\nIf you complete the Guild Castle opening quest line, you'll gain entry to the " + guild.getName() + " guild's very own Guild Castle.\r\nWould you like to begin the Guild Castle opening quest line?\r\n#r* You need a minimum of 5 guild members to properly proceed through the quest line."):
    sm.dispose()
sm.lockInGameUI(True, False)
particles(True)
sm.setParam(BOX)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(FAINT_VOICE)
sm.sendNext("#face0#He... help... ugh!")
sm.showEffect("Effect/OnUserEff.img/emotion/oh", 0, 0, 0, 0, 0, True, 0)
sm.sendDelay(1000)
sm.sendDelay(1000)
sm.speechBalloonForUser(True, 0, 1, "What... is this sound?", 1500, 0, 0, 0, 0, 4, 0)
sm.sendDelay(500)
sm.sendNext("#face0#Help... me. If anyone...\r\ncan hear my voice...")
sm.sendDelay(500)
sm.setParam(BOX_FLIP)
sm.sendNext("#fc0xFFbfbfbf#(What is that? I can't tell where the sound is coming from.)")
sm.sendSay("Who are you? Do you need help?")
sm.sendDelay(500)
sm.setParam(BOX)
sm.setInnerOverrideSpeakerTemplateID(FAINT_VOICE)
sm.sendNext("#face0#You... ugh. How... are you here...!")
sm.setParam(BOX_FLIP)
sm.sendSay("Are you okay? What happened?")
sm.setParam(BOX)
sm.setInnerOverrideSpeakerTemplateID(FAINT_VOICE)
sm.sendSay("#face0#.......")
sm.sendDelay(500)
sm.setParam(BOX_FLIP)
sm.sendNext("#fc0xFFbfbfbf#(I don't hear that indistinct voice anymore. There's just this unknown energy glimmering around me.)#k")
if sm.sendAskAccept2("#fc0xFFbfbfbf#(I'm not sure what's going on, but someone seems to be in great danger. Should I follow this energy?)#k\r\n\r\n#b#e*If you accept, you'll be moved and proceed with the Guild Castle opening quest."):
    sm.startQuestNoCheck(QUEST)
    sm.setQuestEx(STORY, "rMap", str(sm.getFieldID()))
    sm.setQuestEx(STORY, "master", "1")
    particles(False)
    sm.lockInGameUI(False, True)
    sm.warp(SCENE)
else:
    particles(False)
    sm.lockInGameUI(False)
sm.dispose()
