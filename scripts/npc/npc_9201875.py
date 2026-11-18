# Libae (9201875) - Quanah : Libae's Laboratory
from net.swordie.ms.client.character.items import EquipDropFilter
LIBAE = 9201875
PARAM_4 = 4
EXTRACT_EQUIPMENT = 1
RECEIVE_TEST_EQUIPMENT = 3
EQUIPMENT_SALVAGE = 140143
QUANAH_TUTORIAL = 69469
TEST_CAPES = (1104136, 1104137, 1104138, 1104139, 1104140)

testEquipmentTaken = sm.getQuestEx(QUANAH_TUTORIAL, "getTutoItem") == "1"
menu = ("Hey there! Every single piece of training equipment in Quanah passes through my hands at some point. So what do you need?\r\n"
        "#b#L1# Extract training equipment obtained in Quanah.#k\r\n"
        "#b#L2# Talk to Libae#l#k\r\n")
if not testEquipmentTaken:
    menu += "#b#L3# Receive test equipment from Libae.#l#k\r\n"
sm.setSpeakerType(3)
sm.setParam(PARAM_4)
sm.setInnerOverrideSpeakerTemplateID(LIBAE)
selection = sm.sendNext(menu)
if selection == EXTRACT_EQUIPMENT:
    sm.openUI(EQUIPMENT_SALVAGE)
elif selection == RECEIVE_TEST_EQUIPMENT and not testEquipmentTaken:
    cape = next((c for c in TEST_CAPES if EquipDropFilter.isUsableBy(c, chr)), None)
    if cape is not None:
        sm.giveItem(cape)
        sm.setQuestEx(QUANAH_TUTORIAL, "getTutoItem", "1")
        sm.sendSayOkay("I gave you some primo test equipment! I can't wait to see your amazing progress!")
sm.dispose()
