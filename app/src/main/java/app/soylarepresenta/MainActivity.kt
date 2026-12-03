package app.soylarepresenta

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.util.Base64
import android.view.WindowInsets
import android.webkit.JavascriptInterface
import android.webkit.PermissionRequest
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import android.widget.Toast
import android.window.OnBackInvokedCallback
import android.window.OnBackInvokedDispatcher

class MainActivity : Activity() {
    private lateinit var web: WebView

    // Holds an OnBackInvokedCallback (Android 13+) while the page has history.
    private var backCallback: Any? = null

    // True from a failed load until the site loads again. Back then leaves the app.
    private var retryPageShown = false

    // A mic request from the page that is waiting for the Android permission dialog.
    private var pendingMicRequest: PermissionRequest? = null

    // A file picker opened by an <input type="file"> on the page.
    private var fileCallback: ValueCallback<Array<Uri>>? = null

    // A file the page wants to download, waiting for the user to choose where to save it.
    private var pendingDownload: ByteArray? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        web = WebView(this)
        web.settings.javaScriptEnabled = true
        web.settings.domStorageEnabled = true
        web.settings.mediaPlaybackRequiresUserGesture = false

        web.addJavascriptInterface(DownloadBridge(), "AndroidDownloads")

        web.webViewClient = object : WebViewClient() {
            private var loadFailed = false

            override fun onPageStarted(view: WebView, url: String, favicon: Bitmap?) {
                if (url.startsWith("http")) loadFailed = false
                view.evaluateJavascript(DOWNLOAD_HOOK, null)
            }

            // Once the site is back, drop the retry page and failed loads from
            // the history so Back never returns to "No connection".
            override fun onPageFinished(view: WebView, url: String) {
                view.evaluateJavascript(DOWNLOAD_HOOK, null)
                if (!retryPageShown || loadFailed || !url.startsWith("http")) return
                retryPageShown = false
                view.clearHistory()
                updateBackCallback()
            }

            override fun doUpdateVisitedHistory(view: WebView, url: String, isReload: Boolean) {
                updateBackCallback()
            }

            // Show a simple retry page instead of Chrome's error page when offline.
            override fun onReceivedError(view: WebView, request: WebResourceRequest, error: WebResourceError) {
                if (!request.isForMainFrame) return
                loadFailed = true
                retryPageShown = true
                updateBackCallback()
                view.loadDataWithBaseURL(
                    null,
                    """<html><body style="background:#1b1027;color:#fff;font-family:sans-serif;
                       text-align:center;padding-top:40vh">
                       <p>No connection.</p>
                       <button onclick="location.href='${getString(R.string.app_url)}'"
                       style="padding:12px 24px;font-size:16px">Retry</button></body></html>""",
                    "text/html", "utf-8", null
                )
            }
        }

