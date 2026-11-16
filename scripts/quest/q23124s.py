# 23124 A Gift for the Test Subject - start: the Training Room Entrance scene (931000462) completes it
execfile("scripts/quest/_edelstein_resistance.py")

SOMEWHERE_AT_THE_TRAINING_ROOM_ENTRANCE = 931000462

line(CLAUDINE, "#face2##h0#, are you busy? I know you've been hard at work completing missions, but sometimes other matters take precedence. There's something I think will interest you... It's something for #p2151005#.", True)
line(CLAUDINE, "#face8#The new medicine has been a huge help to us, so we decided to give #p2151005# a little token of our appreciation. ")
line(CLAUDINE, "#face8#We didn't expect #p2151005# to join the Resistance, so we never prepared a proper membership badge. I suppose it's a bit late to give one now, but #p2151005# more than deserves it.")
if accept(CLAUDINE, CLAUDINE_RESISTANCE, "#face8#Will you come with me? I'm sure #p2151005# would be happy to see celebrate with you. "):
    sm.warp(SOMEWHERE_AT_THE_TRAINING_ROOM_ENTRANCE)
sm.dispose()
