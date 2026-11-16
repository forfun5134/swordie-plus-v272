if "exp2=1" not in sm.getQRValue(23007):
    sm.sendNext("#face0#What? How'd you find me up here? Ugh...")
    sm.sendSay("#face0#Have you found Jun and Von yet? Von's tricky so keep your eyes open.")
    sm.giveExp(5)
    sm.addQRValue(23007, "exp2=1")
else:
    sm.sendNext("#face0#Have you found Jun and Von yet? Von's tricky so keep your eyes open.")
