package de.tap.easy_xkcd.whatIfArticleViewer

import android.annotation.SuppressLint
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.graphics.Color
import android.os.FileUriExposedException
import android.text.method.LinkMovementMethod
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.view.animation.Animation
import android.view.animation.AnimationUtils
import android.webkit.JavascriptInterface
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.viewModels
import androidx.core.content.ContextCompat
import androidx.core.text.HtmlCompat
import androidx.core.view.MenuCompat
import androidx.lifecycle.lifecycleScope
import com.google.android.material.color.MaterialColors
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.BaseTransientBottomBar
import com.google.android.material.snackbar.Snackbar
import com.tap.xkcd_reader.R
import com.tap.xkcd_reader.databinding.ActivityWhatIfBinding
import dagger.hilt.android.AndroidEntryPoint
import de.tap.easy_xkcd.Activities.BaseActivity
import de.tap.easy_xkcd.misc.OnSwipeTouchListener
import de.tap.easy_xkcd.utils.ProgressDialog
import de.tap.easy_xkcd.utils.observe
import kotlinx.coroutines.launch
import timber.log.Timber

@AndroidEntryPoint
class WhatIfActivity : BaseActivity() {
    companion object {
        const val INTENT_NUMBER = "number"
    }

    val model: WhatIfArticleViewModel by viewModels()

    private lateinit var binding: ActivityWhatIfBinding

    private lateinit var progress: ProgressDialog

    // Animation to display when an article has been loaded
    var pendingAnimation: Animation? = null

    @SuppressLint("ClickableViewAccessibility")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityWhatIfBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupToolbar(findViewById(R.id.toolbar))

        progress = ProgressDialog(this, horizontal = false)
        model.loadingArticle.observe(this) {
            if (it) {
                progress.setTitle(R.string.loading_article)
                progress.show()
            } else {
                progress.dismiss()
            }
        }

        model.loadedArticle.observe(this) { article ->
            supportActionBar?.subtitle = article.article.title

            binding.web.loadDataWithBaseURL(
                "file:///android_asset/.",
                withThemeBackground(article.html),
                "text/html",
                "UTF-8",
                null
            )

            pendingAnimation?.let {
                binding.web.startAnimation(pendingAnimation)
                binding.web.visibility = View.VISIBLE
            }
        }

        binding.web.addJavascriptInterface(object : Any() {
            @JavascriptInterface
            fun performClick(alt: String?) {
                // JavaScript interface methods run on a background thread
                runOnUiThread { MaterialAlertDialogBuilder(this@WhatIfActivity).setMessage(alt).show() }
            }
        }, "img")

        binding.web.addJavascriptInterface(object : Any() {
            @JavascriptInterface
            fun performClick(n: String) = runOnUiThread {
                if (model.loadedArticle.value.number == 141 && n == "2") { //This footnote contains an image
                    MaterialAlertDialogBuilder(this@WhatIfActivity)
                        .setMessage("Here's an image which is great for annoying a few specific groups of people:")
                        .setView(ImageView(this@WhatIfActivity).apply {
                            setImageResource(R.mipmap.brda)
                            scaleType = ImageView.ScaleType.CENTER_INSIDE
                            adjustViewBounds = true
                            maxHeight = 250
                        })
                        .show()
                } else {
                    Timber.d("Refs: ${model.loadedArticle.value.refs}")
                    MaterialAlertDialogBuilder(this@WhatIfActivity)
                        .setMessage(HtmlCompat.fromHtml(
                            model.loadedArticle.value.refs.getOrNull(n.toInt()) ?: "",
                            HtmlCompat.FROM_HTML_MODE_COMPACT
                        ))
                        .show()
                        .findViewById<TextView>(android.R.id.message)?.movementMethod =
                        LinkMovementMethod.getInstance() //enable hyperlinks
                }
            }
        }, "ref")

