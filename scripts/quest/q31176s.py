# [Arkarium] Traces of Arkarium (31176): Bastille, under Arkarium's control, attacks (Corrupted Bastille 9300487).
execfile("scripts/quest/_silent_crusade.py")

if sm.getFieldID() == 272000410 and not sm.hasMobsInField(272000410, 9300487):
    say(BASTILLE_CORRUPTED, "I was looking for you. I received a report from Lora that you saved #p2144004#.")
    you(BASTILLE_CORRUPTED, "#bI did what needed to be done. But you should know that Arkarium went to the Temple of Time, where Rhinne is still imprisoned. ")
    say(BASTILLE_CORRUPTED, "Really? That was sooner than I expected. He must have found the remnant of #p2144010#...")
    you(BASTILLE_CORRUPTED, "#b...#p2144002#?")
    say(BASTILLE_CORRUPTED, "Mwahaha, I wouldn't let you capture #p2144010# like this, you worm! Enjoy eternity in your new resting place!")
    sm.startQuest(parentID)
    npc = sm.getField().getLifeByTemplateId(2144008)
    pos = npc.getPosition() if npc is not None else chr.getPosition()
    sm.removeNpc(2144008)
    sm.spawnMob(9300487, pos.getX(), pos.getY(), False)
sm.dispose()
