# Mover (9000234), Character World Leap: the Challenger World Leap to Quanah (GMS v272, friend1112b MoveToQuanahWorld
# 21:43:37-21:44:12; the client then asks for the leap with WORLD_LEAP_IN_GAME_REQUEST, see ChallengerLeap)
from java.time import LocalDateTime, ZoneOffset
from java.time.format import DateTimeFormatter
from net.swordie.ms.client.character.challenger import ChallengerLeap
from net.swordie.ms.constants import QuestConstants
from net.swordie.ms.enums import UIType

MOVER = 9000234
MAPLE_ADMINISTRATOR = 9010000
LEAP_RECORD = QuestConstants.WORLD_LEAP_TRY
CONFIRM_TEXT = "QuanahWorld"

period = ChallengerLeap.leapPeriodEnd(chr)
if period is None:
    line = sm.getRandomNpcDefaultLine(parentID)
    if line is not None:
        sm.setSpeakerID(parentID)
        sm.sendSayOkay(line)
    sm.dispose()

sm.setSpeakerID(0)
sm.setSpeakerType(3)
sm.setParam(4)
sm.setInnerOverrideSpeakerTemplateID(MOVER)
if sm.sendNext("This leap feels a little different than the others!\r\n#r* World Leap Period: Until #r#e" + period + "#k#n#n#k\r\n\r\n#L0##b[World Leap] Challenger World Leap! #k#fs12##bMove to#k#fs16##e#bQuanah#k#n#l\r\n#L1# Delete Promise Ring and Friendship Ring.#l\r\n#L2# Disband Guild or Guild Union.#l") != 0:
    sm.dispose()
if sm.sendNext("#fs12#Would you like to move your current character to #fs16##e#bQuanah World#k#n?\r\n\r\n#b#L0# I want to move this character. #l\r\n#b#L1# I need to think this over.#l\r\n") != 0:
    sm.dispose()
tryTime = LocalDateTime.now(ZoneOffset.UTC).format(DateTimeFormatter.ofPattern("yyMMddHHmmssSSS"))
if sm.getQuestEx(LEAP_RECORD, "ring2025") != "1":
    sm.setQuestEx(LEAP_RECORD, "leapTryTime", tryTime)
sm.setQRValue(LEAP_RECORD, "ring2025=1;leapTryTime=" + tryTime)
sm.sendNext("#h0#, are you sure you want to move your current character? #e#rYou cannot bring Mesos to Quanah World.#n#k\r\n\r\n#r#e* Items and Mesos in your Storage Room will not be transferred with your character. Check your Storage Room one last time.")
sm.sendSay("Listen, before I transfer you to another world, we need to cover the ground rules. ")
sm.setInnerOverrideSpeakerTemplateID(MAPLE_ADMINISTRATOR)
if not sm.sendAskYesNo("If you're considering transferring worlds, listen to what I have to say and decide carefully."):
    sm.dispose()
