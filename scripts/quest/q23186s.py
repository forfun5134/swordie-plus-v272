# 23186 [Verne Mine] How Is My Father? - start
execfile("scripts/quest/_verne_mine.py")

line(GABRIELLE, "#face0#Umm, you can go back and forth to town freely right? Do you think you can do a favor for me? ", True)
if ask(GABRIELLE, "#face0# I understand that you shouldn't be helping me since you're a member of the Black Wings, but...you're the only one who can help me."):
    if sm.canHold(GABRIELLES_LETTER, 1):
        sm.startQuest(parentID)
        line(GABRIELLE, "#face0#Oh, thank you so much! You really aren't like the other Black Wings. What? You're not really a Black...", True)
        line(GABRIELLE, "#face0#Shh! Lower your voice. If the others hear you, they'll lock you up!")
        line(GABRIELLE, "#face0#Be careful not to reveal your identity to the Black Wings. They can be cold and merciless.")
        line(GABRIELLE, "#face0#Cautiously #bdeliver the letter I just gave you to my father#k. I would like to let him know that I am okay.")
    else:
        line(GABRIELLE, "#face0#I wanted to give you a letter, but I can't right now... Could you clear some space in your inventory?", True)
sm.dispose()
