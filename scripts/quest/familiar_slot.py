from net.swordie.ms.client.character.familiar import FamiliarPolicy, FamiliarProgression

if not FamiliarPolicy.officialLike(chr):
    execfile("scripts/quest/undefined.py")
else:
    sm.setSpeakerID(9133403)
    if familiar_quest_id == 64997:
        message = "I'm Roro! Register Familiar Cards and complete badges. Return after your first badge to unlock another summon slot."
    elif familiar_quest_id == 65456:
        message = "My first update needs one complete badge. Complete the update to unlock your second Familiar summon slot."
    else:
        message = "My second update needs ten complete badges and my first update. Complete it to unlock your third Familiar summon slot."
    if sm.sendAskAccept(message):
        result = FamiliarProgression.claimSlot(chr, familiar_quest_id)
        if result == FamiliarProgression.Result.SUCCESS:
            sm.sendSayOkay("Update complete! Your Familiar progress has been saved.")
        elif result == FamiliarProgression.Result.INELIGIBLE:
            sm.sendSayOkay("You haven't met this update's requirements yet.")
        else:
            sm.sendSayOkay("The update could not be saved. Please try again after reconnecting.")
    sm.dispose()
