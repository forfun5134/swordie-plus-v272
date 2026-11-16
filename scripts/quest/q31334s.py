# [Stone Colossus] Lavi the Listener
LAVI = 2210000

sm.setSpeakerType(4)
sm.setSpeakerID(LAVI)
if sm.sendAskYesNo("Chief Tatamo sent you here? Huh, I suppose he found the seasoned warrior he was hoping for after all. But you should know--the waters here are far from still. Want me to tell you about it?"):
    sm.startQuest(parentID)
    sm.completeQuestNoCheck(parentID)
    sm.sendNext("So, rumors of massive monsters aside, this area has had all kinds of geologic activity lately--that's why we were dispatched to investigate... But one we got here, well, we learned that #rthis mountain is no mountain at all#k! ")
    sm.sendSay("Against all odds, the legend of the #rStone Colossus#k is true! And if it starts moving, Leafre and the Explorer Base will be totally demolished!")
    sm.sendSay("But it seems like fortune is smiling on us, at least for now... The #bStone Colossus#k seems to've settled after its first movement. Still, we can't rest on our oars. That first shift must have opened up underground caves or something--all sorts of monsters are roaming this region now.")
    sm.sendPrev("One by one, the other explorers hoisted their sails outta fear of the beasts, and we're about all that remains. Before you showed up we were thinking about shipping out as well... So... is the situation clear to you now? ")
sm.dispose()
