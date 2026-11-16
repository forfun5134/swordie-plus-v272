# 16059 [Legion] Legion Introduction - start
execfile("scripts/quest/_legion_dame.py")

if chr.getLevel() < 60:
    closing("Characters must be #bLv. 60 or higher#k to carry out Legion tasks.")
    sm.dispose()
line("Hello! Good to see you again.\r\nYou're over level 60 now!", True)
reply("Have we met?")
line("My name is #b#eMs. Appropriation#n#k. \r\nI'm working on a #rnew project#k to help Maple World heroes over #rlevel 60#k grow.")
line("This project lets me give out #e#rgreat rewards#k#n! \r\nShall I tell you about it?")
line("After a long journey, our cruise ship ran aground on an #buncharted island#k full of #rterrible dragons#k.\r\nAfter the captain and crew were dragged off into the jungle and devoured, we passengers realized that there was only one way we were getting off the island alive...")
line("We took up whatever arms we could find. Pots and pans, knives, and the odd broadsword from somebody's luggage. When the dragons returned to carry us off, we charged forward together and beat them to death!")
line("We ate well that night. And while we sat around the campfire, thinking of our fallen comrades, I reached an epiphany.\r\n\r\nSome among us were seasoned warriors, but just as many were flabby tourists. The only reason we survived is because we banded together.")
line("Suddenly, I knew!\r\nI figured out why we couldn't grow any stronger!")
line("Nothing is gained by going it alone. But by working as a group, the strengths of one can compensate for the weaknesses of another.\r\n\r\n#bWhen people work together#k, even a pudgy sightseer can take down a giant dragon.")
line("After a few months on the island, we managed to capture and tame enough dragons to fly the remaining survivors to safety. And when I returned to civilization, I knew exactly what I had to do. \r\nFirst, I told my boss to suck an egg, and I quit. Then I started my #bgrand new project#k.")
line("And that project is the #b#eLegion System!#n#k I'm going to help all those sad, weak, and flabby Maplers reach their true potential by pairing them with other warriors!\r\n\r\nThe end result? Everybody makes mad gains and gets swole like me! Oh and they'll probably level up faster.")
if ready():
    line("#h0#! Don't you want to put together a #b#eLegion#k#n of swole bros to punch dragons in the face and unlock stat bonuses?")
    line("Give me just a moment. \r\nI'll make preparations to create a Legion!")
else:
    line("Oh! But you need to grow a bit stronger to utilize the #bpower of teamwork.#k \r\n\r\nTo truly know the power of teamwork, you need to have a minimum of #r#e3 characters#n#k in the World. Also, since you need to be powerful enough to face the dragon, you need to be at a #b#eCumulative Level#n of at least 500.#k \r\n\r\n#eWhat is Cumulative Level?#n\r\n#bYour Cumulative Level is the combined level of all your characters on a given world #rwho are Lv. 60+ and have completed the 2nd Job Advancement.#k If you have 42 or more characters, then only your 42 highest-level characters will be counted. However, #rZero#k is a special case. Only your highest level Zero will be counted.")
    line("However, if you've recently come into your own, we're giving you the opportunity to learn about the benefits of teamwork without having to meet the usual conditions.\r\n\r\nIf you have at least 1 #rcharacter who have completed their 5th job advancement#k on the world, you can start a Legion based on their strength.")
    line("I'll come back when you've become strong enough to form a Legion!")
sm.completeQuestNoRewards(parentID)
sm.dispose()
