# Mayrin entry (Season boss): the Gate in Past Fate's Taboo: Bridge of Lost Saints (993297000) and its Maerin_enter portal.
# Normal (level 270), Hard (280); solo only, 20 minutes (BossParty.img 40).
from net.swordie.ms.enums import BossCooldown
from net.swordie.ms.world.field.instance.instancehelper.boss import MayrinData

modes = list(MayrinData.modes().values())

text = "#e<Season Boss: Mayrin>#n\r\nMayrin waits in the cathedral. This fight is solo only.\r\n\r\n#b"
for m in modes:
    text += "#L%d#%s Mode (Level %d+)#l\r\n" % (m.difficulty(), m.name(), m.level())
text += "#L9#Never mind.#l"
sel = sm.sendNext(text)
chosen = [m for m in modes if m.difficulty() == sel]
if chosen:
    mode = chosen[0]
    cd = BossCooldown.Mayrin
    if not mode.open():
        sm.sendSayOkay("Mayrin cannot be fought yet.")
    else:
        if sm.getParty() is None:
            sm.createSoloParty()
        if sm.getParty().getMembers().size() > 1:
            sm.sendSayOkay("Mayrin can only be fought alone. Please leave your party first.")
        elif sm.checkParty(cd, mode.level()):
            sm.setNextInstanceProperty(MayrinData.MODE_KEY, mode.difficulty())
            sm.warpInstanceIn(mode.waiting(), 0, True)
            sm.setInstanceTime(mode.clockSec(), mode.lobby())
            sm.setBossCooldown(cd)
sm.dispose()
