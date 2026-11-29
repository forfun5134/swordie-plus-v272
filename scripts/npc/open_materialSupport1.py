# Operation Ultima (Event List tab 4, row 5, Shadow Supplies): Gen's dialog. The floating HUD is not opened here: the client
# builds it from the event skill's temporary stat, which ShadowSupplies.onFieldEnter sends in hunting fields.
from net.swordie.ms.client.character.ultima import ShadowSupplies

Gen = 9063988
MAX_DROPS = 50

sm.setSpeakerType(3)
sm.setInnerOverrideSpeakerTemplateID(Gen)
available = ShadowSupplies.supplies(chr)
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
