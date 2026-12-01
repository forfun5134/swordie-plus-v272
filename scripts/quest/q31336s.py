# [Stone Colossus] Rolling with Kupo. GMS 272.3 capture Stone-Colossus-02 (2026-11-24): Kupo's lines and the test drive
# question; yes takes you to the test drive scene (Hidden Street: Stone Colossus 924030001), which starts the quest at
# its end. What "no" does isn't captured.
KUPO = 2210002
TEST_DRIVE = 924030001

sm.setSpeakerType(4)
sm.setSpeakerID(KUPO)
sm.sendNext("Who are you? Come to meet the famous driver, master of the wheel, Kupo?! I knew it. My fame is spreading "
            "across Maple World. It'll be a hundred million Mesos for an autograph, but I'll let you take a picture with "
            "me for 75.")
sm.sendSay("Not even a chuckle? Let me introduce myself like a proper gent. The name's Kupo. Rhymes with 'eww, slow'.")
sm.sendSay("You're not much for small talk, are you? I get it. I respect your need for speed. As you may know, getting up "
           "to the Stone Colossus ain't exactly a walk in the park. ")
if sm.sendAskYesNo("But I've got a ride that will make it a trip to remember! Don't believe me? Then how about a #btest "
                   "drive#k? "):
    sm.setParam(1)
    sm.sendNext("That's right! Let's do this!")
    sm.warp(TEST_DRIVE)
sm.dispose()
