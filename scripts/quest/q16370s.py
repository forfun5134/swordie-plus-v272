# 16370 Begin Maple Achievements - start
from net.swordie.ms.client.character import LevelUnlockModule
from net.swordie.ms.enums import UIType
execfile("scripts/quest/_dialogue.py")

MAPLE_ADMIN = 9000086


def admin(text, first=False):
    boxSpeaker(MAPLE_ADMIN, NPC_BOX)
    if first:
        return sm.sendNext(text)
    return sm.sendSay(text)


def reply(text):
    npcSpeaker(MAPLE_ADMIN, PLAYER_SPEAKS)
    return sm.sendSay(text)


admin("Hello! Good to see you!", True)
admin("I'm here to tell you all about #e#bMaple Achievements#k#n.")
admin("Have you ever wished there was some place you could keep a record of your #badventures#k? ")
reply("Umm... I...")
admin("I, for one, can't stop thinking about it.\r\nAnd, this very moment, I will make your wildest adventure recording dreams come true!")
reply("Ah, that's...")
admin("To put it simply, #bMaple Achievements#k will keep track of all your adventuring accomplishments.\r\nThese achievements stand as a testament to your many deeds and heroics!")
admin("As you earn Achievement Points and increase your rank, you'll also be awarded with Crests. Pretty great, huh?")
admin("If you need more information, click on the Help button for details. Now, go forth and record your adventures in #bMaple Achievements#k!")
if LevelUnlockModule.beginAchievements(chr):
    sm.openUI(UIType.ACHIEVEMENT)
sm.dispose()
