# 38822 [Heliseum] Restoring the Blue Dragon Cannon - start (Eurenth), hands over Eurenth's Crumply Note (4037223), the repair plans taken to Edea
ITEM = 4037223
EURENTH = 3001002

sm.setSpeakerType(4)
sm.setSpeakerID(EURENTH)
if not sm.sendAskAccept2("All right. I'll show you how to restore the Blue Dragon Cannon. #bI was going to hold onto these instructions until the stupid Nova council begged for it#k, but... a promise is a promise. They're all yours.\r\n\r\n#e#r* If you accept, you will move to the relevant field.#k"):
    sm.dispose()
sm.sendNext("Take it to #bEdea#k at #bReclamation HQ#k! Hurry!")
sm.sendSay("I should have known Edea sent you. #bShe was my student a long time ago#k But who else knows that I know how to restore the Blue Dragon Cannon?")
sm.startQuest(parentID)
if not sm.hasItem(ITEM) and sm.canHold(ITEM, 1):
    sm.giveItem(ITEM)
sm.dispose()
