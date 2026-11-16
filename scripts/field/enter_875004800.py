# Docks (875004800): the jail cell key (65946 Back Alley Shadows)
execfile("scripts/quest/_moxuan_story.py")
WYVERN = 9601684
UNNAMED_MOB = 9601685
CAPTIVE_NPC = 9401289
BACK_ALLEY_SHADOWS = 65946
WAREHOUSE_KEY_FIELD = 875003032
KEY_POPUP_MS = 2000
CLEAR_DELAY = 3000
MOBS = [(WYVERN, x, y) for x, y in ((-500, -145), (-250, -145), (0, -148), (250, -97), (500, -146), (650, -143))]
MOBS += [(UNNAMED_MOB, x, y) for x, y in ((-350, 242), (-100, 242), (150, 242), (400, 236), (650, 242))]
sm.setMapTaggedObjectVisible("guide", True, 0, 0)
open_quest_map(BACK_ALLEY_SHADOWS, MOBS, [(CAPTIVE_NPC, "#face0#Urgh... Is someone there?")], True)
wait_until_cleared(len(MOBS))
sm.addPopUpSay(0, KEY_POPUP_MS, "#face1##bI found a key! I should be able to open the jail cell now!", "")
sm.sendDelay(CLEAR_DELAY)
sm.warp(WAREHOUSE_KEY_FIELD)
sm.dispose()
