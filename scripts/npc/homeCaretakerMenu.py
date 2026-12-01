# Housing_RunScript (v272.3). The recorded daily conversation is Alvin's market trip.
from java.time.format import DateTimeFormatter
from net.swordie.ms.util import ResetClock
from net.swordie.ms.client.character.home import Home, HomeShopping
import time
import random
from java.lang import System

manager = Home.caretakerOf(chr)
state = Home.CARETAKER_RECORD
# Call Caretaker on Jenny's page: its Housing_RunScript action isn't captured (8 Amy, 9 Alvin; 10 assumed)
JENNY_CALL = 10
# caretaker stats records (Etc/myHome.img Manager/N/statsQuestID): Amy, Alvin, Jenny
stats = {9400921: 501466, Home.JENNY: 501467}.get(manager, 501465)
today = ResetClock.today().format(DateTimeFormatter.ofPattern("yy/MM/dd"))
legacy_day = time.strftime("%Y%m%d", time.gmtime())


def active():
    return Home.canManageCaretaker(chr) and Home.caretakerOf(chr) == manager


def stat(key):
    return int(sm.getQRValue(stats, key) or "0")


# Alvin's lines when you click him or pick Talk, one per conversation (GMS 272.3: the twins line from a packet capture,
# 2026-11-22, with #face1#; the rest from Sena's GMS screenshots the same day, faces not captured, #face1# as the
# captured ones). Which line GMS picks isn't known: one at random. #h0# is the character's name.
ALVIN_LINES = [
    "I like to relax at home, and Amy likes to go out and play. We're twins, but we're total opposites.",
    "Every time we get a new neighbor, my heart starts pounding. Because I just know Amy's going to cause more "
    "problems...",
    "Too bad Mr. Carpenter's not around to help. He's out gathering wood right now.",
    "Time flies whenever I'm watering plants. Something about them just makes me so comfortable. They make great "
    "decorations, too!",
    "#h0#, how are things? Are you doing well?",
    "I think the more chairs, the better. You never know when friends will come over, right?",
    "You know, I think Kitty might be older than we are.",
    "I ran into Ethan in the town square today. He asked if you were putting his table to good use.",
    "Amy's asleep. She goes to bed around ten.",
    "Trudy's always been like my little sister. You know what her first word was? It was 'Kiiitty'.",
    "Did you hear Kenneth's place has some new furniture?",
    "Where's Amy? I haven't been able to find her since this morning. She wouldn't go anywhere dangerous, would she?",
    "Hmm... That wall looks a little bare. Maybe put a picture there, just a little one.",
    "#h0#, how was your day today?",
    "I visited another friend's house today, but I still think your house is the nicest.",
    "Just changing the color of the roof will change your home's whole atmosphere.",
    "Miranda was a painter before she started running the flea market. Before that, she wrote songs, and before "
    "that, she took pictures.",
    "Ethan can be a little... mischievous sometimes, but he's got a good heart.",
    "Amy loves to eat. Just watching her eat makes ME full.",
    "For some reason, I'm always mesmerized whenever I look at coral. I should go to an aquarium someday.",
]


