execfile("scripts/quest/_dialogue.py")
import time

TENGU = 9113000
TRIAL_REWARDS = 58791
CROWS_TEST = 800026100
DAILY_CLEARS = 5
EXPLAIN = 0
ALONE = 1
PARTY = 2
NOTHING = 9
MENU = "#face0##e<Trial of the Crow>#n\r\nWill you take the test now?\r\n#L0# Listen to an explanation of the trial.#l\r\n#L1# Attempt it alone.#l\r\n#L2# Attempt it as a party.#l\r\n#L9# Nothing right now.#l"


def crowTrialMenu():
    sel = EXPLAIN
    while sel != ALONE:
        boxSpeaker(TENGU, BOX, 1)
        sel = sm.sendNext(MENU)
        if sel == NOTHING:
            sm.dispose()
    today = time.strftime("%y/%m/%d")
    if sm.getQuestEx(TRIAL_REWARDS, "lastDate") != today:
        sm.setQuestEx(TRIAL_REWARDS, "lastDate", today)
        sm.setQuestEx(TRIAL_REWARDS, "ClearCount", "0")
    if int(sm.getQuestEx(TRIAL_REWARDS, "ClearCount") or 0) >= DAILY_CLEARS:
        sm.dispose()
    sm.warpInstanceIn(CROWS_TEST, 0)
    sm.dispose()
