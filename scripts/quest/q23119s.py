# 23119 The Second Mission - start
execfile("scripts/quest/_edelstein_resistance.py")

line(CLAUDINE, "#face2#Hello, #h0#. You're certainly progressing at a good rate. On behalf of the Resistance, thank you for your dedication.", True)
if accept(CLAUDINE, CLAUDINE_RESISTANCE, "#face2#I think you're ready for your second mission. You'll be working with Go see #p2152010# again, who you helped during your first mission. Are you ready?"):
    begin(parentID)
    line(CLAUDINE, "#face2#Although he does not get involved in actual combat, #p2152010# is a very important member of the Resistance. This mission won't be easy, but I trust you can handle it.", True)
    line(CLAUDINE, "#face2#Like before, you need to speak in code to #p2152010#. #bThe Black Wings are 'roaches,' the surveillance tapes are 'dances,' and the supplies are 'naps.'")
    line(CLAUDINE, "#face2#In addition, the Underground Base is 'underground,' and I am 'her.'#k Please remember all of that.")
sm.dispose()
