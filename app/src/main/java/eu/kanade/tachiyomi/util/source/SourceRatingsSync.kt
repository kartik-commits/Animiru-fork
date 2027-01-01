package eu.kanade.tachiyomi.util.source

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.floatOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import java.lang.reflect.InvocationTargetException
import java.lang.reflect.Method
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

data class RemoteContentRating(
    val average: Float,
    val total: Long,
    val userRating: Int,
) {
    fun mergeInto(existing: JsonObject): JsonObject = buildJsonObject {
        existing.forEach { (k, v) -> put(k, v) }
        put(KEY_AVERAGE, JsonPrimitive(average))
        put(KEY_TOTAL, JsonPrimitive(total))
        put(KEY_USER_RATING, JsonPrimitive(userRating))
    }

    companion object {
        const val KEY_AVERAGE = "rating_average"
        const val KEY_TOTAL = "rating_total"
        const val KEY_USER_RATING = "user_rating"
    }
}

data class RemoteEpisodeRating(
    val up: Long,
    val down: Long,
    val total: Long,
    val userRating: String,
) {
    /**
     * Computes optimistic counters when toggling [target] (`"up"` or `"down"`).
     * Selecting the active vote clears it back to `"none"`.
     */
    fun applyOptimisticVote(target: String): RemoteEpisodeRating {
        val next = when {
            target == userRating -> "none"
            target == "up" || target == "down" -> target
            else -> return this
        }
        var nextUp = up
        var nextDown = down
        var nextTotal = total
        when (userRating) {
            "up" -> {
                nextUp = (nextUp - 1).coerceAtLeast(0L)
                nextTotal = (nextTotal - 1).coerceAtLeast(0L)
            }
            "down" -> {
                nextDown = (nextDown - 1).coerceAtLeast(0L)
                nextTotal = (nextTotal - 1).coerceAtLeast(0L)
            }
        }
        when (next) {
            "up" -> {
                nextUp += 1
                nextTotal += 1
            }
            "down" -> {
                nextDown += 1
                nextTotal += 1
            }
        }
        return RemoteEpisodeRating(
            up = nextUp,
            down = nextDown,
            total = nextTotal,
            userRating = next,
        )
    }
}

/**
 * Caches reflected rating [Method] handles per source class, mirroring [SourcePlayheadSync].
 */
internal object SourceRatingsSync {

    private data class CachedMethods(
        val canRateContent: Method?,
        val fetchContentRating: Method?,
        val setContentRating: Method?,
        val fetchEpisodeRating: Method?,
        val setEpisodeRating: Method?,
    )

    private val methodCache = ConcurrentHashMap<Class<*>, CachedMethods>()

    fun supportsContentRating(source: Any, contentUrl: String): Boolean {
        val methods = methodsFor(source.javaClass)
        val guard = methods.canRateContent ?: return methods.setContentRating != null
        return methods.setContentRating != null &&
            (invokeUnwrapped(guard, source, contentUrl) as? Boolean) == true
    }

    fun fetchContentRating(source: Any, contentUrl: String): RemoteContentRating? {
        val method = methodsFor(source.javaClass).fetchContentRating ?: return null
        val raw = invokeUnwrapped(method, source, contentUrl) as? String ?: return null
        return parseContentRating(raw)
    }

    fun setContentRating(source: Any, contentUrl: String, stars: Int): RemoteContentRating? {
        val method = methodsFor(source.javaClass).setContentRating ?: return null
        val raw = invokeUnwrapped(method, source, contentUrl, stars) as? String ?: return null
        return parseContentRating(raw)
    }

    fun fetchEpisodeRating(source: Any, episodeUrl: String): RemoteEpisodeRating? {
        val method = methodsFor(source.javaClass).fetchEpisodeRating ?: return null
        val raw = invokeUnwrapped(method, source, episodeUrl) as? String ?: return null
        return parseEpisodeRating(raw)
    }

    fun setEpisodeRating(source: Any, episodeUrl: String, rating: String): Boolean {
        val method = methodsFor(source.javaClass).setEpisodeRating ?: return false
        return (invokeUnwrapped(method, source, episodeUrl, rating) as? Boolean) == true
    }

    fun formatCount(count: Long): String = when {
        count >= 1_000_000_000L -> formatCompact(count / 1_000_000_000.0, "B")
        count >= 1_000_000L -> formatCompact(count / 1_000_000.0, "M")
        count >= 1_000L -> formatCompact(count / 1_000.0, "K")
        else -> count.coerceAtLeast(0L).toString()
    }

    private fun formatCompact(value: Double, suffix: String): String {
        val formatted = String.format(Locale.US, "%.1f", value)
        return if (formatted.endsWith(".0")) {
            formatted.dropLast(2) + suffix
        } else {
            formatted + suffix
        }
    }

    internal fun parseContentRating(raw: String): RemoteContentRating? = runCatching {
        val obj = Json.parseToJsonElement(raw).jsonObject
        RemoteContentRating(
            average = obj["average"]?.jsonPrimitive?.floatOrNull ?: 0f,
            total = obj["total"]?.jsonPrimitive?.longOrNull?.coerceAtLeast(0L) ?: 0L,
            userRating = obj["userRating"]?.jsonPrimitive?.intOrNull ?: 0,
        )
    }.getOrNull()

    internal fun parseEpisodeRating(raw: String): RemoteEpisodeRating? = runCatching {
        val obj = Json.parseToJsonElement(raw).jsonObject
        val userRating = when (obj["userRating"]?.jsonPrimitive?.contentOrNull?.lowercase()) {
            "up" -> "up"
            "down" -> "down"
            else -> "none"
        }
        RemoteEpisodeRating(
            up = obj["up"]?.jsonPrimitive?.longOrNull?.coerceAtLeast(0L) ?: 0L,
            down = obj["down"]?.jsonPrimitive?.longOrNull?.coerceAtLeast(0L) ?: 0L,
            total = obj["total"]?.jsonPrimitive?.longOrNull?.coerceAtLeast(0L) ?: 0L,
            userRating = userRating,
        )
    }.getOrNull()

    private fun methodsFor(clazz: Class<*>): CachedMethods = methodCache.getOrPut(clazz) {
        CachedMethods(
            canRateContent = findMethod(clazz, "canRateContent", String::class.java),
            fetchContentRating = findMethod(clazz, "fetchContentRating", String::class.java),
            setContentRating = findMethod(
                clazz,
                "setContentRating",
                String::class.java,
                Int::class.javaPrimitiveType!!,
            ),
            fetchEpisodeRating = findMethod(clazz, "fetchEpisodeRating", String::class.java),
            setEpisodeRating = findMethod(clazz, "setEpisodeRating", String::class.java, String::class.java),
        )
    }

    private fun findMethod(clazz: Class<*>, name: String, vararg paramTypes: Class<*>): Method? =
        runCatching { clazz.getMethod(name, *paramTypes) }.getOrNull()

    private fun invokeUnwrapped(method: Method, target: Any, vararg args: Any?): Any? {
        return try {
            method.invoke(target, *args)
        } catch (e: InvocationTargetException) {
            throw e.cause ?: e
        }
    }
}
