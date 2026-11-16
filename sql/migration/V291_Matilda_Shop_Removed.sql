-- Matilda (9201450, Henesys): her shop came from the v265 reference server priced in quest record 59520 points, which
-- nothing in v271 awards and the client can't name, so nothing in it could be bought. She sells nothing now.
DELETE FROM shopitems WHERE shopid = 9201450 AND pointquestid = 59520;
