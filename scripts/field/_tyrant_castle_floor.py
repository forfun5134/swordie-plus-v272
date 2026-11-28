# Tyrant's Castle floors 993167640/650/660 during [Heliseum] Counterattack (38856), as GMS: twenty Specters per floor
# at fixed spots, the kill count, then the clear effect and sound. Shared by the floors' enter scripts (execfile).
COUNTERATTACK = 38856
CLEAR_EFFECT = "monsterPark/clear"
CLEAR_SOUND = "Party1/Cleard"
CLEAR_SOUND_VOLUME = 0
DEFEATED = "Enemies Defeated: %d/%d"
WARRIOR_SPECTER = 2400127
MAGICIAN_SPECTER = 2400128
REAPER_SPECTER = 2400129
FLOORS = {
    993167640: (WARRIOR_SPECTER, [(-4459 + 100 * i, 153) for i in range(16)] + [(-3786 + 100 * i, -238) for i in range(4)]),
    993167650: (MAGICIAN_SPECTER, [(-4951 + 100 * i, 153) for i in range(14)]
                + [(-4428, -416), (-4226, -214)] + [(-5023 + 100 * i, -214) for i in range(4)]),
    993167660: (REAPER_SPECTER, [(-5501 + 100 * i, 152) for i in range(15)]
                + [(-5450, 152), (-5150, 152), (-4750, 152), (-4550, 152), (-4350, 152)]),
}


def counterattackFloor():
    """True when this character runs 38856 in its own copy of the castle and the floor has no Specters yet."""
    return chr.getInstance() is not None and sm.hasQuest(COUNTERATTACK) and not sm.isComplete(COUNTERATTACK)         and not sm.hasMobsInField()


def runCounterattackFloor(fieldId):
    mob, spots = FLOORS[fieldId]
    for x, y in spots:
        sm.spawnMob(mob, x, y, False)
    for killed in range(1, len(spots) + 1):
        sm.waitForMobDeath(mob)
        sm.chatScript(DEFEATED % (killed, len(spots)))
    sm.showFieldEffect(CLEAR_EFFECT, 0)
    sm.playSound(CLEAR_SOUND, CLEAR_SOUND_VOLUME)
