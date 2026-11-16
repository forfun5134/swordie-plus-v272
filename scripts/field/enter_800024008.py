# Moonlight Bamboo Grove : Crow's Test (800024008)
TENGU = 9113000
BOX = 37
BOX_CLOSEABLE = 36
THE_FINAL_TEST = 58779
THE_CROW_S_TEST = 800024500
TALK_TO_TENGU = 1
MENU = "#face0#(It's Tengu! You should talk to him.)\r\n#L1# Talk to Tengu. #r(The Tengu boss battle will begin.)#k#l\r\n#L9# Nothing right now.#l"

sm.lockInGameUI(False, True)
while True:
    sm.setSpeakerType(3)
    sm.setParam(BOX)
    sm.setColor(1)
    sm.setInnerOverrideSpeakerTemplateID(TENGU)
    if sm.sendNext(MENU) != TALK_TO_TENGU:
        sm.dispose()
    if sm.isPartyLeader():
        break
    sm.setParam(BOX_CLOSEABLE)
    sm.setInnerOverrideSpeakerTemplateID(TENGU)
    sm.sendSayOkay("#face0#(Only a party leader can make that request.)")
sm.setQuestEx(THE_FINAL_TEST, "firstEnter", "1")
sm.warpInstanceIn(THE_CROW_S_TEST, 0)
sm.dispose()
