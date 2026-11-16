# A damage skin coupon: SKIN (the skin's item) replaces the active one, once; SKIN_NAME names it in the chat line.

sm.setSpeakerID(9010000)
sm.flipDialogue()
response = sm.sendAskYesNo("Would you like to replace the #v"+str(sm.getActivatedDamageSkin())+"# #b#t"+str(sm.getActivatedDamageSkin())+"##k\r\nthat is currently active with the new #v" + str(SKIN) + "# #b#t" + str(SKIN) + "##k?")
if response:
    if sm.hasDamageSkin(SKIN):
        sm.sendSayOkay("You already have this damage skin. Please try another.")
        #sm.dispose()
    else:
        sm.addDamageSkin(SKIN)
        sm.chat("The " + SKIN_NAME + " has been added to your account's damage skin collection.")
