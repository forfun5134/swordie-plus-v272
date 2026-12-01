# 38830 [Heliseum] Firepower Matters
from net.swordie.ms.connection.packet.field import ScenePacket
EDEA = 3001000
SAVAGE_DOG_FOREST = 993167560  # first of the 993167560-580 Specter forests, the only Heliseum battle maps no other quest uses

sm.setSpeakerType(4)
sm.setSpeakerID(EDEA)
sm.sendNext("Restoration of the Blue Dragon Cannon is complete! The coordinates have been calculated, testing is done... Now all that's left to do is launch.")
sm.sendSay("The Blue Dragon Cannon is a powerful weapon and will definitely inflict serious damage to enemies. But we can't leave it at that. Our real plan #bbegins right after we fire the cannon#k.")
sm.sendSay("The moment we've fired, when our enemies are distracted, we plan to immediately #bstorm Heliseum Downtown#k. We'll mercilessly push back our enemies and reach the of downtown.")
sm.sendSay("*sigh* ...I'm a bit nervous. This is such a big operation... We couldn't have come this far without you. Once again, thank you.")
sm.sendSay("It's time. I have to go prepare something. Piston will be in charge of the operation after the bombardment. Let's begin.")
if sm.sendAskAccept2("Let's begin!"):
    sm.lockInGameUI(True, False)
    sm.blind(True, 255, 0, 0, 0, 0, 800)
    sm.playSound("Sound/SoundEff.img/blackHeaven/attackdrop4", 100)
    sm.getChr().write(ScenePacket.spineScene("00", "Effect/Direction38.img/helisium_2023/spine/0/skeleton", "animation", 0, 0))
    sm.sendDelay(2800)
    # The scene ended on its blackout with the quest never started; start it and go to the fight.
    sm.startQuest(parentID)
    sm.blind(False, 0, 0, 0, 0, 0)
    sm.lockInGameUI(False, True)
    sm.warp(SAVAGE_DOG_FOREST)
sm.dispose()
