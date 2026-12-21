package com.meshpay.link

import android.os.Parcelable
import kotlinx.parcelize.Parcelize

/**
 * How a Link session ended, as reported by Link.
 *
 * For driving the UI only, never proof of payment: confirm the outcome
 * server-side.
 *
 * New statuses may be added in minor releases, so handle statuses you don't
 * know, for example with an `else` branch in a `when`. Existing statuses keep
 * their meaning and [value] across 1.x.
 */
public enum class LinkExitStatus(public val value: String) {
    /**
     * The user completed the target action — submitted a deposit or transfer,
     * finished a verify-only or connect-only flow, confirmed a withdrawal, or
     * created a fiat ramp transfer.
     */
    SUCCESS("success"),

    /**
     * Anything else, including every session end where Link reported no status.
     */
    CANCELED("canceled"),
}

/**
 * The outcome of a Link session, delivered exactly once through the Activity
 * Result API ([LinkContract]). [Exit] and [Error] are never both delivered for
 * the same session.
 */
public sealed interface LinkResult : Parcelable {
    /**
     * The session ended normally.
     *
     * Every field but [status] is `null` when Link did not send it: an older
     * Link sends none of them, and a session the SDK closed itself (Back before
     * Link loaded, a second Back within 2 s of the Back that asked Link to
     * close, [LinkHandle.close] timing out) has only [status]. The SDK can close
     * that way in the middle of a transfer, so a `null` [outcome] does not mean
     * nothing happened: check your backend or webhooks. A field of the wrong
     * type is dropped (read as `null`), never thrown.
     *
     * For driving the UI only, never proof of payment: never credit funds from
     * this result. Use Mesh webhooks.
     *
     * A plain class, not a `data class`, so a field can be added in a minor
     * release without breaking apps or libraries already built against this one.
     * Only the SDK sets the outcome fields: apps can create an [Exit] from a
     * [status] only.
     *
     * @property status the legacy `success` / `canceled` status.
     * @property outcome how the session ended, e.g. [LinkExitOutcome.SUCCEEDED].
     *   A plain string: an unknown value is passed through as is.
     * @property flow the kind of session, e.g. [LinkFlow.DEPOSIT]; `null` when
     *   Link closed before the session's options loaded.
     * @property step the last Link screen, e.g. `"preview.submittingWallet"`.
     * @property failureReason why the session failed, e.g. `"SESSION_EXPIRED"`,
     *   or `"USER_CLOSED"` on a cancel. Never set on [LinkExitOutcome.PENDING]
     *   or a success. A plain string: an unknown value is passed through as is.
     * @property transferId the session's transfer, when there is one to point at.
     *   On [LinkExitOutcome.PENDING], the transfer whose result is unknown.
     * @property verifyResult the wallet proof, on [LinkExitOutcome.VERIFIED] only,
     *   and not always.
     */
    @Parcelize
    @Suppress("LongParameterList") // One parameter per field Link sends.
    public class Exit internal constructor(
        public val status: LinkExitStatus,
        public val outcome: String?,
        public val flow: String?,
        public val step: String?,
        public val failureReason: String?,
        public val transferId: String?,
        public val verifyResult: LinkVerifyResult?,
    ) : LinkResult {
        /** An exit with only a [status], as reported before Link sent outcomes. */
        public constructor(status: LinkExitStatus) : this(status, null, null, null, null, null, null)

        override fun equals(other: Any?): Boolean =
            this === other ||
                other is Exit &&
                status == other.status &&
                outcome == other.outcome &&
                flow == other.flow &&
                step == other.step &&
                failureReason == other.failureReason &&
                transferId == other.transferId &&
                verifyResult == other.verifyResult

        override fun hashCode(): Int {
            var result = status.hashCode()
            result = 31 * result + outcome.hashCode()
            result = 31 * result + flow.hashCode()
            result = 31 * result + step.hashCode()
            result = 31 * result + failureReason.hashCode()
            result = 31 * result + transferId.hashCode()
            result = 31 * result + verifyResult.hashCode()
            return result
        }

        override fun toString(): String =
            "Exit(status=$status, outcome=$outcome, flow=$flow, step=$step, failureReason=$failureReason, " +
                "transferId=$transferId, verifyResult=$verifyResult)"
    }

    /**
     * Link could not be shown or could not continue.
     *
     * A plain class, not a `data class`, so a field can be added in a minor
     * release without breaking apps or libraries already built against this one.
     */
    @Parcelize
    public class Error(public val error: LinkError) : LinkResult {
        override fun equals(other: Any?): Boolean = this === other || other is Error && error == other.error

        override fun hashCode(): Int = error.hashCode()

        override fun toString(): String = "Error(error=$error)"
    }
}
