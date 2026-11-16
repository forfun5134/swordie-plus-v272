# World Inside the Hat: the way out once Worlds Beyond's door is broken
SPIEGELMANN = 9063175
SPIEGELETTE = 9063744
BOX = 37
BOX_FLIP = 57
TUTORIAL_UI = 1802
SKILLS = 3
SKILLS_X = 411
SKILLS_Y = 50
SPIEGELETTES_SPIRIT = 80000937

if not sm.hyperBlinkFinish():
    sm.dispose()
sm.setSpeakerType(3)
sm.setColor(1)
sm.setParam(BOX_FLIP)
sm.sendNext("Spiegelmann, I'm ready to leave, but I'm not sure what to do once I do...")
sm.setParam(BOX)
sm.setInnerOverrideSpeakerTemplateID(SPIEGELMANN)
sm.sendSay("#face0#Oh? A little bit of choice paralysis, I see.")
sm.sendSay("#face0#You know the #bMaple Guide#k you've been using for your Job Advancements?\r\nIt also has recommended activities sorted by your level for you to go do!")
sm.sendSay("#face0#On top of that, there are the ongoing events found in #bEvent List#k.\r\nMost events are time limited, but make you much stronger. Make good use of events before they're gone!")
sm.sendSay("#face0#Here's a goal: reach your #b5th Job Advancement#k.")
sm.sendSay("#face0#You can use the Maple Guide to start your 5th Job Advancement.\r\nGo outside and proceed with the Job Advancement quest!")
sm.sendSay("#face0#But what's more, my dear sister, #bSpiegelette#k, will be here to guide you well past Lv. 200.")
sm.setInnerOverrideSpeakerTemplateID(SPIEGELETTE)
sm.sendSay("#face0#Oh? Hello there, darlin'. I heard you'd be meeting with my brother, so I thought I'd swing by.")
sm.setParam(BOX_FLIP)
sm.sendSay("Wait... 'Brother'? Then...")
sm.setParam(BOX)
sm.setInnerOverrideSpeakerTemplateID(SPIEGELETTE)
sm.sendSay("#face0#We're two of a kind aren't we? Yes, I'm #bSpiegelette#k, Spiegelmann's sister. I'll be your guide in continuing your #bjourney#k.")
sm.openUI(TUTORIAL_UI)
sm.highlightUI(TUTORIAL_UI, 0, 0, 0, 0)
sm.sendSay("#face0#Click the #bHyper Blink Tutorial#k icon on the left side of the screen to view\r\n#btutorials#k tailored for your level. I'll introduce important concepts as you reach certain level milestones.")
sm.clearUIHighlights()
sm.closeUI(TUTORIAL_UI)
sm.closeUI(SKILLS)
sm.openUI(SKILLS)
sm.moveUI(SKILLS, SKILLS_X, SKILLS_Y)
sm.closeUI(SKILLS)
sm.openUIWithOption(SKILLS, SPIEGELETTES_SPIRIT)
sm.highlightUI(SKILLS, 0, 0, 0, 0)
sm.sendSay("#face0#I've also given you a special buff!\r\nCheck the Beginner tab of your Skill window or the Buff window at the top right of the screen for the #b#s80000937:# Hyper Blink: Spiegelette's Spirit#k skill.")
sm.sendSay("#face0#With my help, we'll get you leveled #rup to Lv. 260#k in a jiffy!")
sm.clearUIHighlights()
sm.closeUI(SKILLS)
sm.setInnerOverrideSpeakerTemplateID(SPIEGELMANN)
sm.sendSay("#face0#My sister is sharp as a tack!\r\nSo go outside and hear her wisdom.")
sm.sendSay("#face0#Goodbye! Farewell! Until our star-crossed paths meet again!")
sm.hyperBlinkLeave()
sm.dispose()
