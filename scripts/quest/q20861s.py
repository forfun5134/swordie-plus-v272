# 20861 The Path of a Dawn Warrior - Mihile (Ereve)
BOX_CLOSEABLE = 36
MIHILE = 1541134

sm.setSpeakerType(3)
sm.setParam(BOX_CLOSEABLE)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(MIHILE)
sm.sendNext("#face0#Let me introduce myself again. I'm #bMihile#k, #bKnight of the Light#k, leader of the #bDawn Warriors#k. If you pursue the path of the Dawn Warrior yourself, you'll be under my command.")
sm.sendSay("#face0#A Dawn Warrior is more than a Warrior. We are swordsmen and swordswomen of light! We deal with enemies head on, relying on our high #bSTR(Strength)#k and HP to win the day!")
sm.sendSay("#face0#A Dawn Warrior is a knight who trains with the Soul Light. The soul that has been refined to a heightened state becomes the universe itself and can embrace the #bCelestial Light#k. Therefore, if you become a Dawn Warrior, you will receive Protection of Soul.")
sm.sendSay("#face0#In battle, your soul will be your partner and your guardian, always by your side, and the #blight of the cosmos#k will dwell within your sword.")
sm.sendSay("#face0#And so, a #bDawn Warrior#k must possess a shining soul, sharp eyes, an even sharper blade, and, of course, undying loyalty to the Empress.")
if sm.sendAskAccept2("#face0#Let me know if you wish to pursue this glorious path!"):
    sm.startQuest(parentID)
    sm.sendNext("#face0#Okay, I will make you become a Dawn Warrior. Talk to me again later.")
sm.dispose()
