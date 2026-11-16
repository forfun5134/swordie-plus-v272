# Helmsman Tanya anchors the Riena Skiff: the caller sets DESTINATION, DESTINATION_PORTAL, ANCHOR_QUESTION and INSTANCE
from net.swordie.ms.client.character.skills.temp import CharacterTemporaryStat

HELMSMAN_TANYA = 1510006
RIENA_SKIFF = 1930000
TANYA_SPEAKS = 5
PLAYER_THOUGHT = 17

ANCHOR_REPLIES = [
    [(TANYA_SPEAKS, HELMSMAN_TANYA, "I think I'll anchor up and grab me a bit of hot soup.")],
    [(TANYA_SPEAKS, HELMSMAN_TANYA, "I'm ready, rain or shine!")],
    [(TANYA_SPEAKS, HELMSMAN_TANYA, "As ya like, cap'n!")],
    [(TANYA_SPEAKS, HELMSMAN_TANYA, "You probably oughta tip me, don't ya think?")],
    [(TANYA_SPEAKS, HELMSMAN_TANYA, "I'm going to anchor up! You're lookin' a little green there! Hahaha!")],
    [(TANYA_SPEAKS, HELMSMAN_TANYA, "I'll rest on the boat. I always prefer the swell o' the sea to the rocks and grass.")],
    [(TANYA_SPEAKS, HELMSMAN_TANYA, "Hurry up and finish what you're doin'! Meter's tickin'!"),
     (PLAYER_THOUGHT, 0, "......?"),
     (TANYA_SPEAKS, HELMSMAN_TANYA, "Hahaha, I was just joshin', little tuna! The ship will come to anchor now.")],
    [(TANYA_SPEAKS, HELMSMAN_TANYA, "Thank you. That'll be #b5 million mesos#k."),
     (PLAYER_THOUGHT, 0, "......"),
     (TANYA_SPEAKS, HELMSMAN_TANYA, "I was just yankin' yer chain! Don't get serious, please. Let's get out on that sea!!")],
]

sm.setSpeakerType(3)
sm.setParam(4)
sm.setColor(0)
sm.setInnerOverrideSpeakerTemplateID(HELMSMAN_TANYA)
if not sm.sendAskYesNo(ANCHOR_QUESTION):
    sm.dispose()
for param, speaker, text in ANCHOR_REPLIES[sm.getRandomIntBelow(len(ANCHOR_REPLIES))]:
    sm.setParam(param)
    sm.setInnerOverrideSpeakerTemplateID(speaker)
    sm.sendSay(text)
if sm.getnOptionByCTS(CharacterTemporaryStat.RideVehicle) == RIENA_SKIFF:
    sm.removeCTS(CharacterTemporaryStat.RideVehicle)
if INSTANCE:
    sm.warpInstanceIn(DESTINATION, DESTINATION_PORTAL)
else:
    sm.warp(DESTINATION, DESTINATION_PORTAL)
sm.dispose()
