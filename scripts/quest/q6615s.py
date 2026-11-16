# 6615 Teaching Link Skill - start
from net.swordie.ms.client.character.modules import LinkSkillsModule
from net.swordie.ms.loaders import StringData
execfile("scripts/quest/_dialogue.py")

MAPLE_MAILBOX = 9010023

link = StringData.getSkillStringById(LinkSkillsModule.ownLink(chr))
name = link.getName() if link is not None else "Link Skill"
npcSpeaker(MAPLE_MAILBOX, NOT_CANCELLABLE)
sm.sendNext("You can teach the Link Skill #b#e" + name + "#n#k to a different character in the same world.\r\nLog in to the character you would like to learn it as and use the #b#eLink Manager#n#k skill.")
sm.startQuest(parentID)
sm.dispose()
