# Mr. Do (2090004), Mu Lung. The Peach Tree Herb Pouch uses his herbal medicine book.
QUEST = 3821
BOOK = 4161030
POUCH = 4031554
INGREDIENTS = (4000286, 4000287, 4000293)
COUNT = 20

if sm.hasQuest(QUEST) and not sm.hasItem(POUCH):
    if sm.sendNext("#b#L0#I have a special request I would like to ask Mr. Do.#l") == 0:
        if sm.sendNext("#b#L0#Let's make medicine.#l") == 0:
            if not sm.hasItem(BOOK):
                sm.chat("Bring Mr. Do's Book on Herbal Medicine.")
            elif not all(sm.hasItem(item, COUNT) for item in INGREDIENTS):
                sm.chat("Bring 20 Straw Dolls, 20 Wooden Dolls, and 20 Bellflowers.")
            elif not sm.canHold(POUCH, 1):
                sm.chat("Make room in your Etc inventory.")
            else:
                for item in INGREDIENTS:
                    sm.consumeItem(item, COUNT)
                sm.giveItem(POUCH)
else:
    line = sm.getRandomNpcDefaultLine(parentID)
    if line is not None:
        sm.sendSayOkay(line)
