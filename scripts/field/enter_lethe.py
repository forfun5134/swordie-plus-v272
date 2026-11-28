# Lethe's Mansion (301080000-301080002), on entering: the Bedroom shows the Lethe of the character's gender.
execfile("scripts/quest/_lethe_story.py")

BEDROOM = 301080000

if sm.getFieldID() == BEDROOM:
    show_gender_object()
