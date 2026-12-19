package com.potatographics.app.shizuku

import kotlin.system.exitProcess

/** Запускается Shizuku в отдельном процессе с правами shell (uid 2000). Не root. */
class ShellService : IShellService.Stub() {
    override fun destroy() = exitProcess(0)

    override fun exec(command: String, output: Array<String>?): Int {
        val p = Runtime.getRuntime().exec(arrayOf("sh", "-c", command))
        val text = p.inputStream.bufferedReader().readText() +
                p.errorStream.bufferedReader().readText()
        output?.set(0, text)
        return p.waitFor()
    }
}
