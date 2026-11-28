# A revived event story quest with no script of its own (RevivedStoryQuests): the client won't offer or hand in a
# quest whose Quest.wz dates are long past, so its Quest.wz dialogue (Say.img) plays from here instead.
if startQuest:
    sm.questStartDialogue(parentID, questNpc)
else:
    sm.questEndDialogue(parentID, questNpc)
sm.dispose()
