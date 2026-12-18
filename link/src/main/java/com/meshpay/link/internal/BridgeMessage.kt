package com.meshpay.link.internal

import com.meshpay.link.LinkExitStatus
import com.meshpay.link.LinkLoad
import com.meshpay.link.LinkLoadMode
import com.meshpay.link.LinkResult
import com.meshpay.link.LinkVerifyResult
import org.json.JSONException
import org.json.JSONObject

/**
 * Messages from Link that the SDK acts on. Link also posts `transferFinished`,
 * `withdrawalRequested` and `brokerageAccountAccessToken`; they are dropped,
 * because their payloads carry user data and broker credentials.
 */
internal sealed interface LinkMessage {
    data class Close(val exit: LinkResult.Exit) : LinkMessage

    data class Loaded(val load: LinkLoad) : LinkMessage
}

/**
 * Parse a bridge payload from Link. Anything that is not a known message —
 * invalid JSON, a non-object, a missing `type` — yields `null` and never throws.
 */
internal fun parseLinkMessage(data: String?): LinkMessage? {
    if (data.isNullOrBlank()) return null
    val message =
        try {
            JSONObject(data)
        } catch (_: JSONException) {
            return null
        }
    return when (message.optString("type")) {
        "close" -> LinkMessage.Close(parseExit(message.optJSONObject("payload")))
        "loaded" -> LinkMessage.Loaded(parseLoad(message.optJSONObject("payload")))
        else -> null
    }
}

/**
 * The `close` payload. Older Link builds post `close` with no payload, or with
 * `status` only, so every other field is optional. Only an explicit `success`
 * counts, so `success` is never reported unless Link says so. A field that is
 * missing, empty or of the wrong type is read as `null`.
 */
private fun parseExit(payload: JSONObject?): LinkResult.Exit {
    val status = if (payload?.opt("status") == "success") LinkExitStatus.SUCCESS else LinkExitStatus.CANCELED
    if (payload == null) return LinkResult.Exit(status)
    return LinkResult.Exit(
        status,
        payload.nonEmptyString("outcome"),
        payload.nonEmptyString("flow"),
        // Only Link's `step`: `page` is not copied over, as in the other SDKs.
        payload.nonEmptyString("step"),
        payload.nonEmptyString("failureReason"),
        payload.nonEmptyString("transferId"),
        parseVerifyResult(payload.optJSONObject("verifyResult")),
    )
}

/** Kept only when all five fields are present, non-empty and well typed; otherwise dropped whole. */
private fun parseVerifyResult(json: JSONObject?): LinkVerifyResult? {
    if (json == null || json.opt("isVerified") != true) return null
    val (address, message, signedMessageHash) =
        listOf("address", "message", "signedMessageHash").map { json.nonEmptyString(it) ?: return null }
    val timeStamp = (json.opt("timeStamp") as? Number)?.toEpochMillis() ?: return null
    return LinkVerifyResult(address, message, signedMessageHash, timeStamp, true)
}

/** Whole milliseconds; `null` for a non-finite number. */
private fun Number.toEpochMillis(): Long? =
    when (this) {
        is Int, is Long -> toLong()
        else -> toDouble().takeIf { it.isFinite() }?.toLong()
    }

/**
 * The `loaded` payload. Older Link builds send none, which reads as
 * normal / tier 1, like the other SDKs: any mode but `backup` is normal, any
 * tier but 2 is 1.
 */
private fun parseLoad(payload: JSONObject?): LinkLoad {
    val mode = if (payload?.opt("mode") == LinkLoadMode.BACKUP) LinkLoadMode.BACKUP else LinkLoadMode.NORMAL
    // By value, not boxed type: JSON `2.0` or `2e0` parses as a Double. A string is never a tier.
    val tier = if ((payload?.opt("tier") as? Number)?.toDouble() == TIER_2.toDouble()) TIER_2 else 1
    return LinkLoad(mode, tier)
}

private const val TIER_2 = 2

/** The value at [key] if it is a non-empty string. Unlike `optString`, never coerces a number or `null`. */
private fun JSONObject.nonEmptyString(key: String): String? = (opt(key) as? String)?.takeIf { it.isNotEmpty() }

/**
 * Run at document start in the main frame: announces the host to Link before any
 * of its code runs. `isLegacySdk()` and Link's analytics read these globals.
 */
internal fun buildDocumentStartScript(version: String): String =
    "window.meshSdkPlatform = ${JSONObject.quote(SDK_PLATFORM)};" +
        "window.meshSdkVersion = ${JSONObject.quote(version)};" +
        "true;"

/**
 * The `meshSDKSpecs` handshake, sent after Link reports `loaded`. No `origin`:
 * the native transport does not need one.
 */
internal fun buildSdkSpecsScript(version: String): String =
    buildPostMessageScript(
        JSONObject()
            .put("type", "meshSDKSpecs")
            .put("payload", JSONObject().put("platform", SDK_PLATFORM).put("version", version)),
    )

/** Asks Link to close gracefully, so it can report the session status. */
internal fun buildCloseRequestedScript(): String = buildPostMessageScript(JSONObject().put("type", "closeRequested"))

/**
 * In a top-level WebView `window.parent === window`, so a message posted to the
 * page itself passes Link's "came from the host" check. Values are always
 * JSON-encoded by [JSONObject], never concatenated into the script.
 */
private fun buildPostMessageScript(message: JSONObject): String = "window.postMessage($message, '*');true;"
