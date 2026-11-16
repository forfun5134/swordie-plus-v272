# Vallora maps - New Shores (36837): Farol shows Ren the Interdimensional Portal on the seashore
execfile("scripts/quest/_dialogue.py")

NEW_SHORES = 36837
SOMEWHERE_ON_THE_SEASHORE = 410004112
LITH_HARBOR = 104000000
FAROL = 3006665
PLAIN_BOX = 2

if sm.getFieldID() == SOMEWHERE_ON_THE_SEASHORE and sm.hasQuest(NEW_SHORES):
    boxSpeaker(FAROL, BOX_CLOSEABLE, 1)
    sm.sendNext("#face0#Here it is...the top secret location of our Interdimensional Portal! You're now one of the select few with the clearance to use the Valloran portal! Are you impressed? ...Usually people look impressed.")
    if sm.sendAskYesNo("#face0#Man, I wouldn't want to face you over a card table. But anyway, I was told you needed to get out fast, so why don't we finish talking in Maple World? I'll walk you through the rest on the other side."):
        sm.sendNext("#face0#I'm sure Karman gave you the rundown, but getting to Maple World is as simple as stepping through the Interdimensional Portal. Some people say it helps to close your eyes, but I like to go through like I'm walking through a door. Here, I'll go first--watch what I do and follow after me.")
        boxSpeaker(0, PLAIN_BOX, 0)
        if sm.sendAskYesNo("#b(Travel through the Interdimensional Portal to Maple World?)"):
            sm.warp(LITH_HARBOR)
sm.dispose()
