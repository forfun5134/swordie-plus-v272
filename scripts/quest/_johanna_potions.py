# Johanna's scripted talks are the prerequisites for her three potion quests.
JOHANNA_TALKS = (41355, 41361, 41367)
JOHANNA_SPEECH = "24800051"


def record_johanna_talk(quest):
    if not sm.hasQuest(quest):
        return False
    speeches = (sm.getQRValueByKey(quest, "NpcSpeech") or "").strip("/").split("/")
    if JOHANNA_SPEECH not in speeches:
        speeches = [speech for speech in speeches if speech]
        speeches.append(JOHANNA_SPEECH)
        sm.setQRValue(quest, "NpcSpeech", "/".join(speeches))
    if sm.getQRValueByKey(quest, "clear") != "clear":
        sm.setQRValue(quest, "clear", "clear")
    return True
