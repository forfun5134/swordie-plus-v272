# Henesys (867111007), Maya's house - Turtle Trouble (59710) scene: Chase asks Maya about the lost turtle.
# Lines as in the GMS playthrough (Jaqdaw, "Stellar Detective 2", 1:37 to 1:56).
execfile("scripts/quest/_stellar.py")

TURTLE_TROUBLE = 59710

if not sm.hasQuest(TURTLE_TROUBLE):
    sm.dispose()
openScene()
hero = actor(CHASE, 60, -64)
sm.sendDelay(SCENE_BEAT_MS)
scene(CHASE, "Hello, ma'am. I'm Detective Chase, and I'd like to ask you a few questions if you don't mind.", True)
scene(MAYA, "You seem a little young to be a detective... How can I help?")
scene(CHASE, "I'm working the case of a missing froggy. His name's Tutu and he's thiiiiiiis big. Have you seen him?")
scene(MAYA, "I think I would remember seeing a frog that large. I'm sorry.")
scene(CHASE, "Mrs. Ming Ming says you met someone who lost a turtle a few days ago.")
scene(CHASE, "I... (sniffs) I was hoping this missing turtle might be related to my friend Toots.")
scene(CHASE, "Two animals disappearing? You don't need to be a detective to think that's fishy!")
scene(MAYA, "Well, I don't know if it's related, but I did speak with the person you're talking about.")
scene(MAYA, "They didn't give me any details. They only asked if I had seen a turtle.")
scene(MAYA, "I think they're still here, actually. Why not talk to them yourself?")
scene(CHASE, "(Gasps) This is my biggest lead yet. Thanks Maya!")
scene(MAYA, "I hope you find Tutu!")
sm.sendDelay(SCENE_BEAT_MS)
clearPage(TURTLE_TROUBLE, 11)
closeScene([hero])
