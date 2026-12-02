# A fall in Path of Adversity returns the player to this map's checkpoint or entrance.
field = sm.getFieldID()
if 410001050 <= field <= 410001061 and sm.hasQuest(39946):
    instance = chr.getInstance()
    checkpoint = None if instance is None else instance.getProperty("magneCheckpoint:%d" % field)
    if checkpoint is None:
        entrance = chr.getField().getInfo().getPortalByName("st00")
        checkpoint = 0 if entrance is None else entrance.getId()
    sm.teleportToPortal(checkpoint)
