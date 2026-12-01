# 64606 [Home] This House Was Built for Me (start, Amy, in your Home): lines and faces from a GMS 272.3 packet capture
# (2026-11-21, recording-04); the quest starts after her second line.
AMY = 9400920

# Dialogue exactly as GMS sends it: NPC lines are box chat with param 0x25 and the portrait NPC as the inner speaker,
# the player's lines param 0x39. The texts carry GMS's own #face# and #b codes.
def npc_line(portrait, text):
    sm.resetParam()
    sm.setBoxChat()
    sm.setParam(0x25)
    sm.setInnerOverrideSpeakerTemplateID(portrait)
    return sm.sendNext(text)

def me(text):
    sm.resetParam()
    sm.setBoxChat()
    sm.setParam(0x39)
    return sm.sendNext(text)

npc_line(AMY, "#face2#If you press the #i3801390##t3801390# button in the Home menu, you can view the blueprints that "
              "you can use.")
npc_line(AMY, "#face1#Let's build that new house with the blueprint that Kenneth gave you! ")
sm.startQuest(parentID)
sm.dispose()
