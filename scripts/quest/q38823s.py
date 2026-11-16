# 38823 [Heliseum] Shadows of Grandis
EDEA = 3001000
SECRET_MERCHANT_MEET_UP = 401020300
HELISEUM_COMMUNICATOR = 2636969

sm.setSpeakerType(4)
sm.setSpeakerID(EDEA)
sm.sendNext("I looked into how to restore the Blue Dragon Cannon. Naturally, it's not gonna be easy. I mean, it's a cannon that responds to a person's will after all. And Reclamation HQ doesn't have the resources to produce a lot of them, so parts are hard to come by.")
sm.sendSay("We can get most of this without too much trouble, but the #bamplifier#k--that'll be difficult. The materials we need don't even exist in Pantheon. We've always had to trade for them.")
sm.sendSay("But all of our trade routes were disrupted when Heliseum fell, and it'll take too long to create a new one.")
sm.sendSay("*sigh* ...We have no choice but to trade with the #bShadowdealers#k. Do you know anything about them?")
sm.sendSay("As the name suggests, the Shadowdealers operate in the shadows of Grandis, but they have incredible reach. I heard #kthey were the ones who delivered the Vision Bomb to the High Flora#k.")
sm.sendSay("That's not to say they support the High Flora. #bNo, the Shadowdealers are only in it for the money. In fact, they'd sell their own souls if you made a good offer.#k I wouldn't trust them as far as I could throw them, but it seems this is our only option.")
sm.sendSay("The Shadowdealers have made several lucrative offers to the Nova recently, so I'm sure they'll be happy to hear we're finally interested. Why don't you meet with them and see if we can come to some kind of arrangement? ")
if sm.sendAskAccept2("Here. Take this receiver. You can use it at the merchant meet-up spot to call them. Good luck.\r\n\r\n#e#r* If you accept, you will move to the relevant field.#k"):
    sm.sendNext("You're still planning to get that #bamplifier for the Blue Dragon Cannon#k, right? I certainly can't. I'm working on all the other parts we need for the cannon.")
    sm.giveItem(HELISEUM_COMMUNICATOR)
    sm.startQuest(parentID)
    sm.warp(SECRET_MERCHANT_MEET_UP)
sm.dispose()
