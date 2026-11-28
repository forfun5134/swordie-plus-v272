# Lethe story: [Lethe] To Maple World, Scarrs
execfile("scripts/quest/_lethe_story.py")
SCARRS = 1300007

sm.setSpeakerType(3)
sm.setParam(BOX_CLOSEABLE)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(SCARRS)
sm.sendNext("#face0#Hello, yes. What is it? Hm? Some kind of...soft blue floating monster? Why that sounds just like the imp that the Explorer's Guild is chasing!")
sm.sendSay("#face0#They suspect it was the cause of the recent stampede. Well, I suppose they would! They are utterly blind to the subtle poetry of fungal spores, or the patterns to be found in a mushroom's gills! Why, my hypothesis is that--")
sm.setParam(BOX_CLOSEABLE)
sm.setInnerOverrideSpeakerTemplateID(lethe())
sm.sendSay("#face0#And where were they hunting this wicked beast?")
sm.setParam(BOX_CLOSEABLE)
sm.setInnerOverrideSpeakerTemplateID(SCARRS)
sm.sendSay("#face0#Huh? Oh, they think it's somewhere on the Dreamy Forest Trail, to the north of the town.")
sm.sendSay("#face0#But since your explorer compatriots are already searching for the creature, surely you have time to discuss the life cycle of the Cynical Orange Mushroom with me! It's critical to understanding the ruckus that recently occurred!")
sm.sendSay("#face0#Don't worry--I have some excellent learning aids right here! ...Hey, where are you going?")
mark_talk(parentID, "13000073")
