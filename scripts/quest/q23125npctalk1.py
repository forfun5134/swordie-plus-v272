# 23125 Delivering the Test Subject's Medicine: the talk with J (2159200) at the Secret Meeting Place (Check.img npcSpeech
# q23125npctalk1). The talk is recorded as NpcSpeech=<npc><order>, which Claudine checks before taking the quest in.
execfile("scripts/quest/_edelstein_resistance.py")

J = 2159009
SECRET_PLAZA = 310010000
DELIVERY = 23125
TALK_DONE = "NpcSpeech=21592001"

if sm.hasQuest(DELIVERY):
    line(J, "#face0#Huh...? It's you...", True, BOX)
    line(0, "Huh...? You're...?", param=BOX_FLIP)
    line(J, "#face0#Well, well, it's great to see you again, kid. ", param=BOX)
    line(J, "#face0#I'd heard you joined the Resistance. Good for you. Congrats. ", param=BOX)
    line(J, "#face0#Whatever happened to that kid we rescued? #p2151005#, wasn't it?", param=BOX)
    line(0, "#p2151005# joined the Resistance and is currently living at our base.", param=BOX_FLIP)
    line(0, "Actually, Vita's the one who made the medicine included in these supplies!", param=BOX_FLIP)
    line(J, "#face0#Ah, no wonder I've been seeing the initial V on all my medicine lately. Here I thought it stood for 'Victorious J'! Haha! That medicine is popular amongst us secret agents because it's so effective. ", param=BOX)
    line(J, "#face0#Still...there's something strange about the medicine...", param=BOX)
    line(J, "#face0#Eh, forget I said that.", param=BOX)
    line(J, "#face0#Anyway, thanks for the goods, kiddo. I have a feeling we'll be in battle together soon. ", param=BOX)
    line(J, "#face0#Until then, fight the good fight. (He winks at you.)", param=BOX)
    record = sm.getQRValue(DELIVERY) or ""
    if TALK_DONE not in record:
        sm.setQRValue(DELIVERY, record + (";" if record else "") + TALK_DONE)
    sm.warp(SECRET_PLAZA)
sm.dispose()
