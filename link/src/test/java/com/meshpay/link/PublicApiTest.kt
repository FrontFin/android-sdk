package com.meshpay.link

import android.os.Parcel
import android.os.Parcelable
import kotlinx.parcelize.parcelableCreator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * The handwritten value semantics of the public input types, which are plain
 * classes (not data classes) so they can grow in 1.x without breaking callers.
 */
@RunWith(RobolectricTestRunner::class)
@Config(manifest = Config.NONE)
class PublicApiTest {
    private val options = options(LinkEnvironment.SBX, "es", LinkTheme.DARK, "int-1", "DKK")

    @Test
    fun `LinkOptions defaults`() {
        val defaults = LinkOptions()
        assertEquals(null, defaults.environment)
        assertEquals(null, defaults.language)
        assertEquals(null, defaults.theme)
        assertEquals(null, defaults.integrationId)
        assertEquals(null, defaults.displayFiatCurrency)
    }

    @Test
    fun `builder sets only the options given`() {
        val sbx = LinkOptions { environment(LinkEnvironment.SBX) }
        assertEquals(LinkEnvironment.SBX, sbx.environment)
        assertEquals(null, sbx.theme)
        assertEquals(LinkOptions(), LinkOptions { })
    }

    @Test
    fun `builder is not shadowed by a same-named local variable`() {
        val environment: LinkEnvironment = LinkEnvironment.SBX
        val options = LinkOptions { environment(environment) }
        assertEquals(LinkEnvironment.SBX, options.environment)
    }

    @Test
    fun `LinkOptions equal by value`() {
        val same = options(LinkEnvironment.SBX, "es", LinkTheme.DARK, "int-1", "DKK")
        assertEquals(options, options)
        assertEquals(options, same)
        assertEquals(options.hashCode(), same.hashCode())
        assertNotEquals(options, null)
        assertNotEquals(options, "not options")
    }

    @Test
    fun `LinkOptions differ when any field differs`() {
        val variants =
            listOf(
                options(LinkEnvironment.PROD, "es", LinkTheme.DARK, "int-1", "DKK"),
                options(LinkEnvironment.SBX, "en", LinkTheme.DARK, "int-1", "DKK"),
                options(LinkEnvironment.SBX, "es", LinkTheme.LIGHT, "int-1", "DKK"),
                options(LinkEnvironment.SBX, "es", LinkTheme.DARK, "int-2", "DKK"),
                options(LinkEnvironment.SBX, "es", LinkTheme.DARK, "int-1", "USD"),
            )
        variants.forEach { assertNotEquals(options, it) }
    }

    @Test
    fun `LinkOptions toString names every field`() {
        assertEquals(
            "LinkOptions(environment=SBX, language=es, theme=DARK, integrationId=int-1, displayFiatCurrency=DKK)",
            options.toString(),
        )
    }

    @Test
    fun `LinkConfiguration equal by value`() {
        val config = LinkConfiguration("tok", "cid", options)
        val same =
            LinkConfiguration("tok", "cid", options(LinkEnvironment.SBX, "es", LinkTheme.DARK, "int-1", "DKK"))
        assertEquals(config, config)
        assertEquals(config, same)
        assertEquals(config.hashCode(), same.hashCode())
        assertNotEquals(config, null)
        assertNotEquals(config, "not a config")
        assertNotEquals(config, LinkConfiguration("tok2", "cid", options))
        assertNotEquals(config, LinkConfiguration("tok", "cid2", options))
        assertNotEquals(config, LinkConfiguration("tok", "cid"))
        assertEquals(LinkOptions(), LinkConfiguration("tok", "cid").options)
    }

    @Test
    fun `LinkConfiguration toString never contains the token`() {
        val text = LinkConfiguration("secret-session-token", "cid", options).toString()
        assertFalse(text.contains("secret-session-token"))
        assertTrue(text.contains("token=<redacted>"))
        assertTrue(text.contains("clientId=cid"))
        assertTrue(text.contains(options.toString()))
    }

    @Test
    fun `input types survive a Parcel round trip`() {
        val config = LinkConfiguration("tok", "cid", options)
        assertEquals(config, roundTrip(config, parcelableCreator<LinkConfiguration>()))
        assertEquals(options, roundTrip(options, parcelableCreator<LinkOptions>()))
    }

    @Test
    fun `LinkError equal by value`() {
        val error = LinkError(LinkErrorCode.LOAD_ERROR, "token is required.")
        val same = LinkError(LinkErrorCode.LOAD_ERROR, "token is required.")
        assertEquals(error, error)
        assertEquals(error, same)
        assertEquals(error.hashCode(), same.hashCode())
        assertNotEquals(error, null)
        assertNotEquals(error, "not an error")
        assertNotEquals(error, LinkError(LinkErrorCode.LOAD_TIMEOUT, "token is required."))
        assertNotEquals(error, LinkError(LinkErrorCode.LOAD_ERROR, "clientId is required."))
        assertEquals("LinkError(code=LOAD_ERROR, message=token is required.)", error.toString())
    }

