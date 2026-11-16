# 37701 [Yum Yum] A Message From Chu Chu Village - start script, generated from the official quest texts in the client (Quest.wz QuestInfo/Say).
from net.swordie.ms.loaders import QuestData
from net.swordie.ms.client.character.quest.requirement import QuestRecordRequirement


def satisfy_own_record_flags(qid):
    # flags on this quest's own record that its (unwritten) live script would have set
    info = QuestData.getQuestInfoById(qid)
    if info is None:
        return
    for req in info.getQuestCompleteRequirements():
        if not isinstance(req, QuestRecordRequirement) or req.getQuestID() != qid or req.hasRequirements(chr):
            continue
        for entry in req.getEntries():
            if entry.getExVariable():
                sm.setQRValue(qid, entry.getExVariable(), entry.getValue())
            else:
                sm.setQRValue(qid, entry.getValue())
            if not req.isAndOption():
                break


def finish_without_npc(qid):
    # no NPC to hand it in to and nothing left to do: its live script finished it (as quest/undefined.py does)
    info = QuestData.getQuestInfoById(qid)
    if info is None or info.getEndNpc() != 0 or info.isSelfComplete():
        return
    qm = chr.getQuestManager()
    quest = qm.getQuestById(qid)
    if quest is not None and qm.hasQuestInProgress(qid) and quest.isComplete(chr) and qm.meetsCompleteRequirements(qid):
        sm.completeQuestNoCheck(qid)

SKIP_WORD = "Skip"
SKIP_REWARD = 2630437
SKIP_RECORD = 38503
SKIP_FIELD = 450015060
SKIPPED_QUESTS = [SKIP_RECORD] + range(37700, 37727)

sm.setSpeakerID(3004726)
if sm.hasQuest(parentID) or sm.hasQuestCompleted(parentID):
    satisfy_own_record_flags(parentID)
    finish_without_npc(parentID)
    sm.dispose()
sm.setSpeakerType(3)
sm.setParam(4)
sm.setInnerOverrideSpeakerTemplateID(3004726)
if sm.sendAskYesNo("You can skip all #b#eYum Yum Island#n#k prerequisite quests without playing through the regional story quests.\r\n\r\n#b#eDo you want to skip all of the prerequisite quests?#n#k \r\n\r\nIf you select #b#eYes#n#k, you can #r#eskip#n#k the Yum Yum Island story or watch a #r#estory summary#n#k for the Yum Yum Island region(s).\r\nNext, #r#eall prerequisite quests will be marked complete#n#k.\r\n\r\nIf you select #r#eNo#n#k, you will need to play through the quests as normal. #r#eOnce you start a region's story quests#n#k,\r\nyou #r#ecannot decide to change the prerequisite quest completion status#n#k with this character."):
    answer = sm.sendAskText("\r\nIf you want to complete all of the regional quests without playing through them,\r\nenter #fs17##r#e'Skip'#k#n#fs12# or #fs17##r#e'View Summary'#k#n#fs12#. \r\n\r\nIf you enter #r#eSkip#n#k, the quests will be #r#einstantly completed#n#k.\r\nIf you enter #r#eView Summary#n#k, you will watch the quest #r#estory summary#n#k.\r\n\r\n* However, after you skip all of the regional story quests,\r\nyou will not be able to play the\r\n#b#eYum Yum Island region prerequisite quests\r\nas this character.#n#k", "", 0, 10)
    if answer == SKIP_WORD and sm.canHold(SKIP_REWARD):
        sm.giveItem(SKIP_REWARD)
        sm.createQuestWithQRValue(SKIP_RECORD, "reward=1")
        sm.createQuestWithQRValue(37700, "03=h2;04=h2;05=h2;27=h2")
        for questID in SKIPPED_QUESTS:
            sm.completeQuestNoRewards(questID)
        sm.warp(SKIP_FIELD)
        sm.setSpeakerType(3)
        sm.setParam(37)
        sm.setColor(1)
        sm.setInnerOverrideSpeakerTemplateID(9063744)
        sm.sendSay("#face0#You can find #rrecommended hunting zones#k in the #bMaple Guide#k. Put in some time #bhunting#k and rack up those levels!")
    sm.dispose()
sm.sendNext(u"A message arrived from Chief Lyon of Chu Chu Village. It seems like he has a favor to ask of you.")
if not sm.sendAskAccept(u"#b(Accept #e[Yum Yum] A Message From Chu Chu Village#n?)#k"):
    sm.dispose()
sm.startQuest(parentID)
satisfy_own_record_flags(parentID)
finish_without_npc(parentID)
sm.dispose()
