# 64604 [Home] Thanks, Kenneth (start, Kenneth, at the housewarming party, after Miranda and Ethan): lines from a GMS
# 272.3 packet capture (2026-11-21, recording-03); he leaves when the quest is handed in.
AMY = 9400920
KENNETH = 9400922

# Dialogue exactly as GMS sends it: NPC lines are box chat with param 0x25 and the portrait NPC as the inner speaker,
# the player's lines param 0x39. The texts carry GMS's own #face# and #b codes.
def npc_line(portrait, text):
    sm.resetParam()
    sm.setBoxChat()
    sm.setParam(0x25)
    sm.setInnerOverrideSpeakerTemplateID(portrait)
    return sm.sendNext(text)

def me(text):
    sm.resetParam()
    sm.setBoxChat()
    sm.setParam(0x39)
    return sm.sendNext(text)

def kenneth(text):
    return npc_line(KENNETH, text)

kenneth("#face1#Sorry to drop by late! It's good to see you all. ")
me("#bNice to meet you too. You've done a great job here! ")
kenneth("#face0#It is truly amazing and reassuring to see such a famous hero moving to our humble town. ")
kenneth("#face0#Before I settled here, I was also an Explorer of Maple World. It's already an old story, though... ")
kenneth("#face0#I'll save that tale for another time. How did you end up moving here, anyway? The house had been vacant "
        "for so long that I assumed it would just be empty forever. ")
npc_line(AMY, "#face3#Haha, our town is a little famous now, isn't it? Haha... ")
me("#bYes, I suppose...")
kenneth("#face0#The house seems a little small for you. Are you sure you're comfortable? ")
kenneth("#face1#If you ever need my help, stop by anytime. I built most of the houses here, after all! ")
me("#bReally? ")
kenneth("#face1#Yes, really. Haha. ")
me("#bThank you! ")
kenneth("#face0#Right, I'll see you again next time.")
sm.completeQuestNoRewards(parentID)
sm.removeNpc(KENNETH)
sm.showQuestCompleteEffect()
sm.dispose()
