# A caretaker in your house (Amy 9400920, Alvin 9400921: the template maps' NPCs, the same script for both). Caretaker's Support, once a
# day: one of the four Caretaker's Support skills (String/Skill.img 80011827, 80011830-80011832), values and duration
# from the MapleStory Wiki (Home: Caretaker's Support), see Home.caretakerSupport. The caretakers' own lines aren't in
# the client data apart from the question in the tutorial picture.
from net.swordie.ms.client.character.home import Home
import time

HOME_QR = 89999941  # server-only record: Home dailies (key support = the day the support buff was taken)
today = time.strftime("%Y%m%d", time.gmtime())  # GMS dailies reset at 00:00 UTC

if sm.getQRValue(HOME_QR, "support") == today:
    sm.chat("You already received Caretaker's Support today.")
else:
    # the question is GMS's (the Home tutorial picture Effect/DirectionWz2.img/effect/myHomeTuto/6 shows it)
    text = "#face0#You know I'm always rooting for you, right? What can I do for you today?\r\n"
    for i, skill in enumerate(Home.CARETAKER_SUPPORT):
        text += "#L%d##s%d# #q%d##l\r\n" % (i, skill, skill)
    sm.setBoxChat()
    sel = sm.sendNext(text)
    if 0 <= sel < len(Home.CARETAKER_SUPPORT):
        Home.caretakerSupport(chr, sel, 0, 0)
        sm.setQRValue(HOME_QR, "support", today)
sm.dispose()
