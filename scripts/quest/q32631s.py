# 32631 [Grand Athenaeum] Hatsar's Request - start
PARAM_5 = 5
PARAM_17 = 17
SERVANT = 2510001
ENCOUNTER_WITH_HATSAR_1 = 302090110

sm.setSpeakerType(3)
sm.setParam(PARAM_5)
sm.setInnerOverrideSpeakerTemplateID(SERVANT)
sm.sendNext("Hatsar is struggling with the monsters that have been hounding his trade route.")
sm.setParam(PARAM_17)
sm.sendSay("(The monsters were definitely peculiar... Felt like something ghoulish.)")
sm.setParam(PARAM_5)
sm.setInnerOverrideSpeakerTemplateID(SERVANT)
sm.sendSay("Only one person in the world can solve this problem. But they've gone missing. That's why Hatsar wants to find them.")
sm.setParam(PARAM_17)
sm.sendSay("Who is that?")
sm.setSpeakerType(4)
sm.setSpeakerID(SERVANT)
sm.setParam(PARAM_5)
sm.setInnerOverrideSpeakerTemplateID(SERVANT)
if sm.sendNext("I don't know, ask him for the details! Hatsar will shower you in riches if you do what he wants. I'm sure this is a pretty big deal for a mercenary like you!\r\n\r\n#b#L0#Accept the request. #l\r\n#L1#You're not feeling it.") != 0:
    sm.dispose()
sm.setSpeakerType(3)
sm.sendNext("Then go see Hatsar right away. \r\n\r\n(Talk to Hatsar.) ")
sm.startQuest(parentID)
sm.warp(ENCOUNTER_WITH_HATSAR_1)
sm.dispose()
