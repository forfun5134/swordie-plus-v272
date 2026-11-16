# [6th Job] quest scenes (38602-38609): the speakers are the goddesses and the party, in speech boxes (execfile).
execfile("scripts/quest/_dialogue.py")
from net.swordie.ms.client.character.hexa import SixthJobQuest as SJ
from net.swordie.ms.connection.packet.field import ScenePacket

LILY = 3006351
ELWIN = 3006352
GRENDEL = 3006353
GODDESS_OF_MAPLE_WORLD = 3006354
GODDESS_OF_GRANDIS = 3006355
GODDESS_OF_TYNERUM = 3006356
FAINT_VOICE = 3006358
CLEAR_VOICE = 3006359
YOU = 0
ERDA_SCENE = 993217487
SYMBOL_EXP = 50000000000
HEXA_TUTORIAL = 993217498


def scene(lines, opening=True, goddessBox=BOX_CLOSEABLE, youBox=BOX_THOUGHT):
    first = opening
    for who, text in lines:
        if who == YOU:
            setSpeaker(SPEAKER_BOX, 0, youBox, 1)
        else:
            boxSpeaker(who, goddessBox, 1)
        if first:
            sm.sendNext(text)
            first = False
        else:
            sm.sendSay(text)


def newErdaScene():
    scene([
        (ELWIN, "#face3#It's like we didn't even hit them! What ARE these things?"),
        (ELWIN, "#face3#Did Master awaken something even stronger than the #bBlack Mage#K?!"),
        (YOU, "No. It feels more like it did when I first went to the #bArcane River#k."),
        (LILY, "#face4#All the Erda there was so dense."),
        (LILY, "#face4#It took special training to fight the monsters who came out of it."),
        (ELWIN, "#face2#Well, I don't think anyone's better trained than #h0#!"),
        (ELWIN, "#face2#So, wait, does that mean the #fc0xFFad90f0#Purple Erda#k...?"),
        (GRENDEL, "#face0#It could be an #fc0xFFad90f0#all-new kind of Erda#k."),
        (ELWIN, "#face3#...Isn't that really bad?"),
        (GRENDEL, "#face0#Something to do with the Convergence, maybe. Or perhaps there was something I didn't catch..."),
        (YOU, "#fc0xFFbfbfbf#(Special training to handle Erda...)"),
        (YOU, "#fc0xFFbfbfbf#(And why did I hear the goddesses' voices?)"),
        (YOU, "#fc0xFFbfbfbf#(Are they okay? I hope nothing's happened to them.)"),
        (LILY, "#face2#Do you have any ideas, #h0#?"),
        (YOU, "I'm not positive, but..."),
        (ELWIN, "#face3#Um... Hey, real quick..."),
        (ELWIN, "#face3#Did something just move over there?"),
    ])


def fireNewErda():
    from net.swordie.ms.client.character.hexa import SixthJobQuest as SJ
    newErdaScene()
    sm.startQuest(SJ.NEW_ERDA)
    sm.warp(ERDA_SCENE, 0)


def faintVoiceScene():
    scene([
        (GODDESS_OF_MAPLE_WORLD, "#face0#I didn't expect to see you here. Are you all right?"),
        (GODDESS_OF_MAPLE_WORLD, "#face0#How did you make it out of the flood?"),
        (YOU, "I followed your voice."),
        (YOU, "You were talking about the Erda."),
        (GODDESS_OF_MAPLE_WORLD, "#face0#I see. The Erda must have... caught our echoes, as it were."),
        (GODDESS_OF_MAPLE_WORLD, "#face0#Well, I'm glad it helped you, in any case."),
        (YOU, "There was another voice too."),
        (YOU, "The Erda's voice, I think. If I heard them right, they said... #bthey were this world#k."),
        (GODDESS_OF_MAPLE_WORLD, "#face2#They... What?"),
        (GODDESS_OF_MAPLE_WORLD, "#face0#Hmm. #h0#, listen."),
        (GODDESS_OF_MAPLE_WORLD, "#face0#It was us who first awakened the Erda in you and guided you to a new power."),
        (GODDESS_OF_MAPLE_WORLD, "#face0#But even with that power, you continued to move forward and search for more."),
        (GODDESS_OF_MAPLE_WORLD, "#face0#The farther you journeyed, the stronger you became."),
        (GODDESS_OF_MAPLE_WORLD, "#face0#Strong enough to fight the Erdas in the merged dimension."),
        (GODDESS_OF_MAPLE_WORLD, "#face0#It makes sense that you could do what we couldn't, in that respect."),
        (YOU, "Maybe I can find out more if I keep going through the flood."),
        (YOU, "Hopefully, I can help the other two goddesses, while I'm at it."),
        (GODDESS_OF_MAPLE_WORLD, "#face0#I hold that same hope."),
        (GODDESS_OF_MAPLE_WORLD, "#face0#Please help the goddesses of Grandis and Tynerum."),
        (GODDESS_OF_MAPLE_WORLD, "#face0#I'll be waiting where the flood subsides."),
        (GODDESS_OF_MAPLE_WORLD, "#face0#Please take care, #h0#."),
    ])


