PIERRE = 8900000
WELCOME_LINE_ITEM = 5120098
WELCOME_LINE_SECONDS = 3

field.broadcastBlowWeather(WELCOME_LINE_ITEM, "From the bottom of my heart, welcome to the tea party!", WELCOME_LINE_SECONDS, True)
sm.showFieldEffect("Map/Effect.img/rootabyss/firework") # "Welcome" effect
sm.spawnMobAppearing(PIERRE, 1000, 551, 80000000000, 1)
