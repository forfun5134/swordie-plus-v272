# 23120 Catching the Water Thief Monster - end
execfile("scripts/quest/_edelstein_resistance.py")

line(SURL, "#face0#Oh, did you fill the water tank? Thank you! I won't have to worry about taking a 'nap' for a while.", True)
finish(parentID)
line(SURL, "#face0#I'll tell the 'girl' 'underground' that you were extremely helpful.")
sm.dispose()
