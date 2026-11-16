# A cosmetic lens colour of the current face, for 5,000,000 mesos.

from net.swordie.ms.loaders import StringData

options = []

al = chr.getAvatarData().getAvatarLook(chr.isZeroBeta())
faceColour = al.getFace() % 1000 - al.getFace() % 100
baseFace = al.getFace() - faceColour

for colour in range(0, 900, 100):
    colourOption = baseFace + colour
    if not StringData.getItemStringById(colourOption) is None:
        options.append(colourOption)

answer = sm.sendAskAvatar("With our specialized machine, you can see the results of your potential treatment in advance. "
"What kind of lens would you like to wear? Please choose the style of your liking.", False, False, options)
if answer < len(options):
    if sm.getMesos() >= 5000000:
        sm.deductMesos(5000000)
        sm.changeCharacterLook(options[answer])
    else:
        sm.sendSayOkay("You don't have enough 5,000,000 mesos to change your look!")
