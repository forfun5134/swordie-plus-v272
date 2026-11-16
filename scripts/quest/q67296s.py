# 67296 [Sia Astelle] Fallen Stars - start
SIA_LINE_CLOSEABLE = 44
SHINING_FOREST_PATH_867172032 = 867172032
SIA_ASTELLE = 9402210

sm.setSpeakerType(3)
sm.setParam(SIA_LINE_CLOSEABLE)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(SIA_ASTELLE)
sm.sendNext("#face0#We found Antares, but...")
sm.sendSay("#face0#The other stars have scattered across Maple World.")
sm.sendSay("#face0#We must descend to the mortal world and reunite with the stars.#b#e\r\n\r\n* You will leave Oort and travel to Maple World.#k#n")
sm.warp(SHINING_FOREST_PATH_867172032)
sm.dispose()
