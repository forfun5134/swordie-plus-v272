# 69522 [Quanah] The Mapae's Memory
BOX_FLIP = 57
BOX = 37
ALTHEA = 9201880

sm.setSpeakerType(3)
sm.setParam(BOX_FLIP)
sm.setColor(1)
sm.sendNext("This is really useful. I should go back to the Proving Fields and try it out.")
sm.setParam(BOX)
sm.setInnerOverrideSpeakerTemplateID(ALTHEA)
sm.sendSay("#face0#Actually, there's one more thing I wanted to show you.")
sm.sendSay("#face0#I told you the training methods here are a bit different than what you're used to, right?")
sm.sendSay("#face0#Part of that is linked to the mapae. They're not just badges--they can make a record of your training.")
sm.sendSay("#face0#See that gauge at the bottom right?")
sm.sendSay("#face0#That's shows your #bInspector Level#k. It's how we measure progress here.")
sm.sendSay("#face0#As you keep training and levelling up, you'll get #bSkill Coupons#k every 5 levels.")
sm.sendSay("#face0#Press that Obtain Skills button, and you'll be able to select a Dimensional skill from a few choices.")
sm.setParam(BOX_FLIP)
sm.sendSay("Are those like the equipment skills Libae was talking about?")
sm.setParam(BOX)
sm.setInnerOverrideSpeakerTemplateID(ALTHEA)
sm.sendSay("#face0#Not quite. The equipment skills are Quanah's power, imbued in equipment so we can handle it. But Dimensional skills are from your own potential--the technology just intensifies it and draws it out.")
sm.sendSay("#face0#Since you're still new here, there's a limit to how much of this power you'll be able to handle. I think you should start with five skills.")
sm.sendSay("#face0#Check out the Dimensional Skills UI to pick your skills, and discover a new kind of power.")
sm.completeQuestNoCheck(parentID)
sm.dispose()