    @Test
    fun `LinkResult outcomes equal by value`() {
        val exit = LinkResult.Exit(LinkExitStatus.SUCCESS)
        assertEquals(exit, exit)
        assertEquals(exit, LinkResult.Exit(LinkExitStatus.SUCCESS))
        assertEquals(exit.hashCode(), LinkResult.Exit(LinkExitStatus.SUCCESS).hashCode())
        assertNotEquals(exit, LinkResult.Exit(LinkExitStatus.CANCELED))
        assertNotEquals(exit, null)
        assertEquals(
            "Exit(status=SUCCESS, outcome=null, flow=null, step=null, failureReason=null, transferId=null, " +
                "verifyResult=null)",
            exit.toString(),
        )

        val error = LinkResult.Error(LinkError(LinkErrorCode.LOAD_TIMEOUT, "timeout"))
        assertEquals(error, error)
        assertEquals(error, LinkResult.Error(LinkError(LinkErrorCode.LOAD_TIMEOUT, "timeout")))
        assertEquals(error.hashCode(), LinkResult.Error(LinkError(LinkErrorCode.LOAD_TIMEOUT, "timeout")).hashCode())
        assertNotEquals(error, LinkResult.Error(LinkError(LinkErrorCode.LOAD_ERROR, "timeout")))
        assertFalse(error.equals(exit))
        assertNotEquals(error, null)
        assertEquals("Error(error=LinkError(code=LOAD_TIMEOUT, message=timeout))", error.toString())
    }

    @Test
    fun `output types survive a Parcel round trip`() {
        val exit = LinkResult.Exit(LinkExitStatus.CANCELED)
        val error = LinkResult.Error(LinkError(LinkErrorCode.SESSION_INTERRUPTED, "gone"))
        assertEquals(exit, roundTrip(exit, parcelableCreator<LinkResult.Exit>()))
        assertEquals(error, roundTrip(error, parcelableCreator<LinkResult.Error>()))
        assertEquals(fullExit, roundTrip(fullExit, parcelableCreator<LinkResult.Exit>()))
        assertEquals(verify, roundTrip(verify, parcelableCreator<LinkVerifyResult>()))
    }

    private val verify = LinkVerifyResult("0xabc", "Sign me", "0xsig", 1_734_441_600_000L, true)

    private val fullExit =
        LinkResult.Exit(LinkExitStatus.SUCCESS, "verified", "verify", "done", null, "tr-1", verify)

    @Test
    fun `status-only Exit has every outcome field null`() {
        val exit = LinkResult.Exit(LinkExitStatus.CANCELED)
        assertEquals(LinkResult.Exit(LinkExitStatus.CANCELED, null, null, null, null, null, null), exit)
        assertEquals(null, exit.outcome)
        assertEquals(null, exit.verifyResult)
    }

    @Test
    fun `Exit equal by value and differs when any field differs`() {
        val same = LinkResult.Exit(LinkExitStatus.SUCCESS, "verified", "verify", "done", null, "tr-1", verify)
        assertEquals(fullExit, same)
        assertEquals(fullExit.hashCode(), same.hashCode())
        val variants =
            listOf(
                LinkResult.Exit(LinkExitStatus.CANCELED, "verified", "verify", "done", null, "tr-1", verify),
                LinkResult.Exit(LinkExitStatus.SUCCESS, "pending", "verify", "done", null, "tr-1", verify),
                LinkResult.Exit(LinkExitStatus.SUCCESS, "verified", "deposit", "done", null, "tr-1", verify),
                LinkResult.Exit(LinkExitStatus.SUCCESS, "verified", "verify", "x", null, "tr-1", verify),
                LinkResult.Exit(LinkExitStatus.SUCCESS, "verified", "verify", "done", "X", "tr-1", verify),
                LinkResult.Exit(LinkExitStatus.SUCCESS, "verified", "verify", "done", null, "tr-2", verify),
                LinkResult.Exit(LinkExitStatus.SUCCESS, "verified", "verify", "done", null, "tr-1", null),
            )
        variants.forEach { assertNotEquals(fullExit, it) }
    }

