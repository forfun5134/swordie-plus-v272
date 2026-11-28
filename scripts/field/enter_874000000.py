# Momijigaoka (874000000): a player who took Ayame's Investigation (65510) before its start script opened her shrine
# mission gets the record value that lets 65511 Ambush the Oda start.
execfile("scripts/quest/_asura.py")

if (sm.hasQuest(AYAMES_INVESTIGATION) or sm.hasQuestCompleted(AYAMES_INVESTIGATION)) \
        and sm.getQRValueByKey(ASURA_RECORD, "field") != "1":
    sm.setQuestEx(ASURA_RECORD, "field", "1")
sm.dispose()
