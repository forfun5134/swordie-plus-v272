# Root Abyss Set Box (execfile'd by each box script with STARS and FAFNIR_WEAPON_BOX set)
from net.swordie.ms.client.character.items import GiftBoxes

MAPLE_ADMINISTRATOR = 9010000
MIN_LEVEL = 150
DAYS = 90
HATS = [1006425, 1006426, 1006427, 1006428, 1006429]
TOPS = [1042458, 1042459, 1042460, 1042461, 1042462]
BOTTOMS = [1062296, 1062297, 1062298, 1062299, 1062300]
STAT_NAMES = {1: "Strength (STR)", 2: "Dexterity (DEX)", 3: "Intelligence (INT)", 4: "Luck (LUK)"}

sm.setSpeakerType(3)
sm.setParam(4)
sm.setInnerOverrideSpeakerTemplateID(MAPLE_ADMINISTRATOR)
equipClass = GiftBoxes.EquipClass.of(chr.getJob())
pieces = GiftBoxes.classPieces(chr.getJob(), [HATS, TOPS, BOTTOMS])
if chr.getLevel() < MIN_LEVEL:
    sm.sendSayOkay("You must be #bLv. 150#k or higher to open this box.")
elif equipClass is None or pieces.size() < 3:
    sm.sendSayOkay("Your job can't use the Root Abyss Set.")
else:
    setName = "Root Abyss Set (%s)" % equipClass.getName()
    text = "Please select the Potential Ability to apply to the #b%s#k.\r\n" % setName
    for stat in GiftBoxes.potentialChoices(chr.getJob()):
        text += "\r\n#L%d##b%s#k#l" % (stat.getIndex(), STAT_NAMES[stat.getIndex()])
    stat = GiftBoxes.potentialChoice(chr.getJob(), sm.sendNext(text))
    items = list(pieces) + [FAFNIR_WEAPON_BOX]
    question = "Do you want to receive the #b%s#k?\r\n\r\n#b" % setName
    question += "\r\n".join(["#i%d:# #t%d#" % (i, i) for i in items])
    if stat is not None and sm.sendAskYesNo(question):
        if not GiftBoxes.open(chr, parentID, items, [STARS, STARS, STARS, 0], stat, DAYS):
            sm.sendSayOkay("Please make room in your Equip and Use inventories first.")
