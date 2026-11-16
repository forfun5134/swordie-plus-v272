# [Ellinel Fairy Academy] Cootie's Suggestion
IVANA = 1500001
KALAYAN = 1500002
COOTIE = 1500000

sm.setSpeakerType(4)
sm.setSpeakerID(IVANA)
sm.setParam(0)
res = sm.sendNext("You think YOU can find the missing children? How do you propose to do that?#b\r\n#L0#Let's look around the lake. #l\r\n#L1#Why don't we use magic?#l#l\r\n#L2#I'd like to look through the childrens' rooms.#l")
if res == 0:
    sm.sendNext("The lake has been searched ten times over at this point. There's nothing left there to find.  ")
elif res == 1:
    sm.sendNext("The forests around Ellinel are full of old magic. Even if we could detect the kids, we couldn't be sure that the place we discovered would even be in the same spot when we got there. ")
elif res == 2:
    sm.sendNext("Do you think you can find some clues in their things? That might actually work... ")
    sm.setInnerOverrideSpeakerTemplateID(KALAYAN)
    sm.sendSay("You're just looking for a way to steal from us! Headmistress Ivana, we must not listen to these cunning strangers!")
    sm.setInnerOverrideSpeakerTemplateID(IVANA)
    sm.sendSay("I have not given them my full trust, but the safety of those students must be our top priority. We have no choice but to allow them some leeway.")
    sm.sendSay("#b#h0##k. I will grant you permission to search the academy. You shall be restricted to the dormitories on the second and third floors. And do be careful. The academy was constructed with a number of defenses to ward off intruders and I do not feel the need to have them deactivated, considering the situation. ")
    sm.setInnerOverrideSpeakerTemplateID(KALAYAN)
    sm.sendSay("I've got my eye on you, outsider.")
    sm.setInnerOverrideSpeakerTemplateID(COOTIE)
    sm.sendSay("We'll find those precious children, no matter what it takes! I'll meet you on the second floor. \r\n#b(Head to the 2nd floor of Ellinel Fairy Academy and meet Cootie the Really Small.)#k")
    sm.completeQuest(parentID)
