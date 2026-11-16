# Lethe's Mansion, Parlor Room: the portal to Maple World. Haezel sees Lethe off to the hill north of Henesys while
# [Lethe] To Maple World is open; later it leads back to the map the character came from.
execfile("scripts/quest/_lethe_story.py")
MANSION = (301080000, 301080001, 301080002)
HILL_NORTH_OF_HENESYS = 100010000
TO_MAPLE_WORLD = 37215
if sm.hasQuest(TO_MAPLE_WORLD):
    sm.setSpeakerType(SPEAKER_THOUGHT)
    sm.setParam(BOX_CLOSEABLE)
    sm.setColor(1)
    sm.setInnerOverrideSpeakerTemplateID(HAEZEL)
    if sm.sendAskYesNo("#face0#Safe travels, Dominus! I'll be here if you need me!"):
        sm.warp(HILL_NORTH_OF_HENESYS)
else:
    back = chr.getPreviousFieldID()
    sm.warp(HENESYS if back in MANSION or back <= 0 else back)
