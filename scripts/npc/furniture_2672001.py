# Night Sky Crystal Ball (furniture 2672001, type portal): to one of these towns, once every 10 minutes. The list and
# the cooldown are the MapleStory Wiki's (Home: Night Sky Crystal Ball - Town Portal List); the names come from the
# game's map strings.
import time

HOME_QR = 89999941  # server-only record: Home cooldowns (key ball = when the crystal ball was last used, ms)
COOLDOWN_MS = 10 * 60 * 1000
TOWNS = [
    104020000,  # Six Path Crossway
    100000000,  # Henesys
    101000000,  # Ellinia
    102000000,  # Perion
    103000000,  # Kerning City
    104000000,  # Lith Harbor
    105000000,  # Sleepywood
    120000100,  # Nautilus
    130000000,  # Ereve
    140000000,  # Rien
    200000000,  # Orbis
    211000000,  # El Nath
    220000000,  # Ludibrium
    221000000,  # Omega Sector
    222000000,  # Korean Folk Town
    230000000,  # Aquarium
    240000000,  # Leafre
    250000000,  # Mu Lung
    251000000,  # Herb Town
    260000000,  # Ariant
    261000000,  # Magatia
    310000000,  # Edelstein
    101050000,  # Elluel
    241000000,  # Kritias
    310070000,  # Scrapyard
    105300000,  # Dark World Tree
    402000000,  # Savage Terminal
]

sm.setPlayerAsSpeaker()
now = int(time.time() * 1000)
last = sm.getQRValue(HOME_QR, "ball")
left = COOLDOWN_MS - (now - int(last)) if last and last.isdigit() else 0
if left > 0:
    sm.chat("The Night Sky Crystal Ball can be used again in %d minute(s)." % ((left + 59999) // 60000))
else:
    text = ""
    for i, town in enumerate(TOWNS):
        text += "#L%d##m%d##l\r\n" % (i, town)
    sel = sm.sendNext(text)
    if 0 <= sel < len(TOWNS):
        sm.setQRValue(HOME_QR, "ball", str(now))
        sm.warpInstanceOut(TOWNS[sel], 0)  # out of the Home instance, as the house door does
sm.dispose()
