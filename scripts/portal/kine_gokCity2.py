# id 3 (go_out), field 331001000
# Nero only follows Kinesis after "Are Black Cats Unlucky?" (22729), until Kinesis leaves for Maple World
if sm.hasQuestCompleted(22729) and not sm.hasQuestCompleted(22740):
    sm.setSpeakerType(3)
    sm.setParam(37)
    sm.setColor(1)
    sm.setInnerOverrideSpeakerTemplateID(1531052) # Kinesis
    sm.sendNext("No, Nero. You stay here. Jay, make sure Nero doesn't follow me.")
    sm.setInnerOverrideSpeakerTemplateID(1531003) # Nero
    sm.sendSay("#face4#Meow! Meow! ")
    sm.setInnerOverrideSpeakerTemplateID(1531001) # Jay
    sm.sendSay("#face1#And put myself in scratching range? No way.")
    sm.setInnerOverrideSpeakerTemplateID(1531052) # Kinesis
    sm.sendSay("I can't take a kitten into battle. Think of it as a special mission... partner.")
sm.warp(331000000, 2)  # City Center, at the hideout door