def whoseVoiceScene():
    scene([
        (GODDESS_OF_GRANDIS, "#face3#That's what the Goddess of Maple World said."),
        (GODDESS_OF_GRANDIS, "#face3#Now I have an theory on that voice you heard."),
        (YOU, "Were the Purple Erdas talking to me?"),
        (GODDESS_OF_GRANDIS, "#face0#I believe so. What other explanation could there be?"),
        (YOU, "...There's something bothering me."),
        (YOU, "The voice said, '#bwe are this world#k.'"),
        (YOU, "It said they'd seen me in Limina. When I 'chose to live.'"),
        (GODDESS_OF_GRANDIS, "#face3#..."),
        (YOU, "Now, I'd assumed that Purple Erda was some completely new kind of energy."),
        (YOU, "Like a byproduct of the dimensional seal being broken, something like a toxic leak."),
        (GODDESS_OF_GRANDIS, "#face3#That was our assumption as well. It's clearly a danger."),
        (GODDESS_OF_GRANDIS, "#face3#All we aimed to do was hold it back."),
        (YOU, "But what if -- hear me out -- those Erdas #bused to live with us in the same world#k?"),
        (GODDESS_OF_GRANDIS, "#face0#It's too early to tell. In any case, the Goddess of Tynerum is still in the flood."),
        (GODDESS_OF_GRANDIS, "#face0#Perhaps, if you seek her out, you may hear their voices again."),
        (GODDESS_OF_GRANDIS, "#face2#Before you go, let me thank you for all you've done so far."),
        (GODDESS_OF_GRANDIS, "#face2#If not for you, I might have disappeared without learning anything."),
        (GODDESS_OF_GRANDIS, "#face2#Did you say the Goddess of Maple World went to the place where the flood subsides?"),
        (GODDESS_OF_GRANDIS, "#face2#I'll join her, then. We'll both wait for you there."),
        (GODDESS_OF_GRANDIS, "#face2#Good luck, #h0#."),
    ])


def goddess1Start():
    scene([
        (YOU, "#fc0xFFbfbfbf#(The goddess must have exhausted all her power...)"),
        (YOU, "#fc0xFFbfbfbf#(The edges of the statue are gradually turning purple. If it's left alone, it'll disappear forever.)"),
        (YOU, "..."),
        (YOU, "#fc0xFFbfbfbf#(If I can somehow calm this flood of Erda, I might be able to wake her up.)"),
        (YOU, "#fc0xFFbfbfbf#(IF I have the power to do that...)"),
        (YOU, "#fc0xFFbfbfbf#(I'll load up on Arcane Power, and then... go for it and hope for the best.)"),
    ])


def goddess1Scene():
    scene([
        (YOU, "#fc0xFFbfbfbf#(I think I've gathered enough power.)"),
        (YOU, "#fc0xFFbfbfbf#(Am I ready to help the goddess?)"),
        (FAINT_VOICE, "#face0#..."),
        (YOU, "(Wait, what is that voice?)"),
        (YOU, "(More echoes of the goddesses, like before? Or...)"),
    ])
    return askVoice(GODDESS_OF_MAPLE_WORLD, "(I should see where they're coming from.)\r\n\r\n\r\n\r\n#r(You will move to where the voice is leading you if you accept.)#k", BOX_THOUGHT)


def goddess2Start():
    scene([
        (YOU, "#fc0xFFbfbfbf#(There's the Grandis Goddess.)"),
        (YOU, "#fc0xFFbfbfbf#(Looks like she got frozen trying to stop the Purple Erda, just like the Maple World Goddess was.)"),
        (YOU, "#fc0xFFbfbfbf#(Maybe I can use Arcane Power to wake the goddess.)"),
    ])


def goddess2Scene():
    scene([
        (YOU, "#fc0xFFbfbfbf#(I hope it's not too late to save her...)"),
        (YOU, "#fc0xFFbfbfbf#(And...)"),
        (FAINT_VOICE, "#face0#..."),
    ])
    return askVoice(GODDESS_OF_GRANDIS, "(It's that voice again. Should I follow it?)\r\n\r\n\r\n\r\n#r(* You will move to where the voice is leading you if you accept.)#k", BOX_THOUGHT)


def whoseVoiceEnd():
    scene([
        (GODDESS_OF_TYNERUM, "#face1##fc0xFFbfbfbf#(The goddess has been frozen in blue crystal.)"),
        (GODDESS_OF_TYNERUM, "#face1##fc0xFFbfbfbf#(She has a stern expression, as if she's enduring something.)"),
    ])


def goddess3Scene():
    scene([
        (YOU, "#fc0xFFbfbfbf#(She's been in here the longest, and it looks like the crystal's already eroding. I need to be quick.)"),
        (YOU, "#fc0xFFbfbfbf#(Also, if I calm the flood, maybe the Erda will talk to me again.)"),
    ])


def goddess3VoiceScene():
    scene([
        (CLEAR_VOICE, "#face0##h0#..."),
        (YOU, "*gasp*"),
        (YOU, "#fc0xFFbfbfbf#(The voice is so much clearer than before.)"),
    ])
    return askVoice(GODDESS_OF_TYNERUM, "#face0#We want to talk. Will you come see us?\r\n\r\n\r\n\r\n#r(* You will move to where the voice is leading you if you accept.)#k", BOX_CLOSEABLE, CLEAR_VOICE)


