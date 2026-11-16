# 65921 That's Just My Two Pills - Shang Xuan, Xuanshan School
execfile("scripts/quest/_moxuan_story.py")

line(SHANG_XUAN, "#face0#You've only just returned and you're already quite busy. If it will allow you to rest, I'll gladly mentor the disciples in your place.", True, param=BOX_CLOSEABLE)
line(MO_XUAN, "#face1#It's no problem at all. Returning home has reenergized me.", param=BOX_CLOSEABLE)
line(SHANG_XUAN, "#face0#Haha. I understand that well.", param=BOX_CLOSEABLE)
sm.sendSay("#face0#Here, take these just in case you need an extra boost.")
line(MO_XUAN, "#face0#Oh, thank you.", param=BOX_CLOSEABLE)
line(SHANG_XUAN, "#face0#Nothing relieves fatigue like a Vitality Pill and a Mind Pill.", param=BOX_CLOSEABLE)
if sm.sendAskAccept2("#face0#Won't you take them right away? I can't have you collapsing after you've returned, of all times."):
    sm.giveItem(VITALITY_PILL)
    sm.giveItem(MIND_PILL)
    sm.startQuest(parentID)
    sm.systemMessage("Open the Inventory window by pressing the I key.")
    sm.systemMessage("Drag and drop the item icon to assign it to a hotkey in the bottom right.")
sm.dispose()
