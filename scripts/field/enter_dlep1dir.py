# Grand Athenaeum, Episode I story maps (302090xxx): each map asks to skip its scene and a skip does what the scene ends with
PARAM_5 = 5
MAPLE_ADMINISTRATOR = 9010000
ARIN_RECORD = 32628
QUEST_32629 = 32629
QUEST_32631 = 32631
QUEST_32635 = 32635
QUEST_32636 = 32636
QUEST_32638 = 32638
QUEST_32644 = 32644
QUEST_32645 = 32645
QUEST_32647 = 32647
QUEST_32649 = 32649
QUEST_32600 = 32600
MISSION_RECORD = 503136


def skip_asked():
    sm.setSpeakerType(3)
    sm.setParam(PARAM_5)
    sm.setInnerOverrideSpeakerTemplateID(MAPLE_ADMINISTRATOR)
    return sm.sendAskYesNo("Would you like to skip the tutorial cutscenes?")


def finish(quest, exp=0):
    if sm.hasQuestCompleted(quest):
        return
    if exp:
        sm.giveExp(exp)
    sm.completeQuestNoCheck(quest)


def prologue_scene():
    sm.lockInGameUI(True)
    sm.blind(1, 255, 0, 0)
    sm.playExclSoundWithDownBGM("Voice.img/Library/Mercenary/M/0", 100)
    sm.sayMonologue("I am a wandering mercenary.\r\n", False)

    sm.playExclSoundWithDownBGM("Voice.img/Library/Mercenary/M/1", 100)
    sm.sayMonologue("Looking back, it was a life that could end anywhere, at anytime.", False)

    sm.playExclSoundWithDownBGM("Voice.img/Library/Mercenary/M/2", 100)
    sm.sayMonologue("The sun will set and the wind will blow, and someday I will be lost to history.", False)

    sm.playExclSoundWithDownBGM("Voice.img/Library/Mercenary/M/3", 100)
    sm.sayMonologue("\r\n\r\nAnd perhaps...today will be that day.", True)

    sm.blind(1, 255, 0, 0)
    sm.sendDelay(1200)

    sm.blind(0, 0, 0, 1000)
    sm.sendDelay(1400)

    sm.removeEscapeButton()
    sm.flipDialoguePlayerAsSpeaker()
    sm.sendNext("...")

    sm.playExclSoundWithDownBGM("Voice.img/Library/Mercenary/M/4", 100)
    sm.sendSay("What happened to everyone? His followers trusted him...!")

    sm.moveCamera(300, 450, 185)

    sm.moveCameraBack(300)

    sm.playExclSoundWithDownBGM("Voice.img/Library/Mercenary/M/5", 100)
    sm.sendNext("Were his words all lies?")

    sm.blind(1, 200, 0, 1300)
    sm.sendDelay(1600)

    sm.playExclSoundWithDownBGM("Voice.img/Library/Mercenary/M/7", 100)
    sm.sayMonologue("Where shall I start...?", True)

    sm.playExclSoundWithDownBGM("Voice.img/Library/Mercenary/M/8", 100)
    sm.sayMonologue("...Yes. Let's begin when I first heard about the White Mage.", True)

    sm.blind(1, 255, 0, 500)
    sm.sendDelay(500)

    sm.sendDelay(1200)
    sm.sayMonologue("#fs40#Episode I: The White Mage", True)

