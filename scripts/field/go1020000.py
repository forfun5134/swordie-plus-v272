# Split Road of Destiny (1020000)
SUGAR = 1541022
SUGAR_QUEST = 36304
JOB_QUEST = 36307
FIRST_VISIT_KEY = "1020000_first"
POPUP_MS = 1200
POPUP_GAP_MS = 2300

sm.showEffect("Map/Effect.img/maplemap/enter/1020000")
sm.log.info("[{}] Managed to enter map".format(
    chr.getName()))
if sm.getFieldID() == 1020000 and sm.hasQuestCompleted(SUGAR_QUEST) and not sm.hasQuestCompleted(JOB_QUEST)         and sm.getQuestEx(SUGAR_QUEST, FIRST_VISIT_KEY) != "1":
    sm.addPopUpSay(SUGAR, POPUP_MS, "#face0#Explorers have five different job paths.", "")
    sm.invokeAfterDelay(POPUP_GAP_MS, "addPopUpSay", SUGAR, POPUP_MS,
                        "#face0#If you want to know about a path, just click on the Job Instructor!", "")
    sm.setQuestEx(SUGAR_QUEST, FIRST_VISIT_KEY, "1")
# Explorer story: the destroyed Maple Island's copy of this map (1120000) - water for the burning Maple Tree
# (32317 The Girl and the Maple Tree, 32318 Wounded Hands)
if sm.getFieldID() == 1120000:
    for quest, bucket in ((32317, 4033894), (32318, 4033896)):
        if sm.hasQuest(quest) and not sm.hasItem(bucket):
            sm.giveItem(bucket)
            sm.chatScript("You fill the bucket with water from the stream.")

