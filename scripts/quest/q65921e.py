# 65921 That's Just My Two Pills - Shang Xuan, Xuanshan School
execfile("scripts/quest/_moxuan_story.py")
TRAINING_IN_THE_YARD = 65922
EXP_REWARD = 589
TUTORIAL_TARGET_QUEST = 1951
ELDER_VOICE = "VoiceWz2.img/Mukhyun/K/Male/3"

line(MO_XUAN, "#face2#Wow! I feel like I could train for three days and nights straight.", True, param=BOX_CLOSEABLE)
line(SHANG_XUAN, "#face0#I'm glad to hear that. We have plenty more, so help yourself.", param=BOX_CLOSEABLE)
sm.systemMessage("You can always buy restoration potions from the General Store in town.")
sm.setQuestEx(parentID, "item", "1")
sm.giveItem(VITALITY_PILL)
sm.completeQuest(parentID)
sm.giveExp(EXP_REWARD)
sm.startQuest(TRAINING_IN_THE_YARD)
sm.sendSay("#face0#Hm.")
line(MO_XUAN, "#face1#Master?", param=BOX_CLOSEABLE)
line(SHANG_XUAN, "#face0#I'm truly glad that you returned safely. You've done me proud.", param=BOX_CLOSEABLE)
line(MO_XUAN, "#face1#Thank you for the trust you've placed in me.", param=BOX_CLOSEABLE)
line(SHANG_XUAN, "#face0#Haha. You've grown up so fast. Now hurry along. Your brothers and sisters are waiting for you.", voice=ELDER_VOICE)
sm.setQuestEx(TUTORIAL_TARGET_QUEST, "targetMapID", str(XUANSHAN_TOWN))
sm.setQuestEx(TUTORIAL_TARGET_QUEST, "questID", "0")
sm.dispose()