def desert_scene():
    HATSAR = 2510001
    sm.lockInGameUI(True)
    sm.moveCamera(0, -205, -500)

    sm.blind(1, 255, 0, 0)
    sm.sendDelay(1200)

    sm.blind(0, 0, 0, 1000)
    sm.sendDelay(1400)

    sm.blind(1, 200, 0, 1300)
    sm.sendDelay(1600)

    sm.playExclSoundWithDownBGM("Voice.img/Library/Mercenary/M/9", 100)
    sm.sayMonologue("I was always alone.", False)

    sm.playExclSoundWithDownBGM("Voice.img/Library/Mercenary/M/10", 100)
    sm.sayMonologue("My weapons were the only thing I trusted. I had to put my life on the line just to eat.", False)

    sm.playExclSoundWithDownBGM("Voice.img/Library/Mercenary/M/11", 100)
    sm.sayMonologue("\r\nI am lucky enough to be alive today, but...I can't say that about all my friends.", True)

    sm.playExclSoundWithDownBGM("Voice.img/Library/Mercenary/M/12", 100)
    sm.sayMonologue("As I learned to fight, I also learned not to fear the end.", True)

    sm.moveCameraBack(100)

    sm.playExclSoundWithDownBGM("Voice.img/Library/Mercenary/M/13", 100)
    sm.sayMonologue("War and famine, plagues and disasters... The world was surely falling apart.", False)

    sm.playExclSoundWithDownBGM("Voice.img/Library/Mercenary/M/14", 100)
    sm.sayMonologue("And the rich lined their pockets with comfort as they watched it happen. The worst of them was Hatsar, the mogul of Ariant.", True)

    sm.blind(0, 0, 0, 1300)
    sm.sendDelay(1600)

    sm.removeEscapeButton()
    sm.setSpeakerID(HATSAR)
    sm.sendNext("*Huff huff* Hey, are you the servant that Hatsar sent? To escort me to Ariant?")

    sm.flipDialoguePlayerAsSpeaker()
    sm.sendSay("...What? It's mercenary, not servant.")

    sm.setSpeakerID(HATSAR)
    sm.sendSay("Hey, nothing wrong with being a servant! Anyway, good. Do you have some water? It's rough having to carry all these myself.")

def arrival_done():
    if not sm.hasQuestCompleted(QUEST_32629):
        sm.startQuestNoCheck(QUEST_32629)
        sm.giveExp(25968)
        sm.completeQuestNoCheck(QUEST_32629)
    sm.warp(302010000, 0)


def hatsar_request_done():
    finish(QUEST_32631, 77904)
    sm.warp(302020000, 0)


def arin_met():
    sm.setQuestEx(ARIN_RECORD, "arin", "1")
    sm.warp(302020400, 0)


def arin_talk_done():
    finish(QUEST_32635, 77904)
    sm.warpInstanceOut(302030000, 0)


def white_mage_found():
    finish(QUEST_32636, 233711)
    sm.warp(302040000, 0)


def omen_piece_done():
    finish(QUEST_32638, 77904)
    sm.warp(302040010, 0)


def arin_about_started():
    sm.startQuest(QUEST_32644)
    sm.warp(302040010, 0)


def doubt_started():
    sm.startQuest(QUEST_32645)
    sm.warp(302040010, 0)


def whole_truth_done():
    finish(QUEST_32647, 116856)
    sm.warp(302050020, 0)


def mercenary_end():
    if not sm.hasQuestCompleted(QUEST_32649):
        sm.giveExp(116856)
        sm.completeQuestNoCheck(QUEST_32649)
        sm.completeQuestNoCheck(QUEST_32600)
        sm.setQuestEx(MISSION_RECORD, "missionState", "000001")
    sm.warp(302001000, 0)


def to(field, instance_in=False):
    def go():
        if instance_in:
            sm.warpInstanceIn(field, 0)
        else:
            sm.warp(field, 0)
    return go


SKIPS = {
    302090110: to(302090120),
    302090120: to(302090130),
    302090130: to(302090140),
    302090140: hatsar_request_done,
    302090200: arin_met,
    302090210: to(302020600, True),
    302090220: to(302090230),
    302090230: to(302090240),
    302090240: arin_talk_done,
    302090300: to(302090310),
    302090310: to(302090320),
    302090320: white_mage_found,
    302090400: to(302090402),
    302090402: omen_piece_done,
    302090404: arin_about_started,
    302090405: doubt_started,
    302090406: to(302090410),
    302090410: whole_truth_done,
    302090500: to(302090510),
    302090510: mercenary_end,
}

field_id = sm.getFieldID()
if field_id == 302090000:
    if skip_asked():
        sm.warp(302090100, 0)
    else:
        prologue_scene()
        sm.lockInGameUI(False)
        sm.warp(302090100, 0)
elif field_id == 302090100:
    if skip_asked():
        arrival_done()
    else:
        desert_scene()
        sm.lockInGameUI(False)
        arrival_done()
elif field_id in SKIPS:
    SKIPS[field_id]()
sm.dispose()
