package com.bg6.videohome

import android.app.Activity
import android.content.Intent
import android.content.pm.ResolveInfo
import android.graphics.Color
import android.media.AudioManager
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.FrameLayout
import android.widget.GridView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.VideoView

class MainActivity : Activity() {

    private lateinit var root: FrameLayout
    private lateinit var video: VideoView
    private var apps: List<ResolveInfo> = emptyList()
    private val pick = 1

    private val adapter = object : BaseAdapter() {
        override fun getCount() = apps.size
        override fun getItem(p: Int): Any = apps[p]
        override fun getItemId(p: Int): Long = p.toLong()
        override fun getView(p: Int, cv: View?, parent: ViewGroup?): View {
            val item = apps[p]
            val pm = packageManager
            val cell: LinearLayout
            if (cv == null) {
                cell = LinearLayout(this@MainActivity)
                cell.orientation = LinearLayout.VERTICAL
                cell.gravity = Gravity.CENTER_HORIZONTAL
                val icon = ImageView(this@MainActivity)
                cell.addView(icon, LinearLayout.LayoutParams(dp(48), dp(48)))
                val label = TextView(this@MainActivity)
                label.setTextColor(Color.WHITE)
                label.textSize = 12f
                label.maxLines = 1
                label.gravity = Gravity.CENTER
                label.setShadowLayer(4f, 0f, 0f, Color.BLACK)
                cell.addView(label, LinearLayout.LayoutParams(-2, -2))
            } else {
                cell = cv as LinearLayout
            }
            (cell.getChildAt(0) as ImageView).setImageDrawable(item.loadIcon(pm))
            (cell.getChildAt(1) as TextView).text = item.loadLabel(pm)
            return cell
        }
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        root = FrameLayout(this)
        root.setBackgroundColor(Color.BLACK)

        video = VideoView(this)
        root.addView(video, FrameLayout.LayoutParams(-1, -1, Gravity.CENTER))

        val grid = GridView(this)
        grid.numColumns = 4
        grid.verticalSpacing = dp(16)
        grid.setPadding(dp(8), dp(70), dp(8), dp(16))
        grid.clipToPadding = false
        grid.adapter = adapter
        grid.setOnItemClickListener { _, _, pos, _ ->
            val ai = apps[pos].activityInfo
            val i = Intent(Intent.ACTION_MAIN)
            i.addCategory(Intent.CATEGORY_LAUNCHER)
            i.setClassName(ai.packageName, ai.name)
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
            startActivity(i)
        }
        root.addView(grid, FrameLayout.LayoutParams(-1, -1))

        val btn = TextView(this)
        btn.text = "🎬 اختر فيديو"
        btn.textSize = 14f
        btn.setTextColor(Color.WHITE)
        btn.setBackgroundColor(Color.argb(150, 0, 0, 0))
        btn.setPadding(dp(14), dp(8), dp(14), dp(8))
        btn.setOnClickListener {
            val i = Intent(Intent.ACTION_OPEN_DOCUMENT)
            i.addCategory(Intent.CATEGORY_OPENABLE)
            i.type = "video/*"
            i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION)
            startActivityForResult(i, pick)
        }
        val lp = FrameLayout.LayoutParams(-2, -2, Gravity.TOP or Gravity.END)
        lp.setMargins(dp(12), dp(30), dp(12), 0)
        root.addView(btn, lp)

        setContentView(root)
    }

    override fun onStart() {
        super.onStart()
        val pm = packageManager
        val q = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        apps = pm.queryIntentActivities(q, 0)
            .filter { it.activityInfo.packageName != packageName }
            .sortedBy { it.loadLabel(pm).toString().lowercase() }
        adapter.notifyDataSetChanged()
        val s = getSharedPreferences("p", 0).getString("uri", null)
        if (s != null) play(Uri.parse(s))
    }

    override fun onStop() {
        video.stopPlayback()
        super.onStop()
    }

    private fun play(uri: Uri) {
        video.setOnPreparedListener { mp ->
            mp.isLooping = true
            mp.setVolume(0f, 0f)
            val vw = mp.videoWidth
            val vh = mp.videoHeight
            if (vw > 0 && vh > 0 && root.width > 0) {
                val s = maxOf(root.width.toFloat() / vw, root.height.toFloat() / vh)
                video.layoutParams = FrameLayout.LayoutParams((vw * s).toInt(), (vh * s).toInt(), Gravity.CENTER)
            }
            (getSystemService(AUDIO_SERVICE) as AudioManager).abandonAudioFocus(null)
            video.start()
        }
        video.setOnErrorListener { _, _, _ -> true }
        video.setVideoURI(uri)
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == pick && resultCode == RESULT_OK) {
            val u = data?.data ?: return
            try {
                contentResolver.takePersistableUriPermission(u, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            } catch (e: Exception) {
            }
            getSharedPreferences("p", 0).edit().putString("uri", u.toString()).apply()
        }
    }

    override fun onBackPressed() {
    }
}
