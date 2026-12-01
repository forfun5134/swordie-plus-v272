# 64597 [Home] Housewarming Party Prep (start, Alvin): the table and Miranda's shop. Lines and faces from a GMS 272.3
# packet capture (2026-11-21, recording-03); the quest starts after "Got it!".
ALVIN = 9400921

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

def alvin(text):
    return npc_line(ALVIN, text)

alvin("#face1##h0#! It occurs to me that there should be a table around here. It would be nice to have something to "
      "fill this space up! ")
me("#bYou're not wrong. Where can I find such a thing? ")
alvin("#face0#You can purchase interior accessories from Miranda's shop in the square. ")
alvin("#face0#You'll have to go to a workshop in another town to buy furniture, but since we don't have much time right "
      "now, maybe we can just ask Ethan. ")
alvin("#face1#I'll talk to Ethan, so why don't you head to Miranda's place with Amy to buy some furnishings? ")
me("#bGot it!")
sm.startQuest(parentID)
sm.dispose()
