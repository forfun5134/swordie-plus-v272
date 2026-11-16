# Coloring Prism (v271.5)

Coloring Prisms recolour a cash equip (a "decoration") in the Decoration inventory. Found on
`client-v271.5/MapleStory.exe` with Frida and the fast disassembler; confirmed in game 2026-11-07 (Premium prism on a
cash weapon: prism used up, coloured icon and tooltip label, coloured weapon when worn, kept after a channel change).

| Item | Request after the prism | Colours |
|---|---|---|
| 5782000 Premium Coloring Prism | `int Decoration slot, int item, int colour 1, int colour 2` | as chosen in the window |
| 5782003 Coloring Prism Pro | as Premium (read when present) | as chosen, else random |
| 5782002 Regular Coloring Prism | `int Decoration slot, int item` | random hue |
| 5782001 Prism Color Restore | `int Decoration slot, int item` | none (the item's own) |

5782004 (Weapon Effect Prism) is a different feature and isn't handled here. The window won't open on equipped items.

## What was wrong

The server had no case for these items (`Cash item 5782000 is not implemented`), and nothing carried the colours:
the equip packet sent 0 where the client reads them, and the avatar look sent 528 zero bytes.

## The client

- **A colour** (Prism window `0x1444E1B80`): `tag << 28 | hue << 16 | b1 << 8 | b0`, hue 0-359, `b1`/`b0` the
  window's two 0-100 sliders, tag 1 for the first colour and 2 for the second (`0x11286464` = hue 296).
- **On the equip** (`GW_ItemSlotEquip` `+0x22E` / `+0x232`; "is coloured" vtable `+0x268` = `0x1407BA070`, "colours"
  `+0x270` = `0x1407B88C0`; the tooltip's ColoringPrism label depends on it at `0x140923694`). In the equip packet,
  right after the cash item option block and a long:

  ```
  long  (0)
  int   colour 1
  byte  colour 2 follows
  [int  colour 2]
  ```

- **On the avatar** (other players): AvatarLook's 0x210-byte block at `+0x249` (read raw at `0x1407A0859`) is 66
  pairs of colours indexed by body part; a cash weapon (position 111) is slot 11. The local character builds the same
  array from its equips (`0x145A5F35D`, CharacterData `+0x2B78`).

## Server

`client/character/items/ColoringPrism.java`, in three steps from `ItemHandler`:

1. read the Decoration slot, the item id and, for Premium/Pro, the two colours;
2. `ColoringPrism.use`: checks the slot holds that cash equip and sets its colours (`UseResult`, `Refusal`);
3. `ColoringPrism.sendUseResult`: takes the prism and sends the equip again.

`Equip.prismColour1/2` are saved in `items.prismcolour1/2` (migration V248). `AvatarLook.setPrismColours` holds the
equipped cash items' colours by slot, refreshed by `ColoringPrism.refreshLook` on equip, unequip and field entry.

## Checking it

- Premium prism on a cash item in Decoration > Apply: the prism is used, the icon and tooltip show the colour, and
  worn it's drawn coloured; it stays after a channel change (`SELECT prismcolour1, prismcolour2 FROM items WHERE
  itemid = ...`).
- Regular prism: random colours. Prism Color Restore: back to normal.
- Another player sees the colour when you enter their map or re-equip.
