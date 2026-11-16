# 38805 [Heliseum] Another World
from net.swordie.ms.connection.packet.field import ScenePacket
BOX = 37
NEINHEART = 3001120

sm.lockInGameUI(True, False)
sm.setSpeakerType(3)
sm.setParam(BOX)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(NEINHEART)
sm.sendNext("You're here. Shall we continue discussing the other worlds?")
sm.sendSay("According to our records, I have no doubt that there are other worlds outside of Maple World. One of them is a place called #bGrandis#k.")
sm.getChr().write(ScenePacket.illustrationShow("00", "Effect/Direction38.img/helisium_2023/illust/0", True, 0, -80, 0, 1500, False, -1, 255))
sm.sendDelay(4000)
sm.sendNext("As I said, there are already people from Grandis in Maple World. Among them are people #bwho have formed friendly relations with our Alliance#k, a race called the #bNova#k.")
sm.sendSay("We've been... united under a common enemy, #rCommander Magnus#k, who works for the Black Mage. He is a traitor to the Nova. ")
sm.sendSay("Until now, we've been too preoccupied with our own problems in Maple World to notice. But it seems #rthis threat from another world has been lurking just out of sight the whole time#k.")
sm.sendSay("Now that we're aware of the problem and on good terms with the Nova, we intend to rectify the oversight and learn all we can about Grandis. ")
sm.getChr().write(ScenePacket.illustrationRemove("00", 1000))
sm.sendDelay(1500)
sm.sendNext("Which brings me to why we asked you here. I'm looking for someone to take on this mission. ")
sm.startQuest(parentID)
sm.completeQuest(parentID)
sm.lockInGameUI(False, True)
sm.dispose()
