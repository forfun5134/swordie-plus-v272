# 67277 [Sia Astelle] Potion for Your Pains - start
from net.swordie.ms.enums import UIType
SIA_LINE = 45
STORY_LINE = 37
SPROUT_POTION = 2000059
SIA_ASTELLE = 9402210
SIRIUS = 9402216

chr.addItemToInventory(SPROUT_POTION, 100)
sm.completeQuestNoRewards(parentID)
sm.showQuestItemEffect(SPROUT_POTION, 100)
sm.setSpeakerType(3)
sm.setParam(SIA_LINE)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(SIA_ASTELLE)
sm.sendNext("#face10#I thought I was fine when I fell...but it looks I took a little damage... ")
sm.setParam(STORY_LINE)
sm.setInnerOverrideSpeakerTemplateID(SIRIUS)
sm.playExclSoundWithDownBGM("GL_Sia.img/SiaVoice/2/0", 100)
sm.sendSay("#face0#Good... Only scrapes. Here, use this #b#i2000059:# #t2000059:##k to keep them clean.\r\n\r\n#r* (Press the default hotkey (I) to move your potions to a quick slot. You can buy more potions from the merchant in town.)")
sm.setParam(SIA_LINE)
sm.setInnerOverrideSpeakerTemplateID(SIA_ASTELLE)
sm.playExclSoundWithDownBGM("GL_Sia.img/SiaVoice/2/1", 100)
sm.sendSay("#face10#Sirius... Thank you.")
sm.setParam(STORY_LINE)
sm.setInnerOverrideSpeakerTemplateID(SIRIUS)
sm.sendSay("#face0#I put the potion in your inventory. Give it a look.")
sm.openUIWithOption(UIType.ITEM, 2)
sm.closeUI(UIType.STAT)
sm.closeUI(UIType.SKILL)
sm.avatarOrientedRepeat("UI/tutorial.img/Sia/consume", 5000)
sm.dispose()
