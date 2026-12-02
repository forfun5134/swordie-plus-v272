# 501024 [Home] Unquenched Thirst (auto-start at the Caretaker spot, Quest.wz startscript). The episode is 65433 to
# 65444: this sets 65433 start=1 (Alvin in the square, Npc.wz condition2). It has no end condition in Quest.wz, so
# the Caretaker spot takes it at once, as the other episodes' opening quests end at their first step. Placeholder line (QuestInfo text).
from net.swordie.ms.client.character.home import Home
execfile("scripts/quest/_homeEpisode.py")
if episode_start(501024, Home.caretakerOf(chr) or 9400920,
                 "#b(Placeholder: GMS's lines for this scene aren't known.)#k\r\nIt's another lovely day in Querencia, yet Amy "
                 "stands by the plaza fountain looking tired and distressed. Something must be wrong."):
    sm.setQRValue(65433, "start", "1")
sm.dispose()
