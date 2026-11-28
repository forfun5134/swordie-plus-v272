# Item Burning Box (Item Burning Plus): opens into the character's Challenger equipment. A class that can wear more
# than one Challenger weapon picks one; the server checks the pick and that this is the character's own box.
MAPLE_ADMINISTRATOR = 9010000

sm.setSpeakerID(MAPLE_ADMINISTRATOR)
weapons = sm.getItemBurningWeapons()
weapon = 0
if weapons.size() > 1:
    text = "Choose your Challenger weapon:\r\n"
    for i in range(weapons.size()):
        text += "#L%d##v%d# #t%d##l\r\n" % (i, weapons.get(i), weapons.get(i))
    selection = sm.sendNext(text)
    if 0 <= selection < weapons.size():
        weapon = weapons.get(selection)
if weapons.size() <= 1 or weapon != 0:
    why = sm.openItemBurningBox(weapon)
    if why:
        sm.sendSayOkay(why)
sm.dispose()
