# [Legion] Champion's Path (end, Sir Hamselot 9010112): Legendary Legion I and a Lv. 260+ character unlock the Champions
from net.swordie.ms.client.character.union import ChampionModule

sm.setSpeakerID(9010112)
if not ChampionModule.pathQualified(chr.getAccount()):
    sm.sendSayOkay("Hm... Didn't you read the recruitment posting carefully?\r\n"
                   "You don't have the #bqualifications of a Champion#k yet.\r\n\r\n"
                   "#r* To unlock the Legion Champion system, please talk to Sir Hamselot after your raid is "
                   "Legendary Legion Rank I or higher and you have 1 character within the world that is Lv. 260+.#k")
    sm.dispose()
tier = chr.getUnion().getUnionRankName().rsplit(" ", 1)[0]
sm.sendNext("Um... You must be the hero mentioned by #bDame Appropriation#k.\r\nI've been waiting.")
if not sm.sendAskYesNo("Ooh... You're #e#b" + tier + "#k#n. You look like a worthy Champion.\r\n\r\n"
                       "I won't make this long. Will you walk the #e#rChampion's path#k#n?"):
    sm.dispose()
if not sm.completeQuest(parentID):
    sm.dispose()
ChampionModule.sendRecords(chr)
sm.systemMessage("The <Legion Champion> has been unlocked. You can add and manage your Champions through the "
                 "Champion tab in the Legion UI.")
sm.sendSay("Then, let me give you a brief introduction of the #r<Legion Champion>#k.\r\n\r\n"
           "First, the #r<Legion Champion>#k is an #belite troop#k formed by the most powerful characters assigned "
           "from your Legion.")
sm.sendSay("To be assigned as a #r<Legion Champion>#k, a character must be #bLv. 260+#k.\r\n\r\n"
           "Also, all Champions will be given a #r<Champion Rank>#k.\r\n"
           "When Champions are first added, they start off as #bRank C#k. The rank can increase later through the "
           "#r<Champion Warm-up Match>#k.")
sm.sendSay("The Champion is added to the #r<Champion Slot>#k. You are initially provided with 2 "
           "#r<Champion Slots>#k.\r\n\r\n"
           "Every time all your added Champions reach a #rcertain rank#k, additional #r<Champion Slots>#k will be "
           "unlocked.")
sm.sendSay("Starting from #bRank B#k Champion, you're given the #r<Champion Insignia>#k.\r\n\r\n"
           "#r<Champion Insignia>#k provides powerful stats that are shared between #ball Champions#k.\r\n"
           "Keep in mind that #bcharacters not added as Champions#k can't receive the insignia effect.\r\n\r\n"
           "The higher the #r<Champion Rank>#k, the #emore insignias#n you can own.")
sm.sendSay("Lastly, the added Champions can explore #r<Draco Isle>#k, an island ruled by ferocious dragons.\r\n\r\n"
           "As you can substitute Champions in #r<Draco Isle>#k, you can test the #bdistribution and cooperation "
           "of Champions#k.")
sm.sendSay("When you succeed in exploring Draco Isle, you're given #r<Champion Coins>#k.\r\n\r\n"
           "#r<Champion Coins>#k allow you to use the #r<Champion's Renown>#k which is a special power that only "
           "Champions can use.\r\n"
           "Using the #r<Champion's Renown>#k costs Champion Coins and gives you #bpowerful stats temporarily#k.")
sm.sendPrev("I think that's enough for the explanation.\r\n"
            "Level up your Legion to another level through the #r#e<Legion Champion>#n#k.")
sm.dispose()
