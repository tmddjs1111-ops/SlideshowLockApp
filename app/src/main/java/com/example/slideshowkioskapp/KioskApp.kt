package com.example.slideshowkioskapp

import android.app.Application
import android.content.Intent
import android.os.Process
import android.util.Log
import kotlin.system.exitProcess

/**
 * 앱이 오류로 꺼지면 안드로이드가 홈 앱을 다른 런처로 바꿔 띄우므로, 키오스크가 풀린다.
 * 그래서 오류가 나면 스스로 다시 켠다. 켜자마자 또 꺼지는 경우(10초 안에 반복)는
 * 무한히 다시 켜지 않도록 원래 오류 처리로 넘긴다.
 */
class KioskApp : Application() {
    override fun onCreate() {
        super.onCreate()
        val defaultHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            Log.e("KioskApp", "Crashed, restarting", error)
            val prefs = getSharedPreferences("crash_guard", MODE_PRIVATE)
            val now = System.currentTimeMillis()
            val lastCrash = prefs.getLong("last_crash", 0L)
            prefs.edit().putLong("last_crash", now).commit()

            if (now - lastCrash < 10_000L) {
                defaultHandler?.uncaughtException(thread, error)
                return@setDefaultUncaughtExceptionHandler
            }
            try {
                startActivity(
                    Intent(this, MainActivity::class.java).addFlags(
                        Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                    )
                )
            } catch (e: Exception) {
                Log.e("KioskApp", "Restart failed", e)
            }
            Process.killProcess(Process.myPid())
            exitProcess(10)
        }
    }
}
