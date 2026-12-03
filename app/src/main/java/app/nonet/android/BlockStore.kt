package app.nonet.android

import android.content.Context

/** Persists the set of package names whose internet is blocked. */
object BlockStore {
    private const val PREFS = "blocked_apps"
    private const val KEY = "packages"

    fun get(ctx: Context): Set<String> =
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getStringSet(KEY, emptySet())?.toSet() ?: emptySet()

    fun set(ctx: Context, pkg: String, blocked: Boolean) {
        val next = get(ctx).toMutableSet()
        if (blocked) next.add(pkg) else next.remove(pkg)
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putStringSet(KEY, next).apply()
    }
}