def askVoice(npc, text, param, inner=None):
    setSpeaker(SPEAKER_NPC, npc, param, 1)
    if inner:
        sm.setInnerOverrideSpeakerTemplateID(inner)
    return sm.sendAskYesNo(text)


def eraseEffects():
    sm.removeAdditionalEffect()
    sm.lockInGameUI(True, False)


def erdaGlow(thirdKey="02"):
    for key, x, y, z, path in (("00", 900, 300, 10000, "solErda_BigGlow"), ("01", 900, 300, 12, "solErda_smallGlow"),
                               (thirdKey, 700, 400, 10000, "karotte_karing_particle")):
        sm.getChr().write(ScenePacket.keyedLayerOn(key, 1500, x, y, z, "Effect/particle/" + path))


def showIllustration(key, path):
    sm.getChr().write(ScenePacket.illustrationShow(key, path, True, 0, -80, 0, 1500, False, -1, 255))


def leaveScene(stage, nextField, goddess=True):
    sm.lockInGameUI(False, True)
    if sm.completeQuest(stage) and goddess:
        SJ.goddessSaved(chr)
    sm.warp(nextField, 0)


def unfamiliarErda1():
    eraseEffects()
    sm.blind(True, 255, 0, 0, 0, 0)
    sm.zoomCamera(0, 1300, 0, 80, -111)
    sm.sendDelay(1200)
    sm.changeBGM("Sound/Bgm59.img/Tangled Nebula", 0, 0)
    erdaGlow("03")
    showIllustration("00", "Effect/Direction36.img/6thSkill_story/illust/0")
    sm.sendDelay(2000)
    scene([
        (GODDESS_OF_MAPLE_WORLD, "#face2#The Barrier Between Worlds is bleeding. This Erda keeps flooding out. It could take everything apart..."),
        (FAINT_VOICE, "#face0#..."),
        (FAINT_VOICE, "#face0#..."),
        (GODDESS_OF_TYNERUM, "#face3#Our powers don't work on this Erda."),
        (GODDESS_OF_GRANDIS, "#face3#This Erda's alien to us. We can't connect to it. We can't hear its voice."),
        (FAINT_VOICE, "#face0#..."),
        (FAINT_VOICE, "#face0#..."),
        (YOU, "These ARE the voices of the goddesses. And one more voice I don't recognize..."),
        (YOU, "No, multiple voices. It sounds like a crowd."),
        (YOU, "I can almost get the gist of what they're saying."),
        (YOU, "They don't sound like they're trying to destroy anything. They sound like... lost children."),
        (FAINT_VOICE, "#face0#Why...here...?"),
        (FAINT_VOICE, "#face0#destroying... world... that's not..."),
        (FAINT_VOICE, "#face0#We..."),
        (FAINT_VOICE, "#face0#...ARE this world."),
        (YOU, "('That's not...' what?)"),
        (YOU, "(And what do they mean, 'they ARE this world'?)"),
        (FAINT_VOICE, "#face0#You..."),
        (CLEAR_VOICE, "#face0#Who are you?"),
    ], True, BOX, BOX_FLIP)
    sm.getChr().write(ScenePacket.illustrationRemove("00", 1000))
    sm.getChr().write(ScenePacket.keyedLayerOff("00", 1200))
    sm.getChr().write(ScenePacket.keyedLayerOff("01", 1200))
    sm.getChr().write(ScenePacket.keyedLayerOff("03", 1200))
    sm.sendDelay(1600)
    sm.playSound("Sound/SoundEff.img/6thSkillStory/completeSolErdaMapd", 100)
    sm.blind(False, 0, 0, 0, 0, 1000)
    sm.sendDelay(2500)
    sm.zoomCamera(3000, 1500, 3000, 80, -111)
    sm.playSound("Sound/SoundEff.img/BM3/soul2d", 100)
    sm.sendDelay(300)
    sm.sendDelay(2500)
    scene([
        (GODDESS_OF_MAPLE_WORLD, "#face2#The flood has receded. How...?"),
    ], True, BOX, BOX_THOUGHT)
    sm.sendDelay(1200)
    scene([
        (GODDESS_OF_MAPLE_WORLD, "#face0#I thought I'd never open my eyes again."),
        (GODDESS_OF_MAPLE_WORLD, "#face0#Ah, so it was you who saved me."),
    ], True, BOX, BOX_THOUGHT)
    sm.zoomCamera(3500, 1200, 3500, 80, -111)
    sm.sendDelay(3000)
    sm.zoomCamera(3000, 1200, 3000, 80, 111)
    sm.sendDelay(3500)
    sm.forcedMove(False, 180)
    sm.sendDelay(2000)
    scene([
        (GODDESS_OF_MAPLE_WORLD, "#face0##h0#. It's good to see you again."),
    ], True, BOX, BOX_THOUGHT)
    sm.sendDelay(2000)
    leaveScene(SJ.GODDESS_1, SJ.COLLAPSING_1)


