# Ritual Altar (874000015), a scene map: Sakuno faces Oda Nobunaga alone at the Demon King ritual altar. Ends 65533
# Find the Princess, opens 65534 Oda's Awakening and moves on to the Honnou-ji flashback (874000012).
execfile("scripts/quest/_asura.py")

if not (sm.hasQuest(FIND_THE_PRINCESS) or sm.hasQuest(ODAS_AWAKENING)):
    sm.warp(SAKUNOS_CAMP)
    sm.dispose()

GROUND = 306  # x -607 to 1106; the altar steps rise to the east
scene_open()
objs = scene_npcs((SAKUNO, -260, GROUND, False), (ODA_NOBUNAGA, 520, GROUND, True))
scene_reveal()
caption("Demon King Ritual Altar")
sm.sendDelay(2500)

say(ODA_NOBUNAGA, "Now... what do we have here? The last descendant of the Matsuyama family?", True)
say(ODA_NOBUNAGA, "Oh, that's right. I haven't had the opportunity to express my condolences. I'm sorry for what happened to your family, haha.")
say(ODA_NOBUNAGA, "I assure you, they died for a grander purpose than petty vengeance.")
say(SAKUNO, "Nobunaga...")
say(ODA_NOBUNAGA, "Ha. All by yourself?")
say(ODA_NOBUNAGA, "You're still just a reckless little girl.")
say(SAKUNO, "You know, it was thanks to you that I realized the vast power of the mana within me...")
say(SAKUNO, "And with that power, #rI will defeat you#k. I vow it on the Matsuyama family's honor!")
say(ODA_NOBUNAGA, "Hahaha! You think a girl like you could stop me, just because you have some mana within you? How ridiculous!")
say(ODA_NOBUNAGA, "Your abilities are too poor for you to count on your #bbloodline#k alone to save you!")
say(SAKUNO, "It's not my name or my bloodline that will allow me to defeat you.")
say(SAKUNO, "All of the Sengoku Warriors are out there as we speak, putting their lives on the line for our cause.")
say(SAKUNO, "It is their boundless courage and willingness to put everything on the line that drives me...")
say(SAKUNO, "That is why I do not fear you. That is why I will not step aside.")
say(ODA_NOBUNAGA, "Enough of your prattling, girl. Just surrender, and there will be no need for you to suffer.")
say(ODA_NOBUNAGA, "Now kneel!")
say(ODA_NOBUNAGA, "Ha, not bad!")
say(SAKUNO, "Since the day we arrived in this foreign land, I've been training in secret to wield this power.")
say(SAKUNO, "No longer will I stand by and watch as people I care about are taken from me, or wait helplessly for some hero to rescue me.")
say(SAKUNO, "#eNo longer will I allow others to fight my battles for me!#n")
say(ODA_NOBUNAGA, "Hahaha... Hahaha!")
say(ODA_NOBUNAGA, "You probably don't realize this but the ritual you're hoping to stop was set in motion long ago. It has been slowly building, and now it is already halfway complete...")
say(SAKUNO, "What are you saying...?")
say(ODA_NOBUNAGA, "What I'm saying is, whatever heroic plan you hoped to achieve by coming here, no matter how determined you may be, you're already too late...")
say(ODA_NOBUNAGA, "Not only are you too late, but you are the very thing I needed to complete the ritual, and you came here alone of your own free will! Hahaha!")
say(ODA_NOBUNAGA, "Now that you're here, the ritual to summon the Demon King of the Sixth Heaven into my body will finally be complete! The power I've sought for so long will finally be #eMINE#n!")

if sm.hasQuest(FIND_THE_PRINCESS):
    sm.completeQuest(FIND_THE_PRINCESS)
if not sm.hasQuest(ODAS_AWAKENING) and not sm.hasQuestCompleted(ODAS_AWAKENING):
    sm.startQuestNoCheck(ODAS_AWAKENING)
scene_close(objs, HONNOUJI_PAST_SCENE)
sm.dispose()
