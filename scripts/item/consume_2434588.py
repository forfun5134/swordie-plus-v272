# Piece of Ruin 
# 2434588
# Exchanges 15 Pieces of Ruin for a Level 140 Empress Weapon of the player's choice. The player's matching weapon(s) is/are recommended first.
from net.swordie.ms.client.character.items import EquipDropFilter

def exchangePieces(gear):
    if not sm.hasItem(parentID, 15):
        sm.sendSayOkay(sm.join(["You need #b15 ", sm.formatInlineItem(parentID), "#k to exchange for #b", sm.formatInlineItem(gear), "#k."]))
    elif not sm.canHold(gear):
        sm.sendSayOkay("Please make room in your Equip inventory.")
    else:
        sm.consumeItem(parentID, 15)
        sm.giveItem(gear)

admin = 2007

masterList = [
    {"ItemID": 1212014}, # Thanatos (Shining Rod)
    {"ItemID": 1213015}, # Restraint (Bladecaster)
    {"ItemID": 1214015}, # Splendid Nero (Whispershot)
    {"ItemID": 1215017}, # Dream Sword (Ren Sword)
    {"ItemID": 1216017}, # Decree (Lethe Dominium)
    {"ItemID": 1222014}, # Soul Drinker (Soul Shooter)
    {"ItemID": 1232014}, # Painful Destiny (Desperado)
    {"ItemID": 1242042}, # Fallen Queen (Thief) (Whip Blade)
    {"ItemID": 1242014}, # Fallen Queen (Pirate) (Whip Blade)
    {"ItemID": 1252014}, # Memorial Staff (Scepter)
    {"ItemID": 1253015}, # Celestial Light
    {"ItemID": 1254021}, # Spirit Walker Fan
    {"ItemID": 1262015}, # Psy-limiter
    {"ItemID": 1272014}, # Chain
    {"ItemID": 1282014}, # Lucent Gauntlet
    {"ItemID": 1292015}, # Ritual Fan
    {"ItemID": 1302152}, # Cutlass (1H Sword)
    {"ItemID": 1312065}, # Champion Axe (1H Axe)
    {"ItemID": 1322096}, # Battle Hammer (1H Blunt)
    {"ItemID": 1332130}, # Baselard (Dagger)
    {"ItemID": 1342036}, # Shadow Katara
    {"ItemID": 1362019}, # Crimson Cane
    {"ItemID": 1372084}, # Arc Wand
    {"ItemID": 1382104}, # War Staff
    {"ItemID": 1402095}, # Battle Scimitar (2H Sword)
    {"ItemID": 1403015}, # Martial Brace
    {"ItemID": 1404015}, # Chakram
    {"ItemID": 1412065}, # Battle Axe (2H Axe)
    {"ItemID": 1422066}, # Blast Maul (2H Blunt)
    {"ItemID": 1432086}, # Fuscina (Spear)
    {"ItemID": 1433017}, # Gram
    {"ItemID": 1442116}, # Partisan (Polearm)
    {"ItemID": 1452111}, # Composite Bow
    {"ItemID": 1462099}, # Heavy Crossbow
    {"ItemID": 1472122}, # Metal Fist (Claw)
    {"ItemID": 1482084}, # Wild Talon (Knuckle)
    {"ItemID": 1492085}, # Sharpshooter (Gun)
    {"ItemID": 1522018}, # Dual Bowguns
    {"ItemID": 1532018}, # Supernova (Hand Cannon)
    {"ItemID": 1542015}, # Red King (Katana)
    {"ItemID": 1552015}, # Fan
    {"ItemID": 1582015}, # Valore (Arm Cannon)
    {"ItemID": 1592015}, # Ancient Bow
]

recList = [gear["ItemID"] for gear in masterList if EquipDropFilter.isUsableBy(gear["ItemID"], chr)]

# To use as last option for initial recommendation
viewAll = len(recList)

sm.setSpeakerID(admin)
recString = ["Equipment for your class will be recommended first. #b\r\n"]
# Construct initial recommendations
for index, gear in enumerate(recList):
    recString.append(sm.join(["#L", repr(index), "#", sm.formatInlineItem(gear), "#l\r\n"]))
recString.append("#L{}#View the entire item list.#l\r\n".format(viewAll))
recSelection = sm.sendNext(sm.join(recString))

# Look at everything
if recSelection == viewAll:
    selString = ["Please select the weapon you'd like to receive. #b\r\n"]
    allItems = sm.selectionString("#L{i}##i{ItemID}# #z{ItemID}##l", masterList)
    selString.append(allItems)
    selection = sm.sendNext(sm.join(selString))

    selectedGear = masterList[selection]["ItemID"]
    exchangePieces(selectedGear)
# Picked recommended gear
else:
    selectedGear = recList[recSelection]
    exchangePieces(selectedGear)