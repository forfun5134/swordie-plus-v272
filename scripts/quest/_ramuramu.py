# Ramuramu (36011-36013): Chief Slime's quests (execfile). Quest.wz has no Say or Act text for them and no GMS log
# shows them, so the Chief asks with his own String.wz line and refuses with the quests' Say stop line. The Slimes'
# talks (Check.img npcSpeech q3601x_npcN) have no script on the server: NpcHandler records each one as
# "NpcSpeech=<npc><order>" in the quest's record, which the hand-in checks.
CHIEF_SLIME = 1013502
ASK_LINE = "*ahem, ahem*"
NOT_ALL_MET = "*Ahem, ahem* Haven't you meet all the Slimes yet?"


def start_chief_quest(quest):
    if sm.hasQuest(quest) or sm.hasQuestCompleted(quest):
        return
    sm.setSpeakerID(CHIEF_SLIME)
    if sm.sendAskAccept(ASK_LINE):
        sm.startQuest(quest)


def end_chief_quest(quest, talks):
    if not sm.hasQuest(quest):
        return
    done = (sm.getQuestEx(quest, "NpcSpeech") or "").split("/")
    if [talk for talk in talks if talk not in done]:
        sm.setSpeakerID(CHIEF_SLIME)
        sm.sendSayOkay(NOT_ALL_MET)
        return
    sm.completeQuest(quest)
