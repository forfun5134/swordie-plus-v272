# Portal script muk_0101_0103: Lower Waterfall Path (875000101) goLeft.
# Destinations come from the game's map data (the portal on the other side that leads here, or a map named in
# the script's name).
execfile("scripts/quest/_moxuan_story.py")
TRIALS_ON_THE_PATH = 65940
WATERFALL_SIDE_ROAD = 875004300
DEST = {
    (875000101, 3): (875000103, 1),  # Xuanshan / Lower Waterfall Path -> Xuanshan / Waterfall Side Road (reverse link)
}

if sm.getFieldID() == 875000101 and sm.hasQuest(TRIALS_ON_THE_PATH):
    line(MO_XUAN, "#face0#It's been so long since I was last here...", True)
    line(MO_XUAN, "#face0#We struggled here so much in the early days of our training, but for as hopeless as we must have looked, Master saw potential in us.")
    line(MO_XUAN, "#face5#Am I capable of seeing things the way he did...?")
    if ask(MO_XUAN, "#face0#*sigh* Enough stalling.\r\n\r\n#r(* If you accept, you'll travel to the quest map.)"):
        sm.warp(WATERFALL_SIDE_ROAD)
else:
    dest = DEST.get((sm.getFieldID(), parentID))
    if dest is not None:
        sm.warp(dest[0], dest[1])
sm.dispose()
