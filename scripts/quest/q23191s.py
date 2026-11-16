# 23191 [Verne Mine] Those Who Resist - start (Wonny). Hands over Gabrielle's Intel (4037289), which is delivered to Claudine (nothing else gives it).
execfile("scripts/quest/_verne_mine.py")

ITEM = 4037289

line(WONNY, "#face0#Hey, you... I appreciate you delivering Gabrielle's papers. It gave me a lot to think about. I just have one more favor to ask you.", True)
line(WONNY, "#face0#Not everyone in Edelstein is happy to let the Black Wings walk all over them. I want you to take this intel and get it to the #bResistance#k.")
if ask(WONNY, "#face0#I'd do it myself, but there's no way they'd believe anything I handed them was legit. It's better if you deliver it instead."):
    sm.startQuest(parentID)
    if not sm.hasItem(ITEM) and sm.canHold(ITEM, 1):
        sm.giveItem(ITEM)
    line(WONNY, "#face0#Thanks. Don't let all her efforts be in vain...", True)
    line(WONNY, "#face0#The Resistance will reach out to you sooner or later. There's no way they didn't notice you poking around in Black Wing business.")
sm.dispose()