sm.sendNext("#e#bPrecautions during World Transfer#n#k\r\n\r\n1. You may only transfer to the #r#edeparture/destination world you selected first#n#k, and the departure/destination world #r#ecannot be changed#n#k afterward.\r\n\r\n2. When creating a character, only a #e#rsingle designated character#n#k can move to Quanah.\r\n\r\n3. #e#rIf the world you're leaping to does not have any open character slots, #e#ran extra slot will be added to allow for your transfer. However, if the world leaping to has the #r#emaximum number of characters#k#n already, you will not be able to leap there.#n#k#n#k\r\n\r\n4. Mu Lung Dojo, Donation King, and other ranks/achievements will be reset.\r\n\r\n5. Some quest and friend data will be deleted.\r\n\r\n6. Items stored in the Storage Room will not transfer.\r\n\r\n7. #e#rItems in your Cash Inventory will not transfer.#k#n\r\n\r\n8. You must leave any guilds or guild unions you are in before you can transfer.\r\n\r\n9. Gifts in the homepage Coupon Vault will be deleted, so claim the items before moving, if applicable.\r\n\r\n10. Any Mesos and Maple Points being traded on the Meso Market won't transfer with you. Complete your transactions before transferring worlds.\r\n\r\n11. #fs16##e#rChallenger World and event rewards can't be claimed in the Quanah World after a leap.#n#k#fs12#\r\n\r\n12. Any backgrounds obtained through coupons that are #r#eshared between characters with the same world#k#n will not be transferred.\r\n\r\n13. If you clear an Epic Dungeon in this world, you will not be able to claim the #r#eEpic Dungeon Bonus Rewards#k#n in the destination world.#k#n\r\n\r\n14. #r#eYou cannot take Mesos to Quanah world.#k#n\r\n\r\n15. #r#eCharacters leaping to the Quanah World cannot receive MVP benefits.#k#n\r\n\r\n16. Items like Rebirth Flame and Cubes #r#ecannot be used in the Quanah World.#k#n You can only enhance equipment with the #b#i2833562:# #t2833562##k that can only be acquired in the Quanah World.")
sm.setInnerOverrideSpeakerTemplateID(MOVER)
if sm.sendAskText("#e[Quanah World Leap Guide]#n\r\n\r\n#fs16#When you leap from Quanah to a regular world, #r#eyou can only move to a world of the same type as your previous Challenger World.#n#k#fs12#\r\nIn other words, #bHeroic#k Challenger World characters can move to #r#eHeroic Worlds#n#k, and #bInteractive#k Challenger World characters can move to #r#eInteractive Worlds#n#k.\r\n\r\nIn Quanah, #r#e#fs16#Scrolls, Spell Traces, Bonus Potential Enhance items can't be used. These items will still disappear when they expire.#fs12##n#k They can be used after leaping back to a Regular World.\r\n\r\n#r#e* You cannot bring Mesos to Quanah.#n#k\r\n\r\n#r#e* Characters who leap to Quanah can't return to a Challenger World.#n#k\r\n\r\n#r#e* #fs16##bSkills that can be obtained by progressing through quests like Hero's Echo will have the quest completed and automatically obtained after Quanah World Leap.#r#fs12##n#k\r\n\r\n#r#e#fs16#* You cannot proceed with the Genesis/Destiny awakening quest in Quanah World.#fs12##n#k\r\n\r\n#r#e#fs16#* You cannot equip 23-star or higher equipment in Quanah World.#fs12##n#k\r\n\r\nIf you have reviewed the explanation above and still wish to continue,\r\nenter '#fs16##r#eQuanahWorld#n#k#fs12#' in the text box below.", "", 1, 30) != CONFIRM_TEXT:
    sm.sendSayOkay("\r\nYou can't leap if you don't enter the text exactly.")
    sm.dispose()
sm.setInnerOverrideSpeakerTemplateID(MAPLE_ADMINISTRATOR)
if not sm.sendAskYesNo("Are you SURE you want to transfer, #h0#? Press #b[Yes]#k to proceed with the transfer.\r\n\r\n#e#rOnly one character can leap to Quanah, and once you transfer, there's no going back. Please decide carefully.#n#k "):
    sm.dispose()
sm.sendNext("#e[Active Event Guide]#n\r\n#e#i4310386# #t4310386# will not be transferred.\r\n#e#i4310405# #t4310405# will not be transferred.\r\n#e#i4310483# #t4310483# will not be transferred.\r\n#e#i4310484# #t4310484# will not be transferred.\r\n#e#i4310485# #t4310485# will not be transferred.\r\n\r\n#e#rIf you have any unused or unclaimed coins, please make sure to use them before transferring.")
sm.sendSay("#e[Active Event Guides]#n\r\n#b#e[Training Report]#k#n\r\nYour Combat Training and Special Training levels from the Training Report will not be retained. However, your Combat Training Cards and Special Training Cards will, so use them to set your levels again once you arrive in your new world.#n#k\r\n")
sm.openUI(UIType.WORLD_TRANSFER)
sm.dispose()
