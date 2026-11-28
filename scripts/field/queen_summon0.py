# Root Abyss | Queen's Castle (Boss Map)
from net.swordie.ms.enums import WeatherEffNoticeType

CHAOS_FIELD = 105200710
WAKE_LINE_ITEM = 5120025
WAKE_LINE_SECONDS = 5

if field.getId() == CHAOS_FIELD:
    field.broadcastBlowWeather(WAKE_LINE_ITEM, "Attempt to wake the Crimson Queen.", WAKE_LINE_SECONDS, True)
else:
    sm.showWeatherNotice("Attempt to wake the Crimson Queen.", WeatherEffNoticeType.SnowySnowAndSprinkledFlowerAndSoapBubbles, 10000)
