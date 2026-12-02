# 500765 [Home] The Postcard (Tales from Home: Episode 2), start at the Caretaker spot (Quest.wz startscript). Its
# objective is Lith Harbor (64627 enter=1, set there by HomeEpisodes); it ends at Amy (9400944), who HomeEpisodes
# spawns there, and the episode goes on with 64627 to 64633. Placeholder line (QuestInfo text).
from net.swordie.ms.client.character.home import Home
execfile("scripts/quest/_homeEpisode.py")
episode_start(500765, Home.caretakerOf(chr) or 9400920,
              "#b(Placeholder: GMS's lines for this scene aren't known.)#k\r\nOn the back of the postcard Alvin and Amy's parents "
              "sent was a picture with palm trees and old-style buildings with a beach in the background. Odds are "
              "good the photo was taken at either Lith Harbor, Gold Beach Resort, or Commerci. Since Lith Harbor is "
              "closest, it seems like a good place to start your search.")
sm.dispose()
