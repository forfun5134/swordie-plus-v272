if "exp3=1" not in sm.getQRValue(23007):
    sm.sendNext("#face0#Aw shucks. You're so good at this game!")
    sm.sendSay("#face0#Heehee. I'll come up with a good spot next time.")
    sm.giveExp(3)
    sm.addQRValue(23007, "exp3=1")
else:
    sm.sendNext("Hehehe... I should have hidden somewhere else.")