def faintVoiceWalk():
    eraseEffects()
    sm.blind(True, 255, 0, 0, 0, 0)
    sm.zoomCamera(0, 1800, 0, -703, 309)
    sm.forcedFlip(False)
    sm.sendDelay(1200)
    sm.forcedMove(False, 350)
    sm.zoomCamera(2400, 1800, 2400, -413, 309)
    sm.blind(False, 0, 0, 0, 0, 1000)
    sm.sendDelay(3000)
    sm.sendDelay(800)
    sm.zoomCamera(3000, 1200, 3000, 78, -112)
    sm.sendDelay(3800)
    sm.zoomCamera(0, 2200, 0, 75, -118)
    sm.sendDelay(1100)
    sm.playSound("Sound/SoundEff.img/BM3/sould", 100)
    sm.sendDelay(2200)
    leaveScene(SJ.FAINT_VOICE, SJ.COLLAPSING_2, False)


def unfamiliarErda2():
    eraseEffects()
    sm.blind(True, 255, 0, 0, 0, 0)
    sm.zoomCamera(0, 1300, 0, 69, -109)
    sm.changeBGM("Sound/Bgm59.img/Tangled Nebula", 0, 0)
    erdaGlow()
    showIllustration("00", "Effect/Direction36.img/6thSkill_story/illust/3")
    sm.sendDelay(2000)
    scene([
        (FAINT_VOICE, "#face0#Don't mean... to... break..."),
        (FAINT_VOICE, "#face0#Would never... break..."),
        (FAINT_VOICE, "#face0#...melt... shatter... but..."),
        (FAINT_VOICE, "#face0#...don't mean... please... forgive us... help..."),
        (YOU, "(Those voices again.)"),
        (YOU, "(They sound scared.)"),
        (YOU, "..."),
        (FAINT_VOICE, "#face0#You... hear us."),
        (FAINT_VOICE, "#face0#You're... first..."),
        (FAINT_VOICE, "#face0#...It's you."),
        (FAINT_VOICE, "#face0#...You're the one... We were there..."),
        (YOU, "(They know I can hear them.)"),
        (YOU, "(I don't know how to help them, but... Wait.)"),
        (YOU, "You've seen me before?"),
        (YOU, "When you say, 'you were there,' where? What are you talking about?"),
    ], True, BOX, BOX_FLIP)
    sm.changeBGM("Bgm00/Silence", 0, 0)
    sm.playSound("Sound/SoundEff.img/adele/memory_outd", 100)
    sm.getChr().write(ScenePacket.illustrationRemove("00", 1000))
    sm.sendDelay(1200)
    sm.changeBGM("Bgm50/LostSpace", 0, 0)
    sm.playSound("Sound/SoundEff.img/adele/memory_ind", 100)
    showIllustration("01", "Effect/Direction36.img/6thSkill_story/illust/4")
    sm.sendDelay(2500)
    scene([
        (FAINT_VOICE, "#face0##h0#."),
        (FAINT_VOICE, "#face0#We saw you... when you chose to live."),
        (YOU, "You saw me at Limina?"),
    ], True, BOX, BOX_FLIP)
    sm.getChr().write(ScenePacket.illustrationRemove("01", 1000))
    sm.playSound("Sound/SoundEff.img/adele/memory_outd", 100)
    sm.sendDelay(1200)
    sm.getChr().write(ScenePacket.keyedLayerOff("00", 1200))
    sm.getChr().write(ScenePacket.keyedLayerOff("01", 1200))
    sm.getChr().write(ScenePacket.keyedLayerOff("02", 1200))
    sm.sendDelay(1600)
    sm.changeBGM("Bgm00/Silence", 0, 0)
    sm.playSound("Sound/SoundEff.img/6thSkillStory/completeSolErdaMapd", 100)
    sm.blind(False, 0, 0, 0, 0, 1000)
    sm.sendDelay(2500)
    sm.zoomCamera(3000, 1550, 3000, 69, -109)
    sm.playSound("Sound/SoundEff.img/BM3/soul2d", 100)
    sm.sendDelay(2500)
    sm.changeBGM("Sound/Bgm59.img/Tangled Nebula", 0, 0)
    scene([
        (GODDESS_OF_GRANDIS, "#face0#Hello, stranger. ...No, I should learn your name, shouldn't I?"),
        (GODDESS_OF_GRANDIS, "#face2##h0#. Are you the one who calmed the flood?"),
        (GODDESS_OF_GRANDIS, "#face2#Then, and I do begin to tire of saying this, I am in your debt."),
    ], True, BOX, BOX_THOUGHT)
    sm.zoomCamera(3500, 1300, 3500, 69, -109)
    sm.sendDelay(2500)
    sm.zoomCamera(3000, 1300, 3000, 69, 248)
    sm.sendDelay(2500)
    sm.forcedMove(False, 180)
    sm.sendDelay(3000)
    scene([
        (YOU, "Goddess, I have a question."),
    ], True, BOX_CLOSEABLE, BOX_FLIP)
    leaveScene(SJ.GODDESS_2, SJ.COLLAPSING_2)


