execfile("scripts/quest/_lethe_story.py")

BOWMAN_SCHOOL = 100000201

OUT = {993299730: HENESYS, 993299740: BOWMAN_SCHOOL, 993299750: ORBIS, 993299760: ORBIS, 993299770: ORBIS, 993299780: ORBIS, 993299790: LEAFRE}
sm.setSpeakerType(SPEAKER_THOUGHT)
sm.setParam(BOX_CLOSEABLE)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(lethe())
if sm.sendAskYesNo("#face0#Should I forfeit this fight?"):
    out = OUT.get(chr.getFieldID())
    if out is not None:
        sm.warpInstanceOut(out, 0)
