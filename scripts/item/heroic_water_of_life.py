days = sm.heroicWaterDays()
pets = list(sm.heroicWaterPets())
if not pets:
    sm.sendSayOkay("You have no pet this water can help. It adds %d days of life, up to 365 days remaining, and only to the pets it is made for." % days)
else:
    text = "Which pet should receive %d more days of life?\r\n" % days
    for index, pet in enumerate(pets):
        text += "#L%d##i%d# %s#l\r\n" % (index, pet.getItemId(), pet.getName())
    selection = sm.sendNext(text)
    if 0 <= selection < len(pets):
        result = sm.reviveHeroicPet(pets[selection].getId()).name()
        messages = {
            "REVIVED": "Your pet received %d more days of life." % days,
            "NO_WATER": "You need an unexpired Water of Life of this kind in your Cash inventory.",
            "INELIGIBLE": "That pet cannot be revived with this Water of Life.",
            "RETRY": "The revival could not be confirmed. Reconnect before trying again."
        }
        sm.sendSayOkay(messages[result])