        binding.web.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                openUrl(request.url)
                return true
            }

            // Still needed before Android 7.0
            @Suppress("OVERRIDE_DEPRECATION")
            override fun shouldOverrideUrlLoading(view: WebView, url: String): Boolean {
                openUrl(Uri.parse(url))
                return true
            }

            private fun openUrl(url: Uri) {
                val intent = Intent(Intent.ACTION_VIEW, url)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                    try {
                        startActivity(intent)
                    } catch (e: FileUriExposedException) {
                        Timber.e(e)
                    }
                } else {
                    startActivity(intent)
                }
            }

            override fun onPageFinished(view: WebView, url: String) {
                if (sharedPrefs.showWhatifTip) {
                    Snackbar.make(
                        findViewById(android.R.id.content),
                        R.string.what_if_tip,
                        BaseTransientBottomBar.LENGTH_LONG
                    )
                        .setAction(R.string.got_it) { sharedPrefs.showWhatifTip = false }
                        .show()
                }
            }
        }

        binding.web.settings.builtInZoomControls = true
        binding.web.settings.useWideViewPort = true
        binding.web.settings.javaScriptEnabled = true
        binding.web.settings.displayZoomControls = false
        binding.web.settings.loadWithOverviewMode = true
        binding.web.settings.textZoom = settings.getZoom(binding.web.settings.textZoom)
        binding.web.settings.allowFileAccess = true

        // These are needed for MathJax
        binding.web.settings.domStorageEnabled = true
        // No replacement short of serving the assets through WebViewAssetLoader
        @Suppress("DEPRECATION")
        binding.web.settings.allowUniversalAccessFromFileURLs = true

        binding.web.setOnTouchListener(object : OnSwipeTouchListener(this@WhatIfActivity) {
            override fun onSwipeRight() {
                if (sharedPrefs.swipeEnabled && model.hasNextArticle.value) {
                    showPreviousArticle()
                }
            }

            override fun onSwipeLeft() {
                if (sharedPrefs.swipeEnabled && model.hasPreviousArticle.value) {
                    showNextArticle()
                }
            }
        })
    }

    override fun onRestoreInstanceState(savedInstanceState: Bundle) {
        binding.web.restoreState(savedInstanceState)
        super.onRestoreInstanceState(savedInstanceState)
    }

    /** With dynamic colors, the article is drawn on the background of the app instead of the one of its CSS */
    private fun withThemeBackground(html: String): String {
        if (!appTheme.dynamicColors) return html
        val color = MaterialColors.getColor(this, android.R.attr.colorBackground, Color.BLACK)
        val css = "#entry-wrapper { background-color: #%06X; }".format(color and 0xFFFFFF)
        return html.replaceFirst("</head>", "<style>$css</style></head>")
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.menu_what_if, menu)
        menu.findItem(R.id.action_night_mode).isChecked = appTheme.nightThemeEnabled
        menu.findItem(R.id.action_swipe).isChecked = sharedPrefs.swipeEnabled
        MenuCompat.setGroupDividerEnabled(menu, true)
        return true
    }

    override fun onPrepareOptionsMenu(menu: Menu): Boolean {
        fun MenuItem.enableOrGrayOut(enabled: Boolean) {
            isEnabled = enabled
            icon?.alpha = if (enabled) 250 else 130
        }

        model.hasPreviousArticle.observe(this) {
            menu.findItem(R.id.action_back).enableOrGrayOut(it)
        }
        model.hasNextArticle.observe(this) {
            menu.findItem(R.id.action_next).enableOrGrayOut(it)
        }

        if (menu.findItem(R.id.action_swipe).isChecked) {
            menu.findItem(R.id.action_back).isVisible = false
            menu.findItem(R.id.action_next).isVisible = false
        }

        model.isFavorite.observe(this) { isFavorite ->
            menu.findItem(R.id.action_favorite).setIcon(
                ContextCompat.getDrawable(
                    this,
                    if (isFavorite) R.drawable.ic_favorite_on_24dp else R.drawable.ic_favorite_off_24dp
                )
            ).setTitle(if (isFavorite) R.string.action_favorite else R.string.action_favorite_remove)
        }

        return super.onPrepareOptionsMenu(menu)
    }

    fun showNextArticle() {
        model.showNextArticle()
        binding.web.startAnimation(AnimationUtils.loadAnimation(this, R.anim.slide_out_left))
        binding.web.visibility = View.INVISIBLE
        pendingAnimation = AnimationUtils.loadAnimation(this, R.anim.slide_in_right)
    }

    fun showPreviousArticle() {
        model.showPreviousArticle()
        binding.web.startAnimation(AnimationUtils.loadAnimation(this, R.anim.slide_out_right))
        binding.web.visibility = View.INVISIBLE
        pendingAnimation = AnimationUtils.loadAnimation(this, R.anim.slide_in_left)
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        when (item.itemId) {
            R.id.action_next -> {
                showNextArticle()
                return true
            }
            R.id.action_back -> {
                showPreviousArticle()
                return true
            }
            R.id.action_night_mode -> {
                item.isChecked = !item.isChecked
                appTheme.nightThemeEnabled = item.isChecked
                setResult(RESULT_OK)
                finish()
                startActivity(intent)
                return true
            }
            R.id.action_swipe -> {
                item.isChecked = !item.isChecked
                sharedPrefs.swipeEnabled = !sharedPrefs.swipeEnabled

                // Next/Prev buttons are only visible if swipe is disabled, so reload the menu
                invalidateOptionsMenu()
                return true
            }
            R.id.action_browser -> {
                startActivity(model.openArticleInBrowser())
                return true
            }

            R.id.action_share -> {
                startActivity(model.shareArticle())
                return true
            }

            R.id.action_random -> {
                model.showRandomArticle()
                return true
            }

            R.id.action_favorite -> {
                model.toggleArticleFavorite()
                return true
            }

            R.id.action_thread -> {
                lifecycleScope.launch {
                    progress.setTitle(R.string.loading_thread)
                    progress.show()

                    val url = model.getRedditThread()

                    progress.dismiss()
                    if (url == null) {
                        Toast.makeText(
                            this@WhatIfActivity,
                            resources.getString(R.string.thread_not_found),
                            Toast.LENGTH_SHORT
                        ).show()
                    } else {
                        startActivity(Intent(Intent.ACTION_VIEW, url))
                    }
                }
                return true
            }
        }
        return super.onOptionsItemSelected(item)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        binding.web.saveState(outState)
        super.onSaveInstanceState(outState)
    }
}