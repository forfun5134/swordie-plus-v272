# Operation Ultima (window 1794, button 2008 "Enter Ultimapolis" / Story): Aliene's prompt, as GMS shows it
# (2026-11-26 reference: "Hear me out first. (* You must advance the [Operation Ultima] Hard-Fought Intel quest
# through the Quest Notifier first.)"). Chapter 1 itself is not scripted yet.
Aliene = 9064009

sm.setSpeakerType(3)
sm.setInnerOverrideSpeakerTemplateID(Aliene)
sm.sendNext("Hear me out first.")
sm.sendSayOkay("#r(* You must advance the #b[Operation Ultima] Hard-Fought Intel#k quest through the "
               "#bQuest Notifier#k first.)#k")
