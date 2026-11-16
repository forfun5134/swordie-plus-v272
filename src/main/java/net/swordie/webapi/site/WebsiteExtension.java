package net.swordie.webapi.site;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.ext.ServerExtension;
import net.swordie.ms.ext.ServerHooks;

/** Keeps the ranking statistics the public routes under /api/public read. */
public class WebsiteExtension implements ServerExtension, ServerHooks.Hooks {

    @Override
    public void install() {
        ServerHooks.register(this);
    }

    @Override
    public void onLogout(Char chr) {
        RankingStats.onLogout(chr);
    }
}
