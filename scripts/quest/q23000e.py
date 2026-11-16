# 23000 Spill It, Headmaster! - end
execfile("scripts/quest/_edelstein_resistance.py")

line(FERDI, "#face0#Ah, you're back, young #h0#! And how do you feel? Did you enjoy helping others?", True)
prompt(0, FERDI_NPC, BOX_THOUGHT)
sm.sendSay("\r\n#L0##rIt's amazing! A few tasks and Edelstein's better than ever!#k#b#l\r\n#L1#Ugh, why can't they help themselves? I'm SO over this.#l#L2#Meh, whatever. I'm ready for a nap.#l")
line(FERDI, "#face0#I suspected you might feel that way, #h0#.", True)
sm.completeQuest(parentID)
sm.dispose()