# Amy's lines when you click her or pick Talk (GMS 272.3 packet capture 2026-11-22: 18 in 40 clicks, all #face1#,
# GMS's typos and trailing spaces kept). Whether there are more, and how GMS picks, isn't known: one at random.
AMY_LINES = [
    "#face1#Ugh, I went to Trudy's place a while ago because I wanted some Cream Bread, but her dad they were already sold out. I'm glad they're doing well, but... I kinda wanted it to be my secret restaurant, you know? ",
    "#face1#Umm, #h0#? You're awake?",
    "#face1#Hmm... #h0# should have been here by now... Oh! You're here! Hey, you haven't seen a letter from my parents lying around, have you? Maybe it got delievered to the wrong place? They usually write me once a year, but...",
    "#face1#Hey, #h0#, what's it feel like to have an adventure? ",
    "#face1#Hmm, magic is really hard. Just BUFFING magic is hard. How does anybody ever throw fire and ice? Magicians really are amazing! ",
    "#face1#I think we've got another new neighbor! It's good to have more company, but now I'm seeing Alvin less. He's probably out helping the new person with all their interior design. ",
    "#face1##h0#, you're back! What have you been up to?",
    "#face1##h0#, what's your favorite food? Don't tell anybody, but I'm practicing cooking these days, hehe.",
    "#face1#There are a lot of people in the square. Is there an event going on or something? ",
    "#face1#I saw Miranda painting at the fountain bench today. If she keeps it up at that pace, she'll get really good, really fast.",
    "#face1##h0#, you've probably tasted all the food in Maple World, right? I'm so jealous! What was your favorite? ",
    "#face1#Hey, #h0#, have you eaten yet? I'm starving!",
    "#face1#There are so many violets in the forest! You can smell the flowers all through Querencia. I hope it's like this every day! ",
    "#face1#Trudy really misses you! When you have some free time, why don't you go to the town square and play with her?",
    "#face1#Don't let his looks fool you; Ethan gets scared easily. He was over at the flowerbed, and he freaked out over some bees! ",
    "#face1#Looks like you had another good day, #h0#. You must be tired, though. Have a seat, get some rest! ",
    "#face1#I think more people are giving Kitty food. She's so chonky now. I've got to start taking her on longer walks! ",
    "#face1#Did you do anything fun today? I want to hear all about it!",
    # GMS 272.3 capture NisosIce-Amy-01 (2026-11-23)
    "#face1##h0#, have you had lunch yet? The weather was so nice, I bought a sandwich and went to eat in the town square!",
]


# The talk's packets as GMS 272.3 sends them (packet capture 2026-11-22): the caretaker's lines with choices are
# AskMenu from the Caretaker spot (9400930, speaker type 4, flags 0x84) with the caretaker as inner speaker; the
# player's topic menu the same with flags 0x82; the caretaker's last line box chat (type 3, flags 0x24) and the
# reward box chat as the player (type 3, flags 0x38).
SPOT = 9400930


def dialogue(speaker_type, outer, param, inner=0):
    sm.resetParam()
    sm.setSpeakerID(outer)
    sm.setParam(param)
    sm.setSpeakerType(speaker_type)
    sm.setColor(1)
    if inner:
        sm.setInnerOverrideSpeakerTemplateID(inner)


# The last reply picked from a caretaker's menu (None until one is): a reply no capture covers yet still gets the day's
# reward (see talk()).
picked = [None]
refused = [False]


def ask(text):
    dialogue(4, SPOT, 0x84, manager)
    picked[0] = sm.sendNext(text)
    return picked[0]


def me_ask(text):
    dialogue(4, SPOT, 0x82)
    return sm.sendNext(text)


def say(text):
    dialogue(3, 0, 0x24, manager)
    return sm.sendNext(text)


def todays(talks, salt):
    """One of the known talks for a topic, the same all day for a character. GMS gives different characters different
    talks the same day (2026-11-25: Amy's burgers and orange juice weather talks); how it picks isn't known, so here
    it's random per character and day."""
    rng = random.Random((chr.getId() * 100003 + ResetClock.today().toEpochDay()) * 31 + salt)
    return talks[rng.randrange(len(talks))]


# What a reply raises: the same reply raised different amounts and even a different attribute on different days
# (Amy's picnic, first reply: Shopping +2, Closeness +5 on 2026-11-22, +5, +3 on 2026-11-28; Alvin's buff practice,
# "That's good to hear!": Shopping +5, Closeness +3 on 2026-11-26, Decorating +4, Closeness +4 on 2026-11-30; Amy's
# cocoa, "Maybe you're just tired?": Decorating +2, Closeness +3, then Housework +4, Closeness +1). So the attribute
# and both amounts look random: across every captured talk the attribute went up 1-5 and Closeness 1-6. One reply
# lowered Closeness instead (-2, then -3): rolled in that range.
# The attributes and amounts in each stat_gain call are what that capture gave.
ATTRIBUTE_GAIN = (1, 5)
CLOSENESS_GAIN = (1, 6)
# Amy's "I agree. You should keep practicing." lowered Closeness by 2 (2026-11-28), then by 3 (2026-12-01); the
# community talk-options sheet (Maplestory Housing - Talk Options, 2024-10-02, GMS players' entries) has -5 and -3
CLOSENESS_LOSS = (-5, -2)
# An "I have a question!" answer raises Closeness more: +4 to +8 in that sheet (Alvin's question 2 captured: +6)
CLOSENESS_QUESTION_GAIN = (4, 8)
question_talk = [False]
ATTRIBUTES = [("s1", "Housework"), ("s2", "Decorating"), ("s3", "Shopping"), ("s4", "Hospitality")]


