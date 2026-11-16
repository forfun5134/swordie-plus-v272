# 36512 [Cygnus Knights] Urgent Mission (Wiz the Librarian, end)
BOX_CLOSEABLE = 36
WIZ_THE_LIBRARIAN = 2040052

sm.setSpeakerType(3)
sm.setParam(BOX_CLOSEABLE)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(WIZ_THE_LIBRARIAN)
sm.sendNext("#face0#Oh, you must be the Cygnus Knight I've been waiting for. Bad news, I'm afraid... \r\nBefore you arrived, #bstrangers#k showed up and took the book away.")
sm.completeQuest(parentID)
sm.giveExp(277030)
sm.dispose()
