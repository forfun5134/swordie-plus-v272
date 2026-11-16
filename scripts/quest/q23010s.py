# 23010 Mysterious Invitation - start
execfile("scripts/quest/_edelstein_resistance.py")

line(FERDI, "#face0##h0#! You're looking tough! Dare I put a number to it: Lv. 10 or so! Marvelous.", True)
if confirm(FERDI, FERDI_NPC, "#face0#Allow me to reward you for doing such a great job.\r\n#b(There is a twinkle in the headmaster's eye.)#k\r\nBut the reward is in a special location. Do you want to know where?"):
    line(FERDI, "#face0#Then allow me to direct you to the #bpipe to my left#k. Yes, that one softly glowing on the inside. The gift waits inside. Don't worry, I assure you it's perfectly sanitary--just as you'd expect of #p2152002#'s handiwork.", True)
    begin(parentID)
sm.dispose()
