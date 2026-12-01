# 993257502, where [Collector's Request] The Last Ally (102008) sends the player when it is accepted (Act.img
# transferField). The map has no portal and no life (Map.wz), and this entry script (onUserEnter) was missing, so the
# quest stranded the player here. It is the way into Stormclaw's Hideout (993257501), where the quest's hand-in NPC,
# Stormclaw (9076139), stands; completing it moves the player on to 993257503, whose exit leads to Griffey Forest.
# The scene GMS plays here isn't in the client data and is skipped.
sm.warp(993257501, 0)
