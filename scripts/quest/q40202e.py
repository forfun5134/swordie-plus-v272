# 40202 The Kid and the Curse - end
EVAN = 2430020
BOX_CLOSEABLE = 32
BOX_FLIP_CLOSEABLE = 44
BETA = 2400006
ALPHA = 2400005
LARELLE_S_DIARY = 40203

sm.setSpeakerType(4)
sm.setSpeakerID(EVAN)
sm.setParam(BOX_CLOSEABLE)
sm.sendNext("Hey, ya made it! That's good... the trails around here are nutso. So, you're looking for #p2430000#, right? Before we go any further, I need to know why. Do you think he's some kinda #rmonster#k?")
sm.setParam(BOX_FLIP_CLOSEABLE)
sm.setInnerOverrideSpeakerTemplateID(BETA)
sm.sendSay("#face11#Oh! Is he a monster? Maybe we should be looking for monsters, #p2400005#!")
sm.setParam(BOX_FLIP_CLOSEABLE)
sm.setInnerOverrideSpeakerTemplateID(ALPHA)
sm.sendSay("#face5#We're not doing that. We're looking for #p2430000# because we're his family. We lost him a long time ago.")
sm.setParam(BOX_CLOSEABLE)
sm.sendSay("I'm not buying that hogwash! You don't look anything like #p2430000#! But you don't seem to want to hurt him... ")
sm.setParam(BOX_FLIP_CLOSEABLE)
sm.setInnerOverrideSpeakerTemplateID(ALPHA)
sm.sendSay("#face11##b(This little kid is pretty clever for his age...)")
sm.setParam(BOX_CLOSEABLE)
sm.sendSay("Fine, I'll tell ya what I know. #p2430000# is a little kid who showed up out of nowhere a long time ago. All the townspeople thought he was an orphan, so they took care of him... but he hasn't grown up after all this time!")
sm.sendSay("At first, the adults thought he just had some kinda hormone problem, you know? But then #rstrange things#k started to happen around #p2430000#...")
sm.sendSay("At first, it was little stuff. Like, the laundry at #p2430000#'s house wouldn't dry, or Mrs. Ming Ming's chili stock wouldn't warm up. It was all pretty silly, until #p2430000# summoned a #rmonster#k a few days ago.")
sm.sendSay("Before that, everybody thought #p2430000# was just unlucky. Now... now they think he's a monster. The town's guards managed to fight off the monsters, but a lot of people were hurt... including Maya.")
sm.sendSay("Everybody's ganging up on #p2430000# because of that... but I don't think he deserves it. He's a nice boy, and he doesn't want to hurt anybody.")
sm.sendSay("I dunno if he really summoned those monsters or not, but even if he did, I'm sure he didn't do it on purpose. Everybody's just jumping to conclusions.")
sm.giveExp(1990000)
sm.completeQuest(parentID)
sm.startQuest(LARELLE_S_DIARY)
sm.dispose()
