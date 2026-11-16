# Amnesiac Temple Keeper - start
execfile("scripts/quest/_silent_crusade.py")

say(TEMPLE_KEEPER, "The #bAmnesiac Temple Keeper#k told me how you helped them out. Thanks.")
you(TEMPLE_KEEPER, "#bThe Temple Keeper who got lost... I guess they're new, huh?#k")
say(TEMPLE_KEEPER, "Well, sort of. They keep trying to go back and find their old memories, but I guess it's not working. They just keep getting lost inside the temple.")
you(TEMPLE_KEEPER, "#bTrying to regain their memories...? Did they lose them?#k")
if accept(TEMPLE_KEEPER, "One day, we found them in the Gate of the Past with all their memories missing. They couldn't even remember their name! We decided to make them a temple keeper just to keep them busy...\r\nWould you be willing to help them get their memories back?"):
    say(TEMPLE_KEEPER, "We'll need help from the #p2140001# to figure out their name. He's the blind one who only looks at the past. If anybody knows who the Amnesiac Temple Keeper is, it'll be him.")
    sm.startQuest(parentID)
sm.dispose()
