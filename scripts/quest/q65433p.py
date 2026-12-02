# 65433 [Home] Gold Beach's Famous Juice: the talk with Little Richie (Quest.wz npcSpeech 0, script q65433p): he hands
# over the Golden Fruit Juice (4036670) the quest asks for. Placeholder line (QuestInfo text) as GMS's isn't known.
execfile("scripts/quest/_homeEpisode.py")
JUICE = 4036670
if not sm.hasItem(JUICE) and not sm.canHold(JUICE):
    sm.chat("Make room in your Etc inventory for the juice.")
else:
    episode_line(1082002, "#b(Placeholder: GMS's lines for this scene aren't known.)#k\r\nGo to Gold Beach Resort and pick up "
                          "some Tropical Fruit Juice for Amy.")
    if not sm.hasItem(JUICE):
        sm.giveItem(JUICE)
    value = sm.getQRValue(parentID) or ""
    done = [m for m in value[len("NpcSpeech="):].split("/") if m] if value.startswith("NpcSpeech=") else []
    if "10820021" not in done:
        done.append("10820021")
    sm.setQRValue(parentID, "NpcSpeech=" + "/".join(done))
sm.dispose()
