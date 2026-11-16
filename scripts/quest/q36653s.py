# [Silent Crusade] Silent Crusade's Mission
from net.swordie.ms.ext import ServerHooks

execfile("scripts/quest/_silent_crusade.py")

HP_POTION = 2000026
MP_POTION = 2000029
POTION_COUNT = 50
MISSION_EXP = 6474439
REWARD_KEY = "reward"

boxSay(BASTILLE_SAFE_HOUSE, "I heard from Starling that you've investigated the mysterious crack.")
boxYou("#bYes. When we entered the crack, a Sharenian castle, which was destroyed a long time ago, and undead monsters made of only bones appeared. Then a gatekeeper kind of monster attacked us, which was really strange. It was like...")
boxSay(BASTILLE_SAFE_HOUSE, "You mean it felt like you went back to a Sharenian of the past, right? When I heard about this from Starling, it made me think about something.")
boxYou("#bWhat was it? ")
boxSay(BASTILLE_SAFE_HOUSE, "Do you know about the Black Mage's commanders? They're evil commanders who swore allegiance to the Black Mage and threw Maple World into chaos.")
boxSay(BASTILLE_SAFE_HOUSE, "The Silent Crusade has always kept an eye on them. The Black Mage was sealed, and the commanders disappeared one by one. But when the seal was broken, they began to appear again. ")
boxYou("#bSo you're saying it was a #k#rBlack Mage commander#k#b who created the crack?")
boxSay(BASTILLE_SAFE_HOUSE, "As you might have guessed, what you see on the other side of the gate is the Sharenian of the past. However, even for a civilization of sorcery, it's impossible to create the monsters of the future.")
boxSay(BASTILLE_SAFE_HOUSE, "In other words, this is the work of an outsider who can use time magic advanced enough to recreate the long-lost city. There are only a handful of people in Maple World who can use such magic. ")
boxSay(BASTILLE_SAFE_HOUSE, "Finally, we tracked down the whereabouts of #ba magician#k who's more skilled in time magic than anyone else, and who's been in hiding for a long time. ")
boxSay(BASTILLE_SAFE_HOUSE, "That's right. The perpetrator of this incident is #bCommander Arkarium#k.")
boxYou("#bCommander Arkarium?#k ")
boxSay(BASTILLE_SAFE_HOUSE, "He was a High Priest who served Rhinne, the Goddess of Time, but he betrayed the goddess and became the Black Mage's schemer. He's sly as a snake. I don't know what he's conspiring in Leafre, but it's close to the Temple of Time. We must hasten the investigation.")
boxYou("#bBut I don't know if that place was really Sharenian of the past... The monsters that appeared there were the same as the skeletons currently in Perion. Could that mean that Arkarium's magic isn't perfect? ")
if boxAsk(BASTILLE_SAFE_HOUSE, "Yes, but we shouldn't let our guard down. #h0#, I know this is an overwhelming mission. But I hope you will do your best for the peace of Maple World."):
    boxSay(BASTILLE_SAFE_HOUSE, "Thank you. I'll call you when the time comes. Please be ready.")
    if ServerHooks.isAutomated(chr):
        sm.startQuest(parentID)
        if sm.hasQuest(parentID):
            sm.completeQuest(parentID)
        sm.dispose()
    sm.giveItem(HP_POTION, POTION_COUNT)
    sm.giveItem(MP_POTION, POTION_COUNT)
    sm.giveExp(MISSION_EXP)
    sm.setQuestEx(parentID, REWARD_KEY, "1")
    sm.completeQuestNoCheck(parentID)
sm.dispose()
