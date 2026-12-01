# The Home bar's Settings: the caretaker's menu, as GMS 272.3 shows it (packet capture 2026-11-22, recording-settings-01;
# lines, faces and dialogue packets from it). Home name and visitor permissions are kept in Home.SETTINGS_RECORD.
# Not captured: the shopping line when no trip is running ("none" here), what closing a sub-menu does (back to this
# menu here, as GMS showed it again after each).
from net.swordie.ms.client.character.home import Home
from net.swordie.ms.loaders import ForbiddenWordsData
import time
from java.lang import System

manager = Home.caretakerOf(chr)
ZOOMS = [700, 800, 1000, 1200, 1400, 1600, 1800, 2000]  # GMS: 70%, 80%, 100%, then 20% steps to 200%
PERMISSIONS = {  # GMS AuthorityFlag: 8 + the menu number
    4: ("Allow all visitors", None),
    3: ("Don't allow random visits", "Visits through the random visit function are not permitted."),
    2: ("Don't allow random visits or visits while I'm offline",
        "Random visits aren't permitted, nor can players visit while you're offline."),
    1: ("Don't allow random visits or visits while I'm out of the house",
        "Random visits aren't permitted, nor can players visit unless you're home."),
    0: ("Don't allow any visits", "No one is permitted to visit your home."),
}


def box(msg_param):
    sm.resetParam()
    sm.setSpeakerID(0)
    sm.setParam(msg_param)
    sm.setSpeakerType(3)
    sm.setColor(1)
    sm.setInnerOverrideSpeakerTemplateID(manager)


def menu(text):
    box(0x84)
    return sm.sendNext(text)


def say(text, msg_param=0x24):
    box(msg_param)
    return sm.sendSay(text)


def home_name():
    return Home.homeName(chr) or "%s's Home" % chr.getName()


