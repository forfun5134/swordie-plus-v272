# 59718 [Stellar Detectives] A Space-Gun for Hire - end: Chase brings Jett the loot and Jett joins the detectives.
# Lines as in the GMS playthrough (Jaqdaw, "Stellar Detective 3", 10:03 to 10:43). Starts 59719, which has no
# autoStart of its own.
execfile("scripts/quest/_stellar.py")

SPACE_GUN_FOR_HIRE = 59718
PRICE_OF_KNOWLEDGE = 59719
VALUABLE_LOOT = 4034897
CLEAR_EXP = 275400

if sm.hasQuest(SPACE_GUN_FOR_HIRE) and sm.hasItem(VALUABLE_LOOT, 20):
    scene(CHASE, "Ms. Bounty Hunter person! Is this enough?!", True)
    scene(JETT, "I have a name, you know. It's Jett.")
    scene(CHASE, "'Jett?' That won't do. How about... Agent Ironsight?! I'm Detective Chase, and this here is Agent Swiftblade and Agent White Fan!")
    scene(CHASE, "And this is my friend Detective #h0# who came all the way here to help! Welcome to the team, Agent Ironsight!")
    scene(JETT, "Hey, wait a second, Jett is my real name!")
    scene(HAYATO, "Then it is settled. We will take on PULSAR together.")
    scene(JETT, "Fine, fine! I guess there's no one more motivated than all of you.")
    scene(JETT, "However! I won't split the bounty. If you want my help, those are my terms.")
    scene(JETT, "Once we rescue your animals, we part ways. Got it?")
    scene(HAYATO, "Hmph. We were never interested in your bounty.")
    sm.consumeItem(VALUABLE_LOOT, sm.getQuantityOfItem(VALUABLE_LOOT))
    sm.completeQuestNoCheck(SPACE_GUN_FOR_HIRE)
    sm.setQuestEx(CASE_PROGRESS, "19", "1")
    sm.showClearStageExpWindow(CLEAR_EXP)
    scene(CHASE, "Agent Ironsight, you know more about our enemy than anyone!", True)
    scene(JETT, "Uh... okay. Let's start with the basics.")
    scene(JETT, "I came to Perion looking for PULSAR after I was tipped off by a reliable source about their operation on Maple World.")
    scene(JETT, "Yeah. I have an informant within PULSAR's organization. For a hefty price, he feeds me information on PULSAR's activities.")
    scene(JETT, "If we want any more information, we need something of value to trade him.")
    scene(JETT, "I'm a little reluctant to leave my post in case PULSAR shows.")
    scene(CHASE, "Sooo... What do we do next? Beat up some unsuspecting monsters for their loot?")
    scene(JETT, "Actually, it's not the worst idea. My informant seems pretty interested in weird trinkets. Maybe we'll find something good.")
    scene(CHASE, "Can do, chief! Chase's Detective Agency is the premier monster-punching organization in all of Perion!")
    scene(JETT, "Sounds good. I'll be here keeping an eye out for PULSAR in the mean time.")
    sm.startQuest(PRICE_OF_KNOWLEDGE)
sm.dispose()
