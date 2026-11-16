# 58790 [Mushroom Shrine Tales] Tengu's Training - end
execfile("scripts/quest/_crow_trial.py")

TENGU = 9113000
TRIAL_REWARDS = 58791


def tengu(text, first=False):
    boxSpeaker(TENGU, BOX_CLOSEABLE, 1)
    if first:
        sm.sendNext(text)
    else:
        sm.sendSay(text)


tengu("#face0#Greetings, friend.", True)
tengu("#face0#You will once more face the Trial of the Crow.")
tengu("#face0#Passing the test will allow you to begin drawing out the true power of the #bWings of Fate#k.")
tengu("#face0#In light of Takeno's plight, I may have gone a bit easy on you before... Don't count on that happening again.")
tengu("#face0#Considering the increased challenge, I suppose it would be acceptable for you to bring #bup to 6 others#k to attempt the trial.")
tengu("#face0#You can attempt the trial as many times as you wish, #bbut it may only be completed 5 times per day#k. Even I must rest at times.")
tengu("#face0#Well then, #h0#! Let's see what you've got!")
sm.completeQuest(parentID)
sm.setQuestEx(parentID, "complete", "1")
sm.setQuestEx(TRIAL_REWARDS, "RewardCount", "0")
crowTrialMenu()
sm.dispose()