def unfamiliarErda3():
    eraseEffects()
    sm.blind(True, 255, 0, 0, 0, 0)
    sm.zoomCamera(0, 1300, 0, 80, -111)
    erdaGlow()
    sm.sendDelay(1000)
    sm.sayMonologue("#fc0xFFad90f0#When the seal was broken and worlds collided...", 0)
    sm.sayMonologue("#fc0xFFad90f0#...a great power enveloped the Erdas who stayed behind.", 0)
    sm.sayMonologue("#fc0xFFad90f0#It twisted them into an unstable state, giving them a purple hue...", 0)
    sm.sayMonologue("#fc0xFFad90f0#...and, like a comet, they hurtled toward the unsuspecting world.", 0)
    sm.sayMonologue("", 1)
    sm.sendDelay(1200)
    sm.changeBGM("Sound/Bgm59.img/Tangled Nebula", 0, 0)
    showIllustration("00", "Effect/Direction36.img/6thSkill_story/illust/1")
    sm.sendDelay(2000)
    scene([
        (YOU, "I knew it."),
        (YOU, "These Erdas aren't new at all."),
        (YOU, "They're the ones who formed Maple World and Grandis originally..."),
        (YOU, "That's why they remembered me."),
        (CLEAR_VOICE, "#face0#This world's ours as well as yours. We don't want to destroy it."),
        (CLEAR_VOICE, "#face0#We want to see it. We want to live in it."),
        (CLEAR_VOICE, "#face0#Help us."),
        (CLEAR_VOICE, "#face0#Stop us from hurting everyone. "),
        (CLEAR_VOICE, "#face0#The power we have, we'll give it to you."),
        (CLEAR_VOICE, "#face0#If you have that power..."),
        (CLEAR_VOICE, "#face0#...you can stop us."),
        (CLEAR_VOICE, "#face0#It'll be dangerous, though."),
        (CLEAR_VOICE, "#face0#You already have power. And it's not like ours."),
        (CLEAR_VOICE, "#face0#If those powers meet..."),
        (CLEAR_VOICE, "#face0#...you might get hurt too."),
        (CLEAR_VOICE, "#face0#There might be a fight, inside you."),
        (CLEAR_VOICE, "#face0#Do you still want to try?"),
        (YOU, "Yes. I want to try."),
        (YOU, "For you, and for the world."),
        (CLEAR_VOICE, "#face0#Okay. Here it is..."),
        (CLEAR_VOICE, "#face0#Our #fc0xFFad90f0#power#k... is yours now."),
        (YOU, "(I feel them... They touched my mind... The #fc0xFFbfbfbf##k#fc0xFFad90f0#Sol Erdas#k#fc0xFFbfbfbf#...)#k"),
    ], True, BOX, BOX_FLIP)
    sm.changeBGM("Bgm00/Silence", 0, 0)
    sm.playSound("Sound/SoundEff.img/6thSkillStory/fallingSolErda_falld", 100)
    sm.sendDelay(1000)
    sm.getChr().write(ScenePacket.illustrationRemove("00", 1000))
    sm.sendDelay(1600)
    scene([
        (YOU, "...Something's sapping my strength...!"),
        (YOU, "The...!"),
    ], True, BOX_CLOSEABLE, BOX_FLIP)
    sm.playSound("Sound/SoundEff.img/6thSkillStory/fallingSolErda_goned", 100)
    sm.sendDelay(300)
    sm.playSound("Sound/SoundEff.img/karotte/fallDownd", 100)
    scene([
        (YOU, "The #bArcane Symbols#k!"),
    ])
    sm.playSound("Sound/SoundEff.img/Lara/destoryd", 100)
    sm.sendDelay(2000)
    sm.sendDelay(1200)
    scene([
        (YOU, "They're scattered..."),
    ], True, BOX_CLOSEABLE, BOX_FLIP)
    sm.playSound("Sound/SoundEff.img/blackHeaven/secretmission3F", 100)
    sm.getChr().write(ScenePacket.illustrationRemove("05", 1000))
    sm.sendDelay(1500)
    scene([
        (YOU, "#fc0xFFbfbfbf#(Just like the #k#fc0xFFad90f0#Sol Erda#k#fc0xFFbfbfbf# warned me.)#k"),
        (YOU, "#fc0xFFbfbfbf#(What do I do now?)"),
    ], True, BOX_CLOSEABLE, BOX_FLIP)
    sm.sendDelay(1200)
    sm.playSound("Sound/SoundEff.img/6thSkillStory/completeSolErdaMapd", 100)
    sm.blind(False, 0, 0, 0, 0, 1000)
    sm.sendDelay(2500)
    sm.zoomCamera(3000, 1550, 3000, 69, -109)
    sm.playSound("Sound/SoundEff.img/BM3/soul2d", 100)
    sm.changeBGM("Sound/Bgm59.img/Tangled Nebula", 0, 0)
    sm.sendDelay(2500)
    scene([
        (GODDESS_OF_TYNERUM, "#face0#Hmm. That was quite a nap."),
    ], True, BOX, BOX_THOUGHT)
    sm.sendDelay(1000)
    sm.blind(True, 255, 0, 0, 0, 1200)
    sm.sendDelay(1800)
    sm.zoomCamera(0, 1400, 0, -204, 229)
    sm.sendDelay(1000)
    sm.blind(False, 0, 0, 0, 0, 1500)
    sm.zoomCamera(3000, 1400, 3000, -204, 279)
    sm.sendDelay(1200)
    sm.playSound("Sound/SoundEff.img/HofM/act2/puzzle_cleard", 100)
    sm.sendDelay(1200)
    scene([
        (GODDESS_OF_TYNERUM, "#face2#Oh, you woke me up, #h0#?"),
        (YOU, "Heh. Good morning, Goddess."),
        (GODDESS_OF_TYNERUM, "#face2#You must have saved the other Goddesses too. Bless you."),
        (GODDESS_OF_TYNERUM, "#face2#You look like you have a lot to say. Let's get everyone together and talk about it."),
    ], True, BOX, BOX_FLIP)
    sm.lockInGameUI(False, True)
    sm.warp(SJ.SOMEWHERE_DWINDLING, 0)


