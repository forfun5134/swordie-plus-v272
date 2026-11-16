# 23126 The Third Mission - start
execfile("scripts/quest/_edelstein_resistance.py")
NEGLECTED_PARK = 931000440

line(CLAUDINE, "#face2#Then shall we get started on the third mission? We need to...", True)
line(CLAUDINE, "#face1#...Hold on. We just got a new message. It sounds urgent, let me see what's going on. ")
line(CLAUDINE, "#face2#...")
line(CLAUDINE, "#face1#...")
line(CLAUDINE, "#face1#This is urgent, #h0#. We've received intel that the Black Wings are planning to attack #p2152010# with a squad of soldiers disguised as thieves. ")
line(CLAUDINE, "#face1##p2152010# should be alone at the #b#m931000440##k right now. It's out past #b#m310020100##k")
if accept(CLAUDINE, CLAUDINE_RESISTANCE, "#face1#The Black Wings won't pass up this chance. Please hurry and protect him!\r\n\r\n #b(* If you accept, you will move to the Neglected Park.)#k"):
    line(CLAUDINE, "#face1#There may be a battle with the Black Wings. Please be careful. ", True, BOX)
    begin(parentID)
    if sm.hasQuest(parentID):
        sm.warp(NEGLECTED_PARK)
sm.dispose()
