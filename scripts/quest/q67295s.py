# 67295 [Sia Astelle] The Power of Starlight 2 - start
STORY_LINE = 37
SIRIUS = 9402216

sm.setParam(STORY_LINE)
sm.setInnerOverrideSpeakerTemplateID(SIRIUS)
sm.sendNext("#face0#Now, stay with me a while, so I can tell you what I know of starlight.")
sm.sendSay("#face0#Much as the stars themselves shape Providence to fulfill wishes beyond number, their light is capable of miraculous feats.")
sm.sendSay("#face0#As you channel starlight, you can hold on to a fraction of its destiny-shaping power, which you can record on your Stellagram.")
sm.sendSay("#face0#With the correct combinations of light, you can call upon the constellations to aid you. Like me, and Antares.")
sm.sendSay("#face0#As you grow into your role, you'll discover the many uses of starlight and your Stellagram yourself.")
sm.startQuest(parentID)
sm.sendSay("#face0#Remember, Sia. Anyone can gain power. The greater test is wielding it with wisdom.\r\n\r\n#r* Open the Character Info window by pressing the S key (Secondary Key Bindings: C key), then allocate your Attribute Points (AP).")
sm.avatarOrientedRepeat("UI/tutorial.img/Sia/stellargram", 10000)
sm.dispose()
