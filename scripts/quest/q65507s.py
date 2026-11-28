# 65507 [The Asura Crisis] Back to Momijigaoka - start (auto start at Lv 101)
# The Maple Administrator offers the story so far, then Yamanaka Yukimori comes to invite the player to Momijigaoka.
execfile("scripts/quest/_asura.py")

STORY_SO_FAR = [
    "#e[Sengoku - The Story So Far]#n\r\n\r\nIn the world of Sokoku, a warlord called #bOda Nobunaga#k has finally succeeded in bringing the entire nation of Hinomaru to heel. Triumphant, he begins preparations for the #bDemon King Ritual#k that would grant him untold power.",
    "But for this ritual, a special sacrifice was needed...\r\n\r\n#bPrincess Sakuno#k was the first daughter of the Matsuyama family. Within her delicate frame hid an immense font of mana.",
    "On Oda's orders, Sakuno is kidnapped, and the Matsuyama family is wiped out. The #bSengoku Warriors#k, a union of clans opposed to Nobunaga's tyranny, rally at Honnou-ji to save her...",
    "Before Nobunaga could acquire the power he sought, the ritual is disrupted, but the mana that had been siphoned from Sakuno to perform it grows unstable, and detonates.\r\n\r\nThe resulting explosion transports large swaths of Hinomaru--from across multiple points in history--to an entirely different dimension, a place called #bMaple World#k.",
    "Oda's defeat had been made possible by the betrayal of Akechi Mitsuhide, one of the Four Heavenly Kings who served as his most trusted generals.",
    "Badly injured, and lost in an unfamiliar land, Oda leads his forces into hiding. Meanwhile, Akechi Mitsuhide assumes Oda's identity and collaborates with the villainous Black Wings to drive Maple World's monsters into a rampage and sow chaos. Ultimately, his scheme is foiled by a band of heroes.",
    "At the same time, Oda's cohorts Ranmaru and Princess No strike out on their own for their own nefarious purposes. Their schemes too are undone by the work of heroes.",
    "Ever since arriving in Maple World, the Sengoku Warriors have searched for any trace of Oda Nobunaga in their new world. But despite the occasional clash with Oda's underlings, they had found nothing... Until now.",
]

if ask(MAPLE_ADMINISTRATOR, "The following story takes place after the events of #rHieizan Temple#k. Would you like a summary of #rwhat's happened so far#k before you start?"):
    for i, page in enumerate(STORY_SO_FAR):
        say(MAPLE_ADMINISTRATOR, page, i == 0)

say(YUKIMORI, "Long time no see, #h0#. It's me #bYamanaka Yukimori#k.", True)
say(YUKIMORI, "I'm here at the request of #bPrincess Sakuno#k, on behalf of the #bSengoku Warriors#k.")
me("Good to see you, Yukimori. I take it #bPrincess Sakuno#k has called us here?", YUKIMORI)
say(YUKIMORI, "That's right. As we stand on the brink of a #rnew war#k, we've been gathering those who might be of aid to us.")
if not ask(YUKIMORI, "And naturally, you were one of the first people to come to mind, #h0#. Will you travel to Momijigaoka with me and hear us out?"):
    sm.dispose()
say(YUKIMORI, "#bPrincess Sakuno#k will fill you in on the details. Well then, the #bSengoku Cavalry#k will escort you.", True)
sm.startQuestNoCheck(BACK_TO_MOMIJIGAOKA)
sm.completeQuest(BACK_TO_MOMIJIGAOKA)
sm.warp(ARRIVAL_SCENE)
sm.dispose()
