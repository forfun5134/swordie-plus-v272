# Daedal
# 2012041
# Guild Base <Hall Of Heroes>, the Sharenian Culvert's maps
execfile("scripts/quest/_dialogue.py")
from net.swordie.ms.client.guild import GuildCulvert as GC

DAEDAL = 2012041
FINISH_YES_NO = 5
ENTER = 1
ABOUT = 2
RETRY = 2

INFO = [
    "A very long time ago... there was an ancient kingdom called Sharenian. A single catastrophe caused the downfall of the entire kingdom.",
    "There have been countless attempts to explore the ruins of Sharenian. Eventually, the path there was forgotten.\r\n\r\n#r#eThat is, until recently...",
    "I've been studying the ruins of Sharenian my whole life, and I #bdiscovered a path to the Sharenian Culvert#k in a place no one expected.",
    "The passages are twisted like a maze, but they all lead to an ominous altar.",
    "There's an order out from the Guild Base to explore the Sharenian Culvert. Talk to me to open the door there. Then you can go through the passage to the ominous altar.",
    "You can only explore on your own. If you leave or get kicked in the middle of it, you won't get any dungeon points, and what you lose will be deducted from the guild's total points.",
    "There is no time limit to exploring. However, be warned: the Culvert's ominous energy cancels all buff effects upon entry.",
    "The following buffs will be canceled:\r\n\r\n#b - Noblesse Guild Skill\r\n#b - Blessing of the 250\r\n#b - Blessing of the 275\r\n#b - Blessing of the 300\r\n#b - Wedding Bouquet\r\n#b - Special Wedding Bouquet\r\n#b - Sayram's Elixir\r\n#b - Aurelia's Elixir\r\n#b - Collector's Elixir\r\n#b - Gourmand Power",
    "That said, you will have some time to use buff skills and consumable items in the passage to the altar. This will allow you to prepare for the upcoming ordeal. Just don't dally on the way to the altar. The Culvert will reject you if you take too long to get there.",
    "The altar lies in the deepest part of the waterway. There's a being there, one who's waited ages to awaken... \r\n\r\n                   #rArcanus, the demon of Sharenian#k.\r\n\r\n",
    "It is immortal, and is said to grow stronger as it is attacked. Beware when it is reborn in its strongest state, for no attack will be able to defeat it.\r\nWhat's more, if its attack incapacitates you, you'll be sent outside the altar immediately.",
    "You'll earn dungeon points for the damage dealt to the creatures of the Culvert. Keep up the pressure, as the Guild Base rewards Noblesse SP based on the achievements every Thursday at 12:00 AM UTC. However, your guild's total dungeon points must be at least a certain number to be rewarded.",
    "Also, you can get additional Noblesse SP based on your point ranking. Please note that you must exit from the Culvert and wait a short time for the dungeon points to be calculated.\r\n#rSince it takes time to add the dungeon points from each member, you'll have to wait to see this reflected in the rankings. Don't be taken aback if the points are low. You can always check again later.",
    "#b#e - #r1st Place#k: #b40#k Noblesse SP\r\n - #r2nd Place#k: #b38#k Noblesse SP\r\n - #r3rd Place#k: #b36#k Noblesse SP\r\n - #r4th - 5th Place#k: #b34#k Noblesse SP\r\n - #r6th-10th Place#k: #b32#k Noblesse SP\r\n - #rWithin 5%#k: #b29#k Noblesse SP\r\n - #rWithin 6 - 10%#k: #b27#k Noblesse SP\r\n - #rWithin 15% or \r\n    obtain 60,000+ Ranking Points#k: #b25#k Noblesse SP\r\n - #rWithin 20% or \r\n    obtain 40,000+ Ranking Points#k: #b23#k Noblesse SP\r\n - #rWithin 25% or \r\n    obtain 20,000+ Ranking Points#k: #b21#k Noblesse SP\r\n - #rWithin 30% or \r\n    obtain 10,000+ Ranking Points#k: #b19#k Noblesse SP\r\n - #rWithin 40% or \r\n    obtain 5,000+ Ranking Points#k: #b17#k Noblesse SP\r\n - #rWithin 60% or \r\n    obtain 3,000+ Ranking Points#k: #b15#k Noblesse SP\r\n - #rWithin 80% or \r\n    obtain 1,500+ Ranking Points#k: #b13#k Noblesse SP\r\n - #rObtain 500+ Ranking Points#k: #b10#k Noblesse SP\r\n\r\n#r#e* If you earn less than 500 points, you won't be eligible for rewards, even if you make it into the ranks.#k#n",
    "Also, please note that #rfrom Wednesday 11:50 PM to Thursday 12:30 AM every week#k,\r\nyou cannot enter, because the waterway becomes very unstable.",
]
INFO_END = "You don't need to worry about getting lost, as I will enter the waterway with you. Let's face this challenge together."


def menu(text):
    npcSpeaker(DAEDAL, NPC_BOX)
    sm.setInnerOverrideSpeakerTemplateID(DAEDAL)
    return sm.sendSay(text)


def about():
    boxSpeaker(DAEDAL, NPC_BOX)
    sm.sendNext("Are you curious about the #r#eSharenian Culvert#k#n?")
    for line in INFO:
        sm.sendSay(line)
    sm.sendPrev(INFO_END)


def enterPath():
    npcSpeaker(DAEDAL)
    if sm.sendAskAccept2("Upon entering the Culvert,\r\n#fs16##b#esome of your buffs will be canceled#k#fs12##n.\r\n\r\nAre you sure you want to enter?"):
        sm.warpInstanceIn(GC.PATH)
        sm.setInstanceTime(GC.PATH_SECONDS)


field = sm.getFieldID()
if field == GC.ENTRANCE:
    best = "{:,}".format(GC.weeklyBest(chr))
    pick = menu("\r\nThe ruins are emitting an ominous energy. Are you going to explore the Culvert now?\r\n\r\n#e- This Week's Best Score: #n#r#e" + best + " points#n#k\r\n#L1# #bEnter the Sharenian Culvert.#k#l\r\n#L2# #bWhat kind of place is the Sharenian Culvert?#k#l")
    if pick == ENTER:
        enterPath()
    elif pick == ABOUT:
        about()
elif field == GC.PATH:
    boxSpeaker(DAEDAL, NPC_BOX)
    if sm.sendAskYesNo("I will guide you once you're ready.\r\n\r\n#b#eDo you want to move to the altar now?#n#k"):
        GC.toAltar(chr)
elif field == GC.FINISH:
    pick = menu("\r\nArcanus's power hasn't decreased at all. I will guide you to the Culvert entrance again.\r\n\r\n#b#L1# Return to the culvert entrance.#k#l\r\n#b#L2# Retry.#k#l\r\n#b#L3# End conversation.#k#l")
    if pick == ENTER:
        boxSpeaker(DAEDAL, FINISH_YES_NO)
        if sm.sendAskYesNo("Do you really want to return to the #e#rCulvert Entrance#n#k?"):
            sm.warp(GC.ENTRANCE)
    elif pick == RETRY:
        enterPath()
elif chr.getGuild() is not None:
    pick = menu("Would you like to challenge Arcanus, the demon of Sharenian?\r\n\r\n#L1# #bEnter the Sharenian Culvert.#k#l\r\n#L2# #bWhat kind of place is the Sharenian Culvert?#k#l")
    if pick == ENTER:
        GC.enter(chr)
    elif pick == ABOUT:
        about()
else:
    sm.setSpeakerID(DAEDAL)
    sm.sendSayOkay("Do you have the courage and the wits to explore dangerous places?")
sm.dispose()
