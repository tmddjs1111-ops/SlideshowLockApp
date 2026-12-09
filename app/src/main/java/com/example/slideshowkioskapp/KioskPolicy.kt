package com.example.slideshowkioskapp

import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter

/**
 * 기기 소유자(Device Owner)일 때만 쓸 수 있는 잠금 정책.
 * 기기 소유자가 아니면 화면 고정(Lock Task)이 안 되므로 다른 앱으로 빠져나갈 수 있다.
 */
object KioskPolicy {
    const val SETUP_COMMAND =
        "adb shell dpm set-device-owner com.example.slideshowkioskapp/.KioskDeviceAdminReceiver"

    private fun dpm(context: Context) =
        context.getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager

    private fun admin(context: Context) =
        ComponentName(context, KioskDeviceAdminReceiver::class.java)

    fun isDeviceOwner(context: Context): Boolean = dpm(context).isDeviceOwnerApp(context.packageName)

    /** 이 앱을 기본 홈 앱으로 고정한다. 다른 런처가 깔려 있어도 홈 버튼이 이 앱으로 온다. */
    fun ensureDefaultHome(context: Context) {
        if (!isDeviceOwner(context)) return
        try {
            val filter = IntentFilter(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_HOME)
                addCategory(Intent.CATEGORY_DEFAULT)
            }
            dpm(context).addPersistentPreferredActivity(
                admin(context), filter, ComponentName(context, MainActivity::class.java)
            )
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    /**
     * 키오스크 기기 정책을 건다. 앱이 켜질 때마다 불러도 된다.
     * - 잠금화면(PIN·패턴·밀기)을 끈다: 재부팅 뒤 바로 이 앱이 뜬다.
     *   (기기에 PIN 이나 패턴이 이미 설정돼 있으면 안드로이드가 거부한다. 그때는 기기 설정에서 화면 잠금을 '없음'으로 바꾼다.)
     * - 시스템 업데이트는 새벽 2시~4시에만 설치한다: 낮에 갑자기 재부팅되지 않는다.
     */
    fun applyDevicePolicies(context: Context) {
        if (!isDeviceOwner(context)) return
        val dpm = dpm(context)
        try {
            dpm.setKeyguardDisabled(admin(context), true)
        } catch (e: Exception) {
            e.printStackTrace()
        }
        try {
            dpm.setSystemUpdatePolicy(
                admin(context),
                android.app.admin.SystemUpdatePolicy.createWindowedInstallPolicy(2 * 60, 4 * 60)
            )
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    /**
     * 상단 알림창(빠른 설정 포함)을 막거나 푼다.
     * 이 앱 화면에 있을 때는 막고, 마스터 설정에서 홈·안드로이드 설정으로 나갈 때만 푼다.
     */
    fun setStatusBarBlocked(context: Context, blocked: Boolean) {
        if (!isDeviceOwner(context)) return
        try {
            dpm(context).setStatusBarDisabled(admin(context), blocked)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    /** 기기 소유자를 해제한다. 해제해야 앱을 지울 수 있다. */
    fun releaseDeviceOwner(context: Context) {
        if (!isDeviceOwner(context)) return
        val dpm = dpm(context)
        try {
            dpm.clearPackagePersistentPreferredActivities(admin(context), context.packageName)
            dpm.setLockTaskPackages(admin(context), emptyArray())
            dpm.setStatusBarDisabled(admin(context), false)
            dpm.setKeyguardDisabled(admin(context), false)
            dpm.setSystemUpdatePolicy(admin(context), null)
        } catch (e: Exception) {
            e.printStackTrace()
        }
        @Suppress("DEPRECATION")
        dpm.clearDeviceOwnerApp(context.packageName)
    }
}