    @Test
    fun `Exit toString names every field and hides the wallet proof`() {
        val text = fullExit.toString()
        assertTrue(text.contains("outcome=verified, flow=verify, step=done, failureReason=null, transferId=tr-1"))
        assertFalse(text.contains("0xabc"))
        assertFalse(text.contains("Sign me"))
        assertFalse(text.contains("0xsig"))
        assertTrue(text.contains("timeStamp=1734441600000, isVerified=true"))
    }

    @Test
    fun `LinkVerifyResult equal by value`() {
        assertEquals(verify, verify)
        assertEquals(verify, LinkVerifyResult("0xabc", "Sign me", "0xsig", 1_734_441_600_000L, true))
        val same = LinkVerifyResult("0xabc", "Sign me", "0xsig", 1_734_441_600_000L, true)
        assertEquals(verify.hashCode(), same.hashCode())
        assertNotEquals(verify, null)
        listOf(
            LinkVerifyResult("0xabd", "Sign me", "0xsig", 1_734_441_600_000L, true),
            LinkVerifyResult("0xabc", "Sign", "0xsig", 1_734_441_600_000L, true),
            LinkVerifyResult("0xabc", "Sign me", "0xsih", 1_734_441_600_000L, true),
            LinkVerifyResult("0xabc", "Sign me", "0xsig", 1L, true),
            LinkVerifyResult("0xabc", "Sign me", "0xsig", 1_734_441_600_000L, false),
        ).forEach { assertNotEquals(verify, it) }
    }

    @Test
    fun `LinkLoad equal by value`() {
        val load = LinkLoad(LinkLoadMode.BACKUP, 2)
        assertEquals(load, load)
        assertEquals(load, LinkLoad("backup", 2))
        assertEquals(load.hashCode(), LinkLoad("backup", 2).hashCode())
        assertNotEquals(load, LinkLoad("normal", 2))
        assertNotEquals(load, LinkLoad("backup", 1))
        assertNotEquals(load, null)
        assertEquals("LinkLoad(mode=backup, tier=2)", load.toString())
    }

    @Test
    fun `outcome constants match the Link contract`() {
        assertEquals(
            listOf("succeeded", "withdrawal_requested", "verified", "pending", "canceled", "failed"),
            listOf(
                LinkExitOutcome.SUCCEEDED,
                LinkExitOutcome.WITHDRAWAL_REQUESTED,
                LinkExitOutcome.VERIFIED,
                LinkExitOutcome.PENDING,
                LinkExitOutcome.CANCELED,
                LinkExitOutcome.FAILED,
            ),
        )
        assertEquals(
            listOf("deposit", "withdrawal", "verify", "read-only"),
            listOf(LinkFlow.DEPOSIT, LinkFlow.WITHDRAWAL, LinkFlow.VERIFY, LinkFlow.READ_ONLY),
        )
        assertEquals(listOf("normal", "backup"), listOf(LinkLoadMode.NORMAL, LinkLoadMode.BACKUP))
    }

    @Test
    fun `failure reason constants are named after their code with dots as underscores`() {
        val fields =
            LinkFailureReason::class.java.declaredFields
                .filter { java.lang.reflect.Modifier.isStatic(it.modifiers) && it.type == String::class.java }
        // USER_CLOSED plus the 199 codes Link sends on `failed`.
        assertEquals(200, fields.size)
        fields.forEach { field ->
            val code = field.get(null) as String
            assertEquals(code.replace('.', '_'), field.name)
        }
        assertEquals("RAMP.KYC_REQUIRED", LinkFailureReason.RAMP_KYC_REQUIRED)
        assertEquals("SUBSCRIPTION.NOT_ENABLED", LinkFailureReason.SUBSCRIPTION_NOT_ENABLED)
        assertEquals("USER_CLOSED", LinkFailureReason.USER_CLOSED)
    }

    @Test
    fun `LinkSdk VERSION is the build version`() {
        assertEquals(BuildConfig.SDK_VERSION, LinkSdk.VERSION)
        assertTrue(Regex("""\d+\.\d+\.\d+""").matches(LinkSdk.VERSION))
    }

    /** Every option set, through the public builder. */
    private fun options(
        environment: LinkEnvironment?,
        language: String?,
        theme: LinkTheme?,
        integrationId: String?,
        displayFiatCurrency: String?,
    ): LinkOptions =
        LinkOptions {
            environment(environment)
            language(language)
            theme(theme)
            integrationId(integrationId)
            displayFiatCurrency(displayFiatCurrency)
        }

    private fun <T : Parcelable> roundTrip(
        value: T,
        creator: Parcelable.Creator<T>,
    ): T {
        val parcel = Parcel.obtain()
        try {
            value.writeToParcel(parcel, 0)
            parcel.setDataPosition(0)
            return creator.createFromParcel(parcel)
        } finally {
            parcel.recycle()
        }
    }
}
