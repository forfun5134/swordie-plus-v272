# 3307 [Magatia's Secret] Helping Out Bedin
BEDIN = 2111008
THE_DESERT_OF_SERENITY = 260020610

sm.setSpeakerType(4)
sm.setSpeakerID(BEDIN)
sm.sendNext("Since you're wearing a cape, you must be the new kid everyone's talking about. I'm #p2111008#, nice to meet you. I'm in charge of making the #bMana Rock#k for Zenumist. ...What? You want to know what the Magic Rock does? Well... it's a device that allows one to gather up mana.")
sm.sendSay("Inside the Mana Rock, there's a core that allows one to register a spell in there. A Mana Rock with a spell registered in is called the Magic Rock. It allows even the ones that have never mastered spells to perform one. For example, the Magic Rock at Orbis is made out of the Mana Rock.")
sm.sendSay("The most important ingredient for creating Mana Rocks are silver and #t4011008#. #bSilver is used to register spells#k, and #t4011008# is used to store mana. Every Mana Rock features a core made out of silver, and a power device made out of Lidium. Yes, I made them all...")
sm.sendSay("But...we could always use more firepower! Can you help me out a little?")
if sm.sendAskAccept2("Bring me 10 #t4000352# items from the Dark Sand Dwarves so I can refine the Magic Stone.\r\n\r\n#b#e(If you accept, you'll travel there immediately.)#n#k"):
    sm.startQuest(parentID)
    sm.warp(THE_DESERT_OF_SERENITY)
sm.dispose()
