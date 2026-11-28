# Fort Asura Entrance (874000009), a scene map: three Oda ninjas meet the generals at the gate and lead them to the
# ritual, then Kengo stays behind with Taro. Plays during 65533 Find the Princess, then on to the altar scene.
execfile("scripts/quest/_asura.py")

if not sm.hasQuest(FIND_THE_PRINCESS):
    sm.warp(SAKUNOS_CAMP)
    sm.dispose()

# each NPC stands on the gate's foothold, which slopes from y 253 at its west end (x 200) to 245 at x 880; the
# spawn point (229) is above it, so NPCs there floated, and the ground starts east of x 160
sm.lockInGameUI(True, False)  # direction mode first, or the client never answers the delays (black screen)
sm.blind(True, 255, 0, 0, 0, 0)
shingen = sm.sendNpcController(SHINGEN, 210, 253, False)
kenshin = sm.sendNpcController(KENSHIN, 330, 252, False)
kengo = sm.sendNpcController(KENGO, 520, 249, False)
taro = sm.sendNpcController(TARO, 700, 247, True)
ringo = sm.sendNpcController(RINGO, 800, 246, True)
saburo = sm.sendNpcController(SABURO, 880, 245, True)
generals = (shingen, kenshin)
for obj in generals + (kengo, taro, ringo, saburo):
    sm.showNpcSpecialActionByObjectId(obj, "summon", 0)
sm.sendDelay(1000)
sm.blind(False, 0, 0, 0, 0, 1000)
sm.sendDelay(1200)

say(TARO, "Ugh... what took you so long, Mi-- Err... Umm... #bKengo#k!", True)
say(RINGO, "The ritual is almost complete!")
say(SABURO, "If you don't hurry up, there'll be nobody in this world who can stop Oda!")
say(SHINGEN, "Aren't you guys part of the Oda army?! Why would you tell us all this? It's treason!")
say(KENSHIN, "If you don't tell us what you're scheming this very instant, I'll...!")
say(SABURO, "Are you even listening? There's no time to waste! Come on, we'll lead you to where the ritual is taking place!")
say(RINGO, "Yeah, there'll always be time to kill us later! Now hurry!")
me("I don't know what's going on... but we'd better follow them!", HARUAKI)

# the generals follow Ringo and Saburo inside; Kengo holds Taro back
sm.blind(True, 255, 0, 0, 0, 600)
sm.sendDelay(800)
for obj in generals + (ringo, saburo):
    sm.sendNpcController(obj, False)
sm.hideUser(True)
sm.blind(False, 0, 0, 0, 0, 800)
sm.sendDelay(1000)

say(TARO, "You can't ask us to do any more... If the boss finds out what we've done...", True)
say(KENGO, "You're done when I say you're done.")
say(KENGO, "Unless you want me to relieve you of your worthless lives.")
say(TARO, "Argh... This isn't what we agreed on! You said all we had to do was to spill the beans on #rFort Asura#k...")
say(KENGO, "Sure, consider yourself free.")
say(TARO, "Whew... Thank you so--")
say(KENGO, "You're free to choose whether you die by my hands or Oda's.")
say(TARO, "You... You monster...! Do you realize how much risk you're putting us through?!")
say(KENGO, "If the princess succeeds in eliminating Oda here, then you'll truly be free. We all will.")
say(TARO, "And... if she fails?")
say(KENGO, "Then not one of us will be free. You, or me.")

sm.blind(True, 255, 0, 0, 0, 600)
sm.sendDelay(900)
sm.sendNpcController(kengo, False)
sm.sendNpcController(taro, False)
sm.hideUser(False)
# the warp ends the scene (endSceneOnFieldLeave): unlocking first shows the UI over the black before the map fade
sm.warp(ALTAR_SCENE, 0)
sm.dispose()
