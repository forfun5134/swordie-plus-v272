# id 22712 (Check Yourself 2), field 331001000
sm.setSpeakerType(3)
sm.setParam(36)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(1531001) # Jay
sm.sendNext("Actually, wait. Let me get a preliminary physical reading right now.")
sm.sendSay("#face3#What are you doing, K? You gotta up your 1st Job #bSkill Levels#k. Are you finally slipping?")
sm.sendSay("#face2#You know you can assign skills to any hotkey you want, right?")
sm.setInnerOverrideSpeakerTemplateID(1531052) # Kinesis
sm.sendSay("#face2#Someone has to make sure you're paying attention.\r\n\r\n#fc0xFFbfbfbf#(Use all of your SP to increase your Skill Levels and then speak to Jay again.)#k")
sm.progressMessageFont(3, 20, 20, 0, "Level up to increase your stats and skill levels.")
sm.openUI(2)
sm.levelUntil(11) # Jay's Gripe (22720) needs Lv. 11
sm.playExclSoundWithDownBGM("Voice3.img/Kinesis/guide_03", 100)
sm.completeQuest(parentID)
sm.setInnerOverrideSpeakerTemplateID(1531001) # Jay
sm.sendPrev("Geez, you rebounded from your training super fast. I don't understand how you're in such good shape.")
