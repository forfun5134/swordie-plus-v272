# Inside the Mind (9063971), Where the Mind Blooms (993301700): into Specter Blast. GMS v272's dialog:
# Quick Start (alone), Party Play (the party of up to 2), Learn More, or nothing.
# The run is a private instance (SpecterBlastInstanceHelper, upstream); the champions, levels and rewards are
# SpecterBlast. The leader picks Gaon or Keira and the partner gets the other, or, with specterBlast.selectWindow on,
# both pick in GMS's Character Select window at the Entrance.
from net.swordie.ms.client.character.events import SpecterBlast
from net.swordie.ms.world.field.instance.instancehelper.events import SpecterBlastInstanceHelper as SB
from java.util import ArrayList
RUN_SECONDS = 30 * 60  # GMS: Time Left 29:48 during the 30-second select
SB_LOBBY = 993301700

MAX_PLAYERS = 2
INTRO = ("Gaon and Keira have been dragged into the Mental Realm after clashing with the Spectre Legion.\n"
         "Defeat all the Spectres and escape the Mental Realm!")
ENTER = 1
LEAVE = 2
HOW = 3
C = SpecterBlast.Champion

QUICK_START = 0
PARTY_PLAY = 1
LEARN_MORE = 2
NOTHING = 100  # GMS menu: #L100#
QUICK_MATCH_UI = 1805  # GMS: Quick Start opens UI 1805 (OPEN_UI)
QUICK_MATCH_QUEST = 103124  # its state, sent as QuestEx right before
taken, cumulative, best = SpecterBlast.lobbyInfo(chr)
# GMS v272: the player as the speaker, these lines and these four choices
sm.setPlayerAsSpeaker()
answer = sm.sendNext("#b#eParticipate in Specter Blast?#k#n\r\n"
                     "EXP Rewards Claimed This Week: %d/1\r\n"
                     "Cumulative EXP Rewards Claimed: %d\r\n"
                     "Personal Best: %s\r\n\r\n"
                     "#L0##r#eSpecter Blast#n Quick Start#k#l\r\n"
                     "#L1##r#eSpecter Blast#n Party Play (for 1-2 players)#k#l\r\n\r\n"
                     "#L2##b#eSpecter Blast#n Learn More#k#l\r\n\r\n"
                     "#L100##kI don't want to do anything right now.#l"
                     % (taken, cumulative, ("%d sec" % best) if best > 0 else "No record"))
if answer == QUICK_START:
    # v272 notes: Quick Start is available while not in a party; you are matched with another player who applied
    if chr.getParty() is not None:
        sm.sendSayOkay("#bQuick Start#k is available while you're not in a party. Use #bParty Play#k with your party.")
        answer = 99
    else:
        # GMS: the match state then the Quick Match window (the window's own requests are not known yet)
        for k, v in (("matchType", "0"), ("p1", "0"), ("p2", "0"), ("p3", "0"), ("settled", "0"), ("late", "0"),
                     ("avatar", "gaon"), ("rMap", str(sm.getReturnField())), ("result", "0"), ("timeout", "0"),
                     ("enter", "0")):
            sm.setQuestEx(QUICK_MATCH_QUEST, k, v)
        sm.openUI(QUICK_MATCH_UI)
        wasQueued = SpecterBlast.isQueued(chr)
        partner = SpecterBlast.quickMatch(chr)
        if partner is None:
            # GMS shows only the Quick Match window here
            answer = 99
        else:
            partner.chatScriptMessage("[Specter Blast] A partner was found! Moving to the Entrance.")
            answer = ENTER
            solo = False
elif answer == PARTY_PLAY:
    answer = ENTER
    solo = False
    if chr.getParty() is None:
        # GMS: offered a party, then taken in
        if sm.sendAskYesNo("#b#eYou need to be in a party of 1-2 players to join Party Play#n#k.\r\nDo you want to form a party?\r\n#b(Accept to create a party.)#k"):
            SpecterBlast.formParty(chr)
        else:
            answer = 99
elif answer == LEARN_MORE:
    answer = HOW
else:
    answer = 99
if answer == HOW:
    sm.sendNext("Gaon and Keira have been pulled into the #bMindscape#k! Become one of them, defeat #rOmega Specter#k within the time limit and escape.\r\n\r\n"
                "#bQuick Start#k (not in a party) matches you with another player who applied. #bParty Play#k takes a party of 1-2 players; each player picks a different character.")
    sm.sendNext("Gaon and Keira each have their own skills and learn new ones as they level up. Click a skill in the Character Select window, then press a key to bind it.\r\n\r\n"
                "Normal and boss monsters appear across 5 areas. EXP from hunting is shared with your partner, even on different maps.")
    sm.sendSayOkay("Clear Specter Blast to receive EXP based on your level, #bonce a week per account#k (resets every Wednesday at 12:00 AM UTC). The EXP is given when you leave #bInside the Mind: Escape#k.\r\n\r\n"
                   "After #b2#k and #b4#k weekly EXP rewards, claim #bGaon's Spear Coupon#k and the #bKeiraroid Coupon#k. Clear within #b390 seconds#k for the #bLike a Turtle in Water Medal Coupon#k.")
elif answer == ENTER:
    if not solo and chr.getParty() is not None and not sm.isPartyLeader():
        sm.sendSayOkay("Only the party leader can take the party in.")
    elif not solo and chr.getParty() is not None and sm.getPartySize() > MAX_PLAYERS:
        sm.sendSayOkay("Specter Blast is for up to %d players." % MAX_PLAYERS)
    else:
        players = ArrayList()
        players.add(chr)
        if not solo and chr.getParty() is not None:
            for m in chr.getParty().getOnlineMembers():
                c = m.getChr()
                if c is not None and c.getId() != chr.getId() and c.getFieldID() == sm.getFieldID():
                    players.add(c)
                    break
        problems = [SpecterBlast.entryProblem(p) for p in players if SpecterBlast.entryProblem(p) is not None]
        if problems:
            sm.sendSayOkay(problems[0])
        elif SpecterBlast.selectWindow():
            SpecterBlast.prepareSelect(players)
            sm.warpInstanceIn(SB.ENTRANCE, 0, True)
            sm.setInstanceTime(RUN_SECONDS, SB_LOBBY)  # GMS: "Time Left" 30:00 from the Entrance on
        else:
            pick = sm.sendNext("Who will you become?\r\n#b#L0#Gaon#l\r\n#L1#Keira#l")
            picks = ArrayList()
            picks.add(C.GAON if pick == 0 else C.KEIRA)
            if players.size() > 1:
                picks.add(C.KEIRA if pick == 0 else C.GAON)
            err = SpecterBlast.start(players, picks)
            if err is not None:
                sm.sendSayOkay(err)
            else:
                for i in range(players.size()):
                    players.get(i).chatScriptMessage("[Specter Blast] You are %s." % picks.get(i).title)
                sm.warpInstanceIn(SB.ENTRANCE, 0, True)
                sm.setInstanceTime(RUN_SECONDS, SB_LOBBY)
elif answer == LEAVE:
    sm.warp(sm.getReturnField(), 0)
sm.dispose()
