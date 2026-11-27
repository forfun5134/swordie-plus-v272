# 59741 [Stellar Detectives] A Conspiracy, Continued. Quest.wz names no start script: the client accepts it from the
# quest notifier, then the ending plays (enter_867111039), which completes it. The client's own complete request is
# ignored until then (StellarHold), and a login with 59741 still in progress outside the ending's map runs this again.
execfile("scripts/quest/_stellar.py")

startScene(867111039)
sm.dispose()
