# 23003 Request from a Doctor - start
execfile("scripts/quest/_edelstein_resistance.py")

line(CLAUDINE, "#face11#Hello, #h0#. Is something wrong? Are you in need of a check-up?", True)
line(CLAUDINE, "#face11#...I see. The headmaster's sent you to help people. So you've reached that age already, hm?")
line(CLAUDINE, "#face11#Well, perfect timing. I could use an assistant. Please gather some #t2022712#s from the trees around town.")
if confirm(CLAUDINE, CLAUDINE_NPC, "#face11#They don't taste like much, but they make quite effective medicine. Will you assist me?"):
    line(CLAUDINE, "#face11#Thank you. #rShake the trees by hitting them with regular attacks#k, and they'll drop #t4034738#s. Please fetch me #b2#k of them.", True)
    line(CLAUDINE, "#face11#The trees look like this: #i3800090#.\r\nYou'll find them around the town and in the park.", param=BOX_CLOSEABLE_WIDE)
    begin(parentID)
sm.dispose()
