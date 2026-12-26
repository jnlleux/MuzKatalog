package kz.student.muzkatalog.ui.player

import android.annotation.SuppressLint
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.view.ViewGroup
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.LifecycleResumeEffect
import kotlinx.coroutines.delay
import kz.student.muzkatalog.domain.model.Track

/** Видео осынша уақытта дайын болмаса, келесі нұсқасына көшеміз: қара терезе тұрып қалмауы керек. */
private const val READY_TIMEOUT_MS = 12_000L

/** Видеоның уақыты. durationMs == 0 – видео әлі жүктелуде. */
data class VideoProgress(val positionMs: Long = 0L, val durationMs: Long = 0L, val isPlaying: Boolean = false)

/** Плеер бетіндегі батырмалар мен уақыт сызығы видеоны осы арқылы басқарады. */
class YoutubeController {
    internal var webView: WebView? = null

    fun play() = run("player.playVideo()")
    fun pause() = run("player.pauseVideo()")
    fun load(videoId: String) = webView?.evaluateJavascript("load('$videoId')", null)
    fun setSpeed(speed: Float) = webView?.evaluateJavascript("setSpeed($speed)", null)
    fun seekTo(positionMs: Long) = run("player.seekTo(${positionMs / 1000.0}, true)")

    private fun run(command: String) {
        webView?.evaluateJavascript("if (window.player && player.playVideo) $command", null)
    }
}

/**
 * YouTube-тың ресми плеері (IFrame Player API). Ережесі бойынша видео көрініп тұруы керек,
 * үстіне ештеңе қойылмайды және қолданба жабылса, тоқтайды.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun YoutubePlayer(
    videoId: String,
    speed: Float,
    controller: YoutubeController,
    onProgress: (VideoProgress) -> Unit,
    onEnded: () -> Unit,
    onError: () -> Unit,
    modifier: Modifier = Modifier
) {
    val currentOnProgress by rememberUpdatedState(onProgress)
    val currentOnEnded by rememberUpdatedState(onEnded)
    val currentOnError by rememberUpdatedState(onError)
    val currentId by rememberUpdatedState(videoId)
    val firstId = remember { videoId }
    var webView by remember { mutableStateOf<WebView?>(null) }
    var readyId by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(videoId) {
        currentOnProgress(VideoProgress())
        // WebView қайта жасалмайды: әйтпесе ән ауысқанда экран бір сәтке қарайып кетеді
        if (videoId != firstId || readyId != null) controller.load(videoId)
        delay(READY_TIMEOUT_MS)
        if (readyId != videoId) currentOnError()
    }
    LaunchedEffect(speed, webView) { controller.setSpeed(speed) }
    AndroidView(
        factory = { context ->
            WebView(context).apply {
                // Онсыз WebView биіктігін 0 деп есептейді де, видеоның орны қара болып қалады
                layoutParams = ViewGroup.LayoutParams(MATCH_PARENT, MATCH_PARENT)
                setBackgroundColor(Color.BLACK)
                webChromeClient = WebChromeClient()
                settings.javaScriptEnabled = true
                // Пайдаланушы трекке өзі басқан, сондықтан екінші рет басу талап етілмейді
                settings.mediaPlaybackRequiresUserGesture = false
                webViewClient = ExternalLinksClient
                addJavascriptInterface(
                    PlayerBridge(
                        // JavaScript басқа ағыннан шақырады, post оны main-ге көшіреді
                        onProgress = { id, progress ->
                            post {
                                // Алдыңғы әннің кешіккен хабары жаңасының уақытын бұзбауы керек
                                if (id == currentId) {
                                    readyId = id
                                    currentOnProgress(progress)
                                }
                            }
                        },
                        onEnded = { post { currentOnEnded() } },
                        onError = { post { currentOnError() } }
                    ),
                    "App"
                )
                // baseUrl – Referer: онсыз YouTube 153-қатені береді
                val origin = "https://${context.packageName}"
                loadDataWithBaseURL(origin, playerHtml(firstId, speed, origin), "text/html", "utf-8", null)
                webView = this
                controller.webView = this
            }
        },
        modifier = modifier,
        onRelease = { view ->
            webView = null
            if (controller.webView === view) controller.webView = null
            view.destroy()
        }
    )
    LifecycleResumeEffect(webView) {
        webView?.onResume()
        onPauseOrDispose {
            controller.pause()
            webView?.onPause()
        }
    }
}

private class PlayerBridge(
    private val onProgress: (String, VideoProgress) -> Unit,
    private val onEnded: () -> Unit,
    private val onError: () -> Unit
) {
    /** Секундпен келеді. */
    @JavascriptInterface
    fun progress(videoId: String, position: Double, duration: Double, isPlaying: Boolean) =
        onProgress(videoId, VideoProgress((position * 1000).toLong(), (duration * 1000).toLong(), isPlaying))

    @JavascriptInterface
    fun ended() = onEnded()

    @JavascriptInterface
    fun failed() = onError()
}

