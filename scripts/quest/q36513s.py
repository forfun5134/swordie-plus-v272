# 36513 [Cygnus Knights] Wiz the Librarian
BOX_CLOSEABLE = 36
WIZ_THE_LIBRARIAN = 2040052
BOX_FLIP_CLOSEABLE = 56
OUTSKIRTS_OF_LUDIBRIUM = 993166426

sm.setSpeakerType(3)
sm.setParam(BOX_CLOSEABLE)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(WIZ_THE_LIBRARIAN)
sm.sendNext("#face0#I knew those #rstrangers were suspicious#k, but they didn't take no for an answer.")
sm.setParam(BOX_FLIP_CLOSEABLE)
sm.sendSay("What strangers? Where's the book?")
sm.setParam(BOX_CLOSEABLE)
sm.setInnerOverrideSpeakerTemplateID(WIZ_THE_LIBRARIAN)
sm.sendSay("#face0#None of them gave their names. They simply walked in and demanded it.")
sm.sendSay("#face0#I told them I had it reserved for the knights, but...\r\nThey said #bthe knights were all untrustworthy,#k and that they would keep it safe instead of you. I couldn't have stopped them by myself...")
sm.setParam(BOX_FLIP_CLOSEABLE)
sm.sendSay("Who are they? How do you think they knew about the book?")
sm.setParam(BOX_CLOSEABLE)
sm.setInnerOverrideSpeakerTemplateID(WIZ_THE_LIBRARIAN)
sm.sendSay("#face0#They dressed like ordinary people, but they wore... strange devices. Two of them seemed particularly close with animals.")
sm.sendSay("#face0#They had sharp eyes. Like the eyes of the #bEdelstein Resistance fighters#k. ")
sm.sendSay("#face0#As for the book, it's #bvery old#k. We recently found it on an ancient shelf, here in the library.")
sm.sendSay("#face0#I tried to read it, but the language is foreign to me. I do recall hearing that the #rBlack Wings#k were trying to steal it, which is why the knights decided to retrieve it first.")
sm.setParam(BOX_FLIP_CLOSEABLE)
sm.sendSay("#fc0xFFbfbfbf#(Strange devices, fighters, people who are close with animals...?)")
sm.sendSay("How long has it been since they left here?")
sm.setParam(BOX_CLOSEABLE)
sm.setInnerOverrideSpeakerTemplateID(WIZ_THE_LIBRARIAN)
sm.sendSay("#face0#Not long. They took the book just before you came! You actually might still be able to catch them.")
if sm.sendAskAccept2("#face0#I'll show you the direction they went. Please hurry!\r\n\r\n#b(* If you accept, you will move to track the book's whereabouts.)"):
    sm.warp(OUTSKIRTS_OF_LUDIBRIUM)
sm.dispose()
