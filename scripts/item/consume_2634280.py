# Budding Sprout Damage Skin (2634280)
MAPLE_ADMINISTRATOR = 9010000
CASSANDRA = 9010010
BUDDING_SPROUT_DAMAGE_SKIN = 2634279

active = sm.getActivatedDamageSkin()
sm.setSpeakerType(3)
sm.setParam(4)
sm.setInnerOverrideSpeakerTemplateID(MAPLE_ADMINISTRATOR)
if active == 0 or sm.sendAskYesNo("Would you like to replace the \r\n#b#i%d:# #t%d:##k \r\nthat is currently active with the new \r\n#b#i%d:# #t%d:##k?" % (active, active, BUDDING_SPROUT_DAMAGE_SKIN, BUDDING_SPROUT_DAMAGE_SKIN)):
    if sm.addDamageSkin(parentID):
        sm.setSpeakerType(4)
        sm.setSpeakerID(CASSANDRA)
        sm.setParam(4)
        sm.setInnerOverrideSpeakerTemplateID(MAPLE_ADMINISTRATOR)
        sm.sendNext("You've applied the #b#i%d:# #t%d:##k." % (BUDDING_SPROUT_DAMAGE_SKIN, BUDDING_SPROUT_DAMAGE_SKIN))
sm.dispose()
