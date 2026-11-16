# 23179 [Verne Mine] Edelstein, the City of Iron - end
execfile("scripts/quest/_verne_mine.py")

from net.swordie.ms.constants import JobConstants

isCygnus = JobConstants.isCygnusKnight(sm.getChr().getJob())
if isCygnus:
    line(FERDI, "#face0#Oh, you really came. Thank you. ...Wait. Are you not a member of the Cygnus Knights?", True)
    line(FERDI, "#face0#Hm... Oh dear...")
    line(FERDI, "#face0#The people of Edelstein aren't exactly on the best of terms with the Cygnus Knights, you see. You may not receive a warm welcome here.")
    line(FERDI, "#face0#However... I see things a little differently. I shall do myself to give you a proper introduction to the city.")
else:
    line(FERDI, "#face0#Oh, you actually came! Thank you. Welcome to Edelstein. Allow me to introduce you to the city.", True)
line(FERDI, "#face0#Edelstein, known as the city of iron, is famous for its power plant and mining industry.")
line(FERDI, "#face0#And yet, you have surely sensed that not all is well here. We are a people bereft of freedom... Take a look around. See those folks all dressed in #rblack#k?")
line(FERDI, "#face0#As you've no doubt learned, our town is under the control of the #rBlack Wings#k. And let me make one thing clear: we hate it.")
if not isCygnus:
    line(0, "#fc0xFFbfbfbf#(The Black Wings? I'm sure I heard a name like that back in Riena Strait...)", param=BOX_THOUGHT)
    line(FERDI, "#face0#I see you're already in the know. I guess there's no need for further explanation.")
line(FERDI, "#face0#As if seizing Edelstein's Verne Mine and power plant were not enough, the Black Wings constantly keep the town under #rsurveillance#k. Be careful. It would be best to comply with their orders if you run afoul of them.")
line(FERDI, "#face0#That is enough about the Black Wings for now...")
line(FERDI, "#face0#Like I said, there are many folks here who could use a hand. I hate to impose on you, but please speak with the townsfolk and find out what they need. I would do it myself, but my efforts would not go unnoticed.")
line(FERDI, "#face0#There is one person in particular I truly hope you can help. The man in glasses standing #bby the mansion over there#k. He seems to be in a desperate situation...")
sm.completeQuest(parentID)
sm.dispose()