def dwindlingScene():
    eraseEffects()
    sm.blind(True, 255, 0, 0, 0, 0)
    sm.changeBGM("Bgm59/Tangled Nebula", 0, 0)
    sm.zoomCamera(0, 1400, 0, -542, 276)
    sm.sendDelay(1200)
    sm.blind(False, 0, 0, 0, 0, 1000)
    sm.forcedMove(False, 250)
    sm.zoomCamera(2500, 1300, 2500, -300, 260)
    sm.sendDelay(1400)
    sm.playSound("Sound/SoundEff.img/HofM/act2/puzzle_cleard", 100)
    sm.sendDelay(1200)
    scene([
        (GODDESS_OF_MAPLE_WORLD, "#face0#You saved all three of us."),
        (GODDESS_OF_MAPLE_WORLD, "#face0#Thank you, #h0#. I don't know what would have happened to us without you..."),
    ], True, BOX, BOX_THOUGHT)
    sm.playSound("Sound/SoundEff.img/HofM/act2/puzzle_cleard", 100)
    sm.sendDelay(1200)
    scene([
        (GODDESS_OF_TYNERUM, "#face2#Pretty impressive, for a mortal. I wasn't sure what was going to happen there."),
        (GODDESS_OF_TYNERUM, "#face3#I thought it might be the end, period."),
        (GODDESS_OF_TYNERUM, "#face0#Good thing you came along."),
        (GODDESS_OF_TYNERUM, "#face2#Thanks again."),
    ], True, BOX, BOX_THOUGHT)
    sm.playSound("Sound/SoundEff.img/HofM/act2/puzzle_cleard", 100)
    sm.sendDelay(1200)
    scene([
        (GODDESS_OF_GRANDIS, "#face2#Your journey has forged in you a magnificent soul."),
        (GODDESS_OF_GRANDIS, "#face2#You even sensed and heard what we could not."),
        (GODDESS_OF_GRANDIS, "#face2#Without you, we would have been lost."),
        (GODDESS_OF_GRANDIS, "#face2#And the #fc0xFFad90f0#Sol Erdas#k would have remained a mystery."),
        (GODDESS_OF_MAPLE_WORLD, "#face2#I'd say we can rest easy now, but... that's not really something goddesses do."),
        (GODDESS_OF_MAPLE_WORLD, "#face2#For one thing, we're still not sure how to handle #fc0xFFad90f0#those Erdas#k."),
        (GODDESS_OF_MAPLE_WORLD, "#face2#And if we don't find a way, we're going to see the same thing happen all over again."),
        (GODDESS_OF_MAPLE_WORLD, "#face2#It might take time to figure it out."),
        (YOU, "...There is one other thing."),
        (YOU, "The #fc0xFFad90f0#Sol Erdas#k offered to give me their power."),
    ], True, BOX, BOX_FLIP)
    sm.sendDelay(1000)
    scene([
        (GODDESS_OF_GRANDIS, "#face2#They chose you, did they?"),
        (GODDESS_OF_GRANDIS, "#face2#This is starting to make sense. Even if the worlds collided and distorted, the #fc0xFFad90f0#Sol Erdas#k were part of them from the start."),
        (GODDESS_OF_GRANDIS, "#face2#They wouldn't have wanted to destroy their own home."),
        (GODDESS_OF_GRANDIS, "#face3#But the cosmic imbalance distorted and magnified their powers."),
        (GODDESS_OF_GRANDIS, "#face3#I imagine you'd have reservations about accepting their power."),
        (YOU, "As soon as I came into contact with them, I felt like they were sapping my strength."),
        (YOU, "Then the #bSymbols#k disappeared in a flash, out beyond the flood."),
        (YOU, "Though in their defense, they did warn me first."),
        (YOU, "They said they didn't know what would happen if I accepted them."),
        (YOU, "And, since the alternative was watching it all fall apart..."),
    ], True, BOX, BOX_FLIP)
    sm.zoomCamera(2500, 1380, 2500, -300, 260)
    sm.sendDelay(2800)
    scene([
        (GODDESS_OF_TYNERUM, "#face0#You made the right choice."),
        (GODDESS_OF_TYNERUM, "#face0#Once again, your willpower does wonders."),
        (GODDESS_OF_TYNERUM, "#face2#We're back in our original forms, and the Erdas haven't gone berserk."),
        (GODDESS_OF_TYNERUM, "#face2#Your Symbols must be doing the heavy lifting, fighting the #fc0xFFad90f0#Sol Erdas#k for us."),
        (GODDESS_OF_GRANDIS, "#face3#The two powers are struggling beyond the flood."),
        (GODDESS_OF_GRANDIS, "#face3#But the struggle will end. And not in the Symbols' favor."),
        (GODDESS_OF_GRANDIS, "#face3#Because you, their master, aren't with them."),
    ], True, BOX, BOX_THOUGHT)
    sm.sendDelay(800)
    scene([
        (GODDESS_OF_MAPLE_WORLD, "#face0#Fortunately, we still have a chance."),
        (GODDESS_OF_MAPLE_WORLD, "#face0#There might be a way."),
    ], True, BOX, BOX_THOUGHT)
    leaveScene(SJ.GODDESS_3, SJ.DWINDLING)


