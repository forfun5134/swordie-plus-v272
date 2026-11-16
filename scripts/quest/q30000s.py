# 30000 [Root Abyss] An Urgent Summons - start
from net.swordie.ms.connection.packet import UserPacket
NEINHEART = 1101002
EREVE = 913080000
NOT_CANCELLABLE = 1
SKIP_WORD = "Skip"
SKIP_MEDAL = 1142536
SKIPPED_QUESTS = [30000, 30002, 30003, 30004, 30005, 30006, 30007, 30008, 30013]
SKIPPED_RECORDS = [(30000, "ent", "1"), (30002, "outportal", "2"), (30003, "portaluse", "2"), (30004, "oldscroll", "2")]

sm.setSpeakerType(4)
sm.setSpeakerID(NEINHEART)
if sm.sendAskYesNo("You can skip all #b#eRoot Abyss#n#k prerequisite quests without playing through the story quests.\r\n\r\n#b#eDo you want to skip all of the prerequisite quests?#n#k\r\n\r\nIf you select #b#eYes#n#k, you can skip the story quests. \r\n\r\nIf you select #r#eNo#n#k, you will need to play through the quests as normal. #r#eOnce you start a region's story quests#n#k,\r\nyou #r#ecannot decide to skip them later#n#k with this character."):
    answer = sm.sendAskText("\r\nIf you wish to skip all quests, enter #fs17##r#e'Skip'#k#n#fs12#.\r\n\r\nIf you choose to skip the story quests, you will not be able to play through the #b#eRoot Abyss prerequisite quests as this character.#n#k", "", 0, 10)
    if answer == SKIP_WORD and sm.canHold(SKIP_MEDAL):
        sm.giveItem(SKIP_MEDAL)
        for questID in SKIPPED_QUESTS:
            sm.completeQuestNoRewards(questID)
        for questID, key, value in SKIPPED_RECORDS:
            sm.setQuestEx(questID, key, value)
        chr.write(UserPacket.scriptProgressMessage("Root Abyss Story Quest Skip Complete"))
    sm.dispose()
else:
    sm.setSpeakerType(4)
    sm.setSpeakerID(NEINHEART)
    if sm.sendAskAccept2("#b#h0##k! Your presence is needed in Ereve right away. We haven't a second to lose."):
        sm.setParam(NOT_CANCELLABLE)
        sm.sendNext("I will transport you here.")
        sm.startQuest(parentID)
        if sm.hasQuest(parentID):
            sm.warp(EREVE)
sm.dispose()
