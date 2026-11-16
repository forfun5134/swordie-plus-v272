# 16013 [Legion] We Are Legion - start
from net.swordie.ms.client.character import LevelUnlockModule
from net.swordie.ms.enums import UIType
execfile("scripts/quest/_legion_dame.py")

if not ready():
    closing("You're not ready to join a Legion, hero. You must first meet one of the following 2 conditions to utilize the Legion.\r\n#b#e1. Have a character that has completed the 5th job advancement on the world. #n#k\r\n#b#e2. A Cumulative Level of at least 500#n#k, and a #r#eminimum of 3 characters#n#k.\r\n\r\n#eWhat is Cumulative Level?#n\r\n#bYour Cumulative Level is the combined level of all your characters on a given world who are #rLv. 60+ and have completed the 2nd Job Advancement#k. If you have 42 or more characters, only your 42 highest-leveled characters will be counted. However, #rZero#k is a special case. Only your highest-level Zero will be counted.")
elif not sm.hasQuest(parentID) and not sm.hasQuestCompleted(parentID):
    LevelUnlockModule.foundLegion(chr)
    line("Hero!\r\nYou can create a #b#eLegion#k#n now!", True)
    line("A Legion is a group of #bcharacters in the same world and on the same account#k. Characters must be #rlevel 60 or higher and must have completed the 2nd Job Advancement#k\r\nto be included in the Legion.")
    line("Characters in the Legion can be placed in the #bSynergy Grid#k\r\nto receive #rspecial effects#k.\r\nYou can receive different effects depending on how you place each character.")
    line("The characters on the Synergy Grid can also team up to defeat the #bHuge Dragon#k and earn #rLegion Coins#k.\r\nThen you can use those coins to buy rare items from the Legion Coin Shop.")
    line("Now it's time for you grow through the #bpower of teamwork#k!\r\n\r\nYou can start Legion from the #bMenu button#k at the bottom of the screen!")
    sm.openUI(UIType.UNION_BOARD)
sm.dispose()
