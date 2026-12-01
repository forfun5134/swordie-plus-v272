# Zarak (9310597), Temple Plaza and Mahavira Hall.
execfile("scripts/quest/_zarak_demon_orb.py")

sm.setSpeakerType(3)
sm.setParam(56)
sm.setColor(1)
options = "\r\n#L1#What's a demon orb?#l\r\n#L0#Tell me more about collecting demon orbs.#l"
if sm.hasQuestCompleted(62023):
    options += "\r\n#L2#I'll help. Count me in!#l"
selection = sm.sendNext("Talk to Zarak." + options)
sm.setParam(37)
sm.setInnerOverrideSpeakerTemplateID(9310597)

if selection == 1:
    sm.sendSayOkay("I'm studying how demons are formed. Demon orbs are tightly condensed balls of demonic energy. I'm hoping they'll reveal the background and emotions of the demons you get them from.")
elif selection == 0:
    # no GMS line for this choice is known; the one line of his that is
    sm.sendSayOkay("I'm studying how demons are formed. Demon orbs are tightly condensed balls of demonic energy. I'm hoping they'll reveal the background and emotions of the demons you get them from.")
elif selection == 2 and sm.hasQuestCompleted(62023):
    choices = []
    for quest_id in DEMON_ORB_QUESTS:
        if sm.hasQuestCompleted(quest_id):
            continue
        if sm.hasQuest(quest_id):
            if sm.isComplete(quest_id):
                choices.append("#L%d#Hand in #z%d##l" % (quest_id, demon_orb_item(quest_id)))
        else:
            choices.append("#L%d##z%d##l" % (quest_id, demon_orb_item(quest_id)))

    if all(sm.hasQuestCompleted(quest_id) for quest_id in DEMON_ORB_QUESTS):
        if sm.hasQuestCompleted(62035):
            sm.sendSayOkay("Perhaps we'll meet again, if it's meant to be. Farewell!")
        else:
            execfile("scripts/quest/q62035s.py")
    elif not choices:
        sm.chat("Bring Zarak the demon orbs you've agreed to collect.")
    else:
        quest_id = sm.sendNext("\r\n".join(choices))
        if quest_id in DEMON_ORB_QUESTS and not sm.hasQuestCompleted(quest_id):
            if sm.hasQuest(quest_id):
                turn_in_demon_orb(sm, quest_id)
            else:
                # Check.img for all eleven quests requires 62036's check key.
                sm.setQRValue(62036, "check", "1")
                sm.startQuest(quest_id)
