# [Root Abyss] World Tree Guardian - start
execfile("scripts/quest/_root_abyss.py")

neinheart("The Maple Alliance will focus all resources toward rescuing the World Tree.")
neinheart("The power of the World Tree, the Transcendent of Life, is important, to say the least. It was instrumental in sealing away the Black Mage")
neinheart("The battle took its toll, but Athena Pierce was able to contain its #bLife Spark#k and bring it here before the tree withered away entirely.")
neinheart("But one day, it was gone. I believed it stolen by the Black Mage, but to think that it was healing itself... It's fortunate, to say the least.")
neinheart("The World Tree must be protected at all costs. The one that imprisoned her... It's likely that they are the Black Mage's new Commander. We must act before they do.")
if not askNeinheart("Will you lend us your strength for this mission?"):
    sm.dispose()
neinheart("Alliance forces have been dispatched to Root Abyss.", NOT_CANCELLABLE)
neinheart("This is a rescue mission. Secure the World Tree and bring her back safely to Ereve while Alliance forces hold off the Seal Guardians.", NOT_CANCELLABLE)
neinheart("It is of utmost importance that she not be exposed to the enemy during the escape. The Cygnus Knights escort you.", NOT_CANCELLABLE)
neinheart("There is no time to spare. I will use Shinsoo's power to send you directly to the Root Abyss.", NOT_CANCELLABLE)
sm.startQuest(parentID)
sm.warp(105200000)
sm.dispose()
