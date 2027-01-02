package online.eventeu.app.ads

import android.content.Context
import android.util.TypedValue
import android.view.Gravity
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdLoader
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.nativead.MediaView
import com.google.android.gms.ads.nativead.NativeAd
import com.google.android.gms.ads.nativead.NativeAdOptions
import com.google.android.gms.ads.nativead.NativeAdView

/**
 * Adaptive banner for suitable placements (not over core discovery or publishing controls). It is
 * as wide as its place, not as the screen: AdMob does not show a banner wider than its view.
 * While no unit has given an ad, the next one of [rotation] is tried.
 */
@Composable
fun BannerAd(modifier: Modifier = Modifier, rotation: AdRotation = AdUnits.banner) {
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val width = maxWidth.value.toInt()
        // A loaded banner cannot change its size, so a new width (rotation) needs a new one.
        key(width) {
            val turn = remember { rotation.start() }
            var unit by remember { mutableStateOf(turn.next()) }
            unit?.let { current ->
                // A banner keeps its unit for life, so the next unit needs a new one too.
                key(current) {
                    AndroidView(
                        modifier = Modifier.fillMaxWidth(),
                        factory = { ctx ->
                            AdView(ctx).apply {
                                adUnitId = current
                                setAdSize(AdSize.getCurrentOrientationAnchoredAdaptiveBannerAdSize(ctx, width))
                                adListener = object : AdListener() {
                                    private var shown = false
                                    override fun onAdLoaded() { shown = true }
                                    override fun onAdFailedToLoad(error: LoadAdError) {
                                        ctx.logAdNotLoaded("banner", current, error)
                                        // When only a refresh failed, the ad from before is still there.
                                        if (!shown) turn.nextAfter(error.code)?.let { unit = it }
                                    }
                                }
                                loadAd(AdRequest.Builder().build())
                            }
                        },
                        onRelease = { it.destroy() },
                    )
                }
            }
        }
    }
}

/** Asks the native units in turn. [onResult] gets null when none has an ad. */
fun loadNativeAd(context: Context, onResult: (NativeAd?) -> Unit) =
    AdUnits.native.load(onResult) { unit, onLoaded, onFailed ->
        AdLoader.Builder(context, unit)
            .forNativeAd(onLoaded)
            .withAdListener(object : AdListener() {
                override fun onAdFailedToLoad(error: LoadAdError) {
                    context.logAdNotLoaded("native", unit, error)
                    onFailed(error.code)
                }
            })
            .withNativeAdOptions(
                NativeAdOptions.Builder()
                    .setAdChoicesPlacement(NativeAdOptions.ADCHOICES_TOP_RIGHT)
                    .build(),
            )
            .build()
            .loadAd(AdRequest.Builder().build())
    }

/** The ad box between cards: a native ad from [stock], or a banner when there is none. */
@Composable
fun FeedAd(stock: AdStock<NativeAd>, label: String, modifier: Modifier = Modifier) {
    var ad by remember { mutableStateOf<NativeAd?>(null) }
    var noNative by remember { mutableStateOf(false) }
    LaunchedEffect(stock) {
        ad = stock.take()
        noNative = ad == null
    }
    DisposableEffect(Unit) { onDispose { ad?.destroy() } }
    if (noNative) BannerAd(modifier)
    val loaded = ad ?: return
    val textColor = MaterialTheme.colorScheme.onSurface.toArgb()
    val accent = MaterialTheme.colorScheme.primary.toArgb()
    Surface(modifier = modifier.fillMaxWidth(), tonalElevation = 1.dp, shape = MaterialTheme.shapes.medium) {
        Box(Modifier.padding(12.dp)) {
            AndroidView(
                modifier = Modifier.fillMaxWidth(),
                factory = { ctx -> buildNativeAdView(ctx, label, textColor, accent) },
                update = { view -> bind(view, loaded) },
            )
        }
    }
}

private fun Context.dp(v: Int) = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v.toFloat(), resources.displayMetrics).toInt()

private fun buildNativeAdView(ctx: Context, label: String, textColor: Int, accent: Int): NativeAdView {
    val root = NativeAdView(ctx)
    val column = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL }
    val badge = TextView(ctx).apply { text = label; setTextColor(accent); textSize = 11f }
    val row = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
    val icon = ImageView(ctx).apply { layoutParams = LinearLayout.LayoutParams(ctx.dp(40), ctx.dp(40)).apply { marginEnd = ctx.dp(8) } }
    val headline = TextView(ctx).apply { setTextColor(textColor); textSize = 16f; tag = "headline" }
    val media = MediaView(ctx)
    val body = TextView(ctx).apply { setTextColor(textColor); textSize = 13f; maxLines = 2; tag = "body" }
    val cta = Button(ctx).apply { isAllCaps = false; tag = "cta" }
    row.addView(icon)
    row.addView(headline, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
    column.addView(badge)
    column.addView(row)
    column.addView(media, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, ctx.dp(180)).apply { topMargin = ctx.dp(8) })
    column.addView(body)
    column.addView(cta)
    root.addView(column)
    root.headlineView = headline
    root.bodyView = body
    root.callToActionView = cta
    root.iconView = icon
    root.mediaView = media
    return root
}

private fun bind(view: NativeAdView, ad: NativeAd) {
    (view.headlineView as TextView).text = ad.headline
    (view.bodyView as TextView).apply { text = ad.body; visibility = if (ad.body == null) android.view.View.GONE else android.view.View.VISIBLE }
    (view.callToActionView as Button).apply { text = ad.callToAction; visibility = if (ad.callToAction == null) android.view.View.GONE else android.view.View.VISIBLE }
    (view.iconView as ImageView).apply {
        setImageDrawable(ad.icon?.drawable)
        visibility = if (ad.icon == null) android.view.View.GONE else android.view.View.VISIBLE
    }
    view.setNativeAd(ad)
}
