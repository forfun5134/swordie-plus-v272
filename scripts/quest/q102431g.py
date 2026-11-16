# [Hyper Blink] Allies Have Your Back
SPIEGELMANN = 9063175
BOX = 37
GUIDE_UI = 1561
MISSION_UI = 1562
INVENTORY = 0
EQUIPMENT = 1
SKILLS = 3
USE_TAB = 2
MYSTICAL_POWER_OF_THE_HAT = 80003566


def say(text, first=False):
    sm.setParam(BOX)
    sm.setInnerOverrideSpeakerTemplateID(SPIEGELMANN)
    if first:
        sm.sendNext(text)
    else:
        sm.sendSay(text)


sm.setSpeakerType(3)
sm.setColor(1)
sm.closeUI(GUIDE_UI)
sm.closeUI(MISSION_UI)
if step == 2:
    sm.closeUI(INVENTORY)
    sm.closeUI(MISSION_UI)
    say("#face0#Great job! By default, pets have the following skills:\r\n#b#i5190003:#Item Pouch, #i5190001:#Auto Potion, and #i5190010:#Auto Buff#k.", True)
    say("#face0#First, Item Pouch lets pets pick up nearby items off the ground for you.")
    sm.openUIWithOption(INVENTORY, USE_TAB, 0)
    sm.moveUI(INVENTORY, 862, 50)
    sm.highlightUI(INVENTORY, 20, 94, 221, 472)
    sm.openUIWithOption(EQUIPMENT, 1)
    sm.moveUI(EQUIPMENT, 380, 155)
    sm.highlightUI(EQUIPMENT, 223, 271, 353, 429)
    say("#face0#Auto Potion lets pets automatically use healing items to restore your HP and MP when they drop below a certain threshold.")
    say("#face0#Note that you'll need to set up that feature in the Equipment window for it to work!")
    say("#face0#Choose which healing items to use, and at what threshold they should be used at.")
    say("#face0#Here, this is #i2000068:# Spiegelmann's Power Elixir. Add it to the HP or MP slot in the Potion Use menu.")
    sm.openUI(MISSION_UI)
    sm.moveUI(MISSION_UI, 526, 316)
    sm.hyperBlinkGuideWatch(parentID, "petPotion")
elif step == 3:
    sm.closeUI(MISSION_UI)
    sm.closeUI(INVENTORY)
    say("#face0#Great! Now your pet will be able to save you when you're in trouble!", True)
    say("#face0#Auto Buff lets your pet automatically use your buff skills.")
    say("#face0#No more keeping track of timers. Your pet can do it for you!")
    sm.highlightUI(EQUIPMENT, 23, 191, 341, 250)
    say("#face0#Set up your Auto Buff in the Equipment window by adding a buff skill to the pet's skill slot.")
    say("#face0#Each pet can use up to two buff skills.")
    sm.clearUIHighlights()
    sm.closeUI(EQUIPMENT)
    sm.openUIWithOption(EQUIPMENT, 1)
    sm.moveUI(EQUIPMENT, 330, 155)
    sm.highlightUI(EQUIPMENT, 23, 191, 341, 250)
    sm.openUIWithOption(SKILLS, MYSTICAL_POWER_OF_THE_HAT)
    sm.moveUI(SKILLS, 707, 50)
    sm.highlightUI(SKILLS, 11, 30, 75, 53)
    sm.highlightUI(SKILLS, 11, 60, 530, 540)
    say("#face0#Open your Skill window and navigate to the first tab. There, you'll find the #b#s80003566:# Hyper Blink: Mystical Power of the Hat#k skill.")
    say("#face0#Then add the #b#s80003566:# Hyper Blink: Mystical Power of the Hat#k skill to the #bpet skill#k slot to receive the #bbuff's effects#k!")
    sm.openUI(MISSION_UI)
    sm.moveUI(MISSION_UI, 350, 432)
    sm.hyperBlinkGuideWatch(parentID, "petBuff")
elif step == 4:
    for ui in (SKILLS, INVENTORY, EQUIPMENT, MISSION_UI):
        sm.closeUI(ui)
    sm.openUIWithOption(INVENTORY, USE_TAB, 0)
    sm.moveUI(INVENTORY, 562, 100)
    sm.highlightUI(INVENTORY, 20, 94, 221, 472)
    say("#face0#Good work!", True)
    say("#face0#Pets will take care of you, but you need to take care of your pets too.")
    say("#face0#If they're ever looking unwell, that means they're hungry!")
    say("#face0#You can buy Pet Food at the General Store in towns.")
    say("#face0#I put a sample in your Use tab. Go ahead and feed your pet.")
    sm.openUI(MISSION_UI)
    sm.moveUI(MISSION_UI, 221, 318)
    sm.hyperBlinkGuideWatch(parentID, "petFood")
else:
    sm.setQuestEx(parentID, "step", "done")
    sm.closeUI(INVENTORY)
    sm.closeUI(MISSION_UI)
    sm.openUI(GUIDE_UI)
    sm.hyperBlinkNotice(parentID)
sm.dispose()
