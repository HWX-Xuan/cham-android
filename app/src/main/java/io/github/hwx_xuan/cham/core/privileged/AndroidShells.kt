package io.github.hwx_xuan.cham.core.privileged

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import rikka.shizuku.Shizuku

/**
 * Executes commands through a running Shizuku instance, which grants the shell
 * (uid 2000) identity without root.
 */
class ShizukuShell : ShellRunner {

    override suspend fun run(command: String): ShellResult = withContext(Dispatchers.IO) {
        val unavailable = ShellResult(UNAVAILABLE, "", "Shizuku is not available")
        val version: Int = runCatching { Shizuku.getVersion() }.getOrElse { return@withContext unavailable }
        if (version < MIN_VERSION) return@withContext unavailable
        if (!runCatching { Shizuku.pingBinder() }.getOrDefault(false)) {
            return@withContext unavailable
        }

        val process = runCatching {
            newProcess()?.invoke(null, arrayOf("sh", "-c", command), null, null) as? Process
        }.getOrNull() ?: return@withContext ShellResult(
            DENIED,
            "",
            "Shizuku permission was not granted",
        )

        process.readResult()
    }

    private suspend fun Process.readResult(): ShellResult = withContext(Dispatchers.IO) {
        val out = runCatching { inputStream.bufferedReader().use { it.readText() } }.getOrDefault("")
        val err = runCatching { errorStream.bufferedReader().use { it.readText() } }.getOrDefault("")
        val code = withTimeoutOrNull(TIMEOUT_MS) { waitFor() } ?: run {
            destroy()
            TIMEOUT_EXIT
        }
        ShellResult(code, out, err)
    }

    private companion object {
        const val MIN_VERSION = 10
        const val UNAVAILABLE = 127
        const val DENIED = 126
        const val TIMEOUT_EXIT = 124
        const val TIMEOUT_MS = 10_000L

        /**
         * Shizuku 13 keeps its `newProcess` entry point private, so it is invoked
         * reflectively. The signature has been stable since Shizuku 11; if a future
         * release removes it, [run] reports 126 and the UI offers the root path.
         */
        fun newProcess(): java.lang.reflect.Method? = runCatching {
            Class.forName("rikka.shizuku.Shizuku")
                .getDeclaredMethod(
                    "newProcess",
                    Array<String>::class.java,
                    Array<String>::class.java,
                    String::class.java,
                )
                .apply { isAccessible = true }
        }.getOrNull()
    }
}

/** Executes commands through `su`, for rooted devices. */
class SuShell : ShellRunner {

    override suspend fun run(command: String): ShellResult = withContext(Dispatchers.IO) {
        val process = runCatching {
            Runtime.getRuntime().exec(arrayOf("su", "-c", command))
        }.getOrNull() ?: return@withContext ShellResult(127, "", "su is not installed")

        val out = runCatching { process.inputStream.bufferedReader().use { it.readText() } }.getOrDefault("")
        val err = runCatching { process.errorStream.bufferedReader().use { it.readText() } }.getOrDefault("")
        val code = withTimeoutOrNull(10_000L) { process.waitFor() } ?: run {
            process.destroy()
            124
        }
        if (code == 0 && out.isBlank() && err.isBlank()) {
            // Some su variants print nothing on success; keep the exit code as truth.
            return@withContext ShellResult(0, out, err)
        }
        ShellResult(code, out, err)
    }
}

/** Cheap root probe: runs a trivial command and checks whether it was accepted. */
suspend fun probeRoot(): Boolean = SuShell().run("id -u").run {
    succeeded && output.trim() == "0"
}
