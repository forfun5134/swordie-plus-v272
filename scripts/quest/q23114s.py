# 23114 Awakened Test Subject - start
execfile("scripts/quest/_edelstein_resistance.py")

line(CLAUDINE, "#face2#Oh, on an unrelated note, #h0#, there's something you should know.", True)
line(CLAUDINE, "#face2#Remember the child you saved from the Black Wings's lab, #b#p2151005##k? Well, they've finally open their eyes again. ")
if accept(CLAUDINE, CLAUDINE_RESISTANCE, "#face2#They still need some more rest, but they've been wanting to see you. Would you go pay them a visit?"):
    begin(parentID)
    line(CLAUDINE, "#face2#Good. I know #p2151005# has been excited to see their rescuer again. You can find #p2151005# in the #b#m310010010##k.", True)
sm.dispose()
