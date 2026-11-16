# 3520 [Pink Bean] Goddess's Blessing - start
execfile("scripts/quest/_dialogue.py")

TEMPLE_KEEPER = 2140000
PLAYER_THOUGHT = 2


def keeper(text, first=False, param=0):
    setSpeaker(SPEAKER_NPC, TEMPLE_KEEPER, param, 0)
    if first:
        sm.sendNext(text)
    else:
        sm.sendSay(text)


keeper("Wait a minute. Don't tell me that you can't get into the deepest part of the temple? It should be no problem.", True)
keeper("#bIs it the same as before? You can go there, but the way is blocked. You don't think my oblivion was burnt by #o8220006# flames, do you?#k", param=PLAYER_THOUGHT)
keeper("An oblivion isn't a piece of paper or something that can catch fire. That's strange. You passed the test and got your permissions, there isn't anything that should be stopping you... What do we do here...")
keeper("#bIs there a solution?#k", param=PLAYER_THOUGHT)
keeper("Your other problems were expected. But this is different. An oblivion never disappears. If it WERE to disappear, that could only mean that the #bGoddess's promise#k had been broken... Which... would be impossible...")
keeper("#b(The Goddess' promise?)#k", param=PLAYER_THOUGHT)
setSpeaker(SPEAKER_NPC, TEMPLE_KEEPER, 0, 0)
if sm.sendAskAccept2("There's no reason to believe that yet, but we should check just in case. Go visit #b#p2140003##k and ask what happened to the Goddess' promise. He is the Record Keeper of everything, so he is the only one who would be able to tell you."):
    sm.startQuest(parentID)
    keeper("If the promise has been broken, we might need to wake the Goddess up from her sleep.", True)
sm.dispose()
