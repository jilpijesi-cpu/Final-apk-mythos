package com.build.mythos

import android.app.Activity
import android.app.Application
import android.os.Bundle

/** Memasang pencatat crash sedini mungkin, sebelum Activity mana pun dibuat. */
class MythosApp : Application() {
    override fun attachBaseContext(base: android.content.Context) {
        super.attachBaseContext(base.withLockedDisplay())
    }

    override fun onCreate() {
        super.onCreate()
        resources.enforceLockedDisplayMetrics()
        CrashReporter.install(this)
        registerActivityLifecycleCallbacks(object : ActivityLifecycleCallbacks {
            override fun onActivityCreated(a: Activity, s: Bundle?) = Unit
            override fun onActivityStarted(a: Activity) {
                a.window?.decorView?.let { PressEffect.installTree(it) }
            }
            override fun onActivityResumed(a: Activity) {
                a.window?.decorView?.let { PressEffect.installTree(it) }
            }
            override fun onActivityPaused(a: Activity) = Unit
            override fun onActivityStopped(a: Activity) = Unit
            override fun onActivitySaveInstanceState(a: Activity, out: Bundle) = Unit
            override fun onActivityDestroyed(a: Activity) = Unit
        })
    }

    override fun onConfigurationChanged(newConfig: android.content.res.Configuration) {
        super.onConfigurationChanged(lockDisplayConfiguration(newConfig))
        resources.enforceLockedDisplayMetrics()
    }
}
