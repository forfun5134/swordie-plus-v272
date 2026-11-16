# 67278 [Sia Astelle] Making Meteor Showers - start
SIA_LINE = 45
STORY_LINE = 37
STAR_GARDEN_867172022 = 867172022
SIA_ASTELLE = 9402210
SIRIUS = 9402216

sm.setSpeakerType(3)
sm.setParam(SIA_LINE)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(SIA_ASTELLE)
sm.sendNext("#face0#I better get to the Star Garden. It's time for the star flowers to bloom.")
sm.setParam(STORY_LINE)
sm.setInnerOverrideSpeakerTemplateID(SIRIUS)
sm.sendSay("#face0#A star's death heralds the birth of new light. Old dreams fade and new hopes take their place... Such is the nature of Providence.")
sm.setParam(SIA_LINE)
sm.setInnerOverrideSpeakerTemplateID(SIA_ASTELLE)
sm.sendSay("#face0#Siri, come to the Star Garden and watch the birth of the stars with me!")
sm.warp(STAR_GARDEN_867172022)
sm.dispose()
