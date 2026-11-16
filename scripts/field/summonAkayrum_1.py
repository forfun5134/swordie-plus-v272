# 272010200 Dark Temple of Time: Black Mage's Main Corridor. [Arkarium] Root of the Conspiracy (31178): Arkarium's
# clone (8860001) is about to remove the Black Mage's seal.
if sm.hasQuest(31178) and not sm.isComplete(31178) and chr.getInstance() is not None and not sm.hasMobsInField(272010200, 8860001):
    execfile("scripts/quest/_silent_crusade.py")
    boxYou("(Arkarium is trying to get his hands on the seal. I have to hurry up and stop him!) ", 0x11)
    boxYou("#bHey, #p2144019#! I won't let you get away with this!", 0x11)
    boxSay(ARKARIUM, "Oh, what an unwelcome guest you are. I was gonna finish this before Goddess Rhinne could get to that four-eyed geek... And this doesn't help, to say the least.", 5)
    boxYou("#bArkarium! What are you up to? Weren't you trying to eliminate the heroes?", 0x11)
    boxSay(ARKARIUM, "I was almost there... How annoying you are. You're just like #rthat fool#k who betrayed the Great One!", 5)
    boxSay(ARKARIUM, "Well, you'll be gone soon, so I guess there's no harm in telling you. It's true, I was going to eliminate the heroes who threaten the Great One, but I'm more interested in that #rtraitor#k.", 5)
    boxSay(ARKARIUM, "I tried to catch the #rDemon#k, but he wasn't anywhere in this timeline. So I decided to take the remaining power of Rhinne and go further into the past.", 5)
    boxSay(ARKARIUM, "If I eliminated the Demon, the Great One's barrier would be preserved, and it'd be easier to finish off the already exhausted heroes.", 5)
    boxSay(ARKARIUM, "Agh! No interruptions! My spell was nearly complete!", 5)
    boxSay(ARKARIUM, "I can't believe you had the nerve to disturb my work! You will spend the rest of eternity rotting here!", 5)
    pos = chr.getPosition()
    sm.spawnMob(8860001, pos.getX() + 350, pos.getY(), False)
    sm.chat("Eliminate Arkarium before he removes the Black Mage's seal!")
