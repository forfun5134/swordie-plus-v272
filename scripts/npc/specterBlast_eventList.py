# Specter Blast's Event List entry, as GMS v272 shows it: the player's own portrait, "Participate
# in Specter Blast?" with this week's EXP reward (0/1), the cumulative EXP rewards and the personal best; Participate
# (with the buffs warning), Claim the Cumulative EXP Reward (2: Gaon's Spear Coupon, 4: Keiraroid Coupon), Claim the
# Clear Record Reward (within 390 seconds: Like a Turtle in Water Medal Coupon), Learn More (GMS opens a web page).
# Record 600557 (ecnt, bestCt, r1-r3) feeds the entry's alert.
from net.swordie.ms.client.character.events import SpecterBlast
from net.swordie.ms.world.field.instance.instancehelper.events import SpecterBlastInstanceHelper as SB

HUB = 993301700
FIRST_SPECTER_MAP = 993301100
LAST_SPECTER_MAP = 993301702
PARTICIPATE, CUMULATIVE, CLEAR_RECORD, LEARN_MORE, NOTHING = 0, 1, 2, 3, 4
SPEAR, KEIRAROID, NOT_NOW = 0, 1, 2


def done(text):
    sm.sendSayOkay(text)


info = SpecterBlast.lobbyInfo(chr)
clears = SpecterBlast.syncEventList(chr)
best = "%d sec" % info[2] if info[2] > 0 else "No record"

sm.setPlayerAsSpeaker()
answer = sm.sendNext(
    "#b#eParticipate in Specter Blast?#n#k\r\n"
    "EXP Rewards Claimed This Week: %d/1\r\n"
    "Cumulative EXP Rewards Claimed: %d\r\n"
    "Personal Best: %s\r\n\r\n"
    "#L0##bParticipate in #eSpecter Blast#n#k#l\r\n"
    "#L1##bClaim the #eCumulative EXP Reward#n#k#l\r\n"
    "#L2##bClaim the #eClear Record Reward#n#k#l\r\n\r\n"
    "#L3##bLearn More About #eSpecter Blast#n#k#l\r\n\r\n"
    "#L4#I don't want to do anything right now.#l" % (info[0], clears, best))

if answer == PARTICIPATE:
    problem = SpecterBlast.entryProblem(chr)
    if problem is not None:
        done(problem)
    elif sm.sendAskYesNo("Would you like to participate in the #bSpecter Blast#k event now?\r\n\r\n"
                         "#r* Within the #eSpecter Blast#n event, you'll only have access to certain "
                         "#emini-game systems#n.\r\n* Your current #ebuffs#n will #evanish#n upon entry.#k"):
        if not FIRST_SPECTER_MAP <= sm.getFieldID() <= LAST_SPECTER_MAP:
            sm.setReturnField()
        sm.removeAllBuffs()
        sm.warp(HUB, 0)
elif answer == CUMULATIVE:
    pick = sm.sendNext("Select the reward you want.\r\n\r\n"
                       "#bCumulative EXP Rewards Claimed: #e%d#n#k\r\n\r\n"
                       "#L0##i%d:# #t%d# (2 required)#l\r\n"
                       "#L1##i%d:# #t%d# (4 required)#l\r\n\r\n"
                       "#L2#I don't want to do anything right now.#l"
                       % (clears, SpecterBlast.GAON_SPEAR_COUPON, SpecterBlast.GAON_SPEAR_COUPON,
                          SpecterBlast.KEIRAROID_COUPON, SpecterBlast.KEIRAROID_COUPON))
    if pick in (SPEAR, KEIRAROID):
        why = SpecterBlast.claim(chr, SpecterBlast.CLAIM_SPEAR if pick == SPEAR else SpecterBlast.CLAIM_KEIRAROID)
        done(why if why is not None else "Here's your reward. Check your inventory!")
elif answer == CLEAR_RECORD:
    medal = SpecterBlast.TURTLE_MEDAL_COUPON
    text = ("You need to clear Specter Blast within %d seconds to get this.\r\n\r\nPersonal Best: %s\r\n\r\n"
            "#b[Clear Record Rewards]#k\r\n\r\n#i%d:# #b#t%d##k" % (SB.MEDAL_SECONDS, best, medal, medal))
    if SB.medalEarned(info[2]) and not SpecterBlast.claimed(chr, SpecterBlast.CLAIM_MEDAL):
        sm.sendNext(text)
        why = SpecterBlast.claim(chr, SpecterBlast.CLAIM_MEDAL)
        done(why if why is not None else "Here's your reward. Check your inventory!")
    else:
        done(text)
elif answer == LEARN_MORE:
    # GMS opens its event page in the in-game browser; this server shows the rules instead
    done("#eSpecter Blast#n\r\n\r\n"
         "Gaon and Keira have been pulled into the Mindscape! Pick one of them in the #bCharacter Select#k "
         "(alone or with a partner), clear the rooms, defeat #rOmega Specter#k within the time limit and escape.\r\n\r\n"
         "* Champions level up by hunting in the rooms.\r\n"
         "* EXP reward: once a week (resets every Wednesday 12:00 AM UTC).\r\n"
         "* Cumulative EXP Rewards: 2 times - #t%d#, 4 times - #t%d#.\r\n"
         "* Clear within %d seconds: #t%d#."
         % (SpecterBlast.GAON_SPEAR_COUPON, SpecterBlast.KEIRAROID_COUPON, SB.MEDAL_SECONDS,
            SpecterBlast.TURTLE_MEDAL_COUPON))
sm.dispose()
