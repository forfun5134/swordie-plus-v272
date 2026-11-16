# Oort : Oort Cloud (867172004) - the hub of Sia's story; the first visit after Sirius rescues her gives the 1st job
SIA_ASTELLE_BEGINNER = 18000
FIRST_JOB = 18200

if sm.getChr().getJob() == SIA_ASTELLE_BEGINNER:
    sm.jobAdvance(FIRST_JOB)
sm.dispose()
