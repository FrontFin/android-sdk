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
 * Known values of [LinkResult.Exit.failureReason].
 *
 * [USER_CLOSED] comes with [LinkExitOutcome.CANCELED]. The others come with
 * [LinkExitOutcome.FAILED]; a failure Link has no code for has no
 * `failureReason`. Never sent on [LinkExitOutcome.PENDING] or a success.
 *
 * `failureReason` is a plain `String`: the set grows over time, and an unknown
 * code is passed through unchanged. A constant's name is its code with `.`
 * replaced by `_`, e.g. [RAMP_KYC_REQUIRED] is `"RAMP.KYC_REQUIRED"`.
 */
public object LinkFailureReason {
    public const val USER_CLOSED: String = "USER_CLOSED"
    public const val ABORTED: String = "ABORTED"
    public const val ADDRESS_ALLOWLIST_PENDING: String = "ADDRESS_ALLOWLIST_PENDING"
    public const val ADDRESS_NOT_ALLOWLISTED: String = "ADDRESS_NOT_ALLOWLISTED"
    public const val ALREADY_EXISTS: String = "ALREADY_EXISTS"
    public const val ASSET_ACCOUNT_NOT_FOUND: String = "ASSET_ACCOUNT_NOT_FOUND"
    public const val BALANCE_BELOW_MINIMUM: String = "BALANCE_BELOW_MINIMUM"
    public const val BATCH_RECEIPT_MISSING: String = "BATCH_RECEIPT_MISSING"
    public const val BITCOIN_ACCOUNT_MISMATCH: String = "BITCOIN_ACCOUNT_MISMATCH"
    public const val BITCOIN_CONVERSION_UNSUPPORTED: String = "BITCOIN_CONVERSION_UNSUPPORTED"
    public const val BITCOIN_SENDER_ADDRESS_UNSUPPORTED: String = "BITCOIN_SENDER_ADDRESS_UNSUPPORTED"
    public const val BITCOIN_SENDER_TAPROOT_UNSUPPORTED: String = "BITCOIN_SENDER_TAPROOT_UNSUPPORTED"
    public const val BITCOIN_SESSION_ADDRESS_MISSING: String = "BITCOIN_SESSION_ADDRESS_MISSING"
    public const val BITCOIN_WALLET_PROVIDER_MISSING: String = "BITCOIN_WALLET_PROVIDER_MISSING"
    public const val BROADCAST_FAILED: String = "BROADCAST_FAILED"
    public const val CANCELLED: String = "CANCELLED"
    public const val CAPTCHA_INIT_FAILED: String = "CAPTCHA_INIT_FAILED"
    public const val CAPTCHA_LOAD_FAILED: String = "CAPTCHA_LOAD_FAILED"
    public const val CARDHOLDER_VERIFICATION_REJECTED: String = "CARDHOLDER_VERIFICATION_REJECTED"
    public const val CARDHOLDER_VERIFICATION_REQUIRED: String = "CARDHOLDER_VERIFICATION_REQUIRED"
    public const val CONNECTION_ERROR_CODE_AUTHORIZATION_CODE_INVALID: String =
        "CONNECTION_ERROR_CODE_AUTHORIZATION_CODE_INVALID"
    public const val CONNECTION_ERROR_CODE_AUTH_SCHEME_NOT_SUPPORTED: String =
        "CONNECTION_ERROR_CODE_AUTH_SCHEME_NOT_SUPPORTED"
    public const val CONNECTION_ERROR_CODE_CREDENTIALS_INVALID: String = "CONNECTION_ERROR_CODE_CREDENTIALS_INVALID"
    public const val CONNECTION_ERROR_CODE_CSRF_STATE_MISMATCH: String = "CONNECTION_ERROR_CODE_CSRF_STATE_MISMATCH"
    public const val CONNECTION_ERROR_CODE_FACE_VERIFICATION_FAILED: String =
        "CONNECTION_ERROR_CODE_FACE_VERIFICATION_FAILED"
    public const val CONNECTION_ERROR_CODE_FLOW_EXPIRED: String = "CONNECTION_ERROR_CODE_FLOW_EXPIRED"
    public const val CONNECTION_ERROR_CODE_FLOW_NOT_FOUND: String = "CONNECTION_ERROR_CODE_FLOW_NOT_FOUND"
    public const val CONNECTION_ERROR_CODE_MFA_CODE_EXPIRED: String = "CONNECTION_ERROR_CODE_MFA_CODE_EXPIRED"
    public const val CONNECTION_ERROR_CODE_MFA_CODE_INVALID: String = "CONNECTION_ERROR_CODE_MFA_CODE_INVALID"
    public const val CONNECTION_ERROR_CODE_MFA_RATE_LIMITED: String = "CONNECTION_ERROR_CODE_MFA_RATE_LIMITED"
    public const val CONNECTION_ERROR_CODE_PASSKEY_REQUIRED: String = "CONNECTION_ERROR_CODE_PASSKEY_REQUIRED"
    public const val CONNECTION_ERROR_CODE_PROVIDER_REJECTED: String = "CONNECTION_ERROR_CODE_PROVIDER_REJECTED"
    public const val CONNECTION_ERROR_CODE_PROVIDER_UNAVAILABLE: String = "CONNECTION_ERROR_CODE_PROVIDER_UNAVAILABLE"
    public const val CONNECTION_ERROR_CODE_WALLET_ACCOUNTS_DUPLICATE_NETWORK: String =
        "CONNECTION_ERROR_CODE_WALLET_ACCOUNTS_DUPLICATE_NETWORK"
    public const val CONNECTION_ERROR_CODE_WALLET_TOO_MANY_ACCOUNTS: String =
        "CONNECTION_ERROR_CODE_WALLET_TOO_MANY_ACCOUNTS"
    public const val CONVERSION_AMOUNT_ABOVE_ROUTE_MAXIMUM: String = "CONVERSION_AMOUNT_ABOVE_ROUTE_MAXIMUM"
    public const val CONVERSION_AMOUNT_BELOW_ROUTE_MINIMUM: String = "CONVERSION_AMOUNT_BELOW_ROUTE_MINIMUM"
    public const val CONVERSION_FAILED: String = "CONVERSION_FAILED"
    public const val CONVERSION_INSUFFICIENT_LIQUIDITY: String = "CONVERSION_INSUFFICIENT_LIQUIDITY"
    public const val CONVERSION_NO_ROUTE_FOUND: String = "CONVERSION_NO_ROUTE_FOUND"
    public const val CREDENTIALS_INVALID: String = "CREDENTIALS_INVALID"
    public const val DAPP_CHILD_CANCELED: String = "DAPP_CHILD_CANCELED"
    public const val DEADLINE_EXCEEDED: String = "DEADLINE_EXCEEDED"
    public const val DESTINATION_ADDRESS_PENDING: String = "DESTINATION_ADDRESS_PENDING"
    public const val EXCEEDS_APP_LIMIT: String = "EXCEEDS_APP_LIMIT"
    public const val EXCHANGE_NO_CONNECTION_RETURNED: String = "EXCHANGE_NO_CONNECTION_RETURNED"
    public const val EXCHANGE_UNAVAILABLE: String = "EXCHANGE_UNAVAILABLE"
    public const val EXECUTE_NO_CONNECTION_ID: String = "EXECUTE_NO_CONNECTION_ID"
    public const val EXTENSION_NOT_DETECTED: String = "EXTENSION_NOT_DETECTED"
    public const val FAILED_PRECONDITION: String = "FAILED_PRECONDITION"
    public const val FIAT_REQUIREMENTS_STALLED: String = "FIAT_REQUIREMENTS_STALLED"
    public const val FIAT_UNSUPPORTED_ACTION: String = "FIAT_UNSUPPORTED_ACTION"
    public const val FLOW_EXPIRED: String = "FLOW_EXPIRED"
    public const val FUNDING_BOUGHT_NOT_DELIVERED: String = "FUNDING_BOUGHT_NOT_DELIVERED"
    public const val FUNDING_FAILED: String = "FUNDING_FAILED"
    public const val FUNDING_PLAN_INVALID: String = "FUNDING_PLAN_INVALID"
    public const val GAS_SPONSORSHIP_AMOUNT_TOO_LOW: String = "GAS_SPONSORSHIP_AMOUNT_TOO_LOW"
    public const val GAS_SPONSORSHIP_REFUSED: String = "GAS_SPONSORSHIP_REFUSED"
    public const val HOSTED_WIDGET_NO_REDIRECT: String = "HOSTED_WIDGET_NO_REDIRECT"
    public const val IDENTITY_EMAIL_ALREADY_EXISTS: String = "IDENTITY_EMAIL_ALREADY_EXISTS"
    public const val INSUFFICIENT_BALANCE: String = "INSUFFICIENT_BALANCE"
    public const val INSUFFICIENT_FEE_BALANCE: String = "INSUFFICIENT_FEE_BALANCE"
    public const val INTERNAL: String = "INTERNAL"
    public const val INVALID_ARGUMENT: String = "INVALID_ARGUMENT"
    public const val KYC_REQUIRED: String = "KYC_REQUIRED"
    public const val MESH_ACCOUNT_DELETION_UNAVAILABLE: String = "MESH_ACCOUNT_DELETION_UNAVAILABLE"
    public const val MESH_ACCOUNT_SIGN_IN_NOT_ALLOWED: String = "MESH_ACCOUNT_SIGN_IN_NOT_ALLOWED"
    public const val MFA_CODE_INVALID: String = "MFA_CODE_INVALID"
    public const val NETWORK_ERROR: String = "NETWORK_ERROR"
    public const val NOT_FOUND: String = "NOT_FOUND"
    public const val NO_ELIGIBLE_BALANCE: String = "NO_ELIGIBLE_BALANCE"
    public const val NO_ONRAMP_DESTINATION: String = "NO_ONRAMP_DESTINATION"
    public const val OAUTH_ACCESS_DENIED: String = "OAUTH_ACCESS_DENIED"
    public const val OAUTH_AUTHORIZATION_ABANDONED: String = "OAUTH_AUTHORIZATION_ABANDONED"
    public const val ONRAMP_AMOUNT_ABOVE_MAXIMUM: String = "ONRAMP_AMOUNT_ABOVE_MAXIMUM"
    public const val ONRAMP_AMOUNT_BELOW_MINIMUM: String = "ONRAMP_AMOUNT_BELOW_MINIMUM"
    public const val ONRAMP_AMOUNT_NO_PAYMENT_RAIL: String = "ONRAMP_AMOUNT_NO_PAYMENT_RAIL"
    public const val ONRAMP_FIAT_NOT_SUPPORTED: String = "ONRAMP_FIAT_NOT_SUPPORTED"
    public const val ONRAMP_ORDER_FAILED: String = "ONRAMP_ORDER_FAILED"
    public const val ONRAMP_PAIR_UNAVAILABLE: String = "ONRAMP_PAIR_UNAVAILABLE"
    public const val OTP_EXPIRED: String = "OTP_EXPIRED"
    public const val OTP_INVALID: String = "OTP_INVALID"
    public const val OTP_MAX_ATTEMPTS_EXCEEDED: String = "OTP_MAX_ATTEMPTS_EXCEEDED"
    public const val OUTCOME_UNCONFIRMED: String = "OUTCOME_UNCONFIRMED"
    public const val PASSKEY_NOT_SUPPORTED: String = "PASSKEY_NOT_SUPPORTED"
    public const val PASSKEY_REQUIRED: String = "PASSKEY_REQUIRED"
    public const val PAYER_DETAIL_REQUIRED: String = "PAYER_DETAIL_REQUIRED"
    public const val PAYMENT_FAILED: String = "PAYMENT_FAILED"
    public const val PAYMENT_LATE: String = "PAYMENT_LATE"
    public const val PAYMENT_NOT_ATTRIBUTED: String = "PAYMENT_NOT_ATTRIBUTED"
    public const val PAYMENT_OVERPAID: String = "PAYMENT_OVERPAID"
    public const val PAYMENT_REJECTED: String = "PAYMENT_REJECTED"
    public const val PAYMENT_UNDERPAID: String = "PAYMENT_UNDERPAID"
    public const val PERMISSION_DENIED: String = "PERMISSION_DENIED"
    public const val QUOTE_EXPIRED: String = "QUOTE_EXPIRED"
    public const val QUOTE_NO_PSBT: String = "QUOTE_NO_PSBT"
    public const val QUOTE_NO_TRANSACTION_INSTRUCTIONS: String = "QUOTE_NO_TRANSACTION_INSTRUCTIONS"
    public const val QUOTE_PSBT_UNREADABLE: String = "QUOTE_PSBT_UNREADABLE"
    public const val RAMP_ALFREDPAY_UNCLASSIFIED_ERROR: String = "RAMP.ALFREDPAY_UNCLASSIFIED_ERROR"
    public const val RAMP_AMOUNT_INVALID: String = "RAMP.AMOUNT_INVALID"
    public const val RAMP_CORRIDOR_UNSUPPORTED: String = "RAMP.CORRIDOR_UNSUPPORTED"
    public const val RAMP_DEVICE_INFO_REQUIRED: String = "RAMP.DEVICE_INFO_REQUIRED"
    public const val RAMP_EMAIL_VERIFICATION_FAILED: String = "RAMP.EMAIL_VERIFICATION_FAILED"
    public const val RAMP_FIAT_ACCOUNT_EXISTS: String = "RAMP.FIAT_ACCOUNT_EXISTS"
    public const val RAMP_FIAT_ACCOUNT_INVALID: String = "RAMP.FIAT_ACCOUNT_INVALID"
    public const val RAMP_IDENTITY_INCOMPLETE: String = "RAMP.IDENTITY_INCOMPLETE"
    public const val RAMP_INSUFFICIENT_BALANCE: String = "RAMP.INSUFFICIENT_BALANCE"
    public const val RAMP_KYC_ENHANCED_REQUIRED: String = "RAMP.KYC_ENHANCED_REQUIRED"
    public const val RAMP_KYC_PENDING: String = "RAMP.KYC_PENDING"
    public const val RAMP_KYC_REQUIRED: String = "RAMP.KYC_REQUIRED"
    public const val RAMP_LIMIT_EXCEEDED: String = "RAMP.LIMIT_EXCEEDED"
    public const val RAMP_PAYMENT_METHOD_UNSUPPORTED: String = "RAMP.PAYMENT_METHOD_UNSUPPORTED"
    public const val RAMP_PAYOUT_BENEFICIARY_REQUIRED: String = "RAMP.PAYOUT_BENEFICIARY_REQUIRED"
    public const val RAMP_PROVIDER_UNCLASSIFIED_ERROR: String = "RAMP.PROVIDER_UNCLASSIFIED_ERROR"
    public const val RAMP_QUOTE_INVALID: String = "RAMP.QUOTE_INVALID"
    public const val RAMP_TRANSACTION_NOT_FOUND: String = "RAMP.TRANSACTION_NOT_FOUND"
    public const val RAMP_TRANSFI_UNCLASSIFIED_ERROR: String = "RAMP.TRANSFI_UNCLASSIFIED_ERROR"
    public const val RAMP_USER_BLOCKED: String = "RAMP.USER_BLOCKED"
    public const val RAMP_USER_INELIGIBLE: String = "RAMP.USER_INELIGIBLE"
    public const val RAMP_USER_UNDER_REVIEW: String = "RAMP.USER_UNDER_REVIEW"
    public const val RAMP_VENDOR_UNAUTHORIZED: String = "RAMP.VENDOR_UNAUTHORIZED"
    public const val RAMP_VENDOR_UNAVAILABLE: String = "RAMP.VENDOR_UNAVAILABLE"
    public const val RAMP_VENDOR_USER_CONFLICT: String = "RAMP.VENDOR_USER_CONFLICT"
    public const val RAMP_VENDOR_USER_NOT_FOUND: String = "RAMP.VENDOR_USER_NOT_FOUND"
    public const val RAMP_VENDOR_USER_REJECTED: String = "RAMP.VENDOR_USER_REJECTED"
    public const val RAMP_VENDOR_VALIDATION_FAILED: String = "RAMP.VENDOR_VALIDATION_FAILED"
    public const val RAMP_WALLET_ADDRESS_INVALID: String = "RAMP.WALLET_ADDRESS_INVALID"
    public const val RATE_LIMIT_EXCEEDED: String = "RATE_LIMIT_EXCEEDED"
    public const val RECENT_SIGN_IN_REQUIRED: String = "RECENT_SIGN_IN_REQUIRED"
    public const val RECONNECT_REQUIRED: String = "RECONNECT_REQUIRED"
    public const val REGION_BLOCKED: String = "REGION_BLOCKED"
    public const val RESOURCE_EXHAUSTED: String = "RESOURCE_EXHAUSTED"
    public const val SCREENING_BLOCKED: String = "SCREENING_BLOCKED"
    public const val SCREENING_UNAVAILABLE: String = "SCREENING_UNAVAILABLE"
    public const val SELF_TRANSFER_NOT_ALLOWED: String = "SELF_TRANSFER_NOT_ALLOWED"
    public const val SENDER_ADDRESS_NOT_VERIFIED: String = "SENDER_ADDRESS_NOT_VERIFIED"
    public const val SEND_ACCESS_DISABLED: String = "SEND_ACCESS_DISABLED"
    public const val SESSION_CLIENT_ID_MISMATCH: String = "SESSION_CLIENT_ID_MISMATCH"
    public const val SESSION_EXPIRED: String = "SESSION_EXPIRED"
    public const val SESSION_HAS_NO_DESTINATIONS: String = "SESSION_HAS_NO_DESTINATIONS"
    public const val SESSION_SUB_CLIENT_ID_MISMATCH: String = "SESSION_SUB_CLIENT_ID_MISMATCH"
    public const val SOLANA_TRANSACTION_TOO_LARGE: String = "SOLANA_TRANSACTION_TOO_LARGE"
    public const val SUBSCRIPTION_AMBIGUOUS_DESTINATION: String = "SUBSCRIPTION.AMBIGUOUS_DESTINATION"
    public const val SUBSCRIPTION_CONTEXT_UNAVAILABLE: String = "SUBSCRIPTION.CONTEXT_UNAVAILABLE"
    public const val SUBSCRIPTION_INSUFFICIENT_SOL_BALANCE: String = "SUBSCRIPTION.INSUFFICIENT_SOL_BALANCE"
    public const val SUBSCRIPTION_MISSING_TOKEN_ACCOUNT: String = "SUBSCRIPTION.MISSING_TOKEN_ACCOUNT"
    public const val SUBSCRIPTION_NOT_ENABLED: String = "SUBSCRIPTION.NOT_ENABLED"
    public const val SUBSCRIPTION_NO_ELIGIBLE_DESTINATION: String = "SUBSCRIPTION.NO_ELIGIBLE_DESTINATION"
    public const val SUBSCRIPTION_UNSUPPORTED_CHARGE_MODE: String = "SUBSCRIPTION.UNSUPPORTED_CHARGE_MODE"
    public const val SUBSCRIPTION_UNSUPPORTED_FIAT_CURRENCY: String = "SUBSCRIPTION.UNSUPPORTED_FIAT_CURRENCY"
    public const val SUBSCRIPTION_UNSUPPORTED_PERIOD: String = "SUBSCRIPTION.UNSUPPORTED_PERIOD"
    public const val TRANSACTION_REVERTED: String = "TRANSACTION_REVERTED"
    public const val TRANSFER_AMOUNT_ABOVE_MAXIMUM: String = "TRANSFER_AMOUNT_ABOVE_MAXIMUM"
    public const val TRANSFER_STATUS_CANCELLED: String = "TRANSFER_STATUS_CANCELLED"
    public const val TRANSFER_STATUS_EXPIRED: String = "TRANSFER_STATUS_EXPIRED"
    public const val TRANSFER_STATUS_FAILED: String = "TRANSFER_STATUS_FAILED"
    public const val TRANSFER_STATUS_REFUNDED: String = "TRANSFER_STATUS_REFUNDED"
    public const val TRAVEL_RULE_BLOCKED: String = "TRAVEL_RULE_BLOCKED"
    public const val TRAVEL_RULE_INFO_REQUIRED: String = "TRAVEL_RULE_INFO_REQUIRED"
    public const val TRAVEL_RULE_UNAVAILABLE: String = "TRAVEL_RULE_UNAVAILABLE"
    public const val TRAVEL_RULE_WALLET_OWNERSHIP_REQUIRED: String = "TRAVEL_RULE_WALLET_OWNERSHIP_REQUIRED"
    public const val UNAUTHENTICATED: String = "UNAUTHENTICATED"
    public const val UNAVAILABLE: String = "UNAVAILABLE"
    public const val UNKNOWN: String = "UNKNOWN"
    public const val UNSUPPORTED_NETWORK: String = "UNSUPPORTED_NETWORK"
    public const val VERIFICATION_ADDRESS_IS_DESTINATION: String = "VERIFICATION_ADDRESS_IS_DESTINATION"
    public const val VERIFICATION_ADDRESS_NOT_SUPPORTED: String = "VERIFICATION_ADDRESS_NOT_SUPPORTED"
    public const val VERIFICATION_INSUFFICIENT_BALANCE: String = "VERIFICATION_INSUFFICIENT_BALANCE"
    public const val WALLET_ADDRESS_BLOCKED: String = "WALLET_ADDRESS_BLOCKED"
    public const val WALLET_ADDRESS_MISMATCH: String = "WALLET_ADDRESS_MISMATCH"
    public const val WALLET_CANNOT_SIGN_NETWORK: String = "WALLET_CANNOT_SIGN_NETWORK"
    public const val WALLET_CONNECTION_EXPIRED: String = "WALLET_CONNECTION_EXPIRED"
    public const val WALLET_CONNECTION_REJECTED: String = "WALLET_CONNECTION_REJECTED"
    public const val WALLET_CONNECT_FAILED: String = "WALLET_CONNECT_FAILED"
    public const val WALLET_NETWORK_ERROR: String = "WALLET_NETWORK_ERROR"
    public const val WALLET_NOT_AUTHORIZED: String = "WALLET_NOT_AUTHORIZED"
    public const val WALLET_NO_ACCOUNTS_RETURNED: String = "WALLET_NO_ACCOUNTS_RETURNED"
    public const val WALLET_NO_ADDRESS_RETURNED: String = "WALLET_NO_ADDRESS_RETURNED"
    public const val WALLET_NO_CONNECTION_ID: String = "WALLET_NO_CONNECTION_ID"
    public const val WALLET_NO_DESTINATION_ACCOUNTS: String = "WALLET_NO_DESTINATION_ACCOUNTS"
    public const val WALLET_PROOF_UNSUPPORTED: String = "WALLET_PROOF_UNSUPPORTED"
    public const val WALLET_PROVIDER_ERROR: String = "WALLET_PROVIDER_ERROR"
    public const val WALLET_PROVIDER_NOT_DETECTED: String = "WALLET_PROVIDER_NOT_DETECTED"
    public const val WALLET_RELAY_UNAVAILABLE: String = "WALLET_RELAY_UNAVAILABLE"
    public const val WALLET_REQUEST_PENDING: String = "WALLET_REQUEST_PENDING"
    public const val WALLET_RPC_ERROR: String = "WALLET_RPC_ERROR"
    public const val WALLET_SIGN_TIMED_OUT: String = "WALLET_SIGN_TIMED_OUT"
    public const val WALLET_SIMULATION_FAILED: String = "WALLET_SIMULATION_FAILED"
    public const val WALLET_STATUS_UNAVAILABLE: String = "WALLET_STATUS_UNAVAILABLE"
    public const val WITHDRAWALS_PAUSED: String = "WITHDRAWALS_PAUSED"
    public const val WITHDRAWAL_APPROVAL_EXPIRED: String = "WITHDRAWAL_APPROVAL_EXPIRED"
    public const val WITHDRAWAL_APPROVAL_FAILED: String = "WITHDRAWAL_APPROVAL_FAILED"
    public const val WITHDRAWAL_APPROVAL_NO_DEPOSIT_ADDRESS: String = "WITHDRAWAL_APPROVAL_NO_DEPOSIT_ADDRESS"
    public const val WITHDRAWAL_APPROVAL_REJECTED: String = "WITHDRAWAL_APPROVAL_REJECTED"
    public const val WITHDRAWAL_DESTINATION_ADDRESS_INVALID: String = "WITHDRAWAL_DESTINATION_ADDRESS_INVALID"
    public const val WITHDRAWAL_DESTINATION_PAIR_UNSUPPORTED: String = "WITHDRAWAL_DESTINATION_PAIR_UNSUPPORTED"
    public const val WITHDRAWAL_DESTINATION_UNSUPPORTED: String = "WITHDRAWAL_DESTINATION_UNSUPPORTED"
    public const val WITHDRAWAL_FAILED: String = "WITHDRAWAL_FAILED"
    public const val WITHDRAWAL_HOST_UNREACHABLE: String = "WITHDRAWAL_HOST_UNREACHABLE"
    public const val WITHDRAWAL_ROUTE_TEMPORARILY_UNAVAILABLE: String = "WITHDRAWAL_ROUTE_TEMPORARILY_UNAVAILABLE"
}

