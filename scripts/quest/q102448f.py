# [Hyper Blink] Worlds Beyond
SPIEGELMANN = 9063175
BOX = 37
BOX_CLOSEABLE = 36
BOX_FLIP = 57
BOX_FLIP_CLOSEABLE = 56

sm.hyperBlinkDoorHelp()
sm.setSpeakerType(3)
sm.setColor(1)
sm.setParam(BOX)
sm.setInnerOverrideSpeakerTemplateID(SPIEGELMANN)
sm.sendNext("#face0#...I'm sorry, you say you can't open a door? After all this buildup?")
sm.setParam(BOX)
sm.setInnerOverrideSpeakerTemplateID(SPIEGELMANN)
sm.sendSay("#face0#Ah! My apologies, it seems I set #bthe Defense on this door a bit too high#k.")
sm.setParam(BOX)
sm.setInnerOverrideSpeakerTemplateID(SPIEGELMANN)
sm.sendSay("#face0#Here, a compromise. I'll give you a #bbuff which allows you to ignore part of a monster's Defense#k.\r\nWith this, the door should crumble like any other!")
sm.setParam(BOX)
sm.setInnerOverrideSpeakerTemplateID(SPIEGELMANN)
sm.sendSay("#face0#Powerful monsters generally have a #bhigher Defense#k. Therefore, the Enemy DEF Ignored effect plays a crucial role when facing more powerful monsters.")
sm.setParam(BOX)
sm.setInnerOverrideSpeakerTemplateID(SPIEGELMANN)
sm.sendSay("#face0#If you think you're otherwise strong enough, but encounter a monster that seems too difficult, be sure to check the #bIgnore Defense effect#k.")
sm.setParam(BOX)
sm.setInnerOverrideSpeakerTemplateID(SPIEGELMANN)
sm.sendSay("#face0#Alongside Ignore Defense, other factors such as damage, Critical Damage, and Final Damage will make a big difference against boss monsters.")
sm.setParam(BOX)
sm.setInnerOverrideSpeakerTemplateID(SPIEGELMANN)
sm.sendSay("#face0#Now, let's try opening the door again!")
sm.dispose()
