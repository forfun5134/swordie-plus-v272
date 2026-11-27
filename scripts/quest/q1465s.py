# 1465 5th Job: Record of Power, start
from net.swordie.ms.connection.packet import NpcNoticePacket
from net.swordie.ms.connection.packet.field import FieldPacket
from net.swordie.ms.enums import UIType
from net.swordie.ms.world.field.fieldeffect import FieldEffect

MEMORY_KEEPER = 2140001
SPIEGELETTE = 9063744
BOX = 37
BOX_ASKING = 36
ARCANE_STONE_EXP_POTION = 2435902
ARCANE_STONE_EXP_POTIONS = 5
V_MATRIX_CHECK = 500631
MAPLE_GUIDE_5TH_JOB = 102620
MAPLE_GUIDE_ARCANE = 102619
FIFTH_JOB_SCREEN = "Effect/5skill.img/screen"
FIFTH_JOB_SOUND = "Sound/SoundEff.img/5thJob"
FIFTH_JOB_CHARACTER_EFFECT = "Effect/5skill.img/character_delayed"
V_MATRIX_VIDEO = "https://g.nexonstatic.com/maplestory/cms/v1/ms-hyper-blink-v-matrix-igv"
V_MATRIX_TUTORIAL_SEEN = "2"
# Spiegelette's Hyper Blink notice at the screen edge, listed, as GMS shows it once the 5th job is done
HYPER_BLINK_NOTICE_TITLE = "Hyper Blink"
HYPER_BLINK_NOTICE_MS = 10000
HYPER_BLINK_NOTICE_ID = 2
GREATER_POWER_NOTICE = "Now that you've completed your 5th Job Advancement, you can start the #rA Greater Power#k quest.\r\nWhat do you say? Ready to dive in?"

sm.setSpeakerType(3)
sm.setParam(4)
sm.setInnerOverrideSpeakerTemplateID(MEMORY_KEEPER)
sm.sendNext("The three Arcane Stones will guide you to a new power.")
if sm.sendAskYesNo("Now, close your eyes. I will awaken the new potential in your power.\r\n\r\n#b(Press OK to complete your 5th job advancement.)"):
    sm.giveItem(ARCANE_STONE_EXP_POTION, ARCANE_STONE_EXP_POTIONS)
    sm.setQuestEx(parentID, "phase", "1")
    chr.getJobHandler().GiveVSkills(chr)
    sm.setQuestEx(parentID, "phase", "2")
    sm.setQuestEx(parentID, "new", "1")
    sm.setQuestEx(parentID, "new2", "1")
    sm.setQuestEx(parentID, "new3", "1")
    sm.completeQuestNoCheck(parentID)
    sm.setQuestEx(V_MATRIX_CHECK, "vcheck", "1")
    chr.write(FieldPacket.fieldEffect(FieldEffect.topScreen(FIFTH_JOB_SCREEN)))
    sm.playSound(FIFTH_JOB_SOUND)
    sm.avatarOriented(FIFTH_JOB_CHARACTER_EFFECT)
    sm.setQuestEx(MAPLE_GUIDE_5TH_JOB, "5step", "5")
    sm.setQuestEx(MAPLE_GUIDE_ARCANE, "m1", "3")
    if sm.getQuestEx(MAPLE_GUIDE_ARCANE, "m2") == "":
        sm.setQuestEx(MAPLE_GUIDE_ARCANE, "m2", "1")
    sm.setQuestEx(MAPLE_GUIDE_ARCANE, "arcane", "1")
    chr.write(NpcNoticePacket.show(NpcNoticePacket.Notice(SPIEGELETTE, HYPER_BLINK_NOTICE_TITLE, HYPER_BLINK_NOTICE_MS,
            GREATER_POWER_NOTICE, HYPER_BLINK_NOTICE_ID, True)))
    sm.sendNext("You can use the Arcane Stones to accumulate hunting EXP. Once you've accumulated enough through the Arcane Stone, you'll gain your EXP in the form of an EXP potion.")
    sm.sendSay("You have a skill that only you can use. Please check it out.")
    sm.openUI(UIType.V_MATRIX)
    sm.setParam(BOX)
    sm.setColor(1)
    sm.setInnerOverrideSpeakerTemplateID(SPIEGELETTE)
    sm.sendSay("#face0#You've completed your 5th Job Advancement! Amazing! You can now use the #bV Matrix#k.")
    sm.setParam(BOX_ASKING)
    if sm.sendAskYesNo("#face0#Would you like to view the tutorial for the V Matrix?\r\n#r* Press 'Yes' to play the tutorial video."):
        sm.playWebVideoAndWait(V_MATRIX_VIDEO)
        sm.setQuestEx(MAPLE_GUIDE_ARCANE, "m2", V_MATRIX_TUTORIAL_SEEN)
sm.dispose()
