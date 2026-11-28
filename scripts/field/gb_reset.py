# Sharenian Culvert: Path to the Altar (941000100), Daedal's pop-ups and the two Culvert Scarecrows
from net.swordie.ms.client.guild import GuildCulvert as GC

POPUP_MS = 1300
SCARECROWS = [(355, 95), (455, 95)]

sm.addPopUpSay(GC.DAEDAL, POPUP_MS, "An ominous energy\r\n#rcancels some of your buffs#k.", "")
if not sm.hasMobsInField():
    for x, y in SCARECROWS:
        sm.spawnMob(GC.SCARECROW, x, y, False)
sm.addPopUpSay(GC.DAEDAL, POPUP_MS, "Prepare for the battle with #rthe demon of Sharenian#k!", "")
sm.addPopUpSay(GC.DAEDAL, POPUP_MS, "I have a scarecrow behind me. You can use it if you want.", "")
sm.dispose()
