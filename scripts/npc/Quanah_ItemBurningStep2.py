# A Gift for the Future (Event List 14/3): the Challenger World gear, once per account
from net.swordie.ms.client.character.challenger import ChallengerGear

ALTHEA = 9201880
CLAIM = "Claim"
TOTEMS = "#i1202335:# #i1202336:# #i1202337:#"

sm.setSpeakerType(3)
sm.setParam(4)
sm.setInnerOverrideSpeakerTemplateID(ALTHEA)
if ChallengerGear.isLeapCharacter(chr) and not ChallengerGear.claimed(chr):
    sm.sendNext("I'll make sure you have the gear you'll need for the challenges you'll face.")
    sm.sendSay(ChallengerGear.guideText(chr))
    if sm.sendAskYesNo("You'll get the equipment above and #b3 types of Ride or Die Totems#k.\r\n" + TOTEMS + "\r\n"
                       "This reward can be received #ronce per account#k. Do you want to receive it now?"):
        answer = sm.sendAskText("\r\nIf you want to claim the reward, please enter #fs17##r#e'Claim'#k#n#fs12#.", "", 1, 30)
        if answer == CLAIM and ChallengerGear.claim(chr):
            sm.sendSayOkay("Here's the equipment and #b3 types of Ride or Die Totems#k! Please check your Equip tab.\r\n"
                           + TOTEMS)
