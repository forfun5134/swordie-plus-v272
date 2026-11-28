# Momijigaoka (874000000) west exit (exit00). The script was missing, so the portal did nothing. On the east side the
# client takes the hidden hp04 shortcut over the east exit, so this portal also offers Sakuno's camp (874000050),
# where The Asura Crisis goes next.
maps = [
    {"MapID": 874000050, "Portal": 2},  # Sakuno's camp, arriving at its west exit
    {"MapID": 800000000, "Portal": 0},  # Zipangu / Mushroom Shrine
]

sm.flipDialoguePlayerAsSpeaker()
text = ["Where would you like to go? #b\r\n"]
text.append(sm.selectionString("#L{i}##m{MapID}##l", maps))
pick = sm.sendNext(sm.join(text))
sm.warp(maps[pick]["MapID"], maps[pick]["Portal"])
sm.dispose()
