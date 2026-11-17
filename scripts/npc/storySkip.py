# The job story's SKIP / PLAY screen of a class without a tutorial, then the finish of a SKIP (class cards, Lv. 30,
# 2nd job, story quests, summary). See TutorialModule and StorySkipModule.
from net.swordie.ms.client.character import StorySkipModule
from net.swordie.ms.client.character import TutorialModule

TutorialModule.askStoryScreen(sm, chr)
StorySkipModule.run(sm, chr)
