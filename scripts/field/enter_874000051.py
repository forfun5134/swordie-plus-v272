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
elif sm.hasQuest(CRISIS_AVERTED):
    # 65539 Crisis Averted: Sakuno recovering after the altar. Then 65540 A Secret Promise, her memory of the night
    # she asked Kengo to keep everyone from stopping her (enter_874000021).
    say(SAKUNO_CHAMBERS_NPC, "I'm feeling much better, thanks to you, #h0#...", True)
    me("Your Highness...", SAKUNO_CHAMBERS_NPC)
    me("I'm sorry. There is no excuse for the way I defied your will.", SAKUNO_CHAMBERS_NPC)
    me("Your attempted sacrifice was very noble, but...", SAKUNO_CHAMBERS_NPC)
    me("I couldn't just stand there and do nothing...", SAKUNO_CHAMBERS_NPC)
    say(SAKUNO_CHAMBERS_NPC, "Stop beating yourself up over what you did.")
    say(SAKUNO_CHAMBERS_NPC, "You saved my life. You gave me a future I could not have anticipated.")
    say(SAKUNO_CHAMBERS_NPC, "I will do what I can to ensure it is a meaningful and precious future..")
    me("Princess...", SAKUNO_CHAMBERS_NPC)
    say(SAKUNO_CHAMBERS_NPC, "Our people's history will record this battle as #rThe Asura Crisis#k.")
    say(SAKUNO_CHAMBERS_NPC, "And your name feature prominently in that chapter, #h0#.")
    say(SAKUNO_CHAMBERS_NPC, "But so long as #bOda Nobunaga#k lives, another war is inevitable.")
    me("Whenever the Sengoku Warriors or their leader calls, I will be there.", SAKUNO_CHAMBERS_NPC)
    say(SAKUNO_CHAMBERS_NPC, "But when that day comes, I don't know if I'll be able to bear the risk of losing you...")
    say(SAKUNO_CHAMBERS_NPC, "I fear...")
    me("You have nothing to fear, Princess.", SAKUNO_CHAMBERS_NPC)
    say(SAKUNO_CHAMBERS_NPC, "I wish I had your courage.")
    say(SAKUNO_CHAMBERS_NPC, "Truly, I am grateful beyond words, #h0#. Please stop by and see me any time.")
    sm.completeQuest(CRISIS_AVERTED)
    sm.startQuestNoCheck(A_SECRET_PROMISE)
    sm.warp(NIGHT_MEMORY, 0)
elif sm.hasQuest(A_SECRET_PROMISE):
    sm.warp(NIGHT_MEMORY, 0)  # the memory was cut short
sm.dispose()
