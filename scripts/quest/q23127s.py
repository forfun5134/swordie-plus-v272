# 23127 Protecting Surl - start
execfile("scripts/quest/_edelstein_resistance.py")
PARK_CORNER = 931000441

line(SURL, "#face0#It's quiet. Too quiet. Is someone really after me?", True)
line(SURL, "#face0#To think someone would want to hurt an old man like me... Those Black Wings are truly cowards. Still, I'm not worried. I've been through too much in life. They can't scare me!")
line(0, "#fc0xFFbfbfbf#(#p2152010# doesn't seem scared at all. How brave.)", param=BOX_THOUGHT)
line(SURL, "#face0#I think the Black Wings are too chicken to come out with you around.")
line(SURL, "#face0# Let's find a way to lure them out.")
line(0, "But if I leave your side, you'll be in danger. You're the one they're after...", param=BOX_THOUGHT)
line(SURL, "#face0#Heh, you think they can frighten this old man? ")
line(SURL, "#face0#Nah, I trust you. You're a strong member of the Resistance. You'll keep me safe. ")
if accept(SURL, SURL_ESCORT, "#face0#Now, let's go someplace more secluded, where the Black Wings will feel safe enough to show their faces."):
    sm.systemMessage("Protect Surl from the Black Wing assault!")
    begin(parentID)
    if sm.hasQuest(parentID):
        execfile("scripts/quest/_protect_surl.py")
        protectSurl()
sm.dispose()
