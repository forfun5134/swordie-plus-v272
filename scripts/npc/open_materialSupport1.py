# Operation Ultima (Event List 4/5, Shadow Supplies): Gen's dialog. GMS's own lines and options come from the
# 2026-11-26 reference; the drop budget is the event's 10-a-day / 50-stored allowance, which this server keeps in
# 600553:drops (a key the client does not read, so the number is only shown here).
from net.swordie.ms.client.character.ultima import UltimaEvent

Gen = 9063988
MAX_DROPS = 50

sm.setSpeakerType(3)
sm.setInnerOverrideSpeakerTemplateID(Gen)
available = sm.getQRValue(600553, "drops")
available = int(available) if available not in (None, "") else MAX_DROPS
sm.sendNext("Ah, I know that look-you've got a burning question on your mind, don't you? Well, what can I help you with?\r\n\r\n"
            "#bSupply Drops Available: " + str(available) + "/" + str(MAX_DROPS) + "#k")

if sm.sendAskYesNo("Would you like to hear about the Shadow Supplies?"):
    sm.sendSay("Defeat 500 enemies near your level to fill the gauge and summon a Shadowdealers' Box.\r\n"
             "Defeat the box for EXP. Enemies killed while a box is up do not count toward the next gauge.")
if sm.sendAskYesNo("Would you like to hear about the event period?"):
    sm.sendSay("Shadow Supplies runs until 12/15/2026 (Tue) 23:59 PM UTC.")

if not sm.hasQuest(600553) and not sm.hasQuestCompleted(600553):
    sm.startQuestNoCheck(600553)
    chr.chatMessage("Shadow Supplies is active. Defeat 500 enemies near your level to summon a Shadowdealers' Box.")
