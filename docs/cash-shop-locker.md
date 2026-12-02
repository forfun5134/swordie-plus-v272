# Cash Shop locker capacity

The default locker capacity is GMS's 200 entries; server owners can raise it with a setting. The same configured limit controls the visible locker list,
character-to-locker transfers, gifts, and Heroic NX/Reward Point checkout capacity checks. A stack is one entry;
its quantity does not use extra slots. Bulk checkout requests retain their separate 200-entry work limit.

`resources/server.defaults.properties` provides the default. To raise it, set it in your local `server.properties` and
restart the server, for example:

```properties
cashShop.lockerLimit=40000
```

Explicit local settings and environment overrides still take precedence. The effective capacity is clamped to
1..65,535 because the v271.5 load-locker packet reads an unsigned 16-bit entry count. The client loader at
`0x142059060` allocates records dynamically and inserts them into the locker tree. This is evidence that the
protocol can represent 40,000 items, not a claim that 40,000 is the official GMS limit.

Existing overflow remains saved: when more than the configured number of items exists, the visible-list policy
keeps boxes and newer items in view and reveals hidden items as room is made. Raising the limit exposes more of
those saved entries; it does not create, delete, or rewrite items.

Automated checks cover a 40,000-record load-locker packet, the unsigned count above 32,767, the wide packet frame,
the full/not-full boundary, and configured limits. A database-backed regression for a Reward Point purchase
above the old 200-item capacity is included; it requires an explicitly configured disposable MySQL instance and
was skipped in this environment.
Actual client loading/filtering/scrolling performance at 40,000 items still requires an in-game check.
