# Explorer Base (240090000), pt_mid: Kupo's ride up. GMS 272.3 capture Stone-Colossus-Rides (2026-11-24): Kupo asks;
# yes takes you to Kupo's Ride: The Road Up (240090800) on his car (RideVehicle 1932165, skill 80001277), whose 5-second
# time limit (Map.wz) ends at Kupo's Station. No UI lock. Who may ride (here: once Sudden Earthquake is started) and
# what Kupo says to anyone else aren't captured.
KUPO = 2210002
KUPOS_RIDE = 1932165
KUPOS_RIDE_SKILL = 80001277
SUDDEN_EARTHQUAKE = 31339

if sm.hasQuest(SUDDEN_EARTHQUAKE) or sm.hasQuestCompleted(SUDDEN_EARTHQUAKE):
    sm.setSpeakerType(8)
    sm.setParam(4)
    sm.setInnerOverrideSpeakerTemplateID(KUPO)
    if sm.sendAskYesNo("You want to go higher, don't you?"):
        sm.warpInstanceIn(240090800, 0) # Kupo's Ride: The Road Up
        sm.rideVehicle(KUPOS_RIDE, KUPOS_RIDE_SKILL)
        sm.setInstanceTime(5, 240091000)
sm.dispose()