def rolled(key, gain):
    if gain < 0:
        return random.randint(CLOSENESS_LOSS[0], CLOSENESS_LOSS[1])
    if gain == 0:
        return gain
    low, high = ((CLOSENESS_QUESTION_GAIN if question_talk[0] else CLOSENESS_GAIN) if key == "s5"
                 else ATTRIBUTE_GAIN)
    return random.randint(low, high)


def stat_gain(names, gains):
    """The daily talk's reward: caretaker stats up (record 501465 Amy / 501466 Alvin, 0-100), talkDate set."""
    if not active() or sm.getQRValue(state, "talkDate") == today:
        return
    attribute = random.choice(ATTRIBUTES)
    names = [attribute[1] if key != "s5" else name for name, (key, _) in zip(names, gains)]
    gains = [(attribute[0] if key != "s5" else key, rolled(key, gain)) for key, gain in gains]
    old = [stat(key) for key, _ in gains]
    # a gain can be negative (GMS 272.3 capture amy-buff_practice-keep_practicing: Closeness -2, shown as "-2")
    new = [max(0, min(100, value + gain)) for value, (_, gain) in zip(old, gains)]
    sm.setQuestEx(stats, dict((key, str(value)) for (key, _), value in zip(gains, new)))
    sm.setQRValue(state, "talkDate", today)
    dialogue(3, 0, 0x38)
    text = "#b(After a pleasant conversation, #p%d#'s, #p%d# attribute has increased!)" % (manager, manager)
    for name, before, after in zip(names, old, new):
        text += "\r\n#b%s#k has increased by #b%d#k! (%d -> #b%d#k)" % (name, after - before, before, after)
    sm.sendNext(text)


def talk():
    alvin = manager == 9400921
    jenny = manager == Home.JENNY
    # Jenny's lines and talks aren't captured: no greeting and no daily talk for her yet
    available = sm.getQRValue(state, "talkDate") != today and not jenny
    greeting = "" if jenny else "#face1#" + random.choice(ALVIN_LINES) if alvin else random.choice(AMY_LINES)
    if available:
        greeting += "\r\n\r\n#L1# #bSpeak with #p%d##k#l\r\n\r\n#L99# #bView caretaker info#k#l" % manager
    else:
        greeting += "\r\n\r\n\r\n#L99# #bView caretaker info#k#l"
    selection = ask(greeting)
    picked[0] = None  # only a reply to the caretaker counts
    if selection == 99:
        Home.openCaretakerPanel(chr)
        return
    if selection != 1 or not available:
        return
    if alvin:
        alvin_talk()
    else:
        amy_talk()
    if picked[0] is not None and picked[0] >= 0 and not refused[0]:
        # a reply no GMS capture covers yet (its answer isn't known, so none is said): still the day's reward, an
        # attribute and Closeness up as every captured reply gives (does nothing once a captured reply gave it)
        stat_gain(["Housework", "Closeness"], [("s1", 1), ("s5", 1)])


def alvin_talk():
    # The topic menu as Amy's (GMS 272.3 capture 2026-11-22); "How's the weather today?" and Alvin's answer are from a
    # GMS guide video (Sena, 2026-11-22; face not visible, #face1# assumed). Choices whose answer isn't recorded get
    # the day's reward in talk(), without an answer, until they're captured.
    topic = me_ask("(What should I talk to them about?)\r\n\r\n#L0# #b#p9400921#, what are you up to today?#k#l"
                        "\r\n#L1# #bHow's the weather today?#k#l\r\n#L2# #b#p9400921#, I have a question!#k#l")
    if topic == 1:
        if ask("#face1#It's supposed to be clear and sunny all day today. Perfect for outdoor activities.\r\n\r\n"
                    "#L0# #bAny plans today, #p9400921#?#k#l\r\n"
                    "#L1# #bGood weather for adventuring, then. Thanks for the forecast!#k#l\r\n"
                    "#L2# #bI bet Amy's got a picnic planned, then.#k#l") == 0:
            # the reply after "Any plans today?" and its reward (same video: Decorating +5, Closeness +2)
            say("#face1#I was thinking of washing my linens and hanging them out to dry. I should probably also "
                        "water my flowers and take care of some chores.")
            stat_gain(["Decorating", "Closeness"], [("s2", 5), ("s5", 2)])
        return
    if topic == 2:
        alvin_question()
        return
    if topic != 0:
        return
    # "What are you up to today?" is a different talk on different days in GMS (the market, the furniture store, the
    # buff practice)
    todays([alvin_market_talk, alvin_furniture_talk, alvin_buff_talk], 1)()


