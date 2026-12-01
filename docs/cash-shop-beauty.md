# Cash Shop Beauty catalog

The v271.5 client needs server-supplied appearance lists to populate its native Beauty previews. The coupon icons
in Item/Cash/0515.img and the layout in UI/CashShop.img don't contain these lists. On entering the Cash Shop the
server seeds the Beauty cache, then handles individual coupon requests and periodic catalog refreshes.

Edit `resources/data/cashshop-beauty.properties` and restart the server to change the lists. A different file can be
selected with `cashShop.beautyCatalog` in `server.properties`. Each coupon needs `.male` and `.female` values:

```properties
5150040.male=30000,30020,30030
5150040.female=31000,31020,31030
5152053.male=20000,20001,20002
5152053.female=21000,21001,21002
```

Use full appearance IDs present in the server's equip data. `all` expands to one entry per applicable style, in its
base colour (or first available colour). Male/female lists follow the v271.5 client's classification at
`0x1403a6f00`; unisex styles appear in both. Explicit lists reject styles of the wrong gender. Empty values are
allowed. Shared male/female IDs must appear in the same relative order. Invalid keys,
missing gender lists, wrong appearance kinds, and nonexistent appearances reject the configuration with a startup
log on first Cash Shop entry; they aren't sent to the client.

This is a custom preview catalog, not an asserted official GMS Royal rotation or a random-roll probability table.
Prices, sale dates, world restrictions, and purchase validation still come from the existing commodity checkout.
Adding a coupon to this file doesn't put it on sale. Existing coupon-use behavior (the free style studio) is preserved.
The preview/purchase catalog uses the native protocol. Direct application is a separate custom extension below.

Double-clicking a coupon while in the Cash Shop transfers it between the locker and the character's Cash inventory.
To use it, transfer it to the character, leave the Cash Shop, and double-click it in the character's Cash inventory.
That runs the existing free style picker. Trying a style on the Beauty preview does not permanently apply it.

## Apply the preview directly (custom client extension)

After updating the server, copy **only `PatchBeautyClient.cmd`** to the computer running the client. It is self-contained;
no repository folders, JSON files, or separate PowerShell script are needed. Put it beside `MapleStory.exe`, close the
game, and run it. Press Enter to use the nearby executable, or enter its full path (quotes are accepted). The script recognizes only the exact v271.5 executable supplied during
development (SHA-256 is recorded in `resources/client-patches/beauty-apply-v272.3.json`). It refuses other builds,
keeps an original `.before-beauty-apply` backup, and checks the resulting hash. The original patch changes one byte:
at client address `0x14202fa88`, Save Avatar's look-request type changes from 1 to the custom type 3. No WZ edit or
launcher change is included. The button still has its existing Save Avatar label/icon.

1. Enter the Cash Shop and select hair/face styles in Beauty so they appear on your preview character.
2. Click **Save Avatar** beside the preview. With the patch, this is the **apply preview** action.
3. An in-game popup confirms the permanent change. Rejections show the exact appearance IDs and validation reason. You remain in the Cash Shop. Leaving and returning to the shop or game
   uses the saved appearance.

Styling remains free, as with this server's style studio: Apply doesn't charge NX or consume coupons. **Buy** still
purchases the coupon. This replaces the formerly unimplemented Save Avatar request on this client; it is a custom
server feature, not an assertion about official GMS behavior. It applies the previewed hair/face (including colours),
not the preview's equipment, skin, job, or stats. The native billion-offset flag on preview hair/face IDs is
removed before validation; inner mixed-colour data is preserved. Gender, appearance existence, and catalog membership are checked on
the server before either part changes. Zero's Beta and Angelic Buster's dress-up flag select their second appearance.
Saved Beauty Salon entries aren't overwritten. Save the old appearance in your Beauty Salon first if you want it.

The standalone `easy-setup/patch-beauty-client.ps1` also embeds its patch data and can be copied on its own.
To create a separate executable instead of replacing the client, run
`powershell -ExecutionPolicy Bypass -File .\easy-setup\patch-beauty-client.ps1 -ClientExe "PATH\MapleStory.exe"`.
To restore the original in-place executable, add `-Restore` to `PatchBeautyClient.cmd` and select the same path.
If the launcher restores the executable automatically, its distribution needs to use the patched build too.

Native in-game verification is still required after the paired update. Check hair-only, face-only, both together,
colours, reset/preview controls, and leaving/re-entering the Cash Shop. Check AB dress-up and Zero Beta separately.

Opcode 2713 opens URLs in the external browser and must never carry Beauty feedback. The server instead releases
the request lock with 2711 and displays feedback with the existing global popup packet. No additional client patch
is needed for this response correction.

The stat update is also a distinct packet shape: `0x14203b7a0` forwards straight to `0x145a6dee0`, which calls
`0x140783230`. It starts at the stat mask, unlike the normal stat-change handler at `0x145a6df70`, which consumes
three leading bytes and additional trailing fields. Sending that normal wrapper under opcode 2706 corrupts the
mask and causes client Error 38. Beauty's encoder writes only mask, face and hair.

Protocol checked against the v271.5 client executable:

| Direction | Opcode | Body |
| --- | --- | --- |
| Client | 1878 | Coupon ID, cached data type, 8-byte catalog version |
| Client | 1879 | 8-byte catalog version |
| Server | 2715 | Refresh byte, 8-byte version, record count, records |
| Server | 2716 | Coupon ID, presence byte, optional record |
| Client | 1874 | Custom type 3 followed by the preview AvatarLook (paired client patch only) |
| Server | 2706 | Direct stat delta: 8-byte mask (6), 4-byte face, 4-byte hair; no normal stat wrapper |
| Server | 2711 | Request-lock release, mode 4 (no sub-window action) |
| Server | 230 | Global in-game popup, type 1 and message string |

Cash Shop dispatch is at `0x142058150`, the full-result handler at `0x14205fa50`, the individual handler at
`0x14205f900`, and record decoding at `0x1403e1fb0`. Each record contains a data-type int, coupon ID, reserved int,
two FILETIMEs, and two gender groups. Each group contains a gender byte, reserved int, style count, and pairs of
appearance ID/reserved int. The reserved values are zero; their further semantics have not been established.

Validation covers configuration, byte layout, absent coupons, request length/session guards, and dispatch through
the default packet filter and encrypted transport. The native rendering still needs an in-game check: open Beauty,
inspect Royal Hair and Face previews, try both gender filters, buy an eligible coupon, leave, and reopen the shop.


## Retired My Outfits experiment

The custom outfit snapshot/recall feature has been removed: the native saved thumbnails did not provide the verified selection/recall interaction it needed. Save once again applies only the Beauty hair/face preview; Ctrl is not required.

Run the latest standalone patcher after updating/restarting the server. It accepts the original client, the earlier Beauty-only client, and the retired outfit-patched client. For the last one it reverses every outfit instruction and restores the exact earlier Beauty-only executable hash. The original backup is preserved.

Migration V295 is retained unchanged for databases that already applied it. Existing outfit rows are left unused; no wardrobe or equipment is deleted.
