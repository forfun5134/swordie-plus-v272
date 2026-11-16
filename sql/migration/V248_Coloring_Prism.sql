-- Coloring Prism colours on cash equips (ColoringPrism, docs/coloring-prism.md): the two colours the client packs as
-- tag << 28 | hue << 16 | slider << 8 | slider; 0 and 0 = the item's own colours.
ALTER TABLE items
    ADD COLUMN prismcolour1 int NOT NULL DEFAULT 0,
    ADD COLUMN prismcolour2 int NOT NULL DEFAULT 0;
