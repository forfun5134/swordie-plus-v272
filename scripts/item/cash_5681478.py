# Genesis Pass (5681478)
from net.swordie.ms.world.field import GenesisPass

NEINHEART = 9063152
DIALOG_PARAM = 4
SPEAKER_TYPE = 3
WORLD_NAME_MIN = 1
WORLD_NAME_MAX = 50

sm.setSpeakerType(SPEAKER_TYPE)
sm.setParam(DIALOG_PARAM)
sm.setInnerOverrideSpeakerTemplateID(NEINHEART)
if not GenesisPass.canUse(chr):
    sm.sendSayOkay("#bOnly characters Lv. 255+ that are undergoing or have completed the [Genesis Weapon] Traces of Von Leon the Lion King quest#k can use the Genesis Pass.")
elif not GenesisPass.applied(chr):
    period = GenesisPass.periodText()
    world = GenesisPass.worldName(chr)
    sm.sendNext("#e<Genesis Pass>#n\r\n\r\nThe Genesis Pass effect grants the following perks:\r\n\r\n#b - 3x Trace of Darkness obtained\r\n - Parties of 6 pass holders can challenge Genesis bosses at once\r\n - Gain a stat buff when fighting bosses that drop Traces of Darkness\r\n - Receive a Magnificent Commander's Soul Box from, from which you can select the Attack Power/Magic ATT stat guaranteed soul upon the final awakening#k\r\n\r\n#r* When you defeat weekly/monthly bosses during the week/month when the Genesis Pass is applied, a Trace of Darkness Coupon will be applied retroactively.#k")
    answer = sm.sendAskText("\r\n#e<Genesis Pass>#n\r\n\r\nGenesis Pass perks are only available during the event period and only apply to the character that used the Pass, so please choose carefully.\r\n\r\n#ePass Perks Period:#n Until #b%s #k\r\n#eCurrent World:#n #b%s#k\r\n#eCurrent Character:#n #b#h##k\r\n#r#e * Even if you delete the character who used the Genesis Pass, the pass cannot be applied to another character.#n#k\r\n\r\nIf you're sure you want to apply the Genesis Pass to the current character, please enter the#r#e world name#n#k in the text box below.\r\n\r\n#fs15##e#r(Example) %s#n#k" % (period, world, world), "", WORLD_NAME_MIN, WORLD_NAME_MAX)
    if answer == world and sm.sendAskYesNo("\r\n#e<Genesis Pass>#n\r\n\r\nSince you will not be able to change which character the pass is applied to, please confirm once more.\r\nAre you sure you want to use the Genesis Pass on #fs15##e#r#h# in %s#k#n#fs12#?\r\n\r\n#r#e * Even if you delete the character who used the Genesis Pass, the pass cannot be applied to another character.#n#k" % world):
        if GenesisPass.apply(chr, GenesisPass.ITEM):
            sm.showQuestCompleteEffectAfterLine()
            sm.sendSayOkay("The #bGenesis Pass#k has been applied. Defeat the afterimages of the Commanders to collect Traces of Darkness used to awaken the #rGenesis Weapon#k.\r\n\r\n#ePass Perks Period:#n Until #b%s #k" % period)
sm.dispose()
