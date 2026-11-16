# Burning Boss Accessory Box
from net.swordie.ms.client.character.items import GiftBoxes

AQUATIC_LETTER_EYE_ACCESSORY = 1022342
CONDENSED_POWER_CRYSTAL = 1012828
DEA_SIDUS_EARRING = 1032342
SILVER_BLOSSOM_RING = 1113339
GOLDEN_CLOVER_BELT = 1132326
CRYSTAL_VENTUS_BADGE = 1182304
ACCESSORIES = [AQUATIC_LETTER_EYE_ACCESSORY, CONDENSED_POWER_CRYSTAL, DEA_SIDUS_EARRING, SILVER_BLOSSOM_RING,
               GOLDEN_CLOVER_BELT, CRYSTAL_VENTUS_BADGE]
STARS = [8, 10, 15, 10, 15, 0]

if not GiftBoxes.open(chr, parentID, ACCESSORIES, STARS, GiftBoxes.mainPotential(chr.getJob()), 0):
    sm.setSpeakerID(9010000)
    sm.sendSayOkay("Please make 6 slots of room in your Equip inventory first.")
