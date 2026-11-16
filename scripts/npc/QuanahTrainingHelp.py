# Spiegelmann (9201873) - Quanah : Proving Fields: Entrance
SPIEGELMANN = 9201873
PARAM_4 = 4
WHAT_ARE_THE_PROVING_FIELDS = 1
HOW_DO_I_START = 2
MENU = "So, you want to know about the #b#eProving Fields#n#k?\r\n#L1# What are the #b#eProving Fields#n#k?#l\r\n#L2# #bHow do I start?#k#l\r\n\r\n#L99# I don't have any questions.#l"

sm.setSpeakerType(3)
sm.setParam(PARAM_4)
sm.setInnerOverrideSpeakerTemplateID(SPIEGELMANN)
selection = sm.sendNext(MENU)
while selection in (WHAT_ARE_THE_PROVING_FIELDS, HOW_DO_I_START):
    if selection == WHAT_ARE_THE_PROVING_FIELDS:
        sm.sendNext("For starters, we're at the entrance to them. You can reach a few different #b#eProving Fields#n#k from here, with different sections for different skill levels.")
        sm.sendSay("Those skill levels are #rBasic#k, #rIntermediate#k, and #rAdvanced#k. Feel free to choose whichever suits you best.")
        sm.sendSay("Within each level of the Proving Fields, you will find #bthree sections#k. Each section focuses on a different kind of terrain to help our trainees round out their skills.")
        sm.sendSay("There are no level requirements, so consider your skills and choose the level you think you can handle. Keep in mind that each level will have more powerful enemies than the last.")
    else:
        sm.sendNext("See the three doors to the right? Just head into one of them to begin the Proving Fields.")
        sm.sendSay("You can enter the Proving Fields #bby yourself#k or #bwith a party of up to 6#k.")
        sm.sendSay("When you get to the harder Proving Fields, you may want to try getting a #bparty#k together!")
    selection = sm.sendNext(MENU)
sm.dispose()
