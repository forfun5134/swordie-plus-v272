# Ayame (9130100) | Hieizan Temple Plaza: opens the boss window, whose Enter button does the entry (BOSS_UI_REQUEST,
# BossUiEntry and boss-ui-entries.tsv)
from net.swordie.ms.world.field.instance.instancehelper.pq import PrincessNoInstanceHelper as PN
from net.swordie.ms.client.character import PlayStyleModule

PRINCESS_NO = 18  # BossParty.img order

sm.setSpeakerID(9130100)
party = chr.getParty()
if party is None or party.getPartyLeaderID() == chr.getId():
    members = [chr] if party is None else party.getPartyMembersInField(chr)
    for member in members:
        if member.getLevel() >= PN.MIN_LEVEL and PlayStyleModule.autoSkips(member):
            qm = member.getQuestManager()
            if not qm.hasQuestCompleted(PN.PREQUEST):
                qm.completeQuest(PN.PREQUEST, False)
blocker = PN.getEntryBlocker(chr)
if blocker is not None:
    sm.sendSayOkay(blocker)
else:
    sm.openBossUi(PRINCESS_NO)
sm.dispose()
