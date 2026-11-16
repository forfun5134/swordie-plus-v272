# 38824 [Heliseum] No Free Trade
TONERO = 3001004
FOREST_OF_CHOICES = 401010010

sm.setSpeakerType(4)
sm.setSpeakerID(TONERO)
sm.sendNext("I'm Tonero of the Shadowdealers. I've wanted to do business with the Nova for a long time, and I'm glad to see the opportunity has finally arrived. So, what do you need? Weapons? Armor? Information? Whatever you need, I'll find it.")
sm.sendSay("You need an #bamplifier#k? Hmm... Okay, that's actually kind of tricky. Oh, don't worry, I'm not saying it's impossible. But since it's hard to get, the price won't be cheap. Are you okay with that?")
sm.sendSay("Oh, you seem confident. In that case, the first thing I need you to do is get rid of the #rSpecters#k around here and collect their #bNodes#k. About #b10#k should do.")
if sm.sendAskAccept2("Not only are Specter Cores hard to come by, but the demand for them is extremely high. And most people don't want to mess with the Specters to get them. But since the Nova are hostile to Specters anyway, you won't mind doing this, right? Okay then, I'll be counting on you.\r\n\r\n#e#r* If you accept, you will move to the relevant field.#k"):
    sm.startQuest(parentID)
    sm.warp(FOREST_OF_CHOICES)
sm.dispose()
