# Mushroom Castle Banquet Hall (106031000) after [Mushroom Castle] Return of the Prime Minister (30056): the disguised Prime Minister
# takes the stage as the 100th contestant and shows himself.
MUSHKING = 1302000
HEAD_SERVANT = 1302108
PRIME_MINISTER = 1302004
DOMESTIC_SECRETARY = 1302105
FOREIGN_SECRETARY = 1302106
FINANCE_SECRETARY = 1302107
GUARD_CAPTAIN = 1302101
KING = 1302100
CURTAINS = 1302111
MUSHKING_CONTEST = 30080

execfile("scripts/field/_mushroom_scene.py")

sm.lockInGameUI(True, True)
sm.hideUser(False)
sm.removeAdditionalEffect()
sm.spawnNpc(CURTAINS, 137, 257)
sm.spawnNpc(GUARD_CAPTAIN, 374, 190)
sm.spawnNpc(DOMESTIC_SECRETARY, -12, 380)
sm.spawnNpc(FOREIGN_SECRETARY, 541, 380)
sm.spawnNpc(FINANCE_SECRETARY, -238, 380)
for npc in (CURTAINS, GUARD_CAPTAIN, DOMESTIC_SECRETARY, FOREIGN_SECRETARY, FINANCE_SECRETARY):
    sm.showNpcSpecialActionByTemplateId(npc, "summon", 0)
sm.sendDelay(500)
sm.setSpeakerType(3)
sm.setParam(57)
sm.setColor(1)
sm.sendNext("I swear, he IS the Prime Minister!")
say(MUSHKING, "Ha ha ha, you're just mistaken. The next contestant is up.")
sm.sendDelay(2000)
balloon("You are all being ridiculous! He looks the same, except for that mole on his face!", idx=0, link=1)
say(HEAD_SERVANT, "Wow it's our 100th contestant. I only knelt to gain more momentum! This mystery man who hasn't even revealed his name, is faster than anyone else, please show yourself!")
sm.spawnNpc(DISGUISED_MINISTER, 138, 242)
sm.showNpcSpecialActionByTemplateId(DISGUISED_MINISTER, "summon", 0)
sm.sendDelay(500)
sm.showNpcSpecialActionByTemplateId(CURTAINS, "open", 0)
sm.playSound("flowervioleta/curtaind", 100)
sm.sendDelay(1000)
sm.setQRValue(MUSHKING_CONTEST, "")
sm.sendDelay(1000)
question("Why did the cookie go to the hospital?")
question("I'll give you all 5 seconds!")
sm.sendDelay(2000)
balloon("Please don't...", align=1)
question("Because he felt crummy! ")
sm.sendDelay(3000)
sm.sendDelay(3000)
balloon("......", align=1)
for npc in (KING, GUARD_CAPTAIN, DOMESTIC_SECRETARY, FOREIGN_SECRETARY, FINANCE_SECRETARY, HEAD_SERVANT):
    balloon("......", npc, idx=1 if npc == GUARD_CAPTAIN else 0, align=1)
question("Quick, another question! What happens when an almond dies?")
question("Diamond! ")
question("What kind of medicine does a chick eat?")
sm.sendDelay(2000)
balloon("Get him out of my sight.", KING)
sm.sendDelay(2000)
balloon("Hmph, if you must make it harder...", DISGUISED_MINISTER, y=-20)
sm.sendDelay(2000)
balloon("I'm actually...", DISGUISED_MINISTER, align=1, y=-20)
sm.zoomCamera(500, 3000, 0, 139, 260)
sm.playSound("flowervioleta/appeard", 100)
sm.sendDelay(3000)
balloon("The Prime Minister!", DISGUISED_MINISTER, normal=False, align=1, y=-10)
sm.zoomCamera(1000, 1000, 1000, 140, 222)
sm.sendDelay(1500)
sm.playSound("flowervioleta/suprised", 100)
sm.sendDelay(1000)
balloon("A-are you really the Prime Minister?!", DOMESTIC_SECRETARY)
sm.sendDelay(1000)
balloon("His flawless disguise has fooled us all!", FOREIGN_SECRETARY)
sm.sendDelay(1000)
balloon("He must have planned it perfectly!", FINANCE_SECRETARY)
sm.sendDelay(1000)
balloon("I can't believe it! That's really the Prime Minister?!", GUARD_CAPTAIN, idx=1)
sm.sendDelay(2000)
balloon("His disguise tricked us again!", KING)
sm.sendDelay(2000)
balloon("......", align=1)
say(PRIME_MINISTER, "I have returned for my revenge... And with an army of vikings who sail the skies!")
say(PRIME_MINISTER, "Oh, I'm sorry. You just fixed the castle up, right? The vikings will attack the weaker door in the rear, then. Muahaha, it all begins again! I will finally have the Mushroom Kingdom in my grasp!")
sm.lockInGameUI(False, True)
sm.warp(106030000)
