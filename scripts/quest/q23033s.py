# 23033 - Battle Mage 3rd job advancement: Destroying the Energy Conducting Device (start). modernms local addition.
# The quest had no start script, so nothing gave the Black Wings Hat that the Power Plant Security portal
# (scripts/portal/ThirdJobResi.py) checks for before letting you into the power plant.

BLACK_WINGS_HAT = 1003134

sm.setSpeakerID(2151001)  # Brighton
sm.sendNext("The Black Wings get their power from an #bEnergy Conducting Device#k hidden in the Verne Mine power plant. "
            "Destroy it, and you'll prove you're ready for the next step.")
if sm.sendAskYesNo("The guards only let their own people in, so you'll need to look the part. "
                   "Wear this #b#t1003134##k and head into #bPower Plant Security#k in Verne Mine. Will you go?"):
    if not sm.hasItem(BLACK_WINGS_HAT) and not sm.isEquipped(BLACK_WINGS_HAT):
        if not sm.canHold(BLACK_WINGS_HAT):
            sm.sendSayOkay("Make room in your Equip inventory first, so I can give you the disguise.")
        else:
            sm.giveItem(BLACK_WINGS_HAT)
            sm.startQuest(parentID)
            sm.sendSayOkay("Here's your #b#t1003134##k. Put it on before you go through the portal into the power plant.")
    else:
        sm.startQuest(parentID)
        sm.sendSayOkay("You already have a #b#t1003134##k. Wear it, and go through the portal in #bPower Plant Security#k.")
