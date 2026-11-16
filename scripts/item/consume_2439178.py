# Mysterious Cryptic Chest
MAPLE_ADMINISTRATOR = 9010000
SNAIL = 5002179

sm.setSpeakerType(3)
sm.setParam(4)
sm.setInnerOverrideSpeakerTemplateID(MAPLE_ADMINISTRATOR)
if sm.sendAskYesNo("The Snail pet can be used for #r#e30 days#n#k.\r\nThis pet #r#ecan't#n#k be extended.\r\n\r\nDo you want to claim the Snail pet now?"):
    if sm.canHold(SNAIL):
        sm.consumeItem(parentID)
        sm.givePet(SNAIL)
        sm.sendSayOkay("I've given you the gift.\r\nThe Snail pet can be used for #r#e30 days#n#k.\r\nThis pet #r#ecan't#n#k be extended.")
    else:
        sm.sendSayOkay("You don't have enough space in your Cash inventory to receive the reward.")