/**
 * Proof that the user controls a wallet address, sent with
 * [LinkExitOutcome.VERIFIED]. Not always present: a proof already on file has
 * no message or signature.
 *
 * [toString] hides the address, message and signature.
 *
 * @property address the verified wallet address.
 * @property message the message the wallet signed.
 * @property signedMessageHash the wallet's signature.
 * @property timeStamp when the message was signed, in epoch milliseconds.
 * @property isVerified always `true`.
 */
@Parcelize
public class LinkVerifyResult(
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

/** Known values of [LinkLoad.mode]. A plain `String`: Link may add values. */
public object LinkLoadMode {
    /** The normal Link page. */
    public const val NORMAL: String = "normal"

    /** The SDK's backup widget. */
    public const val BACKUP: String = "backup"
}

/**
 * Passed to the `onLoad` callback of [LinkContract] once Link has loaded.
 *
 * @property mode [LinkLoadMode.NORMAL] or [LinkLoadMode.BACKUP]. An older Link
 *   that sends no mode reads as [LinkLoadMode.NORMAL].
 * @property tier `1` or `2`. An older Link that sends no tier reads as `1`.
 */
public class LinkLoad(
    public val mode: String,
    public val tier: Int,
) {
    override fun equals(other: Any?): Boolean =
        this === other || other is LinkLoad && mode == other.mode && tier == other.tier

    override fun hashCode(): Int = 31 * mode.hashCode() + tier

    override fun toString(): String = "LinkLoad(mode=$mode, tier=$tier)"
}
