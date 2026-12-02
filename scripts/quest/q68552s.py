# 68552 [Sengoku Warriors] Local Help - start
KANNA = 9131016
HARUAKI = 9401179
KENSHIN = 9401181
MOURI = 9401182
PARAM = 37
MOURI_NPC = 9130008
HONNOU_JI = 807000000

def say(speaker, text, first=False):
    sm.setSpeakerType(3)
    sm.setColor(1)
    sm.setInnerOverrideSpeakerTemplateID(speaker)
    sm.setParam(PARAM)
    if first:
        sm.sendNext(text)
    else:
        sm.sendSay(text)

if sm.getFieldID() != HONNOU_JI:
    sm.setSpeakerType(4)
    sm.setSpeakerID(MOURI_NPC)
    sm.setColor(1)
    sm.setInnerOverrideSpeakerTemplateID(KANNA)
    sm.setParam(36)
    if sm.sendAskYesNo("#face0#(This quest takes place in #b#m807000000##k. Would you like to travel there now?)"):
        sm.warp(HONNOU_JI)
    sm.dispose()
# the scene's delays and camera moves are answered only in direction mode
sm.lockInGameUI(True, False)
sm.forcedFlip(True)
sm.sendDelay(1200)
sm.sendDelay(1400)
sm.sendDelay(1000)
say(MOURI, "#face0#As #bthe Princess said#k, if we are to expand our influence beyond Honnou-ji, we must find #bsuitable allies#k.", True)
say(MOURI, "#face0#Because we failed to finish this fight in #bHinomaru#k, #bKenshin#k has volunteered to scout the places to the #beast of Maple Tree Forest#k. Seek her out and make contact with the people of this world.")
say(KANNA, "#face0#Understood.")
say(KANNA, "#face0#(Time to go find Kenshin.)")
sm.sendDelay(1000)
sm.sendDelay(500)
sm.sendDelay(1200)
sm.sendDelay(1400)
sm.sendDelay(1000)
say(KENSHIN, "#face0#Hm? What is it?")
say(KANNA, "#face0#I want to know what's #bbeyond Maple Tree Forest#k.")
say(KENSHIN, "#face0#I see. You're planning to do some scouting, as well.")
say(KENSHIN, "#face0#There are even more vast, stranger places #bbeyond Maple Tree Forest#k. In some ways, it resembles #bHinomaru#k, but you can feel it's a different world.")
say(KENSHIN, "#face0#The #byokai and fiends#k of this place have a more natural aura. And there are plenty of #byokai#k out there.")
say(KANNA, "#face0#Their auras, you say?")
say(KENSHIN, "#face0#Didn't you feel it when you were fighting #rKazumasu#k?")
say(KENSHIN, "#face2#Of course, most of the #ryokai#k in the forest were hostile...")
say(KENSHIN, "#face2#Anyway, if you continue east, you'll come across a shrine. That should be your destination.")
say(KANNA, "#face0#Why there?")
say(KENSHIN, "#face2#People tend to gather at shrines. If you're looking to gather information and find allies, that's a good place to start.")
say(KENSHIN, "#face0#I hoped to visit it myself... We should go together.")
say(HARUAKI, "#face1#Oh, we can make an outing of it.")
say(KENSHIN, "#face2#Haruaki?")
say(HARUAKI, "#face3##bFiends#k to play with and a #bshrine#k to study... Maybe I'll even learn something new about #btraveling across dimensions#k.")
say(HARUAKI, "#face3##b#h0##k, I'll keep you company on this journey.")
say(KENSHIN, "#face0#Hm... Then we'll all go.")
say(KENSHIN, "#face0##b#h0##k, I'll head there first. Meet me at the #bshrine#k whenever you're ready.")
say(KENSHIN, "#face0#The name of the shrine is #bMushroom Shrine#k. I'll leave you to learn why it's called that.")
say(KANNA, "#face0#(Kenshin and Haruaki went ahead. Meet them at #bMushroom Shrine#k.)")
sm.lockInGameUI(False, True)
sm.startQuestNoCheck(parentID)
sm.dispose()
