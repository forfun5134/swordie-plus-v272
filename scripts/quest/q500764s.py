# 500764 [Home] Town Meeting (Tales from Home: Episode 1), start at the Caretaker spot (Quest.wz startscript). Its
# only objective is Kenneth's House (64620 dir=1, set there by HomeEpisodes); it ends at Kenneth, and the episode goes
# on with 64620 to 64625 (HomeEpisodes). Placeholder line (QuestInfo text) as GMS's scene isn't known.
from net.swordie.ms.client.character.home import Home
execfile("scripts/quest/_homeEpisode.py")
episode_start(500764, Home.caretakerOf(chr) or 9400920,
              "#b(Placeholder: GMS's lines for this scene aren't known.)#k\r\nPeople in town have been disturbed by a strange "
              "howling that comes every night. An emergency meeting has been convened at Kenneth's house. There's no "
              "time to waste!")
sm.dispose()
