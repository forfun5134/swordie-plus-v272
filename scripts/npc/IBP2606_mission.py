# Item Burning Plus window: a stage's button while its missions are still open, and the crest-pass purchase
from net.swordie.ms.client.character.challenger import ItemBurningPlus

MAPLE_ADMINISTRATOR = 9010000
PARAM = 4
PASS_REFUSALS = {
    "NOT_STARTED": "You have not started the Item Burning Plus event.",
    "NO_PASSES": "You have used all of this week's Item Burning Plus passes.",
    "ALL_EARNED": "You have already earned this week's Challenge Crests by hunting.",
    "NO_POINTS": "You need #b1,000 Maple Points#k to buy an Item Burning Plus Pass.",
}

# only ItemBurningPlus starts this, with action; started bare it just closes
try:
    action
except NameError:
    action = None

sm.setSpeakerType(3)
sm.setParam(PARAM)
sm.setInnerOverrideSpeakerTemplateID(MAPLE_ADMINISTRATOR)
if action == "progress":
    sm.sendSayOkay("The mission is still in progress.\r\n\r\nPlease come back after completing all the missions.")
elif action == "pass":
    refusal = ItemBurningPlus.passRefusal(chr)
    if refusal is not None:
        sm.sendSayOkay(PASS_REFUSALS[refusal.name()])
    else:
        question = ("Use #b1,000 Maple Points#k to receive the #b100 Challenge Crests#k of a Weekly Hunting Mission"
                    " you missed this week?\r\n\r\n#b" + str(ItemBurningPlus.passesLeft(chr))
                    + "#k pass(es) left this week.")
        if sm.sendAskYesNo(question):
            refusal = ItemBurningPlus.buyPass(chr)
            if refusal is None:
                sm.sendSayOkay("You received #b100 Challenge Crests#k.")
            else:
                sm.sendSayOkay(PASS_REFUSALS[refusal.name()])
