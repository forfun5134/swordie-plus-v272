# Item Burning Plus window: a stage's button while its missions are still open, and the crest-pass purchase
from net.swordie.ms.client.character.challenger import ItemBurningPlus

MAPLE_ADMINISTRATOR = 9010000
PARAM = 4
PASS = "Item Burning Plus Pass"
MAPLE_POINTS_PER_PASS = 1000
CRESTS_PER_PASS = 100


def fmt(n):
    return "{:,}".format(n)


# only ItemBurningPlus starts this, with action; started bare it just closes
try:
    action
except NameError:
    action = None


def buy_passes():
    refusal = ItemBurningPlus.passRefusal(chr)
    if refusal is not None:
        sm.sendSayOkay(refusal.message())
        return
    question = ("You can spend #b1,000 Maple Points#k to use the #bItem Burning Plus Pass#k once and obtain"
                " #b100 Challenge Crests#k.\r\n\r\nHow many times would you like to use it?\r\n\r\n"
                "#bAvailable Passes: " + str(ItemBurningPlus.passesLeft(chr)) + "#k\r\n"
                "#bMaple Points Owned: " + fmt(chr.getNX()) + "#k")
    count = sm.sendAskNumber(question, 1, 1, ItemBurningPlus.passesLeft(chr))
    if count < 1:
        return
    plural = "" if count == 1 else "es"
    confirm = ("Use #b" + str(count) + " " + PASS + plural + "#k for #b" + fmt(count * MAPLE_POINTS_PER_PASS)
               + " Maple Points#k and receive #b" + fmt(count * CRESTS_PER_PASS) + " Challenge Crests#k?")
    if not sm.sendAskYesNo(confirm):
        return
    refusal = ItemBurningPlus.buyPasses(chr, count)
    if refusal is None:
        sm.sendSayOkay("You received #b" + fmt(count * CRESTS_PER_PASS) + " Challenge Crests#k.")
    else:
        sm.sendSayOkay(refusal.message())


sm.setSpeakerType(3)
sm.setParam(PARAM)
sm.setInnerOverrideSpeakerTemplateID(MAPLE_ADMINISTRATOR)
if action == "progress":
    sm.sendSayOkay("The mission is still in progress.\r\n\r\nPlease come back after completing all the missions.")
elif action == "pass":
    buy_passes()
