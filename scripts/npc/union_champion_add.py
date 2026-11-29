# The Legion window's Champion register button: Sir Hamselot asks twice, then adds the character
from net.swordie.ms.client.character.union import ChampionModule
from net.swordie.ms.client.character.union import ChampionRaid

CONFIRM_WORD = "addChampion"

# only ChampionModule starts this, with the slot and the character; started bare it just closes
try:
    champion
except NameError:
    champion = None

if champion is not None:
    name = champion.getName()
    sm.setSpeakerType(3)
    sm.setSpeakerID(0)
    sm.setParam(4)
    sm.setInnerOverrideSpeakerTemplateID(ChampionRaid.HAMSELOT)
    answer = sm.sendAskText("\r\n#e<Add Champion to Slot %d>#n\r\n\r\n"
            " - Rank up your #r#echampion#n#k to use #bChampion Insignia#k and #bChampion's Renown#k.\r\n"
            " - Characters can have their #r#echampion#n#k status revoked. However, doing so will #breset all champion"
            " trial data, including the character's champion rank#k, and will cost #b#e1 billion Mesos#n#k.\r\n"
            " - Note that #r#echampions#n#k #b#ecannot participate in Open Advancement#n#k.\r\n\r\n"
            "#e- Character to Be Added:#n #e#b%s#k#n\r\n\r\n"
            "If you're sure you want to make this character a champion,\r\n"
            "enter #r#e'addChampion'#n#k in the text box below.\r\n\r\n"
            "#fs15##e#r(Example) addChampion#n#k" % (slot + 1, name), "", 1, 50)
    if answer == CONFIRM_WORD and sm.sendAskYesNo("\r\n#e<Add Slot %d Champion>#n\r\n\r\n"
            " - You can level up the character added as #r#eChampion#n#k to use the #bChampion Insignia#k and"
            " #bChampion's Renown#k.\r\n"
            " - The #r#eChampion#n#k status can be removed, but if you do, #ball warm-up match information including the"
            " Champion Rank of the character will be reset#k and there will be a cost of #b#e1 billion Mesos#n#k.\r\n"
            " - Please choose carefully as a character added as #r#eChampion#n#k #b#ecannot do the Open"
            " Advancement#n#k.\r\n\r\n"
            "#e- Character to Add as Champion:#n #e#b%s#k#n\r\n\r\n"
            "I'm going to ask you for the last time. #rAre you sure you want to add #fs15##e%s#n#fs12# as Champion?#k"
            % (slot + 1, name, name)):
        if ChampionModule.confirmRegister(chr, slot, champion.getId()):
            sm.sendSayOkay("#r#e%s#n#k has been added as Champion!\r\nI look forward to your future endeavors.\r\n\r\n" % name)
sm.dispose()