/** Плеердегі YouTube сілтемелері плеердің орнына емес, браузерде не YouTube қолданбасында ашылады. */
private object ExternalLinksClient : WebViewClient() {
    override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
        if (!request.isForMainFrame) return false
        view.context.openLink(request.url)
        return true
    }
}

/** videoId алдын ала тексерілген (11 әріп-сан), сондықтан HTML ішіне қауіпсіз қойылады. */
private fun playerHtml(videoId: String, speed: Float, origin: String) = """
<!DOCTYPE html>
<html>
<head>
<meta name="viewport" content="width=device-width, initial-scale=1">
<meta name="referrer" content="strict-origin-when-cross-origin">
<style>html, body { margin: 0; height: 100%; background: #000; overflow: hidden }
iframe { position: absolute; top: 0; left: 0; width: 100%; height: 100%; min-height: 200px }</style>
</head>
<body>
<div id="player"></div>
<script>
var player, isReady = false, wanted = '$videoId', speed = $speed;
function load(id) {
  wanted = id;
  if (isReady) player.loadVideoById(id);
}
function setSpeed(value) {
  speed = value;
  if (isReady) player.setPlaybackRate(value);
}
function report() {
  var state = player.getPlayerState();
  var data = player.getVideoData ? player.getVideoData() : null;
  App.progress(data && data.video_id || '', player.getCurrentTime() || 0, player.getDuration() || 0,
    state === YT.PlayerState.PLAYING || state === YT.PlayerState.BUFFERING);
}
function onYouTubeIframeAPIReady() {
  player = new YT.Player('player', {
    width: '100%', height: '100%', videoId: wanted,
    playerVars: {
      autoplay: 1, playsinline: 1, rel: 0, fs: 0, controls: 0, disablekb: 1, iv_load_policy: 3,
      origin: '$origin', widget_referrer: '$origin'
    },
    events: {
      onReady: function (e) {
        var first = '$videoId';
        isReady = true;
        if (wanted !== first) player.loadVideoById(wanted); else e.target.playVideo();
        setInterval(report, 500);
      },
      onStateChange: function (e) {
        // YouTube соңғы таңдалған жылдамдықты өзі есте сақтайды, сондықтан әр әнде өзіміздікін қоямыз
        if (e.data === YT.PlayerState.PLAYING && player.getPlaybackRate() !== speed) player.setPlaybackRate(speed);
        if (e.data === YT.PlayerState.ENDED) App.ended();
      },
      onError: function () { App.failed(); }
    }
  });
}
</script>
<script src="https://www.youtube.com/iframe_api" onerror="App.failed()"></script>
</body>
</html>
""".trimIndent()

/** Кілт жоқта не видео табылмаса: әнді YouTube-тың өзінде іздейді. */
fun Context.openInYoutube(track: Track) {
    openLink(
        Uri.parse("https://www.youtube.com/results").buildUpon()
            .appendQueryParameter("search_query", "${track.artistName} ${track.name}")
            .build()
    )
}

private fun Context.openLink(uri: Uri) {
    try {
        startActivity(Intent(Intent.ACTION_VIEW, uri))
    } catch (e: ActivityNotFoundException) {
        // Телефонда браузер де, YouTube да жоқ
    }
}
