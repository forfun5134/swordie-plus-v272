# Portal script in_402000000.
# Destinations come from the game's map data (the portal's own target, the portal on the other side that
# leads here, a map named in the script's name, or the room's exit to its town).
DEST = {
    (402000000, 11): (402000003, 1),  # Savage Terminal / Brigand's Row in00 -> Savage Terminal / Luxury Tour Agency east00 (reverse link)
}

dest = DEST.get((sm.getFieldID(), parentID))
if dest is not None:
    sm.warp(dest[0], dest[1])
sm.dispose()
