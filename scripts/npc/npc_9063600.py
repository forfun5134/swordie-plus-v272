# Miho (9063600): at the Blueberry Farm Entrance (993301000) the way in and the farm's rules; in the farm (993300000)
# the way out. The entrance dialog is GMS v272's (Hayato ToO Quests Boss Kai.txt 09:17:48, 09:20:17-33).
from java.lang import System
from net.swordie.ms.client.character import BlueberryFarm

MENU = ("The Blueberries have grown way too vicious...\nI wish someone would help me out...\n"
        "#L1#I want to enter the #b#eBlueberry Farm#n#k.#l\n"
        "#L2#Tell me about #b#eBlueberry Farm#n#k.#l\n\n"
        "#L3#Talk to Miho#l\n\n"
        "#L99#Nothing for now.#l")
ENTER = 1
ABOUT = 2
LEAVE_INFO = ("If you'd like to leave for a while before finishing harvesting all the Blueberries,\nplease talk to me.\n\n"
              "You can re-enter anytime before the farm's #raccess time limit#k\nexpires!\n\n"
              "#r* If you leave the map before the harvest progress reaches 100%\n    or the time limit expires, your progress "
              "will be saved,\n    and you can re-enter through Miho at the\n    Blueberry Farm Entrance.")
RULES = [
    BlueberryFarm.RULES,
    "When you enter the farm, you'll find vicious #b'Blueberries'#k.\nDefeat the #b'Blueberries'#k to help with the harvest!\n\n"
    "#r* Once harvest progress reaches 100%, you will leave the map regardless of the time remaining.#k",
    "You can earn a #bwhole bunch of EXP#k by defeating the #bBlueberries#k.\n\nHowever, when inside the farm, "
    "#rno EXP enhancing effects#k\nwill be applied and Multi KOs will not occur!",
    LEAVE_INFO,
    "Then, I'm counting on you!",
]
NO_PASS = ("* Use the item to gain access to the Blueberry Farm for 24 hours.\n"
           "* Only characters that use the entry pass can visit the Blueberry Farm.")

sm.setSpeakerType(3)
sm.setParam(4)
sm.setInnerOverrideSpeakerTemplateID(BlueberryFarm.MIHO)

if sm.getFieldID() == BlueberryFarm.FARM:
    # no GMS log of Miho in the farm: her own words about leaving, then out
    if sm.sendAskYesNo(LEAVE_INFO):
        BlueberryFarm.leave(chr)
else:
    while True:
        answer = sm.sendNext(MENU)
        if answer == ENTER:
            refusal = BlueberryFarm.levelRefusal(chr.getLevel(), chr.getJob(), sm.hasQuestCompleted(BlueberryFarm.ZERO_STORY))
            if refusal is not None:
                sm.sendSayOkay(refusal)
            elif not BlueberryFarm.passInUse(chr, System.currentTimeMillis()):
                sm.sendSayOkay(NO_PASS)
            else:
                sm.warpInstanceIn(BlueberryFarm.FARM, 0)
            break
        if answer != ABOUT:
            break
        sm.sendNext(RULES[0])
        for line in RULES[1:]:
            sm.sendSay(line)
