# 503149 [Legion] Artifact of Mysterious Power - start
from net.swordie.ms.client.character.union import UnionArtifactModule
execfile("scripts/quest/_legion_dame.py")

line("Hello! It's good to see you again. How is your Legion growth coming along?", True)
line("Our research team recently discovered objects that possess fascinating properties!\r\n\r\nWe call them, #fs14##e#rLegion Artifacts#k#n!")
line("You can store records of your adventures in these #bcrystals#k! The more you store, the stronger the #bcrystal's power#k becomes!\r\n\r\nBut that's not all! You can also use the #bcrystal#k's power to further enhance the #bstats#k of your Legion!")
if ask("Now, I'll just get straight to the point!\r\n\r\nAre you interested in the power of the #fs14##r#eLegion Artifact#n#k#fs12#?"):
    sm.completeQuestNoCheck(parentID)
    UnionArtifactModule.onLogin(chr)
    line("Hero! The power of the #b#eLegion Artifact#k#n is within your control. And to get you started, I've provided #r3 crystals#k my research team recovered.", True)
    line("You can store #brecords#k of all of your Legion activities in this crystal. Simply complete #b#eArtifact Missions#n#k to earn Artifact EXP, so you can control more crystals and make them even more powerful!")
    line("But keep in mind that the crystal's power isn't infinite. If you want to keep benefitting from the crystal's mysterious power, you have to #bkeep recording your adventures#k!")
    line("Now, go! Record your adventures in crystals and make progress in your #bLegion#k even faster!")
sm.dispose()
