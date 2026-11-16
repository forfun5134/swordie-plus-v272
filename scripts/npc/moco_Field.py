sm.setSpeakerID(1540446)
sel = sm.sendNext("Wanna go back to the Conference Pavilion?\r\n\r\n#b#L0#Yeah, let's go. #l\r\n#L1#Not just yet.")
if sel == 0:
    sm.sendNext("Hang on, I want to remember this place...")
    sm.warp(913050010, 0)
sm.dispose()
