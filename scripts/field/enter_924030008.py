# Hidden Street: Battle-Scarred Heart of the Colossus (924030008), after Tarantulus falls in [Stone Colossus] Colossal
# Clean Up 7. GMS 272.3 capture Stone-Colossus-04 (2026-11-24): records 31351 "boss=1" (Npc.wz condition2: Guwaru and
# Valerie now show in Inside the Stone Colossus 3) and 31358 "off", Guwaru's scene, then Inside the Stone Colossus 3
# (240093200), where Clean Up 7 is handed in to Guwaru.
# Not done here: GMS shows Guwaru and Valerie in the scene (local NPCs with "summon" and the heart's special2/special3
# actions), their own emotion effects, and the map tag quest_31351; one client effect (direction event 28) isn't known.
GUWARU = 2210021
VALERIE = 2210015
INSIDE_3 = 240093200


def guwaru():
    sm.setParam(45)
    sm.setInnerOverrideSpeakerTemplateID(GUWARU)


def valerie():
    sm.setParam(37)
    sm.setInnerOverrideSpeakerTemplateID(VALERIE)


def me():
    sm.setParam(57)


sm.setQRValue(31351, "boss", "1")
sm.setQRValue(31358, "off", False)
sm.lockInGameUI(True, False)
sm.blind(1, 255, 0, 0, 0, 0)
sm.zoomCamera(0, 1000, 0, 50, 50)
sm.forcedFlip(True)
sm.sendDelay(1000)
sm.blind(0, 0, 0, 0, 0, 800)
sm.sendDelay(1000)
sm.setSpeakerType(3)
sm.setColor(1)
guwaru()
sm.sendNext("You...")
sm.sendSay("You don't look like you're here to hurt Colossus.")
valerie()
sm.sendSay("What are you doing here?")
guwaru()
sm.sendSay("Yes. I am he who is called Guwaru. ")
sm.showEffect("Effect/OnUserEff.img/emotion/oh", 0, 0, 0, 0, 0, True, 0)
sm.sendDelay(1000)
valerie()
sm.sendNext("You're missing your title there, Commander Guwaru.")
sm.sendSay("I heard you disappeared, but to think we'd find you here!")
sm.sendSay("Are you the one who contaminated Colossus?!")
guwaru()
sm.sendSay("Calm yourself, and trust your eyes if not my words. I was protecting the Stone Colossus's heart from those "
           "beasts.")
valerie()
sm.sendSay("Well... I guess it did look that way...")
sm.sendSay("What's going on, then? You're one of Black Mage's Commanders! Or have you betrayed your master?")
guwaru()
sm.sendSay("Betrayal...? Tell me, can a forced allegiance ever be betrayed? #bI never followed the Black Mage out of my "
           "free will#k.")
sm.showEffect("Effect/OnUserEff.img/emotion/what", 0, 0, 0, 0, 0, True, 0)
sm.sendDelay(1000)
me()
sm.sendNext("What are you talking about?")
guwaru()
sm.sendSay("Tell me--how do you know of me? As some manner of #rcorrupted great spirit#k?")
valerie()
sm.sendSay("Yes. You're the great spirit who became the Black Mage's minion... You summoned corrupted spirits to wreck "
           "chaos on the world, but disappeared after the Black Mage was sealed... That's how we know of you. ")
guwaru()
sm.sendSay("I see... Your understanding is... not incorrect. I was once a minion of the Black Mage, but such a fate is not "
           "the one I would have chosen. ")
sm.sendSay("I am a spirit born of nature. One powerful enough to be considered a great spirit. However, even my strength "
           "could not overcome the influence of a Transcendent. ")
sm.sendSay("When beings as powerful as the Transcendents change their nature, the world changes with them. As do I. When "
           "the Transcendent of Time and the Transcendent of Life lost their power, the influence of the Black Mage, the "
           "corrupted Transcendent of Light, kept growing.")
sm.sendSay("I could not resist. The Transcendents are the balance of Maple World. With the balance broken, I was affected "
           "more than anyone else. #rMy mind was slowly swallowed by darkness#k.")
sm.sendDelay(1000)
me()
sm.sendNext("You mean... you didn't want to become a Commander?")
guwaru()
sm.sendSay("No... In fact, my time as a Commander is very faint in my recollection. I will not pretend I do not recall "
           "anything, but all my actions at the Black Mage's behest are as a dream to me. ")
sm.sendSay("I regained my mind once the Black Mage was sealed. However, Commander #rMagnus took my power#k. His goal was "
           "always to take my strength. ")
sm.sendSay("With my power lost, I was forced to rest for a long time to recover myself. Even now, I have not fully "
           "recovered yet. And as you see, I am barely capable of protecting the Stone Colossus's heart from "
           "contamination.")
valerie()
sm.sendSay("I see... I understand now. But why were you protecting the Stone Colossus? Is it atonement for your days as "
           "a Commander?")
guwaru()
sm.sendSay("Atonement... Perhaps. For I am the reason the Stone Colossus was contaminated by the Black Mage's power in the "
           "first place. ")
sm.sendSay("The birth of this creature is something I had long thought impossible. #bThe spirits of hundreds, if not "
           "thousands, of lesser life forms have combined to become one, gigantic entity.#k")
sm.sendSay("I was the last spirit to give the Stone Colossus the power that animates it... Which makes the colossus as a "
           "child to me, as you would understand it. But that is also how the contamination spread. ")
sm.sendSay("Unlike spirits who were born apart from me... Those I had a hand in creating are connected to me. Of course "
           "they would be affected. ")
sm.sendSay("Beyond its massive size, the Stone Colossus has the power of spirits innumerable. If the corruption takes "
           "hold of it, the world would face catastrophe. ")
sm.sendSay("That is why I am try to purify the Stone Colossus's heart of its contamination... But am I failing. A "
           "powerful monster has settled in its body and attacks whenever I make progress.")
sm.sendDelay(1000)
me()
sm.sendNext("The monster from earlier...?!")
guwaru()
sm.sendSay("Yes. The monster you defeated.")
sm.sendSay("I was so busy stopping its attack that I could not purify the Stone Colossus's heart, which is being slowly "
           "consumed by evil, even now. When the Black Mage broke free, the contamination became stronger than it ever "
           "was before.")
valerie()
sm.sendSay("The Stone Colossus doesn't want that! It's a good being that cares for living creatures!")
guwaru()
sm.sendSay("Yes... It is good. Perhaps the best spirit I have helped create...")
sm.sendSay("Now that the monster is gone, I can purify to the Stone Colossus's heart at last. Watch as its heart returns "
           "to its original color! ")
sm.zoomCamera(1000, 1500, 0, 50, 50)
sm.sendDelay(1000)
sm.playSound("Sound/SoundEff.img/ArcaneRiver/tree_revive")
sm.sendDelay(5000)
sm.sendDelay(4000)
sm.blind(1, 300, 255, 255, 255, 0)
sm.sendDelay(3000)
sm.zoomCamera(0, 1000, 0, 50, 50)
sm.blind(0, 0, 0, 0, 0, 800)
sm.sendDelay(2000)
sm.showEffect("Effect/OnUserEff.img/emotion/oh", 0, 0, 0, 0, 0, True, 0)
sm.sendDelay(2000)
me()
sm.sendNext("The heart!")
valerie()
sm.sendSay("The corruption is gone!")
sm.lockInGameUI(False, False)
sm.warp(INSIDE_3)
sm.dispose()
