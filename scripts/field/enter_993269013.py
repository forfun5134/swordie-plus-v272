# Han the Broker's back room (993269013), where [Aqua Road] In the Camera's Eye (3288) sends the player when it is
# accepted (Act.img transferField). The map has no portal (Map.wz: only the spawn point; return map 261000000) and
# this entry script (Map.wz onUserEnter) was missing, so the quest stranded the player here.
# The scene where Han develops the film isn't in the client data (GMS sends it), so nothing is played: the player goes
# to the map's return map, and the quest goes on to Carta (2060100) as its data says.
sm.warp(261000000, 0)
