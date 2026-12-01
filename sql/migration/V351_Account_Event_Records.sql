-- Account-wide event records (GMS v272 Operation Ultima and later events): one quest-ex record per account and
-- record id, as the "k=v;k=v" text the client reads. GMS shares these with every character of the account; the server
-- copies them into the character's quest-ex records at login (AccountRecords; Specter Blast keeps its run record 600557 here).
CREATE TABLE IF NOT EXISTS account_event_record (
    accountid INT NOT NULL,
    recordid INT NOT NULL,
    value VARCHAR(2048) NOT NULL DEFAULT '',
    PRIMARY KEY (accountid, recordid)
);
