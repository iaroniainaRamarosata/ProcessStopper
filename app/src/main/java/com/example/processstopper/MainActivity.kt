package com.example.processstopper

import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.text.Editable
import android.text.TextWatcher
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.processstopper.databinding.ActivityMainBinding
import com.example.processstopper.model.AppProcessInfo
import com.example.processstopper.ui.AppListAdapter
import com.example.processstopper.util.ProcessControlHelper

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var adapter: AppListAdapter
    private var allApps: List<AppProcessInfo> = emptyList()
    private var showOnlyRecent = true

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        adapter = AppListAdapter { app -> stopApp(app) }
        binding.appsRecyclerView.layoutManager = LinearLayoutManager(this)
        binding.appsRecyclerView.adapter = adapter

        binding.btnUsageAccess.setOnClickListener {
            startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
        }

        binding.btnAccessibility.setOnClickListener {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        }

        binding.chipActive.setOnClickListener {
            showOnlyRecent = true
            applyFilter()
        }

        binding.chipAll.setOnClickListener {
            showOnlyRecent = false
            applyFilter()
        }

        binding.btnStopAll.setOnClickListener {
            val targets = allApps.filter { it.isRecentlyActive }
            if (targets.isEmpty()) {
                Toast.makeText(this, "No recent active apps found", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            var rootStopped = 0
            targets.forEach { app ->
                if (binding.switchRoot.isChecked && ProcessControlHelper.forceStopWithRoot(app.packageName)) {
                    rootStopped++
                } else {
                    ProcessControlHelper.killBackgroundProcess(this, app.packageName)
                }
            }
            val msg = if (binding.switchRoot.isChecked) {
                "Force-stopped $rootStopped/${targets.size} apps via root"
            } else {
                "Killed background processes for ${targets.size} recent apps"
            }
            Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
        }

        binding.searchInput.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = applyFilter()
            override fun afterTextChanged(s: Editable?) = Unit
        })
    }

    override fun onResume() {
        super.onResume()
        updatePermissionStatus()
        loadApps()
    }

    private fun updatePermissionStatus() {
        val hasUsage = ProcessControlHelper.hasUsageStatsPermission(this)
        val hasAccessibility = ProcessControlHelper.isAccessibilityServiceEnabled(this)

        binding.statusText.text = buildString {
            append("Usage Access: ${if (hasUsage) "Granted" else "Not granted"}\n")
            append("Auto Force-Stop (Accessibility): ${if (hasAccessibility) "Enabled" else "Disabled"}")
        }
    }

    private fun loadApps() {
        allApps = ProcessControlHelper.getInstalledAndRecentApps(this)
        applyFilter()
    }

    private fun applyFilter() {
        val query = binding.searchInput.text?.toString()?.trim().orEmpty()
        val filtered = allApps.filter { app ->
            val matchesTab = !showOnlyRecent || app.isRecentlyActive || !ProcessControlHelper.hasUsageStatsPermission(this)
            val matchesQuery = query.isEmpty() ||
                app.appName.contains(query, ignoreCase = true) ||
                app.packageName.contains(query, ignoreCase = true)
            matchesTab && matchesQuery
        }
        adapter.submitList(filtered)
    }

    private fun stopApp(app: AppProcessInfo) {
        if (binding.switchRoot.isChecked) {
            val ok = ProcessControlHelper.forceStopWithRoot(app.packageName)
            val msg = if (ok) "Force-stopped ${app.appName} (root)" else "Root failed; trying background kill"
            Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
            if (ok) return
        }

        ProcessControlHelper.killBackgroundProcess(this, app.packageName)

        if (ProcessControlHelper.isAccessibilityServiceEnabled(this)) {
            ProcessControlHelper.openAppInfoForForceStop(this, app.packageName)
        } else {
            Toast.makeText(
                this,
                "Killed background processes for ${app.appName}. Enable Auto Force-Stop for full stop.",
                Toast.LENGTH_LONG
            ).show()
        }
    }
}
