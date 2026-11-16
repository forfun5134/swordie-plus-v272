# 23111 Sending a Warning - start
execfile("scripts/quest/_edelstein_resistance.py")

line(CLAUDINE, "#face1#Bad news. The Black Wings have eyes on one of our members. Let me show you who it is.", True)
line(CLAUDINE, "#face1##i3800087#\r\n#e#p2152010#")
line(CLAUDINE, "#face2#You probably don't know him very well, since you just joined. #b#p2152010# is a member of the Resistance#k, although he's not as active as other members.")
line(CLAUDINE, "#face2#He supports the Resistance by means outside combat since he's so old.")
line(CLAUDINE, "#face2#I think the Black Wings are suspicious of the items that #p2152010# is purchasing on our behalf. I'm sure of it.")
if accept(CLAUDINE, CLAUDINE_RESISTANCE, "#face2#Please, let #p2152010# know of this. Tell him to be careful."):
    begin(parentID)
    line(CLAUDINE, "#face2##bPlease tell #p2152010# about the Black Wings's surveillance#k. You'll have to talk to him in code. Otherwise, you might compromise all of us.", True)
    line(CLAUDINE, "#face2##bThe Black Wings are 'roaches,' the surveillance tapes are 'dances,' and the supplies are 'naps.'#k Please use the codes appropriately to give him the message.")
sm.dispose()
