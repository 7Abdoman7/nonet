package app.nonet.android

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import android.net.VpnService
import android.os.Build
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.EditText
import android.widget.ImageView
import android.widget.ListView
import android.widget.ProgressBar
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.SwitchCompat
import com.google.android.material.tabs.TabLayout
import kotlin.concurrent.thread

private data class AppItem(val label: String, val pkg: String, val icon: Drawable)

class MainActivity : AppCompatActivity() {

    private val allApps = mutableListOf<AppItem>()
    private val shown = mutableListOf<AppItem>()
    private val blocked = mutableSetOf<String>()
    private lateinit var adapter: Adapter
    private lateinit var status: TextView
    private lateinit var search: EditText
    private lateinit var tabs: TabLayout
    private lateinit var loading: ProgressBar

    /** Package waiting for VPN consent before it can be blocked. */
    private var pendingPkg: String? = null

    private val vpnConsent = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { res ->
        val pkg = pendingPkg
        pendingPkg = null
        if (res.resultCode == Activity.RESULT_OK && pkg != null) {
            setBlocked(pkg, true)
        } else {
            refresh() // revert switch
            status.setText(R.string.vpn_denied)
        }
    }

    private val notifPerm = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* optional; blocking works either way */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        title = getString(R.string.app_title)
        status = findViewById(R.id.status)
        search = findViewById(R.id.search)
        tabs = findViewById(R.id.tabs)
        loading = findViewById(R.id.loading)
        adapter = Adapter()
        findViewById<ListView>(R.id.list).adapter = adapter

        tabs.addTab(tabs.newTab().setText(R.string.tab_all))
        tabs.addTab(tabs.newTab().setText(R.string.tab_blocked))
        tabs.addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
            override fun onTabSelected(tab: TabLayout.Tab?) = refresh()
            override fun onTabUnselected(tab: TabLayout.Tab?) {}
            override fun onTabReselected(tab: TabLayout.Tab?) {}
        })
        search.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) = refresh()
            override fun afterTextChanged(s: Editable?) {}
        })

        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) notifPerm.launch(Manifest.permission.POST_NOTIFICATIONS)

        blocked += BlockStore.get(this)
        loadApps()
    }

    private fun loadApps() {
        thread {
            val pm = packageManager
            val launch = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            val found = pm.queryIntentActivities(launch, 0)
                .map { it.activityInfo.applicationInfo }
                .distinctBy { it.packageName }
                .filter { it.packageName != packageName }
                .map { AppItem(it.loadLabel(pm).toString(), it.packageName, it.loadIcon(pm)) }
                .sortedBy { it.label.lowercase() }
            runOnUiThread {
                allApps.clear(); allApps.addAll(found)
                loading.visibility = View.GONE
                refresh()
            }
        }
    }

    /** Rebuild visible list from current tab + search query. */
    private fun refresh() {
        val onlyBlocked = tabs.selectedTabPosition == 1
        val q = search.text.toString().trim().lowercase()
        shown.clear()
        shown.addAll(allApps.filter {
            (!onlyBlocked || it.pkg in blocked) &&
                (q.isEmpty() || it.label.lowercase().contains(q))
        })
        adapter.notifyDataSetChanged()
        status.text = when {
            blocked.isEmpty() -> getString(R.string.status_none)
            else -> getString(R.string.status_count, blocked.size)
        }
    }

    private fun onToggle(pkg: String, on: Boolean) {
        if (!on) { setBlocked(pkg, false); return }
        val intent = VpnService.prepare(this) // null => consent already granted
        if (intent == null) {
            setBlocked(pkg, true)
        } else {
            pendingPkg = pkg
            vpnConsent.launch(intent)
        }
    }

    private fun setBlocked(pkg: String, on: Boolean) {
        if (on) blocked += pkg else blocked -= pkg
        BlockStore.set(this, pkg, on)
        BlockerVpnService.sync(this)
        refresh()
    }

    private inner class Adapter : BaseAdapter() {
        override fun getCount() = shown.size
        override fun getItem(i: Int) = shown[i]
        override fun getItemId(i: Int) = i.toLong()
        override fun getView(i: Int, convert: View?, parent: ViewGroup): View {
            val v = convert ?: LayoutInflater.from(parent.context)
                .inflate(R.layout.item_app, parent, false)
            val item = shown[i]
            v.findViewById<ImageView>(R.id.icon).setImageDrawable(item.icon)
            v.findViewById<TextView>(R.id.name).text = item.label
            val sw = v.findViewById<SwitchCompat>(R.id.toggle)
            sw.textOn = ""; sw.textOff = ""; sw.showText = false
            sw.setOnCheckedChangeListener(null)
            sw.isChecked = item.pkg in blocked
            sw.setOnCheckedChangeListener { _, checked -> onToggle(item.pkg, checked) }
            return v
        }
    }
}
