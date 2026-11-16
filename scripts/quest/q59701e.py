# 59701 [Stellar Detectives] Memories Best Un-Forgotten - end
execfile("scripts/quest/_stellar.py")


def grendel(text, first=False):
    setSpeaker(SPEAKER_NPC, GRENDEL, BOX, 1)
    sm.setInnerOverrideSpeakerTemplateID(GRENDEL)
    if first:
        sm.sendNext(text)
    else:
        sm.sendSay(text)


def player(text):
    setSpeaker(SPEAKER_NPC, GRENDEL, BOX_FLIP, 1)
    sm.setInnerOverrideSpeakerTemplateID(0)
    sm.sendSay(text)


grendel("Greetings, hero. What brings you to speak with this old man?", True)
player("I found this diary in my bag... but I don't remember where I got it.")
player("It seems pretty important, but it's almost completely blank.")
player("Could you do some of your magicky mumbo-jumbo and find out what's up with it? ")
grendel("Hand it here and I'll take a look. Hmm... Yes, yes. This is indeed a diary.")
grendel("I sense a tale of great weight was written here. There is a distinct odor of adventure, and hardship. Yes, this diary is of great import.")
player("Well, your keen wizardly senses aside, right now it's a paperweight.")
player("And there was something written on the last page... 'PULSAR must be stopped...'")
player("Seems important, right? So... can you do anything to help?")
grendel("Yes, yes. I know just the spell. There is a way to render visible the story that someone has gone to great lengths to obscure. ")
player("Great so, I'll just leave the book here while you...")
grendel("Not so fast, my young friend. If you want to know what the diary says, you'll have to experience it firsthand.")
player("You've lost me, Grendel.")
grendel("Do I not speak plainly enough? All that was written here in the diary... If you wish to know what transpired, you must relive the events.")
grendel("Through the miracle of modern sorcery, you will experience the past as if you were there. What you will see there, I know not. Are you prepared?")
player("Yeah, my schedule's pretty open today. Let's do this thing.")
grendel("Hocus pocus, lorem ipsum. Smelly diary, reveal your secrets!")
grendel("It is done. To relive the past, you need only open the relevant page of the (QUEST ICON) diary.")
grendel("Working one entry at a time, I am certain you will be able to restore the missing diary entries.")
grendel("I wish you luck, hero!")
sm.completeQuest(parentID)
sm.setQuestEx(CASE_PROGRESS, "2", "1")
sm.showClearStageExpWindow(FIRST_PAGE_REWARD_EXP)
sm.dispose()
