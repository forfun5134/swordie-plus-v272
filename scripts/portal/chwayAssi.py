# The PSI markers record the last checkpoint reached on each investigation map.
field = sm.getFieldID()
instance = chr.getInstance()

if 410001050 <= field <= 410001061 and sm.hasQuest(39946) and instance is not None:
    instance.addProperty("magneCheckpoint:%d" % field, parentID)
