# Riena Strait : Middle of the Strait (141060000)
from net.swordie.ms.client.character.skills.temp import CharacterTemporaryStat

RIENA_SKIFF = 1930000
# Map.wz ridingField: the skiff is skill 80001298 (Riena Skiff); the client expects the mount to carry it, like any
# riding skill does (nOption vehicle, rOption skill)
RIENA_SKIFF_SKILL = 80001298
HELMSMAN_TANYA = 1510006
NORA = 1510007
SPEAKER_PARAM = 4

# quest in progress -> (who speaks, lines) when the skiff leaves the harbor
SAILING_LINES = [
    (32163, HELMSMAN_TANYA, ["This is your very first voyage, right? Well, try to keep your lunch down and aim for the horizon! The strait's tough, but she's fair. You can go any place you like, so long as it's connected to the sea.",
                             "If you're on the hunt for lumber, I'd start with them bits of Ship Wreckage right in front of you."]),
    (32167, HELMSMAN_TANYA, ["Ice Station 1 is right up north of the Glacial Observatory. It's not too far a swim, even for a guppy like you!"]),
    (32170, HELMSMAN_TANYA, ["The sounds came from out west, didn't they? Well, shall we sail a bit more to the left, matey?"]),
    (32171, NORA, ["Jeepers, thanks for the assist! Are you on your way back to the Glacial Observatory?"]),
    (32173, HELMSMAN_TANYA, ["Keep on going, you'll run into Ice Station 2 right quick."]),
    (32176, NORA, ["Environmental pollution is a serious problem... Do you really think the witch is behind all of this? Jilly jiminies, that's no goo! We'd better get back to the Glacial Observatory."]),
    (32177, HELMSMAN_TANYA, ["Ready to face off against that Frostwitch Barbara, are ya? Head east and look for her in the deep end!"]),
    (32179, NORA, ["I think these fishes are ready to be caught! Let's go #bsomewhere with a ton of fish#k and use #i2431796##t2431796#."]),
    (32180, HELMSMAN_TANYA, ["That witch isn't causin' trouble? Guess we'd better tell old Putan then. He's gonna be one cross birdy."]),
    (32182, HELMSMAN_TANYA, ["Ice Station 3 is located on the north end of the strait."]),
    (32186, NORA, ["To the observatory!"]),
    (32187, HELMSMAN_TANYA, ["You must be heading toward the Glacier Cutter Base. It'll take a nor'easter to get there."]),
    (32191, HELMSMAN_TANYA, ["To the observatory!"]),
]

if sm.hasCTS(CharacterTemporaryStat.RideVehicle) and sm.getnOptionByCTS(CharacterTemporaryStat.RideVehicle) != RIENA_SKIFF:
    sm.removeCTS(CharacterTemporaryStat.RideVehicle)
sm.rideVehicle(RIENA_SKIFF, RIENA_SKIFF_SKILL)

for quest, speaker, lines in SAILING_LINES:
    if sm.hasQuest(quest):
        sm.setSpeakerType(3)
        sm.setParam(SPEAKER_PARAM)
        sm.setInnerOverrideSpeakerTemplateID(speaker)
        sm.sendNext(lines[0])
        for line in lines[1:]:
            sm.sendSay(line)
        break
