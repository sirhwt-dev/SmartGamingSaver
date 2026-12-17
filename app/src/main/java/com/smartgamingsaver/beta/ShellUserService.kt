package com.smartgamingsaver.beta

import android.os.RemoteException

/** Runs narrowly-scoped commands requested by the app under Shizuku's shell identity. */
class ShellUserService : ICommandService.Stub() {
    @Throws(RemoteException::class)
    override fun exec(command: String): String {
        return try {
            val process = ProcessBuilder("sh", "-c", command)
                .redirectErrorStream(true)
                .start()
            val output = process.inputStream.bufferedReader().use { it.readText() }
            val exitCode = process.waitFor()
            "exit=$exitCode\n${output.trim()}".trim()
        } catch (e: Exception) {
            "ERROR: ${e.javaClass.simpleName}: ${e.message}"
        }
    }

    @Suppress("unused")
    fun destroy() {
        // The service is non-daemon and is tied to the client process lifecycle.
    }
}
