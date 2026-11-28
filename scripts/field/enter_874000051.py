# Sakuno's Chambers (874000051): the private talks with Princess Sakuno. The Asura Crisis quests ending here name no
# end script, so the talk plays on entry and completes the quest.
execfile("scripts/quest/_asura.py")

if sm.hasQuest(AN_UNEXPECTED_CONVERSATION):
    # 65524 An Unexpected Conversation: her thanks, the night before she leaves alone for Fort Asura
    me("It's no trouble at all.", SAKUNO_CHAMBERS_NPC, True)
    say(SAKUNO_CHAMBERS_NPC, "I hope I haven't worried you over nothing. I simply called you here to thank you for all you have done.")
    say(SAKUNO_CHAMBERS_NPC, "Whatever the future holds, I wanted to make sure you knew how grateful I am.")
    me("Princess... You seem tired. Are you feeling all right?", SAKUNO_CHAMBERS_NPC)
    say(SAKUNO_CHAMBERS_NPC, "I suppose I've grown weary living in a foreign land and facing this protracted battle. I'm sure we all have.")
    say(SAKUNO_CHAMBERS_NPC, "Maple World is a beautiful place. Though its history is fraught with pain, its people soldier on resiliently.")
    say(SAKUNO_CHAMBERS_NPC, "One day I'll finally bring this long battle to an end and see my people returned safely to their homeland. When that day comes, I hope you'll be there to send us off with a smile.")
    me("When that day comes, I'll be very sad to see you go.", SAKUNO_CHAMBERS_NPC)
    say(SAKUNO_CHAMBERS_NPC, "Thank you for your kind words. But a leader must know not only how to lead, but how to empower others to lead themselves.")
    me("Still... That day seems so far off.", SAKUNO_CHAMBERS_NPC)
    say(SAKUNO_CHAMBERS_NPC, "Perhaps. Or perhaps it will come tomorrow. I hope you'll continue to stand by the Sengoku Warriors either way.")
    me("...? Of course.", SAKUNO_CHAMBERS_NPC)
    sm.completeQuest(AN_UNEXPECTED_CONVERSATION)
sm.dispose()