        web.webChromeClient = object : WebChromeClient() {
            // getUserMedia({audio:true}) from the "Go live" button lands here.
            override fun onPermissionRequest(request: PermissionRequest) {
                runOnUiThread {
                    val wantsMic = request.resources.contains(PermissionRequest.RESOURCE_AUDIO_CAPTURE)
                    if (!wantsMic) { request.deny(); return@runOnUiThread }
                    if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
                        request.grant(arrayOf(PermissionRequest.RESOURCE_AUDIO_CAPTURE))
                    } else {
                        pendingMicRequest = request
                        requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), REQ_MIC)
                    }
                }
            }

            // <input type="file"> (audio file upload).
            override fun onShowFileChooser(
                view: WebView, callback: ValueCallback<Array<Uri>>, params: FileChooserParams
            ): Boolean {
                fileCallback?.onReceiveValue(null)
                fileCallback = callback
                return try {
                    startActivityForResult(params.createIntent(), REQ_FILE); true
                } catch (e: Exception) {
                    fileCallback = null; false
                }
            }
        }

        val root = FrameLayout(this)
        root.addView(web)
        // Android 15+ draws apps edge to edge: keep the page clear of the
        // system bars, display cutout and keyboard.
        if (Build.VERSION.SDK_INT >= 35) {
            root.setOnApplyWindowInsetsListener { view, insets ->
                val safe = insets.getInsets(
                    WindowInsets.Type.systemBars() or
                        WindowInsets.Type.displayCutout() or
                        WindowInsets.Type.ime()
                )
                view.setPadding(safe.left, safe.top, safe.right, safe.bottom)
                WindowInsets.CONSUMED
            }
        }
        setContentView(root)

        if (savedInstanceState == null) web.loadUrl(getString(R.string.app_url))
        else web.restoreState(savedInstanceState)
        updateBackCallback()
    }

    override fun onRequestPermissionsResult(code: Int, perms: Array<out String>, results: IntArray) {
        super.onRequestPermissionsResult(code, perms, results)
        if (code != REQ_MIC) return
        val req = pendingMicRequest ?: return
        pendingMicRequest = null
        if (results.isNotEmpty() && results[0] == PackageManager.PERMISSION_GRANTED)
            req.grant(arrayOf(PermissionRequest.RESOURCE_AUDIO_CAPTURE))
        else req.deny()
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQ_SAVE) {
            saveDownload(if (resultCode == RESULT_OK) data?.data else null)
            return
        }
        if (requestCode != REQ_FILE) return
        fileCallback?.onReceiveValue(WebChromeClient.FileChooserParams.parseResult(resultCode, data))
        fileCallback = null
    }

    // Called by DOWNLOAD_HOOK. Nothing is written until the user confirms in
    // Android's "Save as" screen, so no storage permission is needed.
    private inner class DownloadBridge {
        @JavascriptInterface
        fun save(name: String, mime: String, base64: String) {
            val bytes = try { Base64.decode(base64, Base64.DEFAULT) } catch (e: IllegalArgumentException) { return }
            runOnUiThread {
                pendingDownload = bytes
                val intent = Intent(Intent.ACTION_CREATE_DOCUMENT)
                    .addCategory(Intent.CATEGORY_OPENABLE)
                    .setType(mime.ifEmpty { "application/octet-stream" })
                    .putExtra(Intent.EXTRA_TITLE, name)
                try {
                    startActivityForResult(intent, REQ_SAVE)
                } catch (e: Exception) {
                    saveDownload(null)
                }
            }
        }
    }

    private fun saveDownload(target: Uri?) {
        val bytes = pendingDownload
        pendingDownload = null
        if (bytes == null || target == null) return
        val saved = try {
            contentResolver.openOutputStream(target)?.use { it.write(bytes) } != null
        } catch (e: Exception) {
            false
        }
        Toast.makeText(this, if (saved) "Saved" else "Could not save the file", Toast.LENGTH_SHORT).show()
    }

    private fun canGoBack() = web.canGoBack() && !retryPageShown

    // While registered, Back goes to the previous page. Otherwise the system
    // handles it and leaves the app.
    private fun updateBackCallback() {
        if (Build.VERSION.SDK_INT < 33) return
        val current = backCallback as OnBackInvokedCallback?
        if (canGoBack() && current == null) {
            val callback = OnBackInvokedCallback { web.goBack() }
            onBackInvokedDispatcher.registerOnBackInvokedCallback(
                OnBackInvokedDispatcher.PRIORITY_DEFAULT, callback
            )
            backCallback = callback
        } else if (!canGoBack() && current != null) {
            onBackInvokedDispatcher.unregisterOnBackInvokedCallback(current)
            backCallback = null
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState); web.saveState(outState)
    }

    // Android 12 and older. Newer versions use updateBackCallback(), so the
    // lint warning about this method does not apply.
    @SuppressLint("GestureBackNavigation")
    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        if (canGoBack()) web.goBack() else super.onBackPressed()
    }

    companion object {
        private const val REQ_MIC = 1
        private const val REQ_FILE = 2
        private const val REQ_SAVE = 3

        // A WebView ignores <a download href="blob:...">. Read the blob right away
        // (the site revokes its URL after the click) and pass it to DownloadBridge.
        private const val DOWNLOAD_HOOK = """
            (function () {
              if (window.__downloadHook) return;
              window.__downloadHook = true;
              var click = HTMLAnchorElement.prototype.click;
              HTMLAnchorElement.prototype.click = function () {
                if (!this.download || this.href.indexOf('blob:') !== 0) return click.call(this);
                var name = this.download;
                fetch(this.href).then(function (r) { return r.blob(); }).then(function (blob) {
                  var reader = new FileReader();
                  reader.onload = function () {
                    AndroidDownloads.save(name, blob.type, reader.result.split(',')[1] || '');
                  };
                  reader.readAsDataURL(blob);
                });
              };
            })();
        """
    }
}
