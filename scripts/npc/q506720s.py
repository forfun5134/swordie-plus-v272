# Watch the Maplayer One Video (Event List 7/150)
MAPLE_ADMINISTRATOR = 9010000
MAPLAYER_ONE_VIDEO = 506720
VIDEO = "https://g.nexonstatic.com/maplestory/cms/v1/ms-maplayer-one-igv"
EXP_COUPON = 2450163
COUPON_HOURS = 14 * 24

sm.setSpeakerType(3)
sm.setParam(4)
sm.setInnerOverrideSpeakerTemplateID(MAPLE_ADMINISTRATOR)
if not sm.hasQuestCompleted(MAPLAYER_ONE_VIDEO):
    sm.sendNext("Hello, #b#h0##k. To celebrate Maplayer One, we've recorded a special video for our Maplers.\r\n"
                "If you give it a look, I'll give you an item reward. Want to watch it now? \r\n"
                " #r(This event quest can be completed once per world until 2/9/2027 11:59 PM UTC.)")
    if not chr.getField().getInfo().isTown():
        sm.sendSay("You can only use that in town.")
    elif not sm.canHold(EXP_COUPON):
        sm.sendSayOkay("Please make room in your Use inventory first.")
    else:
        sm.playWebVideoAndWait(VIDEO)
        sm.giveItemWithExpiry(EXP_COUPON, COUPON_HOURS)
        sm.completeQuestNoRewards(MAPLAYER_ONE_VIDEO)
        sm.setParam(5)
        sm.sendNext("Here, take this #i%d# #b#t%d##k! It's a reward for watching the video. Thanks for being a part of "
                    "Maplayer One!" % (EXP_COUPON, EXP_COUPON))
