# 64610 [Home] A Caretaker's Duties (start, the caretaker): GMS 272.3 packet captures (2026-11-21, recording-04 with
# Alvin, recording-05 with Amy): the caretaker's lines, the support tip picture, the Housewarming Gift (2630702) from
# the residents, the hand-in and [myHome] mirandaShop dummy (500816) started after it. Alvin is the caretaker when GMS's
# 64609 is done (q64608s), Amy when 64608 is (q64609s). Ends the [Home] tutorial: the Home menu then has Build,
# Furnishing Storage, Place Furnishings, invite, management and config, as GMS sends it.
from net.swordie.ms.client.character.home import Home
ALVIN = 9400921
AMY = 9400920
GIFT = 2630702
MIRANDA_SHOP_DUMMY = 500816
ALVIN_CHOSEN = 64609  # GMS completes 64609 when Alvin takes the job
TIP = "Effect/DirectionWz2.img/effect/myHomeTuto/6"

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

if not sm.canHold(GIFT, 1):
    sm.chat("Make room in your Use inventory first.")
else:
    if sm.hasQuestCompleted(ALVIN_CHOSEN):
        alvin("#face1##h0#! I've been thinking about how I can help you out as a caretaker. ")
        sm.onLayer(900, "1", 0, -80, 12, TIP, 4, False, -1, False)
        alvin("#face1#I've been practicing a small buff to grant you, #h0#! It's nothing special, but it's a token of "
              "my appreciation that might actually help you, so don't forget to pick it up every day! ")
        alvin("#face1#I'm still learning, but we'll be doing this for a while together, right? ")
        sm.offLayer(300, "1", False)
        alvin("#face2#I'll be here whenever you need, so let me know if you have any questions.")
        alvin("#face1#Right, this is a gift from the residents of Querencia. We're late with it, I know. But thank you "
              "for being our neighbor, #h0#.")
    else:
        npc_line(AMY, "#face2##h0#! We need to talk! I feel bad if I don't do anything caretaker-y. So I've been "
                      "thinking a bit-- please, hold your applause...")
        sm.onLayer(900, "1", 0, -80, 12, TIP, 4, False, -1, False)
        npc_line(AMY, "#face1#Tada! I've been practicing buffs to help you out, #h0#. Don't tell anyone, but I think "
                      "I've got a talent for this! ")
        npc_line(AMY, "#face2#At this rate, I think I'll be able to become a great magician any day now. So! That "
                      "means you need to help me practice every day, haha!")
        sm.offLayer(300, "1", False)
        npc_line(AMY, "#face1#I'll be here any time you need me, so don't be shy!")
        npc_line(AMY, "#face2#Right! I almost forgot. This is a gift from Kenneth, Miranda, Ethan, me, and my brother "
                      "Alvin! Welcome to the neighborhood, #h0#!")
    sm.giveItem(GIFT, 1)
    sm.completeQuestNoRewards(parentID)
    sm.startQuestNoCheck(MIRANDA_SHOP_DUMMY)
    sm.showQuestCompleteEffect()
    Home.refreshMenu(sm.getChr())
sm.dispose()
