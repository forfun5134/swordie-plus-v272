# Magnus door (Heliseum Heights Entry): opens the boss window, whose Enter button does the entry
# (BOSS_UI_REQUEST, BossUiEntry and boss-ui-entries.tsv); during the Heliseum story it is the way to the throne
execfile("scripts/quest/_heliseum_nova.py")

MAGNUS = 10  # BossParty.img order
CASTLE_RECONNAISSANCE = 38844
THE_FINAL_BATTLE = 38858
STORY_THRONE = 993167670
THRONE_SECONDS = 1200
DOOR_KEY = "door"

if sm.hasQuest(CASTLE_RECONNAISSANCE):
    sm.setQuestEx(CASTLE_RECONNAISSANCE, DOOR_KEY, "1")
    boxSpeaker(0, PLAYER_SPEAKS)
    sm.sendNext("#b(It looks like the door to the Tyrant's Throne is locked... Let's go back and report to Edea. )")
    sm.sendSayOkay("#r#e(You can't enter while the Castle Reconnaissance quest is in progress. Please complete the relevant quest and try again.)")
elif sm.hasQuest(THE_FINAL_BATTLE) and not sm.isComplete(THE_FINAL_BATTLE):
    sm.warpInstanceIn(STORY_THRONE, 0)
    sm.setInstanceTime(THRONE_SECONDS, DOWNTOWN_BLACK_MARKET)
else:
    sm.openBossUi(MAGNUS)
sm.dispose()