def alvin_furniture_talk():
    # GMS 272.3 capture Alvin-Doing-Today-Market (2026-11-24): Shopping +1, Closeness +5. The capture has no client
    # packets; Sena confirmed he picked the first choice.
    reply = ask("#face0#I've got some free time today, so I'm stopping by Miranda's market, and then heading over to a "
                "furniture store. It's been a while since I've decorated, so I'm curious to see what's in style. and get "
                "a peek at how other people are handling their interior design!\r\n\r\n"
                "#L0# #bWhy do you want to see other people's designs?#k#l\r\n"
                "#L1# #bLet me know if you find any cool new furnishings.#k#l\r\n"
                "#L2# #bPlease say hello to Miranda for me.#k#l")
    if reply == 0:
        say("#face1#Decorating is my little hobby. I love to see the unique ways different people arrange their homes to "
            "give me new ideas.")
        stat_gain(["Shopping", "Closeness"], [("s3", 1), ("s5", 5)])
    elif reply == 1:
        # GMS 272.3 capture alvin-up_to-market-cool (2026-11-25)
        say("#face2#It's a deal! And if you bring home any new trophy furnishings, you've got to show them to me.")
        stat_gain(["Hospitality", "Closeness"], [("s4", 1), ("s5", 2)])
    elif reply == 2:
        # GMS 272.3 capture alvin-market-say_hello_to_miranda (2026-12-01): Decorating +2, Closeness +4
        say("#face0#Hmm. It would be better if you said hi in person. You really should stop by the town square to hang "
            "out sometime. Everyone will be delighted!")
        stat_gain(["Decorating", "Closeness"], [("s2", 2), ("s5", 4)])


def alvin_buff_talk():
    # GMS 272.3 capture alvin-up_to-buff_practice-why (2026-11-26): Housework +1, Closeness +1
    reply = ask("#face0#I'm thinking of heading to the square to practice my buffs. I'm always trying to make them last "
                "longer, you know?\r\n\r\n"
                "#L0# #b...Why would you do that in the town square?#k#l\r\n"
                "#L1# #bThat's good to hear!#k#l\r\n"
                "#L2# #bI appreciate you doing all that for me.#k#l")
    if reply == 0:
        say("#face1#Because when you practice with someone else, they benefit too! Ethan loves my buffs. He says they "
            "really help him bring down big trees.")
        stat_gain(["Housework", "Closeness"], [("s1", 1), ("s5", 1)])
    elif reply == 1:
        # GMS 272.3 capture alvin-buff_practice-good_to_hear (2026-11-28): Shopping +5, Closeness +3
        say("#face2#I'm glad you feel that way. I'll continue to do what I can to support you on your adventures.")
        stat_gain(["Shopping", "Closeness"], [("s3", 5), ("s5", 3)])
    elif reply == 2:
        # GMS 272.3 capture alvin-buff_practice-appreciate (2026-11-29): Decorating +5, Closeness +2
        say("#face2#You're welcome! It makes me happy to support you in any way I can.")
        stat_gain(["Decorating", "Closeness"], [("s2", 5), ("s5", 2)])


