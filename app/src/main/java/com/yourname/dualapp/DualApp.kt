// Put this file in: app/src/main/java/com/yourname/dualapp/DualApp.kt
// Uses the Bcore module from NewBlackbox (Apache-2.0, keep its license).
package com.yourname.dualapp

import android.app.Activity
import android.app.Application
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.ListView
import android.widget.Toast
import top.niunaijun.blackbox.BlackBoxCore
import top.niunaijun.blackbox.app.configuration.ClientConfiguration

private const val USER_ID = 0 // first cloned space

class DualApplication : Application() {
    override fun attachBaseContext(base: Context) {
        super.attachBaseContext(base)
        BlackBoxCore.get().doAttachBaseContext(base, object : ClientConfiguration() {
            override fun getHostPackageName(): String = base.packageName
        })
    }

    override fun onCreate() {
        super.onCreate()
        BlackBoxCore.get().doCreate()
    }
}

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        title = "Tap an app to open its copy"

        // All apps on the phone that have a launcher icon, except this one
        val launcher = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val apps = packageManager.queryIntentActivities(launcher, 0)
            .map { it.loadLabel(packageManager).toString() to it.activityInfo.packageName }
            .filter { it.second != packageName }
            .distinctBy { it.second }
            .sortedBy { it.first.lowercase() }

        val list = ListView(this)
        list.fitsSystemWindows = true
        list.adapter = ArrayAdapter(this, android.R.layout.simple_list_item_1, apps.map { it.first })
        list.setOnItemClickListener { _, _, position, _ -> openClone(apps[position].second) }
        setContentView(list)
    }

    private fun openClone(pkg: String) {
        Toast.makeText(this, "Please wait…", Toast.LENGTH_SHORT).show()
        Thread {
            try {
                val core = BlackBoxCore.get()
                if (!core.isInstalled(pkg, USER_ID)) core.installPackageAsUser(pkg, USER_ID)
                if (core.isInstalled(pkg, USER_ID)) core.launchApk(pkg, USER_ID)
                else showError("This app could not be cloned")
            } catch (e: Exception) {
                showError(e.message ?: "Something went wrong")
            }
        }.start()
    }

    private fun showError(text: String) = runOnUiThread {
        Toast.makeText(this, text, Toast.LENGTH_LONG).show()
    }
}
