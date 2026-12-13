package com.vinyasvastha.bookmarkbrain

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.WindowInsets
import android.view.WindowInsetsController
import android.webkit.JavascriptInterface
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import android.window.OnBackInvokedDispatcher
import org.json.JSONArray
import org.json.JSONObject
import kotlin.concurrent.thread

/** Thin shell around app.html: storage, files, Share and links. The page does the rest. */
class MainActivity : Activity() {

    private lateinit var web: WebView
    private lateinit var store: Store
    private var pendingShare: JSONObject? = null
    private var pageReady = false
    private var pickedFile = ""
    private var exportText = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        store = Store(this)
        val root = FrameLayout(this)
        web = WebView(this)
        root.addView(web)
        setContentView(root)
        val night = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
        val bg = Color.parseColor(if (night) "#16171a" else "#f7f6f3")
        root.setBackgroundColor(bg)
        web.setBackgroundColor(bg)
        if (!night && Build.VERSION.SDK_INT >= 30) {
            val light = WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS or WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS
            window.insetsController?.setSystemBarsAppearance(light, light)
        }

        web.settings.javaScriptEnabled = true
        web.settings.domStorageEnabled = true
        web.settings.allowFileAccess = false
        web.settings.allowContentAccess = false
        web.webViewClient = object : WebViewClient() {
            // the page itself never navigates; any link goes to the phone's browser
            override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                openLink(request.url.toString()); return true
            }
        }
        web.addJavascriptInterface(Bridge(), "Android")

        if (Build.VERSION.SDK_INT >= 30) {
            root.setOnApplyWindowInsetsListener { v, insets ->
                val b = insets.getInsets(WindowInsets.Type.systemBars() or WindowInsets.Type.ime())
                v.setPadding(b.left, b.top, b.right, b.bottom)
                WindowInsets.CONSUMED
            }
        }
        if (Build.VERSION.SDK_INT >= 33) {
            onBackInvokedDispatcher.registerOnBackInvokedCallback(OnBackInvokedDispatcher.PRIORITY_DEFAULT) { goBack() }
        }
        takeShare(intent)
        // an https base address gives the page a normal web origin, which the AI service needs
        val page = assets.open("app.html").bufferedReader().use { it.readText() }
        web.loadDataWithBaseURL("https://appassets.androidplatform.net/", page, "text/html", "utf-8", null)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        takeShare(intent)
        if (pageReady) js("checkShare()")
    }

    /** A link shared from another app: the page opens the "Add" form with it. */
    private fun takeShare(i: Intent?) {
        if (i?.action != Intent.ACTION_SEND) return
        val text = i.getStringExtra(Intent.EXTRA_TEXT) ?: return
        val url = Regex("""https?://\S+""").find(text)?.value ?: text.trim()
        val title = i.getStringExtra(Intent.EXTRA_SUBJECT) ?: text.replace(url, "").trim()
        pendingShare = JSONObject().put("url", url).put("title", title.take(200))
    }

    @Deprecated("Only reached below API 33; newer versions use the OnBackInvokedCallback")
    override fun onBackPressed() = goBack()

    private fun goBack() = web.evaluateJavascript("handleBack()") { if (it != "true") finish() }

    private fun js(code: String) = runOnUiThread { web.evaluateJavascript(code, null) }

    private fun toast(msg: String) = js("toast(${JSONObject.quote(msg)})")

    private fun openLink(url: String) {
        if (!url.startsWith("http://") && !url.startsWith("https://")) return
        try {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        } catch (e: ActivityNotFoundException) {
            toast("No browser found")
        }
    }

    // the API key: app-private, and allowBackup is off
    private val keyPrefs get() = getSharedPreferences("byok", MODE_PRIVATE)

    /** Everything the page can ask for, as window.Android.* */
    inner class Bridge {
        @JavascriptInterface
        fun load(): String {
            pageReady = true
            return store.all().toString()
        }

        @JavascriptInterface
        fun add(item: String): String = store.add(JSONObject(item)).toString()

        @JavascriptInterface
        fun addMany(items: String): Int = store.addMany(JSONArray(items))

        @JavascriptInterface
        fun update(patches: String) = store.update(JSONArray(patches))

        @JavascriptInterface
        fun setCategories(list: String) = store.setCategories(list)

        @JavascriptInterface
        fun takeShared(): String = pendingShare?.toString().also { pendingShare = null } ?: ""

        @JavascriptInterface
        fun openUrl(url: String) = runOnUiThread { openLink(url) }

        @JavascriptInterface
        fun importFile() = runOnUiThread {
            val i = Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*")
            startActivityForResult(i, REQ_IMPORT)
        }

        @JavascriptInterface
        fun takeFile(): String = pickedFile.also { pickedFile = "" }

        @JavascriptInterface
        fun exportFile(name: String, text: String) = runOnUiThread {
            exportText = text
            val i = Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE)
                .setType("text/html").putExtra(Intent.EXTRA_TITLE, name)
            startActivityForResult(i, REQ_EXPORT)
        }

        @JavascriptInterface
        fun getKey(): String = keyPrefs.getString("api_key", "") ?: ""

        @JavascriptInterface
        fun setKey(key: String) {
            keyPrefs.edit().putString("api_key", key.trim()).commit()
        }

        @JavascriptInterface
        fun version(): String = BuildConfig.VERSION_NAME
    }

    private fun importFrom(uri: Uri) = thread {
        try {
            contentResolver.openInputStream(uri)?.use {
                val bytes = it.readBytes()
                require(bytes.size < 20 * 1024 * 1024)
                pickedFile = bytes.toString(Charsets.UTF_8)
            } ?: error("no stream")
            js("onFilePicked()")
        } catch (e: Exception) {
            toast("Couldn't read that file")
        }
    }

    private fun exportTo(uri: Uri) = thread {
        try {
            contentResolver.openOutputStream(uri, "wt")?.use { it.write(exportText.toByteArray()) } ?: error("no stream")
            toast("Bookmarks file saved")
        } catch (e: Exception) {
            toast("Couldn't save the file")
        }
    }

    @Deprecated("Plain Activity result API")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        val uri = data?.data
        if (resultCode != RESULT_OK || uri == null) return
        when (requestCode) {
            REQ_IMPORT -> importFrom(uri)
            REQ_EXPORT -> exportTo(uri)
        }
    }

    companion object {
        private const val REQ_IMPORT = 1
        private const val REQ_EXPORT = 2
    }
}
