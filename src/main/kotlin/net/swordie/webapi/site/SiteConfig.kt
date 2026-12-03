package net.swordie.webapi.site

/** Settings of the public data the /api routes serve. */
object SiteConfig {

    /** Show which map online players are on. */
    const val SHOW_PLAYER_LOCATION: Boolean = false

    /** How long database results (rankings, totals) are cached. */
    const val CACHE_SECONDS: Int = 60
}
