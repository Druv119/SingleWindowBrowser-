package com.example.singlewindowbrowser

import android.app.Activity
import android.os.Bundle
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.content.Context
import android.webkit.*
import android.widget.*
import android.net.Uri

class MainActivity : Activity() {

    private lateinit var webView: WebView
    private lateinit var addressBar: EditText
    private lateinit var progressBar: ProgressBar
    private lateinit var goButton: Button
    private lateinit var backButton: Button
    private lateinit var reloadButton: Button
    private lateinit var homeButton: Button

    private var homeUrl: String? = null
    private val prefs by lazy { getSharedPreferences("browser_settings", MODE_PRIVATE) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        buildInterface()
        configureWebView()

        val lastAddress = prefs.getString("last_address", null)
        if (!lastAddress.isNullOrBlank()) {
            loadAddress(lastAddress)
        } else {
            addressBar.requestFocus()
        }
    }

    private fun buildInterface() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.WHITE)
        }

        val addressRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(dp(8), dp(8), dp(8), dp(5))
            gravity = android.view.Gravity.CENTER_VERTICAL
        }

        addressBar = EditText(this).apply {
            hint = "Enter website address"
            singleLine = true
            textSize = 16f
            imeOptions = EditorInfo.IME_ACTION_GO
            inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_VARIATION_URI
            setSelectAllOnFocus(false)
            setPadding(dp(10), dp(8), dp(10), dp(8))
            background = roundedBackground(Color.rgb(245, 245, 245), dp(8))
        }

        goButton = makeButton("GO")
        addressRow.addView(addressBar, LinearLayout.LayoutParams(0, dp(46), 1f).apply {
            marginEnd = dp(6)
        })
        addressRow.addView(goButton, LinearLayout.LayoutParams(dp(62), dp(46)))

        val controls = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = android.view.Gravity.CENTER_VERTICAL
            setPadding(dp(8), 0, dp(8), dp(5))
        }
        backButton = makeButton("BACK")
        reloadButton = makeButton("RELOAD")
        homeButton = makeButton("HOME")
        controls.addView(backButton, LinearLayout.LayoutParams(0, dp(40), 1f).apply { marginEnd = dp(5) })
        controls.addView(reloadButton, LinearLayout.LayoutParams(0, dp(40), 1f).apply { marginEnd = dp(5) })
        controls.addView(homeButton, LinearLayout.LayoutParams(0, dp(40), 1f))

        progressBar = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = 100
            progress = 0
            visibility = View.GONE
        }

        webView = WebView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f
            )
        }

        root.addView(addressRow)
        root.addView(controls)
        root.addView(progressBar, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, dp(3)
        ))
        root.addView(webView)
        setContentView(root)

        goButton.setOnClickListener { submitAddress() }
        addressBar.setOnEditorActionListener { _, actionId, event ->
            if (actionId == EditorInfo.IME_ACTION_GO ||
                (event?.keyCode == KeyEvent.KEYCODE_ENTER && event.action == KeyEvent.ACTION_DOWN)) {
                submitAddress()
                true
            } else false
        }
        backButton.setOnClickListener {
            if (webView.canGoBack()) webView.goBack()
        }
        reloadButton.setOnClickListener { webView.reload() }
        homeButton.setOnClickListener {
            homeUrl?.let { loadAddress(it) }
        }
    }

    private fun configureWebView() {
        webView.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true

            // Keep multiple-window support enabled so new-window requests reach
            // WebChromeClient.onCreateWindow(), where they are explicitly rejected.
            setSupportMultipleWindows(true)
            javaScriptCanOpenWindowsAutomatically = false

            allowFileAccess = false
            allowContentAccess = false
            mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
            loadsImagesAutomatically = true
            builtInZoomControls = true
            displayZoomControls = false
            setSupportZoom(true)
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                safeBrowsingEnabled = true
            }
        }

        webView.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(
                view: WebView,
                request: WebResourceRequest
            ): Boolean {
                val scheme = request.url.scheme?.lowercase()
                // Only web addresses are loaded. Do not launch external apps.
                return scheme != "http" && scheme != "https"
            }

            override fun onPageStarted(view: WebView, url: String, favicon: android.graphics.Bitmap?) {
                addressBar.setText(url)
                backButton.isEnabled = view.canGoBack()
            }

            override fun onPageFinished(view: WebView, url: String) {
                addressBar.setText(url)
                backButton.isEnabled = view.canGoBack()
                progressBar.progress = 100
            }

            override fun onReceivedError(
                view: WebView,
                request: WebResourceRequest,
                error: WebResourceError
            ) {
                if (request.isForMainFrame) {
                    Toast.makeText(this@MainActivity, "Page could not be loaded: ${error.description}", Toast.LENGTH_LONG).show()
                }
            }

            override fun onReceivedSslError(
                view: WebView,
                handler: SslErrorHandler,
                error: android.net.http.SslError
            ) {
                // Never bypass certificate errors.
                handler.cancel()
                Toast.makeText(this@MainActivity, "Secure connection error. Page blocked.", Toast.LENGTH_LONG).show()
            }
        }

        webView.webChromeClient = object : WebChromeClient() {
            override fun onProgressChanged(view: WebView, newProgress: Int) {
                progressBar.progress = newProgress
                progressBar.visibility = if (newProgress in 1..99) View.VISIBLE else View.GONE
            }

            override fun onCreateWindow(
                view: WebView,
                isDialog: Boolean,
                isUserGesture: Boolean,
                resultMsg: android.os.Message
            ): Boolean {
                // Reject every request to create another window or tab.
                return false
            }
        }
    }

    private fun submitAddress() {
        val entered = addressBar.text.toString().trim()
        if (entered.isEmpty()) {
            addressBar.error = "Enter a website address"
            return
        }
        val url = normalizeAddress(entered)
        if (url == null) {
            addressBar.error = "Please enter a valid web address"
            return
        }
        hideKeyboard()
        addressBar.clearFocus()
        if (homeUrl == null) homeUrl = url
        loadAddress(url)
    }

    private fun normalizeAddress(value: String): String? {
        val candidate = if (value.contains("://")) value else "https://$value"
        return try {
            val uri = Uri.parse(candidate)
            if ((uri.scheme == "http" || uri.scheme == "https") && !uri.host.isNullOrBlank()) {
                candidate
            } else null
        } catch (_: Exception) {
            null
        }
    }

    private fun loadAddress(url: String) {
        homeUrl = homeUrl ?: url
        prefs.edit().putString("last_address", url).apply()
        webView.loadUrl(url)
    }

    private fun hideKeyboard() {
        val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
        imm.hideSoftInputFromWindow(addressBar.windowToken, 0)
    }

    private fun makeButton(label: String): Button {
        return Button(this).apply {
            text = label
            textSize = 12f
            isAllCaps = false
            minHeight = 0
            minimumHeight = 0
            setPadding(dp(4), 0, dp(4), 0)
        }
    }

    private fun roundedBackground(color: Int, radius: Int): GradientDrawable {
        return GradientDrawable().apply {
            setColor(color)
            cornerRadius = radius.toFloat()
        }
    }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()

    @Deprecated("Deprecated in Android API")
    override fun onBackPressed() {
        if (::webView.isInitialized && webView.canGoBack()) {
            webView.goBack()
        } else {
            super.onBackPressed()
        }
    }

    override fun onDestroy() {
        if (::webView.isInitialized) {
            webView.stopLoading()
            webView.destroy()
        }
        super.onDestroy()
    }
}
