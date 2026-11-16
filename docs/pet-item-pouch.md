# Pet Item Pouch checkbox (v271.5)

The pet window has an Item Pouch checkbox: pets pick up drops only while it is checked. Its message, "The Item Pouch
skill will be enabled/disabled for all pets", says it applies to every pet. Addresses are in the v271.5 client.

## Where the checkbox reads its state

The checkbox doesn't show the last answer from the server. It shows the **first summoned pet's item**:

- `0x140775e80` walks the cash inventory (`+0x8b0`) for the first summoned pet item (type 3, vtable slot `+0xb0`).
- The pet item's vtable (`0x14729d0f0`) slot `+0x430` is `0x1407bb3a0`: it returns *on* unless bit `0x2` of the
  item's `attribute` is set (`PetItem.ATTRIBUTE_PICK_UP_OFF`).
- `attribute` is the short after `remainLife` in the pet item (`PetItem.encode`; decoded at `0x1407d0170`, kept at
  `+0xa2`).
- The pet window copies it to the checkbox each time it opens (`0x1446561f9`), and the user object reloads it after
  every map change (`[+0x3ef4]` starts at -1, filled lazily at `0x1459e65c0`).

So the server must put the state on the pet items. Turning the pouch on or off sets or clears the bit on every pet item
and sends the items that changed (`PetHandler.changePickUp`). The bit is saved with the item, and a pet picks up
only when its own item has the pouch on (`handlePetDropPickUpRequest`).

## The request (`USER_CASH_PET_PICK_UP_ON_OFF_REQUEST`, 338)

Built at `0x1459c27c0`: int tick, byte state, byte report, then an int when report is 1.

| Sender | Bytes | Meaning |
|---|---|---|
| Pet window click (`0x1446542db`) | state, 0 | turn the pouch on or off |
| `0x1431f64ea` | 0, 1, last answered state (`[+0x3ef8]`) | the client reports its state; not a change |

The report used to be read as "turn it off". It now changes nothing.

## The answer (`CASH_PET_PICK_UP_ON_OFF_RESULT`, 244)

Handler `0x1459c9330`: byte state, then byte success.

- Success: chat line StringPool `0x31a3` (enabled) or `0x31a4` (disabled); the state is kept at `[+0x3ef8]` and
  `[+0x3ef4]`.
- Failure: "You cannot use a pet in this location" (`0xb33`); the box is unchecked and `[+0x3ef8]` is left as it was.

The answer is sent only for a click; a summon doesn't send it (each one printed the enabled line).

Tests: `PetPickUpTest`, `PetItemPickUpTest`, `WvsContextGoldenTest.itemPouchOnOff`.
