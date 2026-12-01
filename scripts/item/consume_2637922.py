# AbsoLab Weapon/Dominator Pendant Selection Box (Zero can only choose Dominator Pendant).
from net.swordie.ms.client.character.items import GiftBoxes, SetBoxes
from net.swordie.ms.constants import JobConstants

MAPLE_ADMINISTRATOR = 9010000
ABSOLAB_WEAPON_BOX = 2630291
DOMINATOR_PENDANT = 1122428
ABSOLAB_STARS = 17
PENDANT_STARS = 15

sm.setSpeakerType(3)
sm.setParam(4)
sm.setInnerOverrideSpeakerTemplateID(MAPLE_ADMINISTRATOR)

abso_box = SetBoxes.get(ABSOLAB_WEAPON_BOX)
abso_cands = [] if JobConstants.isZero(chr.getJob()) or abso_box is None else list(SetBoxes.candidates(chr, abso_box))
options = []
if abso_cands:
    options.append((abso_cands[0], ABSOLAB_STARS, "17-Star Unique #t%d#" % abso_cands[0]))
options.append((DOMINATOR_PENDANT, PENDANT_STARS, "15-Star Unique #t%d#" % DOMINATOR_PENDANT))

text = "Choose one item from #t%d#:\r\n" % parentID
for idx, (item_id, _, label) in enumerate(options):
    text += "#L%d##i%d:# %s#l\r\n" % (idx, item_id, label)

choice = sm.sendNext(text)
if 0 <= choice < len(options):
    item_id, stars, _ = options[choice]
    if not GiftBoxes.openRolled(chr, parentID, item_id, stars, "Unique", 0):
        sm.sendSayOkay("Please make room in your Equip inventory first.")
