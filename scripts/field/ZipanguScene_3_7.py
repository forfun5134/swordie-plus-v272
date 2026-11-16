# Inner World : Investigation in Progress (800022006)
DEDUCTIVE_REASONING = 58747
CLEAR_EXP = 5377700
TENGU = 9111008
BOX = 37
BOX_FLIP = 57
ENTRANCE_TO_GRIEVING_GROTTO = 800022000

WHO_IS_NUE = "#face0#Who is Nue?\r\n#b#L0# God of Grieving Grotto#l\r\n#L1# I don't know#l\r\n#L2# Shrine Maiden of the Mushroom Shrine#l\r\n#L3# My love#l"
GOD_OF_GRIEVING_GROTTO = 0
EVIDENCE_QUESTION = "#face0#What evidence do you have of Nue's deceit?\r\n#b"
EVIDENCE = (
    ("Nue's Strange Sermon", "Nue's sermon is about self-promotion, and seems to have nothing to do with the 'ascension' of specters. If THAT's ascension, then he's one cruel god. I don't know if that alone constitutes proof though."),
    ("Nue's 'Unholy Water'", "The 'Unholy Water' Nue is handing out in his sermons seems to cause the specters to become violent and lose control. But I don't think that's decisive proof."),
    ("Ibaraki's Gut.", "Ibaraki seems pretty certain that Nue is a sham, but I don't think that's going to convince anyone."),
    ("Nue's Bizarre Gospel. How and why would the dead return from the Afterlife?", "This whole thing really smells like a cult. but..."),
)
NEXT_STEP = "#face0#It's definitely suspicious, but what's our next step?\r\n#b#L0# Confront Nue.#l\r\n#L1# Raid the Grieving Grotto.#l\r\n#L2# Keep investigating.#l\r\n#L3# Sneak inside and search for proof.#l"
NEXT_STEP_REPLIES = {
    0: "On second thought, Nue is clearly too wrapped up in his charade. We won't hear the truth from him.",
    1: "Actually, there are too many specters here. Making them our enemies could be extremely dangerous.",
    3: "Why don't we sneak in and look for indisputable proof of Nue's fraud?",
}
SNEAK_INSIDE = 3
VARIABLES = "#face0#Are there any variables that need to be considered?\r\n#b#L0# Nue#l\r\n#L1# Specters#l\r\n#L2# Kubinashi#l\r\n#L3# Kino Konoko#l\r\n#L4# Ibaraki#l"
VARIABLE_REPLIES = {
    0: "Nue is obviously at the center of this, but is there anything else we need to be worried about?",
    1: "I'm not too worried about the Specters. I think we can explain our way out if they catch us.",
    2: "The other Skeletal Samurai seem to take orders from Kubinashi. If anyone is an unknown variable, its her.",
}
KUBINASHI = 2


def ask(text):
    sm.setParam(BOX)
    sm.setInnerOverrideSpeakerTemplateID(TENGU)
    answer = sm.sendNext(text)
    sm.setParam(BOX_FLIP)
    return answer


def askUntil(text, replies, right):
    while True:
        answer = ask(text)
        if answer in replies:
            sm.sendNext(replies[answer])
        if answer == right:
            return


if sm.hasQuestCompleted(DEDUCTIVE_REASONING):
    sm.warp(ENTRANCE_TO_GRIEVING_GROTTO)
    sm.dispose()
for key in range(len(EVIDENCE)):
    sm.setQuestEx(DEDUCTIVE_REASONING, str(key), "0")
sm.setSpeakerType(3)
sm.setParam(BOX_FLIP)
sm.setColor(1)
sm.sendNext("(Answer as best as you can)")
askUntil(WHO_IS_NUE, {GOD_OF_GRIEVING_GROTTO: "Well, Nue seems to be the god of Grieving Grotto. He appeared out of nowhere, and is being worshiped by the specters. But..."}, GOD_OF_GRIEVING_GROTTO)
left = list(range(len(EVIDENCE)))
while left:
    text = EVIDENCE_QUESTION
    for key in left:
        text += "%s#L%d# %s#l" % ("\r\n" if key else "", key, EVIDENCE[key][0])
    answer = ask(text)
    if answer in left:
        sm.sendNext(EVIDENCE[answer][1])
        sm.setQuestEx(DEDUCTIVE_REASONING, str(answer), "1")
        left.remove(answer)
sm.sendSay("We need proof before we make any accusations.")
askUntil(NEXT_STEP, NEXT_STEP_REPLIES, SNEAK_INSIDE)
askUntil(VARIABLES, VARIABLE_REPLIES, KUBINASHI)
sm.sendSay("This should be enough...")
sm.sendSay("We should infiltrate Grieving Grotto.")
sm.completeQuestNoCheck(DEDUCTIVE_REASONING)
sm.showClearStageExpWindow(CLEAR_EXP)
sm.warp(ENTRANCE_TO_GRIEVING_GROTTO)
sm.dispose()
