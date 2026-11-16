# Portal script pt_undercover.
# Grieving Grotto, sneaking past the patrols: each corridor's far door leads on to the next corridor.
NEXT = {
    800022200: 800022210,
    800022210: 800022220,
    800022220: 800022230,
    800022230: 800022240,
    800022300: 800022310,
    800022310: 800022320,
}

dest = NEXT.get(sm.getFieldID())
if dest is not None:
    sm.warp(dest, 0)
sm.dispose()
