# Lulu Spinel: supported Heroic Maple Tour route and authoritative wages.
from net.swordie.ms.client.character import MapleTour, RewardPointWallet
from net.swordie.ms.client.character.challenger import ChallengerWorld
from net.swordie.ms.util import ResetClock
from java.time.format import DateTimeFormatter

sm.setSpeakerID(9401143)
if ChallengerWorld.isChallenger(chr):
    sm.sendSayOkay("You cannot access the MNN Broadcast Station on Challengers World.")
elif not RewardPointWallet.heroic(chr):
    sm.sendSayOkay("Maple Tour is not available in this world.")
else:
    recovered = MapleTour.claimPendingCompletions(chr)
    if recovered > 0:
        sm.sendNext("Your saved Maple Tour completion reward has been delivered.")
    choice = sm.sendNext("Welcome to Maple Tour! The Krakian Jungle studio is open to level 200 and above. "
                        "Clear all six stages within ten minutes. Two free clears are shared across your account each day.\r\n"
                        "#L0#Enter the Krakian Jungle studio.#l\r\n#L1#Check or collect my wages.#l\r\n#L2#How does payment work?#l")
    if choice == 0:
        result = str(MapleTour.enter(chr, MapleTour.FIRST_FIELD))
        messages = {
            "INELIGIBLE": "This studio requires level 200 or above. Enter from the MNN lobby; Zero must have unlocked regular world content.",
            "PAYMENT_REQUIRED": "Your two free clears are used today. Additional paid entries are not available here yet.",
            "CHARACTER_LOCKED": "Another character on your account has an active run or unpaid wages. Finish and collect with that character first.",
            "PAYOUT_REQUIRED": "Your payday has arrived. Collect your wages before starting a new filming period.",
            "RETRY": "Please collect any saved completion reward first, or finish your active run. An interrupted run reservation expires after ten minutes."
        }
        if result != "ENTERED":
            sm.sendSayOkay(messages.get(result, "You cannot enter right now."))
    elif choice == 1:
        quote = MapleTour.quotePayout(chr, ResetClock.millis())
        if quote.availableMesos() == 0:
            sm.sendSayOkay("You have no wages ready to collect. If a completion reward is pending, make room in your Etc inventory first.")
        else:
            text = "You can collect #b" + format(quote.availableMesos(), ",") + " mesos#k now."
            if quote.earlyPenalty():
                payday = ResetClock.wallTime(quote.maturesAt()).format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"))
                text += "\r\nThis is a payday advance: you receive half your accumulated wages and forfeit the other half. Full payment is available at " + payday + " " + str(ResetClock.zone()) + "."
            if sm.sendAskYesNo(text + "\r\nCollect now?"):
                result = str(MapleTour.claimPayout(chr, quote.earlyPenalty()))
                messages = {
                    "PAID": "Your wages have been paid.",
                    "NO_EARNINGS": "These wages have already been collected.",
                    "NOT_MATURE": "Full payment is not available yet.",
                    "MESO_CAP": "There is not enough room for the payment. Your wages are still saved.",
                    "RETRY": "Payment could not be confirmed. Finish any active run or collect its saved coin first; reconnect if this persists."
                }
                sm.sendSayOkay(messages.get(result, "Please try again."))
    else:
        sm.sendSayOkay("Each clear gives one Maple Tour Coin and saves wages based on your level when you finish. "
                      "Full wages are available seven reset dates after your first clear. You can take half early, forfeiting the rest. "
                      "Only the character doing the filming can continue or collect until that period is paid. "
                      "Lower-level studios and additional paid entries are not available yet.")
