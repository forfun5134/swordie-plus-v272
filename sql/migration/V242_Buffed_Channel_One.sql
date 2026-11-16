-- Buffed channels: only channel 2 (they now count up from buffed_first; V127 had made every channel buffed on weekends)
update server_rates set value = 1 where name = 'buffed_channels';
insert into server_rates (name, value) values ('buffed_first', 2) on duplicate key update value = 2;
