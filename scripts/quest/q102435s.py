# [Hyper Blink] Unlock Your Hidden Potential!
SPIEGELMANN = 9063175
BOX = 37
BOX_CLOSEABLE = 36
BOX_FLIP = 57
BOX_FLIP_CLOSEABLE = 56
BOX_WIDE = 45
SPECIAL_MEDAL_OF_HONOR = 2631913
GUIDE_UI = 1561
MISSION_UI = 1562
INVENTORY = 0
USE_TAB = 2
INNER_ABILITY = 204
CHARACTER_INFO = 1454
ABILITY = 1460
CLOSING_PAGE = 0
ABILITY_PAGE = 3
ABILITY_VIDEO = "https://g.nexonstatic.com/maplestory/cms/v1/ms-hyper-blink-ability-igv"

from net.swordie.ms.connection.packet import WvsContext

sm.setSpeakerType(3)
sm.setColor(1)
sm.setParam(BOX_CLOSEABLE)
sm.setInnerOverrideSpeakerTemplateID(SPIEGELMANN)
answer = sm.sendAskYesNo("#face0#Before we begin, do you want to see the mission guide I prepared for you?\r\nIf you select #b#eNo#k#n, you'll proceed with the mission right away!")
sm.giveItem(SPECIAL_MEDAL_OF_HONOR, 1)
sm.setQuestEx(parentID, "give", "1")
sm.startQuest(parentID)
if answer:
    sm.playWebVideoAndWait(ABILITY_VIDEO)
sm.setQuestEx(parentID, {"give": "1", "step": "1" if answer else "skip"})
if answer:
    sm.closeUI(GUIDE_UI)
    sm.closeUI(MISSION_UI)
sm.setParam(BOX_WIDE)
sm.setInnerOverrideSpeakerTemplateID(SPIEGELMANN)
sm.sendNext("#face0#At Lv. 50, you'll unlock your #bInner Ability#k, or just #bAbility#k for short.")
if answer:
    chr.write(WvsContext.characterInfoLocal(CLOSING_PAGE))
    sm.moveUI(CHARACTER_INFO, 446, 16)
    sm.closeUI(CHARACTER_INFO)
    chr.write(WvsContext.characterInfoLocal(ABILITY_PAGE))
    sm.moveUI(ABILITY, 920, 316)
    sm.highlightUI(ABILITY, 0, 0, 0, 0)
sm.setParam(BOX_WIDE)
sm.setInnerOverrideSpeakerTemplateID(SPIEGELMANN)
sm.sendSay("#face0#To see it, open your #bCharacter Info window#k and click the #bAbility#k button at the bottom right.")
sm.setParam(BOX_WIDE)
sm.setInnerOverrideSpeakerTemplateID(SPIEGELMANN)
sm.sendSay("#face0#There are many Abilities in the form of effects and stats, but each belongs to one of four ranks: Rare, Epic, Unique, and Legendary.")
sm.setParam(BOX_WIDE)
sm.setInnerOverrideSpeakerTemplateID(SPIEGELMANN)
sm.sendSay("#face0#Let's talk about how to get new Abilities, and how to increase their ranks.")
sm.setParam(BOX_WIDE)
sm.setInnerOverrideSpeakerTemplateID(SPIEGELMANN)
sm.sendSay("#face0#In the Ability pane, click the #bReset#k button to open the reset pop-up window.")
sm.setParam(BOX_WIDE)
sm.setInnerOverrideSpeakerTemplateID(SPIEGELMANN)
sm.sendSay("#face0#To reset Abilities, you'll need #bHonor EXP#k. When you reset, certain set probabilities determine which new Abilities you'll receive.")
sm.setParam(BOX_WIDE)
sm.setInnerOverrideSpeakerTemplateID(SPIEGELMANN)
sm.sendSay("#face0#Each time you reset, there is a chance for your Ability to #bincrease in rank#k.")
sm.setParam(BOX_WIDE)
sm.setInnerOverrideSpeakerTemplateID(SPIEGELMANN)
sm.sendSay("#face0#This means that they #bwill not be changed#k when you #breset#k! This is a crucial tool for getting the Abilities you want, so don't forget it!")
sm.setParam(BOX_WIDE)
sm.setInnerOverrideSpeakerTemplateID(SPIEGELMANN)
sm.sendSay("#face0#Of course, your abilites are all #fc0xFFad90f0#Epic#k right now, which is too low to be locked.\r\nAbilities of #fc0xFFFF9900#Unique rank#k or higher can be locked!")
sm.setParam(BOX_WIDE)
sm.setInnerOverrideSpeakerTemplateID(SPIEGELMANN)
sm.sendSay("#face0#But we can fix that! Normally, you'll earn #bHonor EXP#k, used to reset your Abilities, by obtaining #i2431174:# #b#t2431174:##k items.")
sm.setParam(BOX_WIDE)
sm.setInnerOverrideSpeakerTemplateID(SPIEGELMANN)
sm.sendSay("#face0#But I've given you a #i2631913:# #b#t2631913:##k to use for now.\r\nGo ahead!")
if answer:
    sm.closeUI(INNER_ABILITY)
    sm.closeUI(CHARACTER_INFO)
    sm.clearUIHighlights()
    sm.openUIWithOption(INVENTORY, USE_TAB, 0)
    sm.moveUI(INVENTORY, 562, 100)
    sm.highlightUI(INVENTORY, 20, 94, 221, 472)
    sm.openUI(MISSION_UI)
    sm.moveUI(MISSION_UI, 221, 318)
    sm.hyperBlinkGuideWatch(parentID, "honorItem")
sm.dispose()
