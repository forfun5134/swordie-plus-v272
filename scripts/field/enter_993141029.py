# Cernium: Palace Main Hall (993141029): Carlisle and Edea explain the Sacred Symbol, ending [Sacred Power] A Divine Power (1484)
execfile("scripts/quest/_dialogue.py")
from net.swordie.ms.client.character import CerniumStoryModule

CARLISLE = 3004433
EDEA = 3004431
YOU = 0
CERNIUM_SQUARE = 410000500
A_DIVINE_POWER = 1484


def scene(lines, opening, goddessBox, youBox):
    first = opening
    for who, text in lines:
        if who == YOU:
            setSpeaker(SPEAKER_BOX, 0, youBox, 1)
        else:
            boxSpeaker(who, goddessBox, 1)
        if first:
            sm.sendNext(text)
            first = False
        else:
            sm.sendSay(text)


def memoryScene():
    sm.removeAdditionalEffect()
    sm.lockInGameUI(True, False)
    sm.changeBGM("Bgm53/TheHolyLand", 0, 0)
    sm.blind(True, 255, 0, 0, 0, 0)
    sm.zoomCamera(0, 2300, 0, 0, 0)
    sm.sendDelay(300)
    sm.forcedFlip(False)
    sm.zoomCamera(10000, 1200, 10000, 0, 200)
    sm.blind(True, 255, 0, 0, 0, 0)
    sm.sendDelay(1200)
    sm.blind(False, 0, 0, 0, 0, 1000)
    sm.sendDelay(1400)
    sm.sendDelay(2000)
    sm.zoomCamera(0, 1200, 0, 0, 150)
    sm.sendDelay(1500)
    scene([
        (CARLISLE, "#face0#Edea works fast. We'd be nowhere near understanding the barrier without her."),
        (EDEA, "#face0#Well, I have a distinct advantage. The Alliance collected a fair amount of information on Transcendents from the last battle. "),
        (EDEA, "#face0#I believe I mentioned earlier that a Transcendent's power was used to create the barrier.  "),
        (EDEA, "#face0#As for its effects, it appears to weaken the #rlife force#k of anyone within its range.\r\nThat explains the weakness we felt in battle. "),
        (EDEA, "#face0#I only know of one person with the ability to create it...#rGerand Darmoor#k."),
        (YOU, "That's not good."),
        (EDEA, "#face0#No. But luckily, it still seems to have little to no effect on most people. "),
        (EDEA, "#face0#There appears to be a threshold--only those with energy above it suffer from it."),
        (EDEA, "#face0#And the higher the energy, the more intensely it's felt. That's why you felt it most of all, #h0#."),
        (CARLISLE, "#face0#But...why? What's the point in aiming it at certain people?"),
        (EDEA, "#face0#Well... At this grand a scale, even a Transcendent would be reaching the limits of their power."),
        (EDEA, "#face0#So the restriction may simply be a practical one. Otherwise..."),
        (EDEA, "#face0#...perhaps he views those below the threshhold as... Simply not worth his time."),
        (YOU, "..."),
        (EDEA, "#face0#It would not be wise to make too many assumptions about his motives, but it does seem to be an effort to bring Grandis under his control."),
        (EDEA, "#face0#Don't fret, though. We've already found a way to counter it."),
    ], True, BOX, BOX_FLIP)
    sm.zoomCamera(2000, 1000, 2000, 0, 0)
    sm.sendDelay(500)
    sm.playSound("Sound/SoundEff.img/ArcaneRiver/fall2d", 100)
    sm.sendDelay(1500)
    sm.playSound("Sound/SoundEff.img/Lara/belld", 100)
    sm.sendDelay(200)
    sm.sendDelay(200)
    sm.sendDelay(200)
    sm.sendDelay(200)
    sm.sendDelay(200)
    sm.sendDelay(200)
    sm.sendDelay(1000)
    scene([
        (EDEA, "#face0#I believe the solution lies in the Arcane Symbols. We'll need to engrave you with a new one."),
        (EDEA, "#face0#If they can protect us from surging Erda, certainly we can design one to protect us from Gerand Darmoor's interference."),
        (YOU, "Where would we get the power for that?"),
        (EDEA, "#face0#Just like with the others, we will use refined Erda. "),
    ], True, BOX, BOX_FLIP)
    sm.sendDelay(800)
    sm.zoomCamera(0, 1200, 0, 0, 150)
    sm.sendDelay(1500)
    scene([
        (EDEA, "#face0#Not that it will be simple. Things are quite different here than they were in the Arcane River. Capturing Erda to turn into a symbol will be the true challenge."),
        (EDEA, "#face0#While searching for a solution, I came across something interesting."),
        (EDEA, "#face0#TThis land's natural Erda is #rat odds#k with the barrier. "),
        (EDEA, "#face0#The Erda seeks to maintain a natural balance, and the barrier disrupts it. So it seems that where they meet, they clash."),
        (EDEA, "#face0#This conflict seems to strengthen the Erda, giving it a power beyond what it naturally posesses."),
        (EDEA, "#face0#This could make it more difficult to use, but with your experience using the power of Erda, I believe you will be able to harness it."),
        (CARLISLE, "#face0#We've decided to call it #bSacred Power#k. "),
        (YOU, "Sounds promising."),
        (EDEA, "#face0#It is, but capturing the Erda remains difficult. So far, we only have enough to form a single symbol."),
    ], True, BOX, BOX_FLIP)
    sm.sendDelay(800)
    sm.playSound("Sound/SoundEff.img/6thSkillStory/createPortalP", 100)
    sm.sendDelay(1200)
    scene([
        (EDEA, "#face0#Here it is--the Sacred Symbol. The Sacred Power it contains will be essential in the battles to come."),
        (EDEA, "#face0#To overcome Darmoor's interference and bring our full power to bear, we'll need to strengthen it as much as we can."),
        (CARLISLE, "#face0#Hah, it seems we have a long road ahead. But... I believe in you, and in us. I'll do anything I can to support you."),
        (EDEA, "#face0#This new fight is only just beginning. I hope we can count on your support."),
    ], True, BOX, BOX_THOUGHT)
    sm.blind(True, 255, 0, 0, 0, 500)
    sm.sendDelay(500)
    sm.sendDelay(500)
    sm.lockInGameUI(False, True)
    sm.completeQuestNoCheck(A_DIVINE_POWER)
    CerniumStoryModule.giveSymbol(chr)
    sm.warp(CERNIUM_SQUARE, 0)


if sm.hasQuest(A_DIVINE_POWER):
    memoryScene()
else:
    sm.warp(CERNIUM_SQUARE, 0)
sm.dispose()
