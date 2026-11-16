-- the v272 equip record's jewel block (JewelOptions): hex of its 21 bytes, empty for none
alter table items add column jeweloptions varchar(42) not null default '';
