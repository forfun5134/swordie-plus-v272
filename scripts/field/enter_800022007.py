# Inner World : Investigation in Progress (800022007)
BOX_FLIP = 57
INFILTRATE_THE_GRIEVING_GROTTO = 58748
ROOM_AFTER_THE_INVESTIGATION = 800022008

if not sm.hasQuest(INFILTRATE_THE_GRIEVING_GROTTO):
    sm.dispose()
sm.setSpeakerType(3)
sm.setParam(BOX_FLIP)
sm.setColor(1)
sm.sendNext("(You should investigate the evidence you've collected.)")
sm.sendSay("Huh? There's something else written on the birthday portrait...")
sm.sendSay("'Happy 12th birthday, Little Master. I hope your year is filled with joy. --Kubinashi'")
sm.sendSay("(Sighs) I should have spent more time searching that pile of books...")
sm.sendSay("Wait a second!")
sm.sendSay("Twelve?")
sm.sendSay("Nue is TWELVE!?")
sm.sendSay("Then he's not some ancient specter-god... Hmm.\r\nCould this be the proof we need to expose him?")
sm.sendSay("Its the Unholy Water recipe. I took this instead of Ledger when it seemed like someone was coming.")
sm.sendSay("Let's see what the water's secret is.")
sm.sendSay("Uhh... 'One feather from a 20-year-old crow, 2 whiskers from a Fox Yokai, and 1 Liter of Dusk Viper venom...'")
sm.sendSay("...This is basically just Dusk Viper venom!")
sm.sendSay("This is the recipe that the Spooky Specter I met at #m800022004# was having me collect ingredients for...")
sm.sendSay("...I can definitely use this to reveal Nue's lies.")
sm.sendSay("This should be enough...")
sm.sendSay("Let's go and expose Nue!")
sm.completeQuest(INFILTRATE_THE_GRIEVING_GROTTO)
sm.warp(ROOM_AFTER_THE_INVESTIGATION)
sm.dispose()
