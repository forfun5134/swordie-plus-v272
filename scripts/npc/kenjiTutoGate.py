# Honnou-ji Eastern Gate | Honnou-ji Eastern grounds
# Author: Tiger

if not sm.hasMobsInField():
    # Honnou-ji Eastern Grounds (807100002) is not in the v272 data, so the cleared gate leads nowhere
    sm.dispose()
else:
    sm.chat("You must clear the gate!") # GMS has no talk here
