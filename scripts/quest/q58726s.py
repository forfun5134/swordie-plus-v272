# [Mushroom Shrine Tales] Kino Konoko's Little Sister
execfile("scripts/quest/_dialogue.py")

TAKENO_TALK = 9112001
TAKENO = 9111001
SPIRITWILDS_HILLTOP = 800020007


def takeno(text, first=False):
    setSpeaker(SPEAKER_NPC, TAKENO_TALK, BOX_CLOSEABLE, 1)
    sm.setInnerOverrideSpeakerTemplateID(TAKENO)
    if first:
        sm.sendNext(text)
    else:
        sm.sendSay(text)


def you(text):
    setSpeaker(SPEAKER_NPC, TAKENO_TALK, BOX_THOUGHT, 1)
    sm.sendSay(text)


takeno("#face0#Such a pity...", True)
takeno("#face0#Why do Yokai and Humans hurt each other...? Why can't we all just be friends?")
you("Who are you?")
takeno("#face0#Hello. I'm #p9111001#, #p9110002#'s younger sister. I don't leave the shrine much... It's nice to meet you.")
you("You're #p9110002#'s little sister?\r\n#b(I don't really see the resemblance...)#k")
takeno("#face0#I've heard a lot about you from my sister.")
takeno("#face0#...I'm glad you're here trying to help me, but stopping this never-ending cycle of hate is way more important!")
setSpeaker(SPEAKER_BOX, 0, 37, 1)
sm.setInnerOverrideSpeakerTemplateID(TAKENO)
sel = sm.sendNext("#face0#I want to perform a ceremony to put the spirits of those who fell here to rest. Will you help me?\r\n#L0# I have to get back to #b#p9110002#...#l#k\r\n#L1# #bWhat do you need me to do?#l#k")
if sel == 0:
    takeno("#face1#It's okay if you're a little late getting back to my sister. We can go together when we're done here!")
takeno("#face1#First, would you burn this incense in the #e#b4#k#n stone lanterns around here? I'll be waiting for you at #e#b#m%d##k." % SPIRITWILDS_HILLTOP)
sm.startQuest(parentID)
sm.dispose()
