# SEN-D (9201899) - Quanah : Emergency Escape
SEN_D = 9201899
PARAM_4 = 4
USE_MAPAE_MODULES = 2
MAPAE_MODULES_UI = 140119

sm.setSpeakerType(3)
sm.setParam(PARAM_4)
sm.setInnerOverrideSpeakerTemplateID(SEN_D)
selection = sm.sendNext("How may I help you?\r\n#b#L2##eUse Mapae Modules.#n#l#n#k\r\n")
if selection == USE_MAPAE_MODULES:
    sm.openUI(MAPAE_MODULES_UI)
sm.dispose()
