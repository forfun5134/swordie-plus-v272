# Kupo's Station (240091000), pt_west: Kupo's ride down. GMS 272.3 capture Stone-Colossus-Rides (2026-11-24): the
# station's Kupo asks; yes takes you to Kupo's Ride: The Road Down (240090801) on his car (RideVehicle 1932165, skill
# 80001277), whose 5-second time limit (Map.wz) ends at the Explorer Base. No UI lock.
KUPO_STATION = 2210003
KUPOS_RIDE = 1932165
KUPOS_RIDE_SKILL = 80001277

sm.setSpeakerType(8)
sm.setParam(4)
sm.setInnerOverrideSpeakerTemplateID(KUPO_STATION)
if sm.sendAskYesNo("You want to go back down?"):
    sm.warpInstanceIn(240090801, 0) # Kupo's Ride: The Road Down
    sm.rideVehicle(KUPOS_RIDE, KUPOS_RIDE_SKILL)
    sm.setInstanceTime(5, 240090000)
sm.dispose()
