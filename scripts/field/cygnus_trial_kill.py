# Death script of Inner Darkness (8645283), set by enter_993166560: marks the Advanced Knighthood trials (36507-36511)
# and sends the knights back to Ereve.
TRIALS = (36507, 36508, 36509, 36510, 36511)
EREVE = 130000000
RETURN_DELAY = 2300

for c in list(field.getChars()):
    csm = c.getScriptManager()
    if any(c.hasQuestInProgress(trial) for trial in TRIALS):
        for trial in TRIALS:
            csm.setQRValue(trial, "kill", "1")
    csm.invokeAfterDelay(RETURN_DELAY, "warp", EREVE, 0)
