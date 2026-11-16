if "exp4=1" not in sm.getQRValue(23007):
    sm.sendNext("#face0#D'oh! You found me. But I'm tiny! Are you a hide-and-seek genius or something?")
    sm.sendSay("#face0#Oh, well. I think I've earned a treat for lasting this long.")
    sm.giveExp(3)
    sm.addQRValue(23007, "exp4=1")
else:
    sm.sendNext("Drats. Might as well eat another piece of candy.")
