# Item Burning Plus window: a stage's button while its missions are still open, and the crest-pass purchase
from net.swordie.ms.client.character.challenger import ItemBurningPlus

MAPLE_ADMINISTRATOR = 9010000
PARAM = 4
PASS = "Item Burning Plus Pass"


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
    price = ItemBurningPlus.passPrice(chr)
    crests = ItemBurningPlus.crestPerPass(chr)
    left = ItemBurningPlus.passesLeft(chr)
    if price <= 0:
        question = ("You can use the #b" + PASS + "#k for free to obtain"
                    " #b" + fmt(crests) + " Challenge Crests#k.\r\n\r\nHow many times would you like to use it?\r\n\r\n"
                    "#bAvailable Passes: " + str(left) + "#k")
    else:
        question = ("You can spend #b" + fmt(price) + " Maple Points#k to use the #b" + PASS + "#k once and obtain"
                    " #b" + fmt(crests) + " Challenge Crests#k.\r\n\r\nHow many times would you like to use it?\r\n\r\n"
                    "#bAvailable Passes: " + str(left) + "#k\r\n"
                    "#bMaple Points Owned: " + fmt(ItemBurningPlus.availableCash(chr)) + "#k")
    count = sm.sendAskNumber(question, 1, 1, left)
    if count < 1:
        return
    plural = "" if count == 1 else "es"
    if price <= 0:
        confirm = ("Use #b" + str(count) + " " + PASS + plural + "#k for free and receive #b"
                   + fmt(count * crests) + " Challenge Crests#k?")
    else:
        confirm = ("Use #b" + str(count) + " " + PASS + plural + "#k for #b" + fmt(count * price)
                   + " Maple Points#k and receive #b" + fmt(count * crests) + " Challenge Crests#k?")
    if not sm.sendAskYesNo(confirm):
        return
    refusal = ItemBurningPlus.buyPasses(chr, count)
    if refusal is None:
        sm.sendSayOkay("You received #b" + fmt(count * crests) + " Challenge Crests#k.")
    else:
        sm.sendSayOkay(refusal.message())


sm.setSpeakerType(3)
sm.setParam(PARAM)
sm.setInnerOverrideSpeakerTemplateID(MAPLE_ADMINISTRATOR)
if action == "progress":
    sm.sendSayOkay("The mission is still in progress.\r\n\r\nPlease come back after completing all the missions.")
elif action == "pass":
    buy_passes()
