# 38814 [Heliseum] Quartermaster Harpoon
HARPOON = 3001008

sm.setSpeakerType(4)
sm.setSpeakerID(HARPOON)
sm.sendNext("Hello. Edea told me a lot about you--the foreigner who came to support the Nova. Good to meet you. I'm Quartermaster Harpoon of Heliseum Reclamation HQ. ")
sm.sendSay("Maroon here is my twin brother. You can tell us apart by our hair color, horns, and the equipment we normally use.")
sm.sendSay("Word is you're here to help with the supplies. Thank you! Let's get you up to speed!")
sm.startQuest(parentID)
sm.completeQuest(parentID)
sm.giveExp(730670)
sm.dispose()
