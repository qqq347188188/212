package com.hisense.aiassistant

import android.Manifest
import android.annotation.SuppressLint
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.util.Log
import android.view.KeyEvent
import android.view.View
import android.view.WindowInsetsController
import android.view.WindowManager
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat

/**
 * 海信电视 AI 助手 - 主 Activity
 *
 * 功能：
 * - WebView 加载本地 HTML 界面
 * - 遥控器 D-pad 导航支持
 * - Android 原生语音识别
 * - JavaScript 桥接
 */
class MainActivity : AppCompatActivity() {

    companion object {
        private const val TAG = "HisenseAI"
        private const val SPEECH_REQUEST_CODE = 1001
    }

    private lateinit var webView: WebView

    // 语音识别请求
    private val speechLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == RESULT_OK && result.data != null) {
            val results = result.data!!.getStringArrayListExtra(
                RecognizerIntent.EXTRA_RESULTS
            )
            if (!results.isNullOrEmpty()) {
                val transcript = results[0]
                Log.d(TAG, "语音识别结果: $transcript")
                // 通过 JS 接口把语音文本填入输入框
                webView.evaluateJavascript(
                    "javascript:if(window.setVoiceInput){window.setVoiceInput('$transcript')}"
                )
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // 保持屏幕常亮
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        // 沉浸式全屏
        setupImmersiveMode()

        // 创建 WebView 作为根视图
        webView = WebView(this)
        setContentView(webView)

        setupWebView()
        requestSpeechPermission()
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun setupWebView() {
        val settings = webView.settings
        settings.javaScriptEnabled = true
        settings.domStorageEnabled = true
        settings.allowFileAccess = true
        settings.allowContentAccess = true
        settings.mediaPlaybackRequiresUserGesture = false
        settings.mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
        settings.userAgentString = settings.userAgentString + " HisenseTV/1.0"

        webView.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(
                view: WebView?,
                request: WebResourceRequest?
            ): Boolean {
                // 外部链接用浏览器打开
                request?.url?.let {
                    if (it.scheme?.startsWith("http") == true &&
                        !it.host.toString().contains("192.168.") &&
                        !it.host.toString().contains("localhost")
                    ) {
                        startActivity(Intent(Intent.ACTION_VIEW, it))
                        return true
                    }
                }
                return false
            }
        }

        webView.webChromeClient = object : WebChromeClient() {
            override fun onConsoleMessage(message: String) {
                Log.d(TAG, "WebView Console: $message")
            }
        }

        // 添加 JS 接口
        webView.addJavascriptInterface(WebAppInterface(this), "Android")

        // 加载本地 HTML
        webView.loadUrl("file:///android_asset/index.html")
    }

    /**
     * JS 桥接接口 - 让网页可以调用原生功能
     */
    inner class WebAppInterface(private val context: MainActivity) {

        @JavascriptInterface
        fun showToast(message: String) {
            runOnUiThread {
                Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
            }
        }

        @JavascriptInterface
        fun startVoiceRecognition() {
            runOnUiThread {
                context.startVoiceRecognition()
            }
        }

        @JavascriptInterface
        fun getDeviceInfo(): String {
            val model = Build.MODEL ?: "Unknown"
            val manufacturer = Build.MANUFACTURER ?: "Unknown"
            val version = Build.VERSION.RELEASE ?: "Unknown"
            return "{\"model\":\"$model\",\"manufacturer\":\"$manufacturer\",\"version\":\"$version\"}"
        }
    }

    /**
     * 启动语音识别
     */
    private fun startVoiceRecognition() {
        if (SpeechRecognizer.isRecognitionAvailable(this)) {
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(
                    RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                    RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
                )
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, "zh-CN")
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_PROMPT, "请说出你的需求")
            }
            speechLauncher.launch(intent)
        } else {
            Toast.makeText(this, "设备不支持语音识别", Toast.LENGTH_LONG).show()
        }
    }

    /**
     * 请求语音权限
     */
    private fun requestSpeechPermission() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO)
            != PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    private val requestPermissionLauncher =
        registerForActivityResult(
            ActivityResultContracts.RequestPermission()
        ) { isGranted ->
            if (!isGranted) {
                Toast.makeText(
                    this,
                    "需要麦克风权限才能使用语音输入",
                    Toast.LENGTH_LONG
                ).show()
            }
        }

    /**
     * 沉浸式模式 - 隐藏状态栏
     */
    private fun setupImmersiveMode() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            window.setDecorFitsSystemWindows(false)
            val controller = window.insetsController
            controller?.let {
                it.hide(WindowInsets.Type.statusBars())
                it.systemBarsBehavior =
                    WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            }
        } else {
            @Suppress("DEPRECATION")
            window.decorView.systemUiVisibility = (
                View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                    or View.SYSTEM_UI_FLAG_FULLSCREEN
                    or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                    or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                    or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                    or View.SYSTEM_UI_FLAG_LAYOUT_STABLE
            )
        }
    }

    /**
     * 遥控器按键处理
     * 海信电视遥控器通过 D-pad 导航，WebView 默认支持，但增强体验：
     * - 方向键：焦点导航
     * - 确认键：触发点击
     * - 返回键：退出应用
     */
    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        return when (keyCode) {
            // 方向键交给 WebView 处理
            KeyEvent.KEYCODE_DPAD_UP,
            KeyEvent.KEYCODE_DPAD_DOWN,
            KeyEvent.KEYCODE_DPAD_LEFT,
            KeyEvent.KEYCODE_DPAD_RIGHT,
            KeyEvent.KEYCODE_DPAD_CENTER,
            KeyEvent.KEYCODE_ENTER -> {
                // 让 WebView 处理焦点导航
                if (event?.action == KeyEvent.ACTION_DOWN) {
                    webView.requestFocus()
                }
                super.onKeyDown(keyCode, event)
            }

            // 菜单键 - 打开设置
            KeyEvent.KEYCODE_MENU -> {
                webView.evaluateJavascript(
                    "javascript:if(window.toggleSettings){window.toggleSettings()}"
                )
                true
            }

            // 语音键 - 触发语音输入
            KeyEvent.KEYCODE_VOICE_ASSIST,
            KeyEvent.KEYCODE_SEARCH -> {
                startVoiceRecognition()
                true
            }

            // 返回键 - 交给 onBackPressed 统一处理
            KeyEvent.KEYCODE_BACK -> {
                super.onKeyDown(keyCode, event)
            }

            else -> super.onKeyDown(keyCode, event)
        }
    }

    override fun onBackPressed() {
        // 先让 WebView 处理（关闭设置面板等）
        webView.evaluateJavascript(
            "javascript:(function(){if(window.handleBack){return window.handleBack()?1:0}else{return 1}})()"
        ) { result ->
            // result 是 "1" 表示已处理（设置面板关闭），"0" 表示需要退出
            if (result?.trim() == "0") {
                @Suppress("DEPRECATION")
                super.onBackPressed()
            }
        }
        // 如果 JS 执行失败（页面未加载），直接退出
        if (webView.progress == 0) {
            @Suppress("DEPRECATION")
            super.onBackPressed()
        }
    }

    override fun onPause() {
        super.onPause()
        webView.onPause()
    }

    override fun onResume() {
        super.onResume()
        webView.onResume()
    }

    override fun onDestroy() {
        webView.destroy()
        super.onDestroy()
    }
}
