# 23111 Sending a Warning - end
execfile("scripts/quest/_edelstein_resistance.py")

quiz(SURL, SURL, "#face0#What do you want kid? You're blocking my breeze!\r\n\r\n#b#L0# Roaches have appeared. #l\r\n#L1# Pincher bugs have appeared. #l\r\n#L2# The Black Wings have appeared.", 0,
     {1: "#face0#What in tarnation is a pincher bug?!", 2: "#face0#No kidding! They're all over town!"}, BOX_CLOSEABLE_WIDE)
quiz(SURL, SURL, "#face0#Roaches? Hm... Now what could those little pests be up to?\r\n\r\n#b#L0# They're contaminating the town. #l\r\n#L1# They're watching you. #l\r\n#L2# They want to dance with you. #l", 2,
     {0: "#face0#I know. That's what roaches do... They contaminate. I thought you were talking about a different kind of roach. Ick."}, BOX_CLOSEABLE_WIDE)
quiz(SURL, SURL, "#face0#That's not good. But what am I supposed to do about it?\r\n\r\n#b#L0# Don't take any naps for a while. #l\r\n#L1# Call an exterminator. #l\r\n#L2# Dance! Dance like you're at a disco! Oooh, baby! #l", 0, {}, BOX_CLOSEABLE_WIDE)
line(SURL, "#face0#*sigh* I understand. Thanks for letting me know.", True)
finish(parentID)
line(SURL, "#face0#Here is a drink for you, to show my appreciation. Drink up! It's free.", True)
sm.dispose()