def alvin_market_talk():
    # the three replies as GMS 272.3 sends them (capture alvin-doing_today-violets, 2026-11-27)
    reply = ask("#face0#I'm going to the market today to buy some ingredients. Amy hasn't been herself lately, "
                "so I thought I'd make her a special meal. While I'm out, I'd also like to pick up a bouquet "
                "of gorgeous violets.\r\n\r\n#L0# #bWhat are you going to make her?#k#l\r\n"
                "#L1# #bDoes it have to be violets?#k#l\r\n#L2# #bWhat's wrong with Amy?#k#l")
    if reply == 1:
        # GMS 272.3 capture alvin-doing_today-violets (2026-11-27): Decorating +5, Closeness +4
        say("#face1#Both Amy's and my birth flowers are violets. I'm sure she'll appreciate the gesture.")
        say("#face2#Oh yeah! Did you know that in the language of flowers, violets mean eternal friendship? It's so "
            "inspiring. What's your birth flower, #h0#?")
        dialogue(3, 0, 0x38)
        sm.sendNext("(What is my birth flower...?)\r\nHmm... I don't know, I'll get back to you on that one.")
        say("#face1#Okay. But it's fine if you don't want to look into it.")
        stat_gain(["Decorating", "Closeness"], [("s2", 5), ("s5", 4)])
        return
    if reply != 0:
        return
    say("#face2#Chicken drumsticks grilled with fresh oranges, topped with a hearty helping of savory cheese! "
                "Doesn't that sound mouthwatering? I spent a long time planning a meal she would love. "
                "I just know it will bring a smile to her face!")
    stat_gain(["Decorating", "Closeness"], [("s2", 3), ("s5", 1)])


def alvin_question():
    question_talk[0] = True
    # GMS 272.3 capture NisusWH-Alvin-01 (2026-11-23). His stats record had askR=1 there, Amy's askR=0 when she
    # wouldn't answer ("It's a secret!"); what askR means isn't known (Alvin's was 0 and Amy's 1 on 2026-11-24, so it
    # changes, maybe daily). The #L numbers look like question ids, three
    # of them offered; whether the three change isn't known, so these three. Only question 2 is captured; the
    # others end the talk without a reward. The capture has no client packets; Sena confirmed he picked the first
    # choice.
    question = ask("#face2#Are you asking because you're interested in me? Then go ahead, ask me anything.\r\n\r\n"
                   "#L2# #bDon't you want to leave Querencia and live somewhere else?#k#l\r\n"
                   "#L7# #bWhat's your dream?#k#l\r\n"
                   "#L4# #bWhat do you think is the most important thing when it comes to interior design?#k#l")
    if question != 2:
        return
    if ask("#face0#I've never thought about leaving Querencia.\r\nI want to go on an adventure to find my parents, "
           "but to me, Querencia is home, and it's the place I'll always come back to.\r\n\r\n"
           "#L0# #bYou really do like Querencia, don't you?#k#l\r\n#L1# #bI'm like Alvin too.#k#l") != 0:
        return
    say("#face1#Yeah... I like Querencia. I like my home, my neighbors, and I like you too, #h0#.")
    stat_gain(["Shopping", "Closeness"], [("s3", 2), ("s5", 6)])

def amy_talk():
    # GMS 272.3 packet captures (2026-11-22 to 30); a reply not captured yet gets the day's reward in talk().
    topic = me_ask("(What should I talk to them about?)\r\n\r\n#L0# #b#p9400920#, what are you up to today?#k#l"
                   "\r\n#L1# #bHow's the weather today?#k#l\r\n#L2# #b#p9400920#, I have a question!#k#l")
    if topic == 1:
        todays([amy_cocoa_talk, amy_burgers_talk, amy_orange_juice_talk], 2)()
        return
    if topic == 2:
        # GMS 272.3 capture housing-talk-shopping-gms-20261122-221107: no reward, and the day's talk isn't used up
        say("#face4#Nooo! It's a secret!")
        dialogue(3, 0, 0x38)
        sm.sendSay("You didn't even hear it yet...")
        dialogue(3, 0, 0x24, manager)
        sm.sendSay("#face2#I'm very, very busy right now! I'll answer later!")
        refused[0] = True
        return
    if topic != 0:
        return
    # "What are you up to today?" is a different talk on different days in GMS (the picnic, the buff practice, the
    # sunbathing)
    todays([picnic_talk, buff_talk, sunbathing_talk], 3)()


