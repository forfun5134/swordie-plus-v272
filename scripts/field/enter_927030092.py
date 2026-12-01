# Deep Inside the Temple : Twilight of Gods (927030092), the map [Pink Bean] Beyond the Ruins (3522) sends the player
# to when it is accepted (Act.img transferField). The map has no portal out (Map.wz: only the spawn point, return map
# 270050000), and this entry script (Map.wz onUserEnter) was missing, so the quest stranded the player here and its
# record (Check.img infoNumber 7402 = 1) was never set.
# The scene at the Goddess's Mirror is the one PinkBeenJob_Event already plays for this quest in 270050000/270050100;
# GMS's own scene for this map isn't in the client data. Then the player goes to the map's return map.
RETURN_MAP = 270050000

execfile("scripts/field/PinkBeenJob_Event.py")
sm.warp(RETURN_MAP, 0)
