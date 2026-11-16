# Mushroom Castle Banquet Hall (106031002) once [Mushroom Castle] The Royal Truth (30072) is done: the Prime Minister's grievance, and
# Violetta learning who her father is.
MUSHKING = 1302000
VIOLETTA = 1302001
PRIME_MINISTER = 1302004
KING = 1302100
GUARD_CAPTAIN = 1302101
DOMESTIC_SECRETARY = 1302105
FOREIGN_SECRETARY = 1302106
FINANCE_SECRETARY = 1302107
HEAD_SERVANT = 1302108
BYSTANDERS = (KING, GUARD_CAPTAIN, DOMESTIC_SECRETARY, FOREIGN_SECRETARY, FINANCE_SECRETARY, HEAD_SERVANT)

execfile("scripts/field/_mushroom_scene.py")

sm.lockInGameUI(True, True)
sm.removeAdditionalEffect()
sm.spawnNpc(DISGUISED_MINISTER, 136, 255)
sm.showNpcSpecialActionByTemplateId(DISGUISED_MINISTER, "summon", 0)
sm.spawnNpc(GUARD_CAPTAIN, 375, 191)
sm.showNpcSpecialActionByTemplateId(GUARD_CAPTAIN, "summon", 0)
say(PRIME_MINISTER, "Mushking! This is all because of your incompetence!")
say(MUSHKING, "What? What does that have to do with all this?")
say(PRIME_MINISTER, "When I was young I was poor, thanks to your incompetent rule. I didn't get the pay I needed to treat my sick wife...")
sm.sendDelay(2500)
balloon("!", align=1)
for npc in BYSTANDERS:
    balloon("!", npc, idx=1 if npc == GUARD_CAPTAIN else 0, align=1)
say(PRIME_MINISTER, "So I was left alone with my newborn daughter. No money, no hope... All I could do was leave her where I thought she'd be taken care of.")
say(MUSHKING, "...You are right. When I was young I was a foolish ruler, and subjects like you suffered for it. I am sorry. Truly, I am.")
say(PRIME_MINISTER, "All I have left is resentment and hate. Now, finish me off! I have no regrets. My daughter that I left on Spore Hill... She is the only thing I will miss about this world...")
sm.sendDelay(2500)
balloon("#r#e!!!", KING, normal=False, align=1)
say(MUSHKING, "D-did you just say Spore Hill? Did you... Did you leave her there twenty years ago, under the full moon?")
sm.sendDelay(2500)
balloon("#r#e!!!", DISGUISED_MINISTER, normal=False, align=1)
say(PRIME_MINISTER, "H-how did you-? Do you know where she is? Please, let me see her one last time... N-no. Just tell me she is all right. Tell me how she is doing.")
say(MUSHKING, "She has lived a good life... Because she is #rVioletta#k!")
sm.sendDelay(2500)
balloon("!", align=1)
balloon("!", DISGUISED_MINISTER, align=1)
balloon("?!", GUARD_CAPTAIN, idx=1, align=1)
for npc in (DOMESTIC_SECRETARY, FOREIGN_SECRETARY, FINANCE_SECRETARY, HEAD_SERVANT):
    balloon("!", npc, align=1)
say(VIOLETTA, "Father, what are you saying? Me? The daughter of the Prime Minister? That makes no sense...")
say(MUSHKING, "Violetta, the truth is... we have adopted you. Your late mother, the queen and I, had no children of our own. When we found you, we thought it was fate, and we raised you as our very own. You are indeed our one and only child, the love of our lives.")
say(VIOLETTA, "Is that true? That means I'm...")
say(MUSHKING, "Yes, if that child on Spore Hill was his daughter... You must be that child. Your biological father is the Prime Minister.")
say(VIOLETTA, "H-how can it be...? I can't believe it! ")
sm.sendDelay(1000)
sm.playSound("Kite/Crownd", 100)
sm.showEffect("Effect/BasicEff.img/pang")
sm.sendDelay(800)
sm.playSound("Kite/Crownd", 100)
sm.showEffect("Effect/BasicEff.img/pang")
sm.sendDelay(500)
sm.sendDelay(3000)
sm.sendDelay(1500)
balloon("P-princess... No, Violetta!", DISGUISED_MINISTER, time=1500)
sm.sendDelay(1500)
balloon("Aaack!", DISGUISED_MINISTER, time=1500)
sm.sendDelay(2000)
balloon("Prime Minister! Somebody, bring the doctor! Hurry!", KING)
sm.lockInGameUI(False, True)
sm.warp(106030000)
