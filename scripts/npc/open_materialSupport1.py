# Operation Ultima (Event List 4/5, Shadow Supplies): Gen's dialog. GMS's own lines and options come from the
# 2026-11-26 reference. The "Supply Drops Available" number is the HUD's own counter, 103113:feverCnt (the label reads
# #R103113ExfeverCnt# and the tooltip's helpBox says "/50"); 600553 is Etherion's collection gauge and carries only m0,
# so nothing is stored there.
from net.swordie.ms.client.character.ultima import ShadowSupplies

Gen = 9063988

sm.setSpeakerType(3)
sm.setInnerOverrideSpeakerTemplateID(Gen)
available = sm.getQRValue(ShadowSupplies.SUPPLY_RECORD, "feverCnt")
available = int(available) if available not in (None, "") else ShadowSupplies.MAX_SUPPLIES
sm.sendNext("Ah, I know that look-you've got a burning question on your mind, don't you? Well, what can I help you with?\r\n\r\n"
            "#bSupply Drops Available: " + str(available) + "/" + str(ShadowSupplies.MAX_SUPPLIES) + "#k")

if sm.sendAskYesNo("Would you like to hear about the Shadow Supplies?"):
    sm.sendSay("Defeat 500 enemies near your level to fill the gauge and summon a Shadowdealers' Box.\r\n"
             "Defeat the box for EXP. Enemies killed while a box is up do not count toward the next gauge.")
if sm.sendAskYesNo("Would you like to hear about the event period?"):
    sm.sendSay("Shadow Supplies runs until 12/15/2026 (Tue) 23:59 PM UTC.")

if not sm.hasQuest(600553) and not sm.hasQuestCompleted(600553):
    sm.startQuestNoCheck(600553)
    chr.chatMessage("Shadow Supplies is active. Defeat 500 enemies near your level to summon a Shadowdealers' Box.")
