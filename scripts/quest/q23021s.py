# 23021 After School Special Training - start
execfile("scripts/quest/_edelstein_resistance.py")
SECRET_PLAZA = 310010000

line(FERDI, "#face0#Hello, #h0#. You've already reached Level 30, I see. You must be diligently studying and working hard to gain experience. I'm proud of you.", True)
line(FERDI, "#face0#We are planning to hold a, erm...#bspecial after-school 'study session'#k for those who have reached Level 30. If you're not too busy, I'd like to invite you...")
if confirm(FERDI, FERDI_NPC, "#face0#Wonderful! The lesson will be taught by your homeroom teacher. If you're prepared, I can send you to the classroom right away.\r\n\r\n#b#e(* If you accept, you will move to the Secret Plaza.)"):
    line(FERDI, "#face0#I think you will find this class both challenging and invigorating.", True)
    begin(parentID)
    if sm.hasQuest(parentID):
        sm.warp(SECRET_PLAZA)
sm.dispose()
