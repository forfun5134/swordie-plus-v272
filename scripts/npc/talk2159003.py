if "exp1=1" not in sm.getQRValue(23007):
    sm.sendNext("#face0#Eep! Aw, man.")
    sm.sendSay("#face0#If only this cart had been a little bigger...")
    sm.sendSay("#face0#Have you found Ulrika and Von yet? Ulrika thinks she's good at this game, but Von's the real pro.")
    sm.giveExp(5)
    sm.addQRValue(23007, "exp1=1")
else:
    sm.sendNext("#face0#Have you found Ulrika and Von yet? Ulrika thinks she's good at this game, but Von's the real pro.")
