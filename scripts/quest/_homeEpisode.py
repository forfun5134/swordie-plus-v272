# Shared by the [Home] story episodes' quest scripts (HomeEpisodes.java). GMS's lines for these scenes aren't known,
# so a step whose text is marked UNKNOWN_LINE says nothing and only moves the quest on; a known line is said in box
# chat with param 0x25 and the step's NPC as the inner speaker (as GMS's Home lines). Item hand-ins take the items
# Quest.wz's Check asks for (the server only runs an end script once they're there).

UNKNOWN_LINE = "#b(Placeholder: GMS's lines for this scene aren't known.)#k"


def episode_line(npc, text):
    if text.startswith(UNKNOWN_LINE):
        return
    sm.resetParam()
    sm.setBoxChat()
    sm.setParam(0x25)
    sm.setInnerOverrideSpeakerTemplateID(npc)
    return sm.sendNext(text)


def episode_start(quest, npc, text):
    """Starts the step with its line (nothing if it's already started or done)."""
    if sm.hasQuest(quest) or sm.hasQuestCompleted(quest):
        return False
    episode_line(npc, text)
    had_start = sm.getQRValue(quest, "start") == "1"
    sm.startQuestNoCheck(quest)
    if had_start:
        # the record's start=1 also shows the step's NPC (Npc.wz conditions, e.g. Alvin for 65433); starting the
        # quest sends its record without it, so the client hid the NPC the step is handed in to
        sm.setQRValue(quest, "start", "1")
    return True


def episode_end(quest, npc, text, items=()):
    """Hands the step in: its line, the items Check asks for, the quest-complete effect."""
    if not sm.hasQuest(quest):
        return False
    for item, count in items:
        if not sm.hasItem(item, count):
            return False
    episode_line(npc, text)
    # completed first, then the items taken: sm.completeQuest checks the Check items, so taking them first left the
    # step in progress with the items gone
    if not sm.isComplete(quest) or not sm.completeQuestNoCheck(quest):
        return False
    for item, count in items:
        sm.consumeItem(item, count)
    sm.showQuestCompleteEffect()
    return True


def episode_scene(quest, npc, text):
    """A step that is only a scene (its Check has no end condition): started and completed at once."""
    if sm.hasQuestCompleted(quest):
        return False
    episode_line(npc, text)
    if not sm.hasQuest(quest):
        sm.startQuestNoCheck(quest)
    if sm.completeQuest(quest):
        sm.showQuestCompleteEffect()
        return True
    return False
