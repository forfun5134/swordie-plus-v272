# Construction Site (871000100) onUserEnter (map_871000100): GMS plays the construction sound, and during [Home] This
# House Was Built for Me (64606) sets the quest's chk=1 and item=0, then Amy and Alvin talk you through the wait and
# Alvin asks how you'll decorate; the quest is handed in at the end of that talk. From a GMS 272.3 packet capture
# (2026-11-21, recording-04). The timer and the trip home are Home.setConstructionInfo's.
ALVIN = 9400921
AMY = 9400920
BUILT_FOR_ME = 64606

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


def decorate():
    """Alvin's question about the new house's style (GMS 272.3 packet capture 2026-11-21, recording-04). The answer
    is kept in the quest's record as item=1/2/3 (GMS wrote item=1 for "warm and cozy"); A Caretaker's gift depends on
    it. "Antique" from a second capture (recording-05, item=2); "eco-friendly" from GMS footage (2026-11-21, faces
    matched to the captured portraits)."""
    answer = npc_line(ALVIN, "#face1#Anyway, how do you want to decorate your new home?\r\n#b#L0# I'm thinking about "
                             "making this one warm and cozy.#l\r\n#L1# I'm thinking a sort of antique style this "
                             "time.#l\r\n#L2# I think I want to go eco-friendly for this house. #l")
    if answer not in (0, 1, 2):
        answer = 0
    if answer == 0:
        npc_line(ALVIN, "#face2#Ahh, a cozy home! Just imagining it makes me all warm and fuzzy inside. ")
        npc_line(ALVIN, "#face1#Let's try a cute orange mushroom doll in a home filled with hardwood and warm fabric "
                        "furniture! ")
        npc_line(AMY, "#face1#I like that plan! Ooh, and how about a kitchen that smells like freshly-cooked rice? ")
        sm.setQRValue(BUILT_FOR_ME, "item", str(answer + 1))
        npc_line(ALVIN, "#face2#I like where your head's at, Amy! ")
    elif answer == 2:
        npc_line(ALVIN, "#face2#Eco-friendly living! The thought nearly brings a tear to my eye.")
        npc_line(ALVIN, "#face1#Let's make a wide window for the wind to blow in, and install a comfortable hammock! "
                        "Surrounding it with green plants will give it a really lush feel.")
        npc_line(AMY, "#face1#We can go wild in the bathroom, too! Picture this: a stand made of aquarium coral and a "
                      "bathtub decorated with vines!")
        sm.setQRValue(BUILT_FOR_ME, "item", str(answer + 1))
        npc_line(ALVIN, "#face2#I like where your head's at, Amy! ")
    else:
        npc_line(ALVIN, "#face2#Antique style! Wow, that's going to look so good... ")
        npc_line(ALVIN, "#face1#Let's do up the living room with carved antique furniture, luxurious marble, and warm "
                        "leather accessories! ")
        npc_line(AMY, "#face1#I like it! And, we can add a study that's got that great papery smell like a library "
                      "has! ")
        sm.setQRValue(BUILT_FOR_ME, "item", str(answer + 1))
        npc_line(ALVIN, "#face2#I like where your head's at, Amy! ")
    me("#bJust thinking about it makes me excited. ")
    npc_line(ALVIN, "#face1#It won't be much longer now. Oh, and your furnishings from the old house will all be moved "
                    "to furnishing storage, so don't be startled.")
    sm.completeQuestNoRewards(BUILT_FOR_ME)
    sm.showQuestCompleteEffect()

from net.swordie.ms.client.character.home import Home
Home.onConstructionSiteEnter(chr)  # leaving and coming back changes the pop-ups (Home.setConstructionInfo)
sm.playSound("Sound/PL_Sound.img/myHome/construction", 100)
if sm.hasQuest(BUILT_FOR_ME) and sm.getQRValue(BUILT_FOR_ME, "chk") != "1":
    sm.setQRValue(BUILT_FOR_ME, "chk", "1")
    sm.setQRValue(BUILT_FOR_ME, "item", "0")
    npc_line(AMY, "#face3#What?! Wh...where's the house?! ")
    npc_line(ALVIN, "#face1#Calm down, Amy. We're building a new house, so don't worry. ")
    me("#bNew house... ")
    npc_line(AMY, "#face3#Oh, right! Geez, that scared me! ")
    npc_line(ALVIN, "#face1##h0#, it takes about a minute to build a new house. You can hang out here, or head to the "
                    "square to kill some time. Sorry for the delay...these old-fashioned construction methods are so "
                    "slow! ")
    decorate()
sm.dispose()
