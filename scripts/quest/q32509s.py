# 32509 [Kritias] Revealing Royalty - start
KRITIAS_THE_REQUEST_OF_A_PRINCESS = 32507
KRITIAS_ROYAL_DECOY = 32508
PARAM_16 = 16

sm.setSpeakerType(3)
sm.setParam(PARAM_16)
sm.sendNext("#bSo, Miriam's a fake? Then where's the real princess?#k")
sm.sendSay("#bThey all escaped the castle together. But there's an invasion going on, so it's not like they could let her wander off. #bThe real princess must be somewhere nearby.#k")
sm.sendSay("#bHow will I find her? The only thing I know about her is that she's a woman, and I'm not even 100% sure about that!#k")
sm.sendSay("#bI've spotted other women in Kritias besides Miriam. I guess I'll have to talk to them all.#k")
sm.startQuest(parentID)
sm.dispose()
