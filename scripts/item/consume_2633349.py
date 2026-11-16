# Extreme Growth Potion
import random

from net.swordie.ms.client.character import BurningModule
from net.swordie.ms.constants import GameConstants
from net.swordie.ms.loaders import DataTable

MAPLE_ADMINISTRATOR = 9010000
HYPER_MIN_LEVEL = 260
MIN_LEVEL = 130
FIXED_EXP_LEVEL = 200
DRINK_SOUND = "Sound/Game.img/Buffd"

sm.setSpeakerType(3)
sm.setParam(4)
sm.setInnerOverrideSpeakerTemplateID(MAPLE_ADMINISTRATOR)


def rates(level):
    rows = DataTable.read("extreme-growth-rates").rows()
    start = max([r.i("level") for r in rows if r.i("level") <= level] or [min(r.i("level") for r in rows)])
    return [(r.i("gain"), r.i("percent")) for r in rows if r.i("level") == start]


def roll(table):
    pick = random.randint(1, sum(p for _, p in table))
    for gain, percent in table:
        pick -= percent
        if pick <= 0:
            return gain
    return table[-1][0]


level = chr.getLevel()
stat = chr.getAvatarData().getCharacterStat()
if BurningModule.isHyper(stat.getBurningType()) and level < HYPER_MIN_LEVEL:
    sm.sendSayOkay("Hyper Burning MAX characters must be #rLv. " + str(HYPER_MIN_LEVEL) + " or above#k to use Extreme Growth Potions.")
elif BurningModule.isBurningNow(stat):
    sm.sendSayOkay("Burning characters cannot use Extreme Growth Potions.")
elif level < MIN_LEVEL:
    sm.sendSayOkay("Only characters #rLv. " + str(MIN_LEVEL) + " or above#k can use Extreme Growth Potions.")
elif level < FIXED_EXP_LEVEL:
    table = rates(level)
    text = ("\r\n#e#fs16#<Current Character> #bLv. %d #h0# #n#k#fs12#\r\n\r\nWould you like to use the #r#eExtreme Growth Potion#n#k now?\r\n\r\n"
            "#e* #nUpon use, you will gain #b#eanywhere from 1 to 10 levels#n#k based on #b#eset rates#k#n.\r\n"
            "    The lower your character's level, within the potion's limits, the greater your chances of getting several more levels.\r\n\r\n"
            "<When used at #bLv. %d#k>" % (level, level))
    for gain, percent in table:
        text += "\r\n - Chance to grant %d %s: %d%%" % (gain, "level" if gain == 1 else "levels", percent)
    if sm.sendAskYesNo(text) and sm.hasItem(parentID):
        sm.consumeItem(parentID)
        gained = roll(table)
        for _ in range(gained):
            chr.gainOneLevel()
        sm.systemMessage("You drank the Extreme Growth Potion and grew to Lv. %d. (Gained %d level(s).)" % (chr.getLevel(), gained))
        sm.playSound(DRINK_SOUND)
        sm.setParam(5)
        sm.sendSayOkay("You gained #e#r%d level(s)#n#k with the Extreme Growth Potion!" % gained)
else:
    gain = GameConstants.charExp[FIXED_EXP_LEVEL - 1]
    after = level
    left = chr.getAvatarData().getCharacterStat().getExp() + gain
    while after < GameConstants.MAX_CHAR_LEVEL and left >= GameConstants.charExp[after]:
        left -= GameConstants.charExp[after]
        after += 1
    percent = 100.0 * left / GameConstants.charExp[after] if after < GameConstants.MAX_CHAR_LEVEL else 0.0
    shown = "{:,}".format(gain)
    if sm.sendAskYesNo("\r\n#e#fs16#<Current Character> #bLv. %d #h0# #n#k#fs12#\r\n\r\nThe character is #r#eLv. 200 or higher#n#k.\r\n"
                       "Are you sure you want to use the #r#eExtreme Growth Potion#n#k?\r\n\r\nObtained EXP: #r#e%s#n#k\r\n"
                       "Level After Use: #r#e%d#n#k Level #r#e(%.3f%%)#n#k\r\n\r\n#b#e*#n #eIf so, this character will receive "
                       "EXP equivalent to the amount necessary to level up from 199 to 200#n." % (level, shown, after, percent)):
        if sm.hasItem(parentID):
            sm.consumeItem(parentID)
            chr.addExp(gain)
            sm.systemMessage("You gained %s EXP after drinking the Extreme Growth Potion." % shown)
            sm.playSound(DRINK_SOUND)
            sm.setParam(5)
            sm.sendSayOkay("You gained #e#r%s#n#k EXP with the Extreme Growth Potion." % shown)
