# 36506 The Advanced Knight's Trial (Neinheart, end)
BOX_CLOSEABLE = 36
NEINHEART = 1541133

sm.setSpeakerType(3)
sm.setParam(BOX_CLOSEABLE)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(NEINHEART)
sm.sendNext("#face0#You're here. Let's get straight to the point: I want you to become an #bAdvanced Knight#k.")
sm.sendSay("#face0#You've grown #bstronger and stronger#k, even after your knighting. I would have you march at the forefront of your fellow knights and show them how strong they can becomme. More than that, our enemies gather more strength every day, and so must we.")
sm.sendSay("#face0#Of course, an Advanced Knight must exemplify not only strength of arms, but strength of heart -- conviction, if you will. I believe you more than qualify on both counts, and I recommend you ask your Chief Knight for permission to take the Advanced Knigthood Trial.")
if sm.sendAskAccept2("#face0#Meet the Chief Knight. I've already talked to Eckhart.\r\nIf you want to be an advanced knight, pass the Chief Knight's exam and prove your abilities."):
    sm.completeQuest(parentID)
sm.dispose()
