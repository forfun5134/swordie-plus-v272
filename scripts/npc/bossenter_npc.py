# Protector General (9201893) - Quanah : Residential Zone: deploys to the Boss Transfer Map and, the first time, explains the boss entry passes
PROTECTOR_GENERAL = 9201893
PARAM_4 = 4
BOX = 37
BOSS_TRANSFER_MAP = 693100011
QUANAH_TUTORIAL = 69469

sm.setSpeakerType(3)
sm.setParam(PARAM_4)
sm.setInnerOverrideSpeakerTemplateID(PROTECTOR_GENERAL)
if sm.sendAskYesNo("Quanah is actively monitoring a number of threats. If we could have your cooperation in preempting said threats, we would be highly appreciative. Of course, Quanah will see to it that you receive the necessary resources to handle the task, as well as commensurate rewards upon mission completion.\r\nWould you like to deploy to face our enemies now?"):
    sm.warp(BOSS_TRANSFER_MAP)
    if sm.getQuestEx(QUANAH_TUTORIAL, "TutoBoss") != "1":
        sm.setParam(BOX)
        sm.setColor(1)
        sm.setInnerOverrideSpeakerTemplateID(PROTECTOR_GENERAL)
        sm.sendNext("#face0#Greetings. I see that this is your first Quanah World boss challenge.")
        sm.sendSay("#face0#Allow me to explain how to challenge bosses in Quanah World.")
        sm.sendSay("#face0#Challenging the bosses in Quanah World is easy...for anyone with #rboss entry pass#k, that is.")
        sm.sendSay("#face0#There are #r2 types#k of boss entry pass.")
        sm.sendSay("#face0#\r\n#i2833474:# #bSilver Entry Pass#k\r\nLotus (Normal/Hard), Damien, Lucid, Will, Gloom, Darknell, Verus Hilla, Guardian Angel Slime, Seren (Normal)\r\n\r\n#i2833475:# #bGold Entry Pass#k\r\nLotus (Extreme), Seren (Hard/Extreme), Black Mage, Kalos, Kaling, First Adversary, Malefic Star, Limbo, Baldrix, Jupiter")
        sm.sendSay("#face0##bSilver Entry Passes#k can be obtained from #rhunting zones and dungeons#k,\r\nand #bGold Entry Passes#k can be obtained from #rIntermediate or higher hunting zones and dungeons#k.\r\nYou can also obtain them as quest rewards.")
        sm.sendSay("#face0#Entry passes #rcannot be traded with other players.#k\r\n\r\n#bThe higher the boss difficulty,#k the more entry passes you'll need.")
        sm.sendSay("#face0#Upon using an entry pass, you can challenge the boss and re-enter for one hour. However, if you challenge another boss or a different difficulty, the time will reset.")
        sm.sendSay("#face0#Collect entry passes through #bhunting and dungeons#k, challenge #bbosses#k with the passes you collect, and become even stronger with the #bequipment and materials#k you get from the bosses!")
        sm.sendSay("#face0#If you have everything you need to challenge the boss you want to fight, you can enter immediately.")
        sm.sendSay("#face0#And when you defeat the boss, you'll get different #rrewards#k, like #bjewels, equipment,#k and even more.")
        sm.sendSay("#face0#You can challenge bosses on your own or as part of a #bparty#k.")
        sm.sendSay("#face0#To enter as a party, #reveryone in the party#k must have the right entry passes for the boss.\r\n\r\n#bEach player will use#k their entry passes.")
        sm.sendSay("#face0#Now go out there, collect passes, and take on those bosses!")
        sm.setQuestEx(QUANAH_TUTORIAL, "TutoBoss", "1")
sm.dispose()
