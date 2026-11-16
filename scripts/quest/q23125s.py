# 23125 Delivering the Test Subject's Medicine - start
execfile("scripts/quest/_edelstein_resistance.py")

if accept(CLAUDINE, CLAUDINE_RESISTANCE, "#face2##h0#, before you begin your next mission, I have a small favor to ask. There won't be any fighting... You just have to deliver some medicine and other supplies."):
    begin(parentID)
    line(CLAUDINE, "#face2#Please take the supplies I just gave you and go to the contact point behind the phone booth at the #b#m310030110##k. ", True)
    line(CLAUDINE, "#face2#Hand over the supplies to the undercover #bResistance secret agent#k there.")
    line(CLAUDINE, "#face2#The agent usually doesn't come into town. Actually he's supposed to be out traveling the world as his alibi, so he can't enter Edelstein even if he wanted to. ")
    line(CLAUDINE, "#face2#Thanks. Please take care of it as soon as you can.")
sm.dispose()
