# Red Snail Pet Box (2634281)
MAPLE_ADMINISTRATOR = 9010000
RED_SNAIL = 5002336

sm.setSpeakerType(3)
sm.setParam(4)
sm.setInnerOverrideSpeakerTemplateID(MAPLE_ADMINISTRATOR)
if sm.sendAskYesNo("The Snail pet can be used for #r#e30 days#n#k.\r\nThis pet #r#ecan't#n#k be extended.\r\n\r\nDo you want to claim the Snail pet now?"):
    if sm.canHold(RED_SNAIL):
        sm.consumeItem()
        sm.giveItem(RED_SNAIL)
sm.dispose()