def amy_cocoa_talk():
    # GMS 272.3 packet capture 2026-11-22 (recording-caretaker-more-talking-2): Decorating +2, Closeness +3. The
    # capture has no client packets; Sena confirmed he picked the first choice.
    reply = ask("#face1#Today's weather makes me want to lie on the sofa and drink hot cocoa!\r\n\r\n"
                "#L0# #bThe weather doesn't seem too bad. Maybe you're just tired?#k#l\r\n"
                "#L1# #bI don't think I've ever heard of that kind of weather.#k#l\r\n"
                "#L2# #bOh. That's good to know, thanks.#k#l")
    if reply == 0:
        say("#face1#The sky's a little cloudy, though. It could still rain. Best to stay at home on a day like this!")
        stat_gain(["Decorating", "Closeness"], [("s2", 2), ("s5", 3)])
    elif reply == 1:
        # GMS 272.3 capture Amy-Weather-Dont-Think (2026-11-24)
        say("#face1#It's gloomy out, and a chilly wind is blowing! Why would you want to do anything else besides "
            "relax at home and drink hot cocoa?")
        stat_gain(["Hospitality", "Closeness"], [("s4", 3), ("s5", 1)])
    elif reply == 2:
        # GMS 272.3 capture amy-cocoa-good_to_know (2026-11-27)
        say("#face2#You're welcome! ")
        stat_gain(["Housework", "Closeness"], [("s1", 3), ("s5", 2)])


def amy_burgers_talk():
    # GMS 272.3 capture amy-weather-burgers-sunny (2026-11-25): Housework +1, Closeness +3
    reply = ask("#face2#Today is a great day for grilling burgers at the park!\r\n\r\n"
                "#L0# #bYou mean because it's warm and sunny out?#k#l\r\n"
                "#L1# #bI don't think I've ever heard of that kind of weather.#k#l\r\n"
                "#L2# #bOh. That's good to know, thanks.#k#l")
    if reply == 0:
        say("#face2#That's right! It's also perfect weather for adventuring. Have a good one out there, #h0#!")
        stat_gain(["Housework", "Closeness"], [("s1", 1), ("s5", 3)])


def amy_orange_juice_talk():
    # GMS 272.3 captures amy-weather-orange_juice-hot (2026-11-25) and amy-weather-orange_juice-dont_think
    # (2026-11-26)
    reply = ask("#face2#On a day like today, I wish I could reach for a glass of freshly-squeezed orange juice. Maybe I "
                "should go out and plant an orange tree! Wouldn't it be great to have fresh oranges you can pick and "
                "juice whenever you want?\r\n\r\n"
                "#L0# #bI'm guessing it's pretty hot out there. Thanks for letting me know.#k#l\r\n"
                "#L1# #bI don't think I've ever heard of that kind of weather.#k#l\r\n"
                "#L2# #bDo you want some orange juice?#k#l")
    if reply == 0:
        say("#face2#That's right! It's really hot outside. If you're going hunting, be careful not to overdo it!")
        stat_gain(["Housework", "Closeness"], [("s1", 5), ("s5", 3)])
    elif reply == 1:
        say("#face4#*sigh*... Are you serious?! After a long day sweating under the scorching sun, what do you think is "
            "the most refreshing beverage? Water? Soda? Nope, it's a delicious glass of orange juice! Take a step out "
            "into that heat and I'm sure you'll agree.")
        stat_gain(["Housework", "Closeness"], [("s1", 3), ("s5", 3)])
    elif reply == 2:
        # GMS 272.3 capture amy-orange_juice-do_you_want (2026-11-27)
        say("#face2#Er... A little? I went out for a bit, and it was super hot! I was sweating so much. A glass of cold "
            "orange juice would definitely hit the spot!")
        stat_gain(["Shopping", "Closeness"], [("s3", 3), ("s5", 2)])


def picnic_talk():
    reply = ask("#face2#Today I'm going on a picnic in the forest with Trudy and Kitty! On the way there, I'll see if "
                   "anyone wants to join us. I bet Ethan will be super stoked to come along. Miranda will probably say "
                   "'I'm all right, thank you. Go enjoy yourselves.'\r\n\r\n"
                   "#L0# #bI'd love to go with you, but I'm pretty busy. I hope you have fun!#k#l\r\n"
                   "#L1# #bIf Miranda isn't going, I doubt Ethan will be interested.#k#l\r\n"
                   "#L2# #bIsn't the forest dangerous?#k#l")
    if reply == 0:
        say("#face0#I figured. That's why I didn't bother to ask. You're #ealways#n busy. It would be nice if we "
            "could spend more time together... ")
        # GMS: Shopping +2, Closeness +5 on 2026-11-22; Shopping +5, Closeness +3 on 2026-11-28
        # (capture amy-what_doing-forest-love_to_go)
        stat_gain(["Shopping", "Closeness"], [("s3", 2), ("s5", 5)])
    elif reply == 1:
        # GMS 272.3 capture housing-talk-shopping-gms-20261122-221107
        say("#face2#Haha! You know Ethan so well!")
        stat_gain(["Housework", "Closeness"], [("s1", 1), ("s5", 2)])
    elif reply == 2:
        # GMS 272.3 capture Amy-Forest-Option-Shopping (2026-11-24)
        say("#face2#It's fine! The area around Querencia is very safe. I've been playing in the forest since I was four "
            "years old, and I've never once run into any monsters... or any jerks! Besides, if I'm in danger, you'll "
            "come running to my rescue, right?")
        stat_gain(["Hospitality", "Closeness"], [("s4", 2), ("s5", 3)])


