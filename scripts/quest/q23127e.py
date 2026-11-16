# 23127 Protecting Surl - end
execfile("scripts/quest/_edelstein_resistance.py")

if not sm.getQuestEx(parentID, "kept"):
    # The client and server both require this native field-set completion record.
    sm.dispose()
line(CLAUDINE, "#face2#Is Surl okay? Whew...that's a relief. ", True)
line(CLAUDINE, "#face8#Good work. To foil a Black Wings ambush on your own... You really are the ace of the Resistance. ")
finish(parentID)
line(CLAUDINE, "#face2#You should probably lay low for a while, in case they got a good ID on you. How about traveling around Maple World and continuing your training? ", True)
line(CLAUDINE, "#face2#Keep up the good work. As you grow stronger, so does the Resistance.")
sm.dispose()
