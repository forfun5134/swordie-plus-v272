# Trainer's Command (5747): Bartos takes the Pet Snack and teaches Follow the Lead
from net.swordie.ms.life.pet import FollowTheLead
BARTOS = 1012006
PET_SNACK = 5460000

sm.setSpeakerID(BARTOS)
skill = FollowTheLead.skillOf(chr)
if not sm.hasItem(PET_SNACK):
    sm.sendSayOkay("You won't find #bPet Snacks#k at a regular store... but you can find it at a big store, where you can buy a huge variety of items. Find it and return to me!")
    sm.dispose()
if skill == 0:
    sm.sendSayOkay("I'm afraid my method won't work for you.")
    sm.dispose()
if not sm.completeQuest(parentID):
    sm.dispose()
sm.consumeItem(PET_SNACK)
sm.giveSkill(skill)
sm.sendSayOkay("Now you know my secret method. You can take #bthree pets#k out at once!")
sm.dispose()