def buff_talk():
    # GMS 272.3 capture NisosIce-Amy-01 (2026-11-23): Decorating +4, Closeness +5. The capture has no client packets;
    # Sena confirmed he picked the first choice.
    reply = ask("#face0#I've been practicing my buff for you today, but it hasn't improved one bit... Sigh...\r\n\r\n"
                "#L0# #bThat's not true! You've gotten much better at it! Your support has made a world of difference.#k#l\r\n"
                "#L1# #bI agree. You should keep practicing.#k#l\r\n"
                "#L2# #bIt's okay if you're not that good at it. Just keep trying!#k#l")
    if reply == 0:
        say("#face2#Really? You mean it? That makes me so happy! I'll practice even harder from now on!")
        stat_gain(["Decorating", "Closeness"], [("s2", 4), ("s5", 5)])
    elif reply == 1:
        # GMS 272.3 captures amy-buff_practice-keep_practicing (2026-11-28): Housework +1, Closeness -2;
        # keep_practicing2 (2026-12-01): Shopping +5, Closeness -3
        say("#face3#...Yeah. I'm not very good at it. I guess I should just give up.")
        say("#face4#...Is that what you expected me to say? Well too bad! Just you wait, I'll show you what I'm capable "
            "of!")
        stat_gain(["Housework", "Closeness"], [("s1", 1), ("s5", -2)])
    elif reply == 2:
        # GMS 272.3 capture amy-buff_practice-its_okay (2026-11-29): Decorating +1, Closeness +3
        say("#face1#I appreciate that, but I'm committed to helping you! Just give me some time to practice! Before "
            "long, my buffs will be so good you'll think I'm a master mage!")
        stat_gain(["Decorating", "Closeness"], [("s2", 1), ("s5", 3)])

def sunbathing_talk():
    # GMS 272.3 capture questamy-what_doing_today-vitamin_d (2026-11-26): Housework +5, Closeness +3
    reply = ask("#face1#I've got a full day planned. Since it's so sunny out, I thought I'd lay out in the square and do "
                "some sunbathing. Gotta get that vitamin C!\r\n\r\n"
                "#L0# #b...Uhh, I think you mean vitamin D...#k#l\r\n"
                "#L1# #bThat sounds like fun!#k#l\r\n"
                "#L2# #bI like to get a little cleaning done on nice days like this.#k#l")
    if reply == 0:
        say("#face3#Er-- I know! I just misspoke. Don't make fun of me!")
        stat_gain(["Housework", "Closeness"], [("s1", 5), ("s5", 3)])
    elif reply == 1:
        # GMS 272.3 capture amy-sunbathing-sounds_like_fun (2026-11-29): Decorating +3, Closeness +2
        say("#face2#Well, I'll be heading out, then! Look after the house, okay?")
        stat_gain(["Decorating", "Closeness"], [("s2", 3), ("s5", 2)])
    elif reply == 2:
        # GMS 272.3 capture amy-sunbathing-cleaning (2026-11-30): Housework +5, Closeness +1
        say("#face1#Oh, uh... nice! Why don't we both do some cleaning, and then you can come out to the town square "
            "with me and enjoy the sun! How does that sound?")
        stat_gain(["Housework", "Closeness"], [("s1", 5), ("s5", 1)])


