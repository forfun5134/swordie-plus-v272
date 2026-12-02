# 65445 [Home] The First and Last Paycheck: auto-start at the Caretaker spot once 65443 is done (Quest.wz Check). The
# Beach Townhouse blueprint (QuestInfo 2: "you were given a blueprint for a Beach Townhouse"; 2631801) and, by
# HomeEpisodes, the Beach Townhouse parts (MapleStory Wiki: completing this quest). Placeholder line (QuestInfo text).
from net.swordie.ms.client.character.home import Home
execfile("scripts/quest/_homeEpisode.py")
BLUEPRINT = 2631801
if not sm.canHold(BLUEPRINT):
    sm.chat("Make room in your Use inventory for your paycheck.")
elif episode_scene(65445, Home.caretakerOf(chr) or 9400920,
                   "#b(Placeholder: GMS's lines for this scene aren't known.)#k\r\nAs payment for your services at Amy's cafe, you "
                   "were given a bluepring for a #bBeach Townhouse#k.\r\n\r\nIt would be pretty cool to have a place by "
                   "the sea to invite friends to. You could even invite Amy!"):
    sm.giveItem(BLUEPRINT)
sm.dispose()
