package online.eventeu.app.ads

import android.content.Context
import android.util.TypedValue
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListState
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
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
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
import kotlinx.coroutines.suspendCancellableCoroutine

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

/** What an ad box between cards shows. */
sealed interface ListAd {
    fun destroy()

    class Native(val ad: NativeAd) : ListAd {
        override fun destroy() = ad.destroy()
    }

    class Banner(val view: AdView) : ListAd {
        override fun destroy() = view.destroy()
    }
}

/** A native ad from [stock], or a loaded banner of [width] dp when there is none; null when nobody has an ad. */
private suspend fun loadListAd(context: Context, stock: AdStock<NativeAd>, width: Int): ListAd? =
    stock.take()?.let { ListAd.Native(it) } ?: loadBanner(context, width)?.let { ListAd.Banner(it) }

/** Loads a banner before it has a place on the screen, so that its box has its full size from the start. */
private suspend fun loadBanner(context: Context, width: Int): AdView? = suspendCancellableCoroutine { caller ->
    AdUnits.banner.load<AdView>({ banner ->
        if (caller.isActive) caller.resume(banner) { _, unused, _ -> unused?.destroy() } else banner?.destroy()
    }) { unit, onLoaded, onFailed ->
        AdView(context).apply {
            adUnitId = unit
            setAdSize(AdSize.getCurrentOrientationAnchoredAdaptiveBannerAdSize(context, width))
            adListener = object : AdListener() {
                private var answered = false
                override fun onAdLoaded() {
                    if (answered) return
                    answered = true
                    onLoaded(this@apply)
                }
                override fun onAdFailedToLoad(error: LoadAdError) {
                    context.logAdNotLoaded("banner", unit, error)
                    // When only a refresh failed, the ad from before is still there.
                    if (answered) return
                    answered = true
                    destroy()
                    if (caller.isActive) onFailed(error.code)
                }
            }
            loadAd(AdRequest.Builder().build())
        }
    }
}

/**
 * The ads for a list of cards, loaded while [allowed]. [cards] are the keys of the cards and
 * [sideMargins] the space beside a card on both sides together.
 */
@Composable
fun rememberListAds(list: LazyListState, cards: List<String>, stock: AdStock<NativeAd>, sideMargins: Dp, allowed: Boolean): ListAds<ListAd> {
    val context = LocalContext.current
    val width = LocalConfiguration.current.screenWidthDp - sideMargins.value.toInt()
    // A loaded banner cannot change its size, so a new width (rotation) needs new ads.
    val ads = remember(context, width) { ListAds<ListAd> { it.destroy() } }
    DisposableEffect(ads) { onDispose { ads.destroyAll() } }
    LaunchedEffect(ads, cards, allowed) {
        if (allowed) ads.keepFilled(list, cards) { loadListAd(context, stock, width) }
    }
    return ads
}

/** The ad box between cards, labelled as an advertisement. */
@Composable
fun ListAdBox(ad: ListAd, label: String, modifier: Modifier = Modifier) = when (ad) {
    is ListAd.Native -> NativeAdBox(ad.ad, label, modifier)
    is ListAd.Banner -> AndroidView(
        modifier = modifier.fillMaxWidth(),
        factory = { ctx ->
            // The list takes the box away when it leaves the screen; the banner itself is used again.
            (ad.view.parent as? ViewGroup)?.removeView(ad.view)
            FrameLayout(ctx).apply {
                addView(ad.view, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, ad.view.adSize!!.getHeightInPixels(ctx)))
                ad.view.resume()
            }
        },
        onRelease = { box ->
            ad.view.pause()
            box.removeView(ad.view)
        },
    )
}

@Composable
private fun NativeAdBox(ad: NativeAd, label: String, modifier: Modifier) {
    val textColor = MaterialTheme.colorScheme.onSurface.toArgb()
    val accent = MaterialTheme.colorScheme.primary.toArgb()
    Surface(modifier = modifier.fillMaxWidth(), tonalElevation = 1.dp, shape = MaterialTheme.shapes.medium) {
        Box(Modifier.padding(12.dp)) {
            AndroidView(
                modifier = Modifier.fillMaxWidth(),
                factory = { ctx -> buildNativeAdView(ctx, label, textColor, accent) },
                update = { view -> bind(view, ad) },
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
