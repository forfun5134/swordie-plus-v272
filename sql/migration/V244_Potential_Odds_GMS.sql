-- Potential lines follow the official cube and scroll odds again: the saved overrides that forced 3 lines and a 100%
-- prime line chance are removed, so the settings fall back to their defaults (off and 0 = each cube's own chance).
DELETE FROM server_features WHERE name IN ('always_three_potential_lines', 'prime_line_chance');
