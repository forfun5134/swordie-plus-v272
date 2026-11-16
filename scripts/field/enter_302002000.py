# Grand Athenaeum : Grand Athenaeum (302002000), the first arrival
from net.swordie.ms.connection.packet.field import ScenePacket
MUSIC_BOX = 2500016
BOOK_OF_ARCANE_RIVER = 2500014
BOOK_OF_GRANDIS = 2500015
SKYLARK_ROMI = 2500013
THALES_THE_LIBRARIAN = 2500010
SKYLARK_RITA = 2500012
BOOK_OF_FORGOTTEN_HISTORY = 2500011
BOOK_OF_THE_BEGINNING = 2500018
PROJECTOR = 2500024
BOOK_OF_THE_COMMANDER = 2500025
CABINET = 2500026
INTRO_RECORD = 502512
GRAND_ATHENAEUM = 302001000

sm.lockInGameUI(True, False)
sm.blind(True, 255, 0, 0, 0, 0)
sm.zoomCamera(0, 1200, 0, -40, -700)
sm.sendDelay(500)
sm.blind(True, 120, 0, 0, 0, 2500)
sm.sendDelay(6000)
sm.getChr().write(ScenePacket.illustrationShow("0", "Map/Effect2.img/BlackOut", False, 0, 0, -100, 1000, True, -1, 255))
sm.sendDelay(1200)
sm.blind(True, 255, 0, 0, 0, 0)
music_box = sm.sendNpcController(MUSIC_BOX, 1010, 245)
sm.showNpcSpecialActionByObjectId(music_box, "summon", 0)
book_of_arcane_river = sm.sendNpcController(BOOK_OF_ARCANE_RIVER, 0, 215)
sm.showNpcSpecialActionByObjectId(book_of_arcane_river, "summon", 0)
book_of_grandis = sm.sendNpcController(BOOK_OF_GRANDIS, 250, 216)
sm.showNpcSpecialActionByObjectId(book_of_grandis, "summon", 0)
skylark_romi = sm.sendNpcController(SKYLARK_ROMI, -436, 15, False)
sm.showNpcSpecialActionByObjectId(skylark_romi, "summon", 0)
thales_the_librarian = sm.sendNpcController(THALES_THE_LIBRARIAN, -382, -442, False)
sm.showNpcSpecialActionByObjectId(thales_the_librarian, "summon", 0)
skylark_rita = sm.sendNpcController(SKYLARK_RITA, 345, -655)
sm.showNpcSpecialActionByObjectId(skylark_rita, "summon", 0)
book_of_forgotten_history = sm.sendNpcController(BOOK_OF_FORGOTTEN_HISTORY, -2, -424)
sm.showNpcSpecialActionByObjectId(book_of_forgotten_history, "summon", 0)
book_of_the_beginning = sm.sendNpcController(BOOK_OF_THE_BEGINNING, -240, 214)
sm.showNpcSpecialActionByObjectId(book_of_the_beginning, "summon", 0)
projector = sm.sendNpcController(PROJECTOR, -1218, -438)
sm.showNpcSpecialActionByObjectId(projector, "summon", 0)
book_of_the_commander = sm.sendNpcController(BOOK_OF_THE_COMMANDER, 490, 214)
sm.showNpcSpecialActionByObjectId(book_of_the_commander, "summon", 0)
cabinet = sm.sendNpcController(CABINET, 979, -435)
sm.showNpcSpecialActionByObjectId(cabinet, "summon", 0)
sm.zoomCamera(0, 1200, 0, -1460, -600)
sm.sendDelay(200)
sm.getChr().write(ScenePacket.illustrationRemove("0", 1000))
sm.zoomCamera(8000, 1200, 8000, -1200, -600)
sm.blind(False, 0, 0, 0, 0, 2000)
sm.sendDelay(3500)
sm.blind(True, 255, 0, 0, 0, 1400)
sm.sendDelay(1000)
sm.sendDelay(500)
sm.getChr().write(ScenePacket.cameraZoomBack())
sm.sendDelay(200)
sm.zoomCamera(0, 1600, 0, 536, -1218)
sm.sendDelay(200)
sm.zoomCamera(10000, 1200, 10000, 0, -470)
sm.sendDelay(200)
sm.blind(False, 0, 0, 0, 0, 4000)
sm.sendDelay(9500)
sm.sendDelay(500)
sm.zoomCamera(3000, 950, 3000, 0, -470)
sm.sendDelay(4000)
sm.blind(True, 255, 0, 0, 0, 1500)
sm.sendDelay(1600)
sm.zoomCamera(0, 1200, 0, 200, 160)
sm.sendDelay(500)
sm.blind(False, 0, 0, 0, 0, 1500)
sm.zoomCamera(3000, 1200, 3000, 0, 160)
sm.sendDelay(4000)
sm.zoomCamera(5000, 1000, 5000, -1507, 136)
sm.sendDelay(5000)
sm.lockInGameUI(False, True)
sm.setQuestEx(INTRO_RECORD, "Dir", "1")
for npc in (book_of_arcane_river, book_of_grandis, skylark_romi, thales_the_librarian, skylark_rita,
            book_of_forgotten_history, book_of_the_beginning, projector, book_of_the_commander):
    sm.sendNpcController(npc, False)
sm.warp(GRAND_ATHENAEUM)
sm.dispose()
