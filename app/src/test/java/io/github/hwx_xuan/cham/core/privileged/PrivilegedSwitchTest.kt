package io.github.hwx_xuan.cham.core.privileged

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** A scripted device: records commands and mutates its own state like Android would. */
private class FakeShell(
    var zone: String? = "Asia/Shanghai",
    var locale: String? = "zh-CN",
    var localeSupported: Boolean = true,
    var alarmWorks: Boolean = true,
    var setpropWorks: Boolean = true,
) : ShellRunner {

    val commands = mutableListOf<String>()

    override suspend fun run(command: String): ShellResult {
        commands += command
        return when {
            command == ShellCommands.READ_TIME_ZONE -> ok(zone.orEmpty())

            command == ShellCommands.DISABLE_AUTO_TIME_ZONE -> ok("")

            command.startsWith("cmd alarm set-timezone ") -> {
                val target = command.removePrefix("cmd alarm set-timezone ")
                if (alarmWorks) {
                    zone = target
                    ok("")
                } else {
                    fail("Unknown command: alarm")
                }
            }

            command.startsWith("setprop persist.sys.timezone ") -> {
                if (setpropWorks) {
                    zone = command.removePrefix("setprop persist.sys.timezone ")
                    ok("")
                } else {
                    fail("setprop: permission denied")
                }
            }

            command == ShellCommands.READ_DEVICE_LOCALE ->
                if (localeSupported) ok(locale.orEmpty()) else fail("Unknown command: locale")

            command.startsWith("cmd locale set-device-locale ") -> {
                if (!localeSupported) {
                    fail("Unknown command: locale")
                } else {
                    val target = command.removePrefix("cmd locale set-device-locale ")
                    // Android canonicalises bare Chinese tags, exactly like the device did.
                    locale = if (target == "zh-CN") "zh-Hans-CN" else target
                    ok("")
                }
            }

            else -> fail("unexpected: $command")
        }
    }

    private fun ok(out: String) = ShellResult(0, "$out\n", "")

    private fun fail(message: String) = ShellResult(1, "", "$message\n")
}

class TimeZoneSwitcherTest {

    @Test
    fun `disables automatic time zone and verifies the result`() = runBlocking {
        val shell = FakeShell(zone = "Asia/Shanghai")
        val outcome = TimeZoneSwitcher(shell).apply("Asia/Tokyo")

        assertEquals(TimeZoneOutcome.Applied("Asia/Tokyo", usedFallback = false), outcome)
        assertTrue(shell.commands.contains(ShellCommands.DISABLE_AUTO_TIME_ZONE))
        assertEquals("Asia/Tokyo", shell.zone)
    }

    @Test
    fun `falls back to setprop when the alarm command fails`() = runBlocking {
        val shell = FakeShell(alarmWorks = false)
        val outcome = TimeZoneSwitcher(shell).apply("Europe/Paris")

        assertEquals(TimeZoneOutcome.Applied("Europe/Paris", usedFallback = true), outcome)
        assertEquals("Europe/Paris", shell.zone)
        assertTrue(shell.commands.any { it.startsWith("setprop persist.sys.timezone") })
    }

    @Test
    fun `reports failure when the property never changes`() = runBlocking {
        val shell = FakeShell(alarmWorks = false, setpropWorks = false)
        val outcome = TimeZoneSwitcher(shell).apply("America/New_York")

        assertTrue(outcome is TimeZoneOutcome.Failed)
        val reason = (outcome as TimeZoneOutcome.Failed).reason
        assertTrue(reason.contains("America/New_York"))
        assertTrue(reason.contains("Asia/Shanghai"))
    }
    @Test
    fun `rejects unsafe shell characters in time zone ids`() = runBlocking {
        val shell = FakeShell()
        val outcome = TimeZoneSwitcher(shell).apply("Asia/Tokyo; rm -rf /")

        assertTrue(outcome is TimeZoneOutcome.Failed)
        assertTrue(shell.commands.isEmpty())
    }
}

class LocaleSwitcherTest {

    @Test
    fun `applies the device locale and reads it back`() = runBlocking {
        val shell = FakeShell(locale = "zh-CN")
        val outcome = LocaleSwitcher(shell).apply("ja-JP")

        assertEquals(LocaleOutcome.Applied("ja-JP"), outcome)
        assertEquals("ja-JP", shell.locale)
    }

    @Test
    fun `treats canonicalised tags as success`() = runBlocking {
        val shell = FakeShell(locale = "en-US")
        val outcome = LocaleSwitcher(shell).apply("zh-CN")

        assertEquals(LocaleOutcome.Applied("zh-Hans-CN"), outcome)
    }

    @Test
    fun `is unsupported before Android 13`() = runBlocking {
        val shell = FakeShell(localeSupported = false)
        val switcher = LocaleSwitcher(shell)

        assertEquals(false, switcher.isSupported())
        assertEquals(LocaleOutcome.Unsupported, switcher.apply("ja-JP"))
        assertTrue(shell.commands.none { it.startsWith("cmd locale set-device-locale") })
    }
    @Test
    fun `rejects unsafe shell characters in language tags`() = runBlocking {
        val shell = FakeShell()
        val outcome = LocaleSwitcher(shell).apply("ja-JP && id")

        assertTrue(outcome is LocaleOutcome.Failed)
        assertTrue(shell.commands.isEmpty())
    }
}

class BackendResolverTest {

    @Test
    fun `prefers Shizuku over root`() = runBlocking {
        val resolver = BackendResolver(
            shizukuGranted = { true },
            rootAvailable = { true },
        )
        assertEquals(BackendKind.SHIZUKU, resolver.resolve().kind)
    }

    @Test
    fun `falls back to root then to none`() = runBlocking {
        val root = BackendResolver(shizukuGranted = { false }, rootAvailable = { true })
        assertEquals(BackendKind.ROOT, root.resolve().kind)

        val none = BackendResolver(shizukuGranted = { false }, rootAvailable = { false })
        val state = none.resolve()
        assertEquals(BackendKind.NONE, state.kind)
        assertEquals(false, state.isPrivileged)
    }
}
