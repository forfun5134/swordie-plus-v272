# 23000 Spill It, Headmaster! - start (Ferdi in front of the school, as on GMS)
execfile("scripts/quest/_edelstein_resistance.py")

line(FERDI, "#face0#Why, hello there, young #h0#. There's no school today, so what brings you here? Are you having trouble with your homework? Perhaps I can help.", True)
line(0, "Someone said I need to toughen myself up. I want to do it, and quick! I figured you'd know how, Headmaster.", param=BOX_THOUGHT)
line(FERDI, "#face0#Toughen yourself up, eh? You must be the one who--ah, never mind. Listen, toughness comes from gaining some life and combat experience.")
line(0, "How am I supposed to do that?", param=BOX_THOUGHT)
line(FERDI, "#face0#There are many ways, but I suggest you start by helping the citizens of Edelstein, #h0#.")
if confirm(FERDI, FERDI_NPC, "#face0#Talk to people who need help and offer them a hand. Do that, and you'll find yourself made of tougher stuff in no time. Is that acceptable?"):
    line(FERDI, "#face0#Very good, very good. Go #btalk to the residents of Edelstein#k and see how you can help them. Just about everyone in town could use a helping hand.", True)
    line(FERDI, "#face0#However, I recommend you start with #b#p2152001#, the kindergarten teacher#k, since he's nearby.")
    begin(parentID)
sm.dispose()
