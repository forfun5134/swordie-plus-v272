# Grant | Ardentmill (9031000): his quest "The Professional" (3194) opens professions; its lines come from Quest.wz.
# After it, his introduction (GMS capture); anything else goes to chat (no GMS dialogue on record).
from net.swordie.ms.client.character import Professions
from net.swordie.ms.constants import JobConstants

sm.setSpeakerID(9031000)
quest = Professions.INTRO_QUEST
if Professions.canTrain(chr):
    # GMS 272.3 (capture professions_01, 2026-11-22): after "The Professional", talking to Grant gives this
    # introduction (say pages, his portrait)
    sm.sendNext("Interested in Professions, eh? Let me give you a brief introduction.\n"
                "Our town is home to five master artisans who practice #bHerbalism, Mining, Smithing, Accessory "
                "Crafting, and Alchemy#k.")
    sm.sendSay("There are two kinds of Harvesting - Herbalism and Mining. You can learn those skills from Saffron and "
               "Cole.")
    sm.sendSay("There are three kinds of Production - Smithing, Accessory Crafting, and Alchemy. You can learn those "
               "from Gere, Intaglio, and Ally.")
    sm.sendSay("Note that you need the Mining skill to learn Smithing and Accessory Crafting, and the Herbalism skill "
               "to learn Alchemy.")
    sm.sendPrev("There's a Harvesting Farm prepared by Ardentmill for those who learned Herbalism and Mining. But don't "
                "forget that you must defeat #b1,000 enemies near your level#k to enter the Harvesting Farm. \r\n"
                "You can also check the number of defeated enemies from the Profession UI.")
elif JobConstants.isZero(chr.getJob()):
    chr.chatMessage("Zero learns professions from Dello in Zero's Temple after Chapter 4.")
elif chr.getQuestManager().canStartQuestQuietly(quest) or sm.hasQuest(quest):
    if sm.questStartDialogue(quest, 9031000):
        sm.questEndDialogue(quest, 9031000)
else:
    chr.chatMessage("Professions open at Level 100 after the second job advancement.")
sm.dispose()
