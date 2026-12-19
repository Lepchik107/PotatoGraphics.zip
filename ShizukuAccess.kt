package com.potatographics.app.shizuku

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.os.IBinder
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import rikka.shizuku.Shizuku
import kotlin.coroutines.resume

enum class ShizukuStatus {
    NOT_INSTALLED,   // приложения Shizuku нет
    NOT_RUNNING,     // установлено, но сервис не запущен
    NEEDS_PERMISSION,// запущен, доступа у нас ещё нет
    DENIED_FOREVER,  // пользователь выбрал «Запретить и не спрашивать»
    CONNECTED        // доступ выдан
}

class ShizukuAccess(private val context: Context) {
    private val reqCode = 4242
    private val _status = MutableStateFlow(compute())
    val status: StateFlow<ShizukuStatus> = _status

    /** Вызывается, когда пользователь ответил в системном окне Shizuku. */
    var onPermissionResult: ((granted: Boolean) -> Unit)? = null

    private val binderReceived = Shizuku.OnBinderReceivedListener { refresh() }
    private val binderDead = Shizuku.OnBinderDeadListener { refresh() }
    private val permListener =
        Shizuku.OnRequestPermissionResultListener { code, result ->
            if (code != reqCode) return@OnRequestPermissionResultListener
            refresh()
            onPermissionResult?.invoke(result == PackageManager.PERMISSION_GRANTED)
        }

    fun register() {
        Shizuku.addBinderReceivedListenerSticky(binderReceived)
        Shizuku.addBinderDeadListener(binderDead)
        Shizuku.addRequestPermissionResultListener(permListener)
    }

    fun unregister() {
        Shizuku.removeBinderReceivedListener(binderReceived)
        Shizuku.removeBinderDeadListener(binderDead)
        Shizuku.removeRequestPermissionResultListener(permListener)
    }

    fun refresh() { _status.value = compute() }

    private fun isInstalled() = try {
        context.packageManager.getPackageInfo("moe.shizuku.privileged.api", 0); true
    } catch (e: PackageManager.NameNotFoundException) { false }

    private fun compute(): ShizukuStatus = when {
        !isInstalled() -> ShizukuStatus.NOT_INSTALLED
        !Shizuku.pingBinder() -> ShizukuStatus.NOT_RUNNING
        Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED -> ShizukuStatus.CONNECTED
        Shizuku.shouldShowRequestPermissionRationale() -> ShizukuStatus.DENIED_FOREVER
        else -> ShizukuStatus.NEEDS_PERMISSION
    }

    /** Кнопка «Запустить Shizuku»: открывает приложение Shizuku (само запустить сервис API не умеет). */
    fun openShizuku(): Boolean {
        val i = context.packageManager.getLaunchIntentForPackage("moe.shizuku.privileged.api")
            ?: return false
        context.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        return true
    }

    /** Системный запрос Shizuku. Используется и для первого нажатия, и для кнопки «Запросить снова». */
    fun requestPermission() {
        refresh()
        when (_status.value) {
            ShizukuStatus.NEEDS_PERMISSION -> Shizuku.requestPermission(reqCode)
            ShizukuStatus.DENIED_FOREVER -> Unit // UI: подсказка включить доступ в приложении Shizuku
            else -> Unit
        }
    }

    // ---- выполнение команд с правами shell ----
    private var service: IShellService? = null
    private val args = Shizuku.UserServiceArgs(
        ComponentName(context.packageName, ShellService::class.java.name)
    ).daemon(false).processNameSuffix("shell").debuggable(false).version(1)

    private suspend fun bind(): IShellService? {
        service?.takeIf { it.asBinder().pingBinder() }?.let { return it }
        return suspendCancellableCoroutine { c ->
            val conn = object : ServiceConnection {
                override fun onServiceConnected(n: ComponentName, b: IBinder) {
                    service = IShellService.Stub.asInterface(b); if (c.isActive) c.resume(service)
                }
                override fun onServiceDisconnected(n: ComponentName) { service = null }
            }
            Shizuku.bindUserService(args, conn)
        }
    }

    suspend fun run(cmd: String): Pair<Int, String> {
        check(compute() == ShizukuStatus.CONNECTED) { "Нет доступа Shizuku" }
        val s = bind() ?: return -1 to "UserService не запустился"
        val out = arrayOf("")
        return s.exec(cmd, out) to out[0]
    }

    /** Выдать WRITE_SECURE_SETTINGS самому себе и убедиться, что это сработало. */
    suspend fun grantSecureSettings(): Boolean {
        val perm = "android.permission.WRITE_SECURE_SETTINGS"
        run("pm grant ${context.packageName} $perm")
        return context.checkSelfPermission(perm) == PackageManager.PERMISSION_GRANTED
    }
}
