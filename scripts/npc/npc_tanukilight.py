# Stone Lantern (9112014) on the Raccoon Hill maps: burns the incense of Kino Konoko's Little Sister
from net.swordie.ms.connection.packet import UserPacket
KINO_KONOKO_S_LITTLE_SISTER = 58726
LANTERNS = {
    800020007: ("map7", "#e#bI make Humans shed tears of blood, just like blood-tears shed by  thousands of fellow raccoons!#k#n"),
    800020008: ("map8", "#e#bWe leave this place. Sick-sick of living here next to thieving Humans!#k#n"),
    800020009: ("map9", "#e#bCome at me Human! We not stand-stand do nothing!#k#n"),
    800020010: ("map10", "#e#bYour people suffered today because you weren't strong enough.#k#n"),
}
LANTERN_KEYS = ["map7", "map8", "map9", "map10"]

lantern = LANTERNS.get(sm.getFieldID())
if lantern is None:
    sm.dispose()
key, monologue = lantern
if not sm.hasQuest(KINO_KONOKO_S_LITTLE_SISTER):
    chr.write(UserPacket.scriptProgressMessage("There is no response."))
    sm.dispose()
if sm.getQuestEx(KINO_KONOKO_S_LITTLE_SISTER, key) == "1":
    chr.write(UserPacket.scriptProgressMessage("There is already incense burning in this stone lantern."))
    sm.dispose()
sm.setQuestEx(KINO_KONOKO_S_LITTLE_SISTER, key, "1")
lit = 0
for lantern_key in LANTERN_KEYS:
    if sm.getQuestEx(KINO_KONOKO_S_LITTLE_SISTER, lantern_key) == "1":
        lit += 1
sm.setQuestEx(KINO_KONOKO_S_LITTLE_SISTER, "state", str(lit))
chr.write(UserPacket.scriptProgressMessage("You placed the incense in the stone lantern."))
sm.lockInGameUI(True, True)
sm.sendDelay(1000)
sm.sayMonologue(monologue, 1)
sm.sendDelay(1500)
sm.lockInGameUI(False, True)
sm.dispose()
