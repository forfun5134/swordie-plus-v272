# Lethe story: [Lethe] Slipping Through the Cracks. End
from net.swordie.ms.connection.packet.field import ScenePacket
execfile("scripts/quest/_lethe_story.py")
GOLEM_FRAGMENTS = (4000022, 4000025, 4000672, 4000671, 4000177)
STORY_EXP = 73044
BRUCE_SCENE = 3007145
QUEST_37220 = 37220

sm.setSpeakerType(3)
sm.setParam(BOX_CLOSEABLE)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(BRUCE_SCENE)
sm.sendNext("#face0#Oh, you're back already? I shouldn't have expected anything less from an explorer handpicked by Athena Pierce!")
sm.sendSay("#face0#Let's take a looksie here...")
sm.sendSay("#face0#Hmm...")
sm.lockInGameUI(True, False)
sm.getChr().write(ScenePacket.illustrationShow("00", "Effect/Direction48.img/lethe/illust/3/0", True, 0, 0, 0, 1000, False, -1, 255))
sm.sendDelay(1200)
sm.setParam(BOX)
sm.setInnerOverrideSpeakerTemplateID(BRUCE_SCENE)
sm.sendNext("#face0#Just like I thought. Some kind of strange magic is disrupting the spells animating the golems... It's unlike anything I've seen before. Unstable, even.")
sm.sendSay("#face0#Good news--it'll take a little research, but I think we can find a way to remove this magic and repair the golems. Bad news--I think we can find a way to remove this magic, but it'll take a little research.")
sm.getChr().write(ScenePacket.illustrationRemove("00", 1000))
sm.sendDelay(1200)
sm.lockInGameUI(False, True)
sm.completeQuest(QUEST_37220)
sm.giveExp(STORY_EXP)
sm.setQuestEx(QUEST_37220, "exp", "give")
for fragment in GOLEM_FRAGMENTS:
    sm.consumeItem(fragment, 1)