def solErdaAsk():
    scene([
        (GODDESS_OF_MAPLE_WORLD, "#face0##h0#, you and the Symbols are still connected. You must have felt it."),
        (GODDESS_OF_MAPLE_WORLD, "#face2#And I'm sure you've also felt the connection growing weaker."),
        (GODDESS_OF_MAPLE_WORLD, "#face2#At worst, it could break forever in the flood."),
        (GODDESS_OF_MAPLE_WORLD, "#face0#But if you manage to calm the flood and recover the Symbols within..."),
        (GODDESS_OF_MAPLE_WORLD, "#face0#...then the strength of the #fc0xFFad90f0#Sol Erdas#k will finally subside."),
        (GODDESS_OF_MAPLE_WORLD, "#face0#It will then become your strength, and grow stable enough to live without harming anyone."),
        (GODDESS_OF_MAPLE_WORLD, "#face0##h0#, I still remember..."),
        (GODDESS_OF_MAPLE_WORLD, "#face0#...that look in your eyes, when there were people #byou had to protect#k..."),
        (GODDESS_OF_MAPLE_WORLD, "#face0#And when you mentioned the #fc0xFFad90f0#Sol Erda#k just now..."),
        (GODDESS_OF_MAPLE_WORLD, "#face0#...I saw that same determination in you."),
        (GODDESS_OF_MAPLE_WORLD, "#face2#In the place across the flood, even we goddesses can't meddle."),
        (GODDESS_OF_MAPLE_WORLD, "#face2#There are cosmic powers locked in struggle there. To call it 'dangerous' would be an understatement."),
        (GODDESS_OF_MAPLE_WORLD, "#face2#Only you, the master of #bArcane Power#k, the one being the #fc0xFFad90f0#Sol Erdas#k recognize, could ever possibly break through."),
    ])
    sm.setSpeakerType(SPEAKER_NPC)
    sm.setSpeakerID(3006374)
    if sm.sendAskYesNo("#face0#So please, lend us your strength once again, for the sake of the world."):
        return True
    boxSpeaker(GODDESS_OF_MAPLE_WORLD, BOX_CLOSEABLE, 1)
    sm.sendNext("#face0#If you need to get ready, please do.")
    return False


def solErdaAfter():
    setSpeaker(SPEAKER_BOX, 0, BOX, 1)
    sm.setInnerOverrideSpeakerTemplateID(GODDESS_OF_MAPLE_WORLD)
    sm.sendNext("#face0#That's the answer I was hoping for. I wish you luck, #h0#.")
    scene([
        (GODDESS_OF_MAPLE_WORLD, "#face0#Stay safe."),
        (GODDESS_OF_MAPLE_WORLD, "#face0#Oh, and before you go, would you talk to the Grandis Goddess?"),
        (GODDESS_OF_MAPLE_WORLD, "#face0#It seems she has something to say to you."),
    ], False)
    boxSpeaker(GODDESS_OF_GRANDIS, BOX_CLOSEABLE, 1)
    sm.sendNext("#face0##h0#. If you plan to enter the flood, you cannot go as you are.")
    scene([
        (GODDESS_OF_GRANDIS, "#face0#Simply facing the flood will eat away at your soul."),
        (GODDESS_OF_GRANDIS, "#face0#We haven't been standing idly by. To resist the flood of the Sol Erda, we've been sealing its energy within a stone."),
        (GODDESS_OF_GRANDIS, "#face3#But the stone has already absorbed as much as it can hold. Its original power has been drained, and now it's filled entirely with the energy of the Sol Erda."),
        (GODDESS_OF_GRANDIS, "#face0#We cannot control the power of the Sol Erda. The stone has become useless to us."),
        (GODDESS_OF_GRANDIS, "#face2#But that isn't the case for you, is it? You've gained the ability to control the Sol Erda..."),
        (GODDESS_OF_GRANDIS, "#face0#I entrust you now with the Sol Erda stored within this stone."),
        (GODDESS_OF_GRANDIS, "#face2#With this power, you should be able to resist the Sol Erda. At least, to an extent."),
    ], False)


