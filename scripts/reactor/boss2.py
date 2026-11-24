# Reactor 2201004 (the Papulatus portal): the Piece of Cracked Dimension dropped on it in the Normal or Chaos
# clocktower fills the crack; the Otherworld Papulatus appears, then the Time Sphere after the portal's animation.
TIME_SPHERES = {220080200: 8500010, 220080300: 8500020}
sphere = TIME_SPHERES.get(field.getId())
if sphere is not None:
    sm.startPapulatusTimeSphere(sphere, -4, 179)
