# 500766 [Home] A Neighborly Competition (start): opens once record 64612 has furniture=15 or more (Quest.wz Check).
# From a GMS 272.3 packet capture (questamy-what_doing_today-vitamin_d, 2026-11-26, Sena): Amy's three lines, box chat
# with param 0x25 and Amy as the inner speaker (her even with Alvin as the caretaker, as the lines speak of him), then
# the quest completes at once with the quest-complete effect and the Home bar's random visit button (500767 key 5)
# opens.
from net.swordie.ms.client.character.home import Home

QUEST = 500766
AMY = 9400920


def amy(text):
    sm.resetParam()
    sm.setBoxChat()
    sm.setParam(0x25)
    sm.setInnerOverrideSpeakerTemplateID(AMY)
    return sm.sendNext(text)


if not sm.hasQuestCompleted(QUEST):
    amy("#face1#Whoa, all the feels! Seems like just yesterday, you were moving into that tiny little hovel. ")
    amy("#face1#How do you like it here? When Alvin does the interior design, he sees and refers to a lot of other "
        "people's houses. ")
    amy("#face0#You know, #h0#, if you want to see other houses for inspiration, click the #i3801394:# button in the "
        "Home UI to visit your neighbors! And who knows? Maybe you'll make new friends!")
    sm.completeQuestNoRewards(QUEST)
    Home.refreshMenu(chr)
    sm.showQuestCompleteEffect()
sm.dispose()