NEW_AGE_LINES = [
    (GODDESS_OF_MAPLE_WORLD, "#face0#You said the #fc0xFFad90f0#Sol Erdas#k called you a guiding light?"),
    (GODDESS_OF_MAPLE_WORLD, "#face0#So you lost your power in the flood..."),
    (GODDESS_OF_MAPLE_WORLD, "#face0#...and the process of regaining it brought you closer to the Sol Erdas."),
    (GODDESS_OF_MAPLE_WORLD, "#face0#No one else in this world could have done all of that."),
    (GODDESS_OF_MAPLE_WORLD, "#face0#The #fc0xFFad90f0#Sol Erdas#k must have seen that talent in you."),
    (GODDESS_OF_MAPLE_WORLD, "#face0#You may know that we Goddesses mold Erda into forms of our choosing."),
    (GODDESS_OF_MAPLE_WORLD, "#face0#The #fc0xFFad90f0#Sol Erdas#k have decided to entrust that role to you."),
    (GODDESS_OF_TYNERUM, "#face0#They're quiet, now that they have their guiding light."),
    (GODDESS_OF_TYNERUM, "#face3#It was touch-and-go for a while there, but..."),
    (GODDESS_OF_TYNERUM, "#face2#...all's well that ends well, right?"),
    (GODDESS_OF_TYNERUM, "#face2#I'm just glad I'm still around to see it."),
    (GODDESS_OF_TYNERUM, "#face2#Thanks again, #h0#."),
    (GODDESS_OF_GRANDIS, "#face2#So this is what happens when two worlds harmonize."),
    (GODDESS_OF_GRANDIS, "#face2#I've studied Erda for eons, but this is new even to me."),
    (GODDESS_OF_GRANDIS, "#face3#There might be more out there, traces of the old dimensions."),
    (GODDESS_OF_GRANDIS, "#face3#I can't say when they might appear, or what they might do."),
    (GODDESS_OF_GRANDIS, "#face2#But I trust you'll be able to handle it."),
    (GODDESS_OF_GRANDIS, "#face2#Whenever you meet them. And wherever you go..."),
    (GODDESS_OF_GRANDIS, "#face2#...the #fc0xFFad90f0#Sol Erdas#k will follow your lead."),
    (GODDESS_OF_GRANDIS, "#face2#Safe travels, #h0#."),
    (GODDESS_OF_GRANDIS, "#face2#I won't forget what I owe you."),
    (GODDESS_OF_MAPLE_WORLD, "#face0##h0#. Look at you. The Savior of Maple World."),
    (GODDESS_OF_MAPLE_WORLD, "#face0#Well, there are plenty of people waiting for you."),
    (GODDESS_OF_MAPLE_WORLD, "#face0#Farewell."),
    (GODDESS_OF_MAPLE_WORLD, "#face0#I'm sure the #fc0xFFad90f0#Sol Erdas#k will enjoy their journey ahead."),
]
NEW_AGE_VOICES = [124, 125, 126, 127, 128, 129, 130, 131, 132, 133, 134, 135, 136, 137, 138, 139, 140, 141, 142,
                  143, 144, 145, 149, 150, 151]


def newAgeScene():
    for i, (who, text) in enumerate(NEW_AGE_LINES):
        sm.playExclSoundWithDownBGM("Voice10.img/6skillStory/8/%d" % NEW_AGE_VOICES[i], 128)
        scene([(who, text)], i == 0)


def newPowerScene():
    scene([
        (GODDESS_OF_MAPLE_WORLD, "#face0#You've crossed the flood, into the place where the two worlds became one."),
        (GODDESS_OF_MAPLE_WORLD, "#face0#Are the Sol Erda still with you? Can you feel them?"),
        (GODDESS_OF_MAPLE_WORLD, "#face0#As their guide, you can use their new powers even outside the flood now."),
    ])


def newPowerEffects():
    sm.getChr().write(ScenePacket.illustrationShow("00", "Effect/BasicEff.img/JobChanged6thFront", False, 0, 0, 1, 0, False, 1, 255))
    sm.getChr().write(ScenePacket.illustrationShow("01", "Effect/BasicEff.img/JobChanged6thBack", False, 0, 0, -1, 0, False, 1, 255))
    sm.getChr().write(ScenePacket.illustrationShow("02", "Effect/BasicEff.img/JobChanged6thCharacter", False, 0, 0, 0, 0, False, 1, 255))
    sm.playSound("Sound/SoundEff.img/6thSkillStory/6thGradeScreenEffect", 100)


def startNextSymbol(quest):
    sm.startQuestNoCheck(quest)
    SJ.setRecordEntries(chr, quest, "_f")
    if not sm.hasItem(SJ.stoneOf(quest)):
        sm.giveItem(SJ.stoneOf(quest))


def hexaMatrixOffer():
    scene([(GODDESS_OF_MAPLE_WORLD, "#face0#You can now wield the power of the HEXA Matrix and improve it.")], True, BOX)
    sm.setSpeakerType(SPEAKER_NPC)
    sm.setSpeakerID(3006384)
    if sm.sendAskYesNo("#face0#Would you like to learn about the details of the HEXA Matrix? \r\n\r\n#r(* You will be moved to the HEXA Matrix tutorial map if you accept.)#k "):
        sm.setQuestEx(SJ.HEXA_MATRIX, "rMap", str(sm.getFieldID()))
        sm.completeQuestNoCheck(SJ.HEXA_MATRIX)
        sm.warpInstanceIn(HEXA_TUTORIAL, 0)
