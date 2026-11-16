# id 22744 (President Present), field 101020400
def grendel():
    sm.setParam(37)
    sm.setInnerOverrideSpeakerTemplateID(1531012)

def kinesis():
    sm.setParam(37)
    sm.setInnerOverrideSpeakerTemplateID(1531052)

def nero():
    sm.setParam(37)
    sm.setInnerOverrideSpeakerTemplateID(1531003)

def association():
    sm.sendNext("Hundreds of years ago, the magicians of Maple World learned a hard lesson when the evil Black Mage ravaged our lands. Knowledge of magic must be shared and preserved if we are to survive the many threats to our world.")
    kinesis()
    sm.sendSay("#fc0xFFbfbfbf#(Black Mage? Wonder if he has anything to do with the White Mage. Nah, that'd be too much of a coincidence, right?)")
    grendel()
    sm.sendSay("Therefore, the magicians of Maple World came together to create an organization where their research can be shared with all. That organization is the Magician Association.")
    sm.sendSay("I have many apprentices, and the child you call Nero is one of them.")
    sm.sendSay("Once we became aware of your world, we sent magicians to watch over it. Nero was our chosen envoy in your city.")
    nero()
    sm.sendSay("#face2#Uh, sir? You just called me Nero... ")
    grendel()

def whyHere():
    sm.sendNext("We had no choice. As long as you remained in the sinkhole, it would have continued to grow. We're all lucky we were able to pull you out when we did.")
    sm.sendSay("It took the combined powers of all the Association summoners to get you here, but we managed. The sinkhole ceased its expansion the moment you arrived in Maple World.")
    sm.sendSay("Once you can control your powers completely, it will be safe for you to return. Until then, I'm afraid you must stay here. For your safety, and the safety of your friends.")

def powers():
    sm.sendNext("In truth, we are just as curious about your powers as you are. Your psychokinesis is extremely rare here, despite how common magic is.")
    sm.sendSay("Even stranger is how you could have developed this ability when your world seems to lack even the most basic magic. Strange indeed...")
    sm.sendSay("But whatever the case, we know one thing for sure. The White Mage can seize control of your powers, and push them to untold heights.")
    sm.sendSay("In this, we can be of assistance--or my apprentice can, specifically. Nero was the one who helped you regain control after you lost consciousness at your place of learning.")
    nero()
    sm.sendSay("#face0#Hee hee. I specialize in Restraining Magic. I am known far and wide as Nella Medionel Ronia, Paragon of Restraint!")
    grendel()

def whiteMage():
    sm.sendNext("You will come to learn of this in your travels, but our White Mage is someone who did the unthinkable here in Maple World several hundred years ago.")
    sm.sendSay("Your world and Maple World are linked in some way we do not yet fully understand. All I can say is that what happens in one world will happen in the other--though changed, like a mirror with a flaw.")
    sm.sendSay("If your White Mage is taking such drastic action, you may be facing a threat similar to the one that forever changed Maple World.")

def damage():
    sm.sendNext("I think it best not to dwell on that right now. You will see the extent for yourself once you are ready. I will say that the damage will take time to recover from.")
    sm.sendSay("However, the rules that govern your world--those you call 'physics'--no longer apply around the sinkhole, and so your people have been unable to address the damage.")
    sm.sendSay("Thousands of people are missing, but no details are known. It's too early to jump to any conclusions.")
    sm.sendSay("You should train with haste to return to your world, but please, do not let this weigh on your conscience. If anything, we are to blame, for failing to stop the White Mage in time.")

def friends():
    sm.sendNext("They are all safe. The sinkhole did not reach your residences.")
    sm.sendSay("They are, however, very concerned for your safety.")

sm.setSpeakerType(3)
sm.setParam(37)
sm.setColor(1)
grendel()
sm.sendNext("You must be Kinesis. I am Grendel the Really Old, president of the Magician Association.")
kinesis()
sm.sendSay("#face2#Oh man, thank goodness. Maybe you can help me get all this straight...")
grendel()
sm.sendSay("I imagine so. I just returned from that enormous sinkhole we pulled you from.")
kinesis()
sm.sendSay("#face0#Wait, what? Sinkhole? It's all a jumble, but... I was hoping I'd imagined that part...")
grendel()
sm.sendSay("Indeed. You will learn this sooner or later, so let us be forthright. The White Mage used your powers to create that sinkhole.")
kinesis()
sm.sendSay("#face0#...!!")
grendel()
sm.sendSay("By the stunned look on your face, I assume you have many questions. I will answer them as best I can.")
topics = {
    1: ("What is the Magician Association?", association),
    2: ("Why did you bring me here?", whyHere),
    3: ("What do you know about my powers?", powers),
    4: ("Who is the White Mage and what does he want?", whiteMage),
    5: ("How bad is the damage from the sinkhole?", damage),
    6: ("Are Yuna and Jay safe?", friends),
}
while True:
    menu = "What else are you curious about?\r\n#b"
    for key in sorted(topics):
        menu += "\r\n#L%d#%s#l" % (key, topics[key][0])
    menu += "\r\n#L7#I have nothing else to ask about.#l"
    res = sm.sendNext(menu)
    if res == 7:
        break
    topics.pop(res)[1]()
sm.sendNext("I wish that I could send you back immediately, but the risk is simply too great.")
sm.sendSay("Unless you have complete mastery of your powers, the sinkhole will draw from them and continue to expand.")
sm.sendSay("Stay here and train. That is the best thing you can do for yourself right now.")
sm.sendSay("This isn't much, but you should take it. Your shoes won't last long in this world, I think. They don't look appropriate for the sand and mud and rocks.\r\n\r\n#b#i1072019# #t1072019#")
sm.giveItem(1072019)
sm.completeQuestNoRewards(parentID)
sm.giveExp(4700)
