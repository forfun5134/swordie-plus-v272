# Black Wyvern mount coupons 2431352 and 2431353 both name "consume_2431352" as their script in Item.wz, so this file
# runs for both. Neither names a ridingSkillID, so the mount comes from resources/mountsFromItem.txt.
MOUNT = "Black Wyvern"
execfile("scripts/item/_mount_coupon.py")
