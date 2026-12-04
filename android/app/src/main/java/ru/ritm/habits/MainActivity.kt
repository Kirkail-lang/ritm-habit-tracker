package ru.ritm.habits

import android.app.Activity
import android.os.Bundle
import android.webkit.JavascriptInterface
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.LinearLayout
import android.widget.TextView
import android.graphics.Color
import android.view.Gravity

class MainActivity : Activity() {
    private lateinit var web: WebView
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        web = WebView(this)
        web.settings.javaScriptEnabled = true
        web.settings.domStorageEnabled = true
        web.settings.loadWithOverviewMode = true
        web.settings.useWideViewPort = true
        web.addJavascriptInterface(WidgetBridge(this), "RitmWidget")
        web.webViewClient = object : WebViewClient() {
            override fun onPageFinished(view: WebView, url: String) {
                super.onPageFinished(view, url)
                view.evaluateJavascript("""
                    (function(){
                      function sync(){ try { if(window.RitmWidget) window.RitmWidget.saveData(localStorage.getItem('ritm-v1') || ''); } catch(e){} }
                      sync();
                      var original=Storage.prototype.setItem;
                      Storage.prototype.setItem=function(k,v){ original.apply(this,arguments); if(k==='ritm-v1') sync(); };
                      document.addEventListener('visibilitychange',sync);
                    })();
                """.trimIndent(), null)
            }
        }
        setContentView(web)
        web.loadUrl("https://kirkail-lang.github.io/ritm-habit-tracker/")
    }
    override fun onBackPressed() {
        if (::web.isInitialized && web.canGoBack()) web.goBack() else super.onBackPressed()
    }
}
class WidgetBridge(private val activity: Activity) {
    @JavascriptInterface fun saveData(json: String) {
        activity.getSharedPreferences("ritm_widget", Activity.MODE_PRIVATE).edit().putString("data", json).apply()
        HabitWidgetProvider.updateAll(activity)
    }
}