def support():
    def used():
        return (sm.getQRValue(state, "buffDate") == today
                or sm.getQRValue(89999941, "support") == legacy_day)
    if used():
        sm.chat("You already received Caretaker's Support today.")
        return
    skills = list(Home.CARETAKER_SUPPORT)
    menu = "\r\n".join("#L%d##b#s%d# #q%d##k#l" % (s, s, s) for s in skills)
    skill = sm.sendNext("#face0#You know I'm always rooting for you, right? What can I do for you today?\r\n\r\n" + menu)
    if skill not in skills:
        return
    level = min(6, stat("s5") // 20 + 1)
    effect = ("*EXP +%d%%, stacks with EXP Coupons (Lv. %d)\r\n" % (4 + level, level) if skill == skills[0] else "")
    if not sm.sendAskAccept("#face0#Do you want #b#s%d# #q%d##k as your buff for the day?\r\n\r\n#b%s* Duration: 15 min#k"
                           % (skill, skill, effect)):
        return
    if active() and not used():
        Home.applyCaretakerSupport(chr, skills.index(skill), stat("s5"), 15)
        sm.setQRValue(state, "buffDate", today)
        sm.setQRValue(89999941, "support", legacy_day)
        sm.sendNext("#face1#Tada! What do you think? I gave you the #b#s%d# #q%d# Lv. %d#k buff today!" % (skill, skill, level))


def call(target):
    """Call Caretaker on a caretaker's page (GMS 272.3 packet captures 2026-11-22: action 8 Amy, 9 Alvin). The
    current caretaker hides or comes back; another one takes over once every 10 minutes (record 500773 lTime, the
    time the next change is allowed, yy/MM/dd/HH/mm on the client's clock), with their greeting (Alvin's captured; Amy's not yet).
    Too soon, the current caretaker says so with the minutes left, rounded down (GMS showed 9 min 4 s after)."""
    if target == manager:
        hide = sm.getQRValue(state, "managerHide") != "1"
        sm.setQRValue(state, "managerHide", "1" if hide else "0")
        sm.sendNext("#face0#All right. I'm sure I can find something to do. Call me back here whenever you miss me!"
                    if hide else "#face0#Were you lonely? I'm glad to be back!")
        return
    allowed = sm.getQRValue(state, "lTime") or ""
    left = (Home.recordMillis(allowed) - System.currentTimeMillis()) / 1000.0
    if left > 0:
        note = ("\r\n\r\n#b(*You can change the caretaker only #ronce every 10 minutes#b. Time Remaining: #r%d min#b )"
                % int(left // 60))
        if manager == 9400921:
            sm.sendNext("#face3#Uh... I don't think there's anyone you can call right now. Why don't you wait a little "
                        "longer?" + note)
        elif manager == Home.JENNY:
            sm.sendNext(note.lstrip())  # Jenny's own line isn't captured
        else:
            # Amy's from GMS footage (2026-11-22); her face matched to the captured portraits (not captured)
            sm.sendNext("#face3#Hey! You should play with me a little more!" + note)
        return
    sm.setQRValue(state, "manager", {9400921: "1", Home.JENNY: "2"}.get(target, "0"))
    sm.setQRValue(state, "managerHide", "0")
    sm.setQRValue(state, "lTime", Home.recordTime(System.currentTimeMillis() + 600000))
    if target == 9400921:
        sm.resetParam()
        sm.setBoxChat()
        sm.setSpeakerID(target)
        sm.sendNext("#face0#All right! I'm looking forward to working with you!")


if active() and caretakerAction == 0:
    talk()
elif active():
    sm.setBoxChat()
    sm.setSpeakerID(manager)
    if caretakerAction == 2:
        talk()
    elif caretakerAction == 1:
        support()
    elif caretakerAction == 7:
        direction = sm.sendNext("#face1#Should I switch positions? Where do you want me to stand?\r\n\r\n"
                                "#r* The caretaker's position will change to where the character is standing.\r\n\r\n"
                                "#L0# #bLook to the left#k#l\r\n#L1# #bLook to the right#k#l")
        if direction in (0, 1) and active():
            Home.moveCaretaker(chr, direction)
            sm.sendNext("#face0#Okay! Is this my spot from now on?")
    elif caretakerAction in (8, 9):
        call(9400920 if caretakerAction == 8 else 9400921)
    elif caretakerAction == JENNY_CALL:
        call(Home.JENNY)
sm.dispose()
