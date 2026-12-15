package com.phantom.browser

import android.app.Activity
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import android.graphics.Typeface

class MainActivity : Activity() {
    private lateinit var webView: WebView
    private lateinit var addressBar: EditText
    private lateinit var homePanel: LinearLayout
    private lateinit var pageStatus: TextView

    private val background = Color.rgb(8, 11, 18)
    private val panel = Color.rgb(16, 28, 43)
    private val cyan = Color.rgb(0, 207, 255)
    private val white = Color.WHITE

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        buildBrowser()
    }

    private fun buildBrowser() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(this@MainActivity.background)
            setPadding(16, 14, 16, 8)
        }

        val header = TextView(this).apply {
            text = "👻  PHANTOM BROWSER"
            textSize = 20f
            setTextColor(cyan)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setPadding(8, 12, 8, 16)
        }
        root.addView(header, matchWrap())

        val addressRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setBackgroundColor(panel)
            setPadding(10, 4, 6, 4)
        }
        addressBar = EditText(this).apply {
            hint = "Поиск или введите адрес..."
            setHintTextColor(Color.LTGRAY)
            setTextColor(white)
            textSize = 15f
            setSingleLine(true)
            imeOptions = EditorInfo.IME_ACTION_GO
            setBackgroundColor(Color.TRANSPARENT)
            setSelectAllOnFocus(false)
            setOnEditorActionListener { _, action, _ ->
                if (action == EditorInfo.IME_ACTION_GO ||
                    action == EditorInfo.IME_ACTION_DONE) {
                    openAddress()
                    true
                } else false
            }
        }
        addressRow.addView(addressBar, LinearLayout.LayoutParams(0, dp(52), 1f))
        addressRow.addView(makeButton("GO") { openAddress() })
        root.addView(addressRow, matchWrap())

        pageStatus = TextView(this).apply {
            text = "Готов к работе"
            textSize = 12f
            setTextColor(Color.LTGRAY)
            setPadding(4, 8, 4, 8)
        }
        root.addView(pageStatus, matchWrap())

        homePanel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(8, 36, 8, 24)
        }
        val welcome = TextView(this).apply {
            text = "Добро пожаловать!"
            textSize = 25f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(white)
            gravity = Gravity.CENTER
        }
        homePanel.addView(welcome, matchWrap())
        val subtitle = TextView(this).apply {
            text = "Открой любой сайт через адресную строку"
            textSize = 14f
            setTextColor(Color.LTGRAY)
            gravity = Gravity.CENTER
            setPadding(8, 12, 8, 24)
        }
        homePanel.addView(subtitle, matchWrap())
        val shortcuts = listOf("YouTube" to "https://m.youtube.com",
            "Google" to "https://www.google.com",
            "GitHub" to "https://github.com",
            "Wikipedia" to "https://www.wikipedia.org")
        shortcuts.forEach { (name, url) ->
            val button = makeButton(name) { loadUrl(url) }
            homePanel.addView(button, LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(46)).apply {
                bottomMargin = dp(8)
            })
        }
        root.addView(homePanel, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))

        webView = WebView(this).apply {
            setBackgroundColor(this@MainActivity.background)
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.loadsImagesAutomatically = true
            settings.javaScriptCanOpenWindowsAutomatically = false
            settings.allowFileAccess = false
            settings.allowContentAccess = false
            settings.mixedContentMode = android.webkit.WebSettings.MIXED_CONTENT_NEVER_ALLOW
            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(
                    view: WebView?, request: WebResourceRequest?
                ): Boolean = false

                override fun onPageStarted(view: WebView?, url: String?, favicon: android.graphics.Bitmap?) {
                    pageStatus.text = "Загрузка страницы…"
                    if (!url.isNullOrBlank()) addressBar.setText(url)
                }

                override fun onPageFinished(view: WebView?, url: String?) {
                    pageStatus.text = "Страница загружена"
                    if (!url.isNullOrBlank()) addressBar.setText(url)
                }
            }
            webChromeClient = WebChromeClient()
        }
        root.addView(webView, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        webView.visibility = android.view.View.GONE

        val nav = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(0, 8, 0, 4)
        }
        nav.addView(makeButton("‹") { if (webView.canGoBack()) webView.goBack() })
        nav.addView(makeButton("⌂") { showHome() })
        nav.addView(makeButton("›") { if (webView.canGoForward()) webView.goForward() })
        nav.addView(makeButton("↻") { webView.reload() })
        root.addView(nav, matchWrap())

        setContentView(root)
    }

    private fun openAddress() {
        val input = addressBar.text.toString().trim()
        if (input.isEmpty()) return
        val url = when {
            input.startsWith("https://", true) || input.startsWith("http://", true) -> input
            input.contains(" ") || !input.contains(".") ->
                "https://duckduckgo.com/?q=" + android.net.Uri.encode(input)
            else -> "https://$input"
        }
        loadUrl(url)
    }

    private fun loadUrl(url: String) {
        homePanel.visibility = android.view.View.GONE
        webView.visibility = android.view.View.VISIBLE
        webView.loadUrl(url)
    }

    private fun showHome() {
        webView.stopLoading()
        webView.visibility = android.view.View.GONE
        homePanel.visibility = android.view.View.VISIBLE
        addressBar.setText("")
        pageStatus.text = "Главная страница"
    }

    private fun makeButton(label: String, action: () -> Unit) =
        Button(this).apply {
            text = label
            setTextColor(cyan)
            textSize = 14f
            setBackgroundColor(panel)
            setOnClickListener { action() }
        }

    private fun matchWrap() = LinearLayout.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()

    override fun onBackPressed() {
        if (::webView.isInitialized && webView.visibility == android.view.View.VISIBLE &&
            webView.canGoBack()) {
            webView.goBack()
        } else if (::webView.isInitialized &&
            webView.visibility == android.view.View.VISIBLE) {
            showHome()
        } else {
            super.onBackPressed()
        }
    }

    override fun onDestroy() {
        if (::webView.isInitialized) webView.destroy()
        super.onDestroy()
    }
}