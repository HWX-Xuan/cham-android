package io.github.hwx_xuan.cham.core.privileged

/** A shell that cannot do anything: keeps callers from null-checking everywhere. */
class NoneShell : ShellRunner {
    override suspend fun run(command: String): ShellResult =
        ShellResult(126, "", "no privileged backend (needs Shizuku or root)")
}

/**
 * Decides which identity Cham can use and exposes ready-to-use switchers.
 *
 * Order: Shizuku (no root needed, survives reboots) → root → none. The result is
 * cached by the caller; [refresh] re-probes after the user grants permission.
 */
class BackendResolver(
    private val shizukuGranted: () -> Boolean = { false },
    private val rootAvailable: suspend () -> Boolean = { probeRoot() },
    private val shizukuFactory: () -> ShellRunner = { ShizukuShell() },
    private val rootFactory: () -> ShellRunner = { SuShell() },
) {

    private var cached: BackendState? = null

    suspend fun resolve(force: Boolean = false): BackendState {
        cached?.let { if (!force) return it }
        val state = if (shizukuGranted()) {
            BackendState(BackendKind.SHIZUKU, shizukuFactory())
        } else if (rootAvailable()) {
            BackendState(BackendKind.ROOT, rootFactory())
        } else {
            BackendState(BackendKind.NONE, NoneShell())
        }
        cached = state
        return state
    }

    fun invalidate() {
        cached = null
    }
}

data class BackendState(val kind: BackendKind, val runner: ShellRunner) {
    val isPrivileged: Boolean get() = kind != BackendKind.NONE
    val timeZone: TimeZoneSwitcher get() = TimeZoneSwitcher(runner)
    val locale: LocaleSwitcher get() = LocaleSwitcher(runner)
}
