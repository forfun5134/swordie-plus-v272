# 67289 [Sia Astelle] The Power of Starlight 1 - start
from net.swordie.ms.enums import UIType
STORY_LINE = 37
SIA_LINE = 45
SHINING_CELESTIAL_LIGHT = 1253000
ZODIAC_COMPASS = 1352870
SIA_ASTELLE = 9402210
SIRIUS = 9402216

sm.setSpeakerType(3)
sm.setParam(STORY_LINE)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(SIRIUS)
sm.sendNext("#face0#While you were able to find Antares without issue, you may not always be so lucky.")
sm.sendSay("#face0#If it comes to it, promise me that you'll harness the power of starlight to protect yourself.")
sm.setParam(SIA_LINE)
sm.setInnerOverrideSpeakerTemplateID(SIA_ASTELLE)
sm.sendSay("#face10#I will.")
sm.setParam(STORY_LINE)
sm.setInnerOverrideSpeakerTemplateID(SIRIUS)
sm.sendSay("#face0#Ah, speaking of, you misplaced your Compass earlier. You'll have a hard time wielding the guiding the stars with only your Celestial Light.")
sm.sendSay("#face0#Be more careful with it in the future.")
sm.giveAndEquip(ZODIAC_COMPASS)
sm.setQRValue(parentID, "first", "1")
sm.openUIWithOption(UIType.EQUIP, 0)
sm.sendSay("#face0#And...the constellations created a new Celestial Light for you, to grant you greater control over the power of starlight. Wield it wisely.\r\n\r\n#r* Use the default key binding (K) to open the skill window and distribute skill points (SP).\r\nAssign any frequently used skills to your quick slots.")
sm.setParam(SIA_LINE)
sm.setInnerOverrideSpeakerTemplateID(SIA_ASTELLE)
sm.sendSay("#face11#Thank you, Sirius.")
sm.setQRValue(parentID, "receive=1;first=1")
sm.closeUI(UIType.EQUIP)
chr.addItemToInventory(SHINING_CELESTIAL_LIGHT, 1)
sm.openUIWithOption(UIType.ITEM, 1)
sm.completeQuestNoRewards(parentID)
sm.showQuestItemEffect(SHINING_CELESTIAL_LIGHT, 1)
sm.avatarOrientedRepeat("UI/tutorial.img/Sia/equip", 7000)
sm.dispose()