def info():
    trip_end = Home.recordMillis(sm.getQRValue(Home.SHOPPING_RECORD, "t") or "")
    left = (trip_end - System.currentTimeMillis()) // 60000
    shopping = "%d hr %d min" % (left // 60, left % 60) if left > 0 else "none"
    menu("#face0#Home Name: #b%s#k\r\nTotal Visitors: #b0#k,\r\nLikes Received: #b0#k\r\nMax Number of Visitors: #b12#k\r\n"
         "Remaining Time for Furniture Shopping: #b%s#k\r\n\r\n#L0# #rConfirm#k#l" % (home_name(), shopping))


def rename():
    box(0x24)
    name = sm.sendAskText("#face0#Your Home is currently named #b%s#k. What do you want to call it instead?\r\n "
                          % home_name(), "", 4, 30)
    if not name:
        return
    name = name.strip()
    if not name or ForbiddenWordsData.isForbiddenChat(name):
        say("#face0#The name you've selected contains an unacceptable term. Why don't you pick another name?")
        return
    Home.setHomeName(chr, name)
    say("#face1#Your home name has been changed to #b%s#k!" % name)


def permissions():
    current = Home.visitorFlag(chr) - 8
    text = "#face0# Your current preferences are:\r\n#b%s.#k\r\n What do you want to change them to?\r\n" \
           % PERMISSIONS.get(current, PERMISSIONS[4])[0]
    for option in (4, 3, 2, 1, 0):
        if option != current:
            text += "\r\n#L%d##b%s#k#l" % (option, PERMISSIONS[option][0])
    pick = menu(text)
    if pick not in PERMISSIONS or pick == current:
        return
    name, detail = PERMISSIONS[pick]
    box(0x24)
    # "Allow all visitors" wasn't picked in the capture: its line is the others' pattern without a description
    body = "#face0##b#e%s#n#k\r\n%s\r\nShould I change your permissions to those listed above?" \
           % (name, "#b%s\r\n#k" % detail if detail else "")
    if not sm.sendAskAccept2(body):
        return
    Home.setVisitorFlag(chr, 8 + pick)
    say("#face1#Visitor permissions have been changed as follows: #b%s#k!" % name, 0x25)


def zoom():
    Home.zoomMenuOpened(chr)
    instance = chr.getInstance()
    current = instance.getProperty("homeZoom") if instance is not None else None
    level = ZOOMS.index(current) if current in ZOOMS else ZOOMS.index(1000)
    while True:
        pick = menu("#face1#You can use the zoom in/zoom out feature to see your home from afar or up close!\r\n"
                    "#b(Current Ratio: %d%%)#k\r\n\r\n#L0# #bZoom the screen in#l\r\n#L100# Revert the screen to "
                    "#bStandard View#k#l\r\n#L1# #bZoom the screen out#l" % (ZOOMS[level] // 10))
        if pick == 0:
            if level == len(ZOOMS) - 1:
                say("#face3#You cannot zoom in further!", 0x25)
                continue
            level += 1
        elif pick == 1:
            if level == 0:
                say("#face3#You cannot zoom out further!", 0x25)
                continue
            level -= 1
        elif pick == 100:
            level = ZOOMS.index(1000)
        else:
            return
        Home.zoomBegin(chr, ZOOMS[level])
        sm.sendDelay(500)
        Home.zoomEnd(chr)
        if instance is not None:
            instance.addProperty("homeZoom", ZOOMS[level])


HELP = [
    ["#face0#Your home is your very own space to decorate and relax! You can select from a variety of #bhouse styles#k "
     "and #bfurniture#k!",
     "#face0#Your home is #bshared between all of your characters on the same world#k. Once unlocked, any of your "
     "characters can use it. You can also invite other players to visit your home."],
    ["#face0#Press the #b#i3801390##t3801390##k button in the Home menu to change the #barchitectural style#k and "
     "#bappearance#k of your home.",
     "#face0#Choose from a variety of customizations such as roofs, walls, and windows, and click the #bApply#k button. "
     "The new design will take effect almost immediately. Mix and match a variety of customizations to create your own "
     "perfect dream home.",
     "#face0#Changing the #bdesign#k of your home affects the homes overall shape, size, and appearance. Click the name "
     "of any of the blueprints you own to see a preview of the structure. Press the #bConfirm#k button to apply the "
     "design.",
     "#face0#However, please note that changing to a new blueprint will require additional construction that will take "
     "#b1 minute#k to complete. Also note that all placed furniture will be sent to storage."],
    ["#face0#Pressing the #b#i3801391##t3801391##k button in the Home menu to opens #bfurnishing storage#k, where you can "
     "see all the furnishings you own. Collect a variety of furnishing to decorate your home in a fashion that's "
     "uniquely you!",
     "#face0#You can enter #bfurnishing placement#k mode by selecting a furnishing from #bfurnishing storage#k and "
     "pressing the #bPlace#k button, or by pressing the #b#i3801392##t3801392##k button in the Home menu.",
     "#face0#In #bfurnishing placement#k mode, you can your furnishings anywhere within the buildable area. Also note "
     "that wall-mounted furnishings can be placed behind floor furnishings!",
     "#face0#Some furnishings possess #bspecial functions#k, which can be used by #bclicking#k them or pressing the "
     "#bspace bar#k while nearby. Who knows what exciting features your furnishings are hiding?"],
    ["#face0#Want to show off your home decor to your friends? Or are you curious about what they've done with their "
     "homes? You can use the #b#i3801393##t3801393##k button, in the Home menu, to visit or invite them.",
     "#face0#Click the Invite button to invite your friends to your home. Also, if you find another home to your "
     "liking, you can add that Home as a neighbor, so you can invite or visit them more easily next time. ",
     "#face0#Your status message is a good way to express yourself to your neighbors.  ",
     "#face0#You can visit a character's home from their #bcharacter information#k window, or by #bright-clicking#k "
     "them.\r\n\r\nYou can also visit a character's home by #bright-clicking#k their name on your #bfriend list#k or "
     "in the #bchat window#k!",
     "#face0#Ever wanted to see how other people decorate their homes? Well good news! Pressing the "
     "#b#i3801394##t3801394##k button in the Home menu will allow you to visit the home of a randomly selected player!",
     "#face0#However, please note that each home has a limit on the number of people who can visit at the same time, "
     "and some players may have opted not to allow any visitors at all!"],
    ["#face0#As someone who's constantly off on adventures, it's important to have someone to look after your home "
     "while you're away. That's where #bCaretakers#k like me enter the picture.",
     "#face0#Caretakers spend most of their day at your home and provide a number of important services including, but "
     "not limited to:\r\n#b1. Granting you a useful daily buff\r\n2. Shopping for new furnishings\r\n3. Welcoming new "
     "visitors#k\r\n",
     "#face0#Once a day, Caretakers can provide your choice of one of a number of buffs. The strength and duration of "
     "the buff will depend on your Caretaker's #battributes#k.",
     "#face0##bFurnishing shopping#k is the primary way you'll acquire new furnishings. However, shopping is a fairly "
     "time-intensive task, so you'll want to check in on our progress periodically.",
     "#face0#Caretakers are also responsible for allowing #bvisitors#k into your home. You can tell us whether you want "
     "to allow visitors, and how many you want to allow at once. Note that the maximum number of visitors is "
     "determined by our Hospitality attribute.",
     "#face0#Your Caretaker thrives on your support and attention. By #btalking with your Caretaker#k every day and "
     "showing an interest, even an unskilled Caretaker will fluorish and their abilities will grow!"],
]


def help_menu():
    while True:
        topic = menu("#face0# What do you want to know?\r\n\r\n#L0# #bTell me about my home#k#l\r\n#L1# #bHome "
                     "design#k#l\r\n#L2# #bFurnishings#k#l\r\n#L3# #bInvitations/Visits#k#l\r\n#L4# #bCaretakers#k#l")
        if not 0 <= topic < len(HELP):
            return
        box(0x24)
        sm.sendNext(HELP[topic][0])
        for page in HELP[topic][1:]:
            sm.sendSay(page)


if manager != 0:
    while True:
        pick = menu("#face0# What can I help you with?\r\n\r\n#L0# #bView home information#k#l\r\n#L1# #bChange home "
                    "name#k#l\r\n#L2# #bAdjust visitor permissions#k#l\r\n#L10# #bZooming In/Out while viewing your "
                    "home#k#l\r\n#L99# #bTell me about my home#k#l")
        if pick == 0:
            info()
        elif pick == 1:
            rename()
        elif pick == 2:
            permissions()
        elif pick == 10:
            zoom()
        elif pick == 99:
            help_menu()
        else:
            break
sm.dispose()
