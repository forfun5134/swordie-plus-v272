# 23024 Revenge and Growth - start
execfile("scripts/quest/_edelstein_resistance.py")

line(BELLE, "#face0#Ready for your next mission? Your objective is to #bdefeat an agent of the Black Wings, and steal the report they are carrying#k. This report contains crucial intel about the world beyond Edelstein.", True)
line(BELLE, "#face0#Don't think for a moment this'll be some cakewalk. The Black Wings provide increased security any time they're delivering important items or messages.")
line(BELLE, "#face0#The Black Wings agent they'll be entrusting this report to is pretty tough. That said, this mission is extremely important. Without this information, the Resistance is blind.")
if confirm(BELLE, BELLE_RESISTANCE, "#face0#I know you've been training. I wouldn't give you this mission if I didn't think you could handle it, but don't be under any illusions. This task will be a difficult one. Are you sure you're up for it?"):
    line(BELLE, "#face0#Good. Head to the air field.", True)
    line(BELLE, "#face0#The Black Wings agent should have arrived at the #b#m310000010##k by now. Defeat him and bring me that report!")
    line(BELLE, "#face0#You may run into an...'old friend' there. Don't get spooked. Consider this an opportunity to show off everything you've learned. Good luck, kiddo!")
    begin(parentID)
sm.dispose()
