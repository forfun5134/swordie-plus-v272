# 36846 [Heliseum] Heliseum Reclamation HQ - start
BOX_CLOSEABLE = 36
BELDAR = 3001152
BELDAR_NPC = 3000002

sm.setSpeakerType(3)
sm.setParam(BOX_CLOSEABLE)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(BELDAR)
sm.sendNext("#face0#That devil-spawn Magnus invaded and took over Heliseum, our capital. Until we can take back the city, we'll be operating out of Pantheon.")
sm.sendSay("#face0#We've been building up our strength little by little, and now we're finally ready to take on that vile monster.")
sm.sendSay("#face0#But Magnus's army is still quite strong, and our chances are teetering between victory and ruin.")
sm.setSpeakerType(4)
sm.setSpeakerID(BELDAR_NPC)
if not sm.sendAskYesNo("#face0#I want you to meet our commanders on the Heliseum front, Edea and Piston, and offer your support to them. Can you do that?"):
    sm.dispose()
sm.setSpeakerType(3)
sm.setParam(BOX_CLOSEABLE)
sm.sendNext("#face0#Take the stairs to the right and use the portal to Heliseum. Tiron will be waiting for you with instructions.")
sm.startQuest(parentID)
sm.dispose()
