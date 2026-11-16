# 34100 [Vanishing Journey] Amnesiac Temple Keeper Kao - start: skip prompt for the Vanishing Journey prerequisite quests
from net.swordie.ms.connection.packet import UserPacket
A_GREATER_POWER = 1466
SKIP_WORD = "Skip"
SKIP_REWARD = 1712001
SKIP_RECORD = 38500
SKIP_FIELD = 450001000
SKIPPED_QUESTS = [SKIP_RECORD] + range(34100, 34121)

sm.setSpeakerType(3)
sm.setParam(4)
sm.setInnerOverrideSpeakerTemplateID(3003131)
if sm.sendAskYesNo("You can skip all #b#eVanishing Journey#n#k prerequisite quests without playing through the regional story quests.\r\n\r\n#b#eDo you want to skip all of the prerequisite quests?#n#k \r\n\r\nIf you select #b#eYes#n#k, you can #r#eskip#n#k the Vanishing Journey story or watch a #r#estory summary#n#k for the Vanishing Journey region(s).\r\nNext, #r#eall prerequisite quests will be marked complete#n#k.\r\n\r\nIf you select #r#eNo#n#k, you will need to play through the quests as normal. #r#eOnce you start a region's story quests#n#k,\r\nyou #r#ecannot decide to change the prerequisite quest completion status#n#k with this character."):
    if not sm.hasQuestCompleted(A_GREATER_POWER):
        sm.sendSayOkay("\r\nIn order to complete all the <Vanishing Journey> prerequisite quests, you must complete the #b#e<#y1466#>#n#k quest and obtain an Arcane Symbol.")
        sm.dispose()
    answer = sm.sendAskText("\r\nIf you want to complete all of the regional quests without playing through them,\r\nenter #fs17##r#e'Skip'#k#n#fs12# or #fs17##r#e'View Summary'#k#n#fs12#. \r\n\r\nIf you enter #r#eSkip#n#k, the quests will be #r#einstantly completed#n#k.\r\nIf you enter #r#eView Summary#n#k, you will watch the quest #r#estory summary#n#k.\r\n\r\n* However, after you skip all of the regional story quests,\r\nyou will not be able to play the\r\n#b#eVanishing Journey region prerequisite quests\r\nas this character.#n#k", "", 0, 10)
    if answer == SKIP_WORD and sm.canHold(SKIP_REWARD):
        sm.giveItem(SKIP_REWARD)
        sm.createQuestWithQRValue(SKIP_RECORD, "reward=1")
        for questID in SKIPPED_QUESTS:
            sm.completeQuestNoRewards(questID)
        sm.startRecordQRValue(34162)
        sm.createQuestWithQRValue(34124, "000=2;300=2")
        sm.createQuestWithQRValue(34125, "310=2;320=2;330=2;340=2;350=2;360=2;370=2;380=2;390=2")
        sm.startRecordQRValue(34156, "2", False)
        chr.write(UserPacket.scriptProgressMessage("Vanishing Journey Story Quest Skip Completed"))
        sm.warp(SKIP_FIELD)
    sm.dispose()
sm.startQuest(parentID)
