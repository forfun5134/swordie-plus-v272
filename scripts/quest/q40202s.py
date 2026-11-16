# 40202 The Kid and the Curse - start
EVAN = 2430003
BOX_CLOSEABLE = 32
BOX_FLIP_CLOSEABLE = 44
ALPHA = 2400005

sm.setSpeakerType(4)
sm.setSpeakerID(EVAN)
sm.setParam(BOX_CLOSEABLE)
sm.sendNext("Wow! Are you the adventurers #p2430002# was talking about! You look so strong! Can you teach me how to fight? And make campfires? And go into space?")
sm.setParam(BOX_FLIP_CLOSEABLE)
sm.setInnerOverrideSpeakerTemplateID(ALPHA)
sm.sendSay("#b(We've made a huge mistake.)")
sm.setParam(BOX_CLOSEABLE)
sm.sendSay("Psst... Are you two looking for #p2430000#? The grown-ups aren't gonna tell you nothing.")
sm.setParam(BOX_FLIP_CLOSEABLE)
sm.setInnerOverrideSpeakerTemplateID(ALPHA)
sm.sendSay("What do you know?")
sm.setParam(BOX_CLOSEABLE)
sm.sendSay("Keep your voices down! This is a peaceful town and I don't wanna lose my dessert tonight. We can talk about things in #b#MDmap323090100##k, away from everybody.")
sm.startQuest(parentID)
sm.dispose()
