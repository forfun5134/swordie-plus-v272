-- Friendship and Couple Rings bought in the Cash Shop: one row per pair, with the item id (serial) of each
-- character's ring. unlinked_by is the character who unlinked the pair while the other was offline (0 = linked).
-- A deleted character takes its pairs with it; the partner keeps a plain ring. See FriendshipRingService.
-- Contributed by sn00py (from the Discord).
CREATE TABLE IF NOT EXISTS linked_rings (
    id BIGINT NOT NULL AUTO_INCREMENT,
    ring_kind TINYINT NOT NULL,
    world_id INT NOT NULL,
    item_id INT NOT NULL,
    char_a INT NOT NULL,
    ring_a BIGINT NOT NULL,
    char_b INT NOT NULL,
    ring_b BIGINT NOT NULL,
    unlinked_by INT NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    UNIQUE KEY linked_rings_ring_a (ring_a),
    UNIQUE KEY linked_rings_ring_b (ring_b),
    KEY linked_rings_char_a (char_a),
    KEY linked_rings_char_b (char_b),
    CONSTRAINT linked_rings_ibfk_1 FOREIGN KEY (char_a) REFERENCES characters (id) ON DELETE CASCADE,
    CONSTRAINT linked_rings_ibfk_2 FOREIGN KEY (char_b) REFERENCES characters (id) ON DELETE CASCADE
);
