# 23185 [Verne Mine] Geared Up and Ready to Go - end
execfile("scripts/quest/_verne_mine.py")

if not sm.hasQuest(parentID):
    sm.dispose()
line(VON, "#face0#Did you get the #t1003134#? Is this it? Yes, this dark color is just like what the Black Wings wear.", True)
line(VON, "#face0#Okay, I'll put this on and sneak into the mine. Then I'm going to rescue #p2154004#! #p2153003# is on the way!")
line(VON, "#face0#Who is selling these hats anyway? What? #p2153000#, the watchman? I haven't seen him in town for awhile...so this is what he's been up to after joining the Black Wings.")
line(VON, "#face0#You probably don't know but #p2153000# was always known in town as a coward.")
if not sm.hasItem(BLACK_WINGS_HAT):
    line(VON, "#face0#Hold on. You were going to give it to me, right? Take it off and hand it over!\r\n\r\n#b(Unequip the hat and try again.)")
    sm.dispose()
line(VON, "#face0#Oh right, I owe you for saving me. I'll pay you back the cost of the hat.")
# complete first: completeQuest checks Check.img's item (the hat), so taking it beforehand made the completion fail
# and lost the hat. Act.img doesn't remove it, so it is taken here once the quest is done.
if sm.completeQuest(parentID):
    sm.consumeItem(BLACK_WINGS_HAT)
    sm.giveMesos(HAT_REFUND)
line(VON, "#face0#Okay, I'm going on. Since you helped me so far, you're welcome to come with!")
sm.dispose()
