# [Ellinel Fairy Academy] Combing the Academy 1
COOTIE = 1500011

sm.setSpeakerType(4)
sm.setSpeakerID(COOTIE)
sm.setParam(0)
sm.sendNext("Isn't this place amazing, #h0#. Let's have a look around.")
sm.setParam(2)
sm.sendSay("What should we do first?")
sm.setParam(0)
sm.setInnerOverrideSpeakerTemplateID(COOTIE)
sm.sendSay("You know what kids love the most? Secrets! I remember trading potion recipes with my friends behind the teacher's backs, hiding away my alchemy research in the nooks around school...")
sm.setParam(0)
res = sm.sendNext("I bet these kids have hidden notes all around the school. But how would we find them?#b\r\n#L0#Find the children and ask them where they hid things.#l\r\n#L1#They must be nearby, we should look around.#l#l\r\n#L2#I have no idea. This is hard...#l")
if res == 0:
    sm.sendNext("What a human thing to say, #h0#. We have to find their secrets FIRST! Then we find them... geez.")
elif res == 2:
    sm.sendNext("What use are you then? You're supposed to be coming up with the ideas here!")
elif res == 1:
    sm.sendNext("Yeah, we'll find them if we search hard! I just know it.")
    if sm.sendAskAccept2("I bet those #r#o3501004##k things got some of the notes... I saw you fighting a moment ago, and you were relatively good at it. Maybe you can get one or two of those #b#t2431768##k notes back?"):
        sm.sendNext("Not all of these notes are going to be useful, but you'll have to read every single one to find the clues!\r\n\r\n(Defeat #r#o3501004##k monsters, gather #b#t2431768##k notes, and read them to find clues.)")
        sm.startQuest(parentID)
