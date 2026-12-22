package com.meshpay.link

import android.os.Parcelable
import kotlinx.parcelize.Parcelize

/**
 * Known values of [LinkResult.Exit.outcome]: how the session ended, in more
 * detail than [LinkExitStatus].
 *
 * `outcome` is a plain `String`, not an enum: Link may add values at any time,
 * and an unknown value is passed through unchanged. Compare against these
 * constants and keep an `else` branch.
 */
public object LinkExitOutcome {
    /** A deposit (or a read-only flow) succeeded. */
    public const val SUCCEEDED: String = "succeeded"

    /** A withdrawal was requested. */
    public const val WITHDRAWAL_REQUESTED: String = "withdrawal_requested"

    /** The user proved ownership of a wallet address. */
    public const val VERIFIED: String = "verified"

    /**
     * Money may have moved, but the result is not known yet. Read the transfer by
     * [LinkResult.Exit.transferId], or wait for the webhook.
     */
    public const val PENDING: String = "pending"

    /** The user closed Link. */
    public const val CANCELED: String = "canceled"

    /** An error, an expired session, a region block or an already used link. */
    public const val FAILED: String = "failed"
}

/**
 * Known values of [LinkResult.Exit.flow]: the kind of session.
 *
 * `flow` is a plain `String`, not an enum: Link may add values, and an unknown
 * value is passed through unchanged.
 */
public object LinkFlow {
    public const val DEPOSIT: String = "deposit"
    public const val WITHDRAWAL: String = "withdrawal"
    public const val VERIFY: String = "verify"
    public const val READ_ONLY: String = "read-only"
}

/**
 * Proof that the user controls a wallet address, sent with
 * [LinkExitOutcome.VERIFIED]. Not always present: a proof already on file has
 * no message or signature.
 *
 * [toString] hides the address, message and signature. Only the SDK creates
 * one, so a later release can add fields without breaking apps.
 *
 * @property address the verified wallet address.
 * @property message the message the wallet signed.
 * @property signedMessageHash the wallet's signature.
 * @property timeStamp when Link saw the proof verified, in epoch milliseconds.
 *   Not the signing time.
 * @property isVerified always `true`.
 */
@Parcelize
public class LinkVerifyResult internal constructor(
    public val address: String,
    public val message: String,
    public val signedMessageHash: String,
    public val timeStamp: Long,
    public val isVerified: Boolean,
) : Parcelable {
    override fun equals(other: Any?): Boolean =
        this === other ||
            other is LinkVerifyResult &&
            address == other.address &&
            message == other.message &&
            signedMessageHash == other.signedMessageHash &&
            timeStamp == other.timeStamp &&
            isVerified == other.isVerified

    override fun hashCode(): Int {
        var result = address.hashCode()
        result = 31 * result + message.hashCode()
        result = 31 * result + signedMessageHash.hashCode()
        result = 31 * result + timeStamp.hashCode()
        result = 31 * result + isVerified.hashCode()
        return result
    }

    override fun toString(): String =
        "LinkVerifyResult(address=<redacted>, message=<redacted>, signedMessageHash=<redacted>, " +
            "timeStamp=$timeStamp, isVerified=$isVerified)"
}

/**
 * The values of [LinkLoad.mode]. A plain `String`, but the SDK only ever
 * reports these two: any other mode Link sends reads as [NORMAL].
 */
public object LinkLoadMode {
    /** The normal Link page. */
    public const val NORMAL: String = "normal"

    /** The SDK's backup widget. */
    public const val BACKUP: String = "backup"
}

/**
 * Passed to the `onLoad` callback of [LinkContract] once Link has loaded.
 * Only the SDK creates one, so a later release can add fields without breaking
 * apps.
 *
 * @property mode [LinkLoadMode.NORMAL] or [LinkLoadMode.BACKUP], never
 *   anything else: an unknown mode, or none from an older Link, reads as
 *   [LinkLoadMode.NORMAL].
 * @property tier `1` or `2`, never anything else: an unknown tier, or none
 *   from an older Link, reads as `1`.
 */
public class LinkLoad internal constructor(
    public val mode: String,
    public val tier: Int,
) {
    override fun equals(other: Any?): Boolean =
        this === other || other is LinkLoad && mode == other.mode && tier == other.tier

    override fun hashCode(): Int = 31 * mode.hashCode() + tier

    override fun toString(): String = "LinkLoad(mode=$mode, tier=$tier)"
}
