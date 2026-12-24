package id.my.reikuroanime.app

import android.app.Activity
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import kotlin.random.Random

val OnbGold = Color(0xFF087BFF)

private const val PARALLAX_DISTANCE_DP = 400
private const val LAST_PAGE = 2

private data class Particle(val x: Float, val y: Float, val radius: Float, val phase: Float)

private fun PagerState.pageOffset(page: Int): Float =
    (currentPage - page) + currentPageOffsetFraction

private fun PagerState.fade(page: Int): Float =
    1f - abs(pageOffset(page)).coerceIn(0f, 1f)

private fun Modifier.parallax(state: PagerState, page: Int, factor: Float): Modifier =
    graphicsLayer {
        translationY = state.pageOffset(page) * PARALLAX_DISTANCE_DP.dp.toPx() * factor
    }

@Composable
fun OnboardingBackground(content: @Composable BoxScope.() -> Unit) {
    val view = LocalView.current
    DisposableEffect(view) {
        val window = (view.context as? Activity)?.window
        val controller = if (window != null) WindowCompat.getInsetsController(window, view) else null
        val prevStatus = controller?.isAppearanceLightStatusBars ?: true
        val prevNav = controller?.isAppearanceLightNavigationBars ?: true
        controller?.isAppearanceLightStatusBars = false
        controller?.isAppearanceLightNavigationBars = false
        onDispose {
            controller?.isAppearanceLightStatusBars = prevStatus
            controller?.isAppearanceLightNavigationBars = prevNav
        }
    }

    val time = rememberInfiniteTransition(label = "bg").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(9000, easing = LinearEasing), RepeatMode.Restart),
        label = "particles"
    )
    val particles = remember {
        val rnd = Random(7)
        List(12) {
            Particle(rnd.nextFloat(), rnd.nextFloat(), 2f + rnd.nextFloat() * 5f, rnd.nextFloat())
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF0C0C0C), Color(0xFF15110C), Color(0xFF111418))
                )
            )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                color = OnbGold.copy(alpha = 0.10f),
                radius = size.width * 0.6f,
                center = Offset(size.width, 0f)
            )
            drawCircle(
                color = Color(0xFF4A6FB5).copy(alpha = 0.10f),
                radius = size.width * 0.55f,
                center = Offset(0f, size.height)
            )
            val t = time.value
            val twoPi = 2f * PI.toFloat()
            for (p in particles) {
                val dy = sin((t + p.phase) * twoPi) * 14.dp.toPx()
                val dx = sin((t + p.phase) * twoPi + 1.3f) * 6.dp.toPx()
                drawCircle(
                    color = OnbGold.copy(alpha = 0.22f),
                    radius = p.radius.dp.toPx(),
                    center = Offset(size.width * p.x + dx, size.height * p.y + dy)
                )
            }
        }
        content()
    }
}

// startPage: 0 = mulai dari Welcome (pertama kali), 2 = mulai dari Login (sudah pernah onboarding).
@Composable
fun OnboardingScreen(
    startPage: Int,
    onReachedLogin: () -> Unit,
    onSession: (SessionResponse) -> Unit
) {
    val pagerState = rememberPagerState(initialPage = startPage, pageCount = { 3 })

    LaunchedEffect(pagerState.currentPage) {
        if (pagerState.currentPage == LAST_PAGE) onReachedLogin()
    }

    val hintBob = rememberInfiniteTransition(label = "hint").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1600, easing = LinearEasing), RepeatMode.Restart),
        label = "hintBob"
    )
    val hintAlpha by animateFloatAsState(
        targetValue = if (pagerState.currentPage < LAST_PAGE) 1f else 0f,
        label = "hintAlpha"
    )

    OnboardingBackground {
        VerticalPager(state = pagerState, modifier = Modifier.fillMaxSize()) { page ->
            when (page) {
                0 -> WelcomePage(pagerState)
                1 -> DisclaimerPage(pagerState)
                else -> Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            alpha = pagerState.fade(LAST_PAGE)
                            translationY = pagerState.pageOffset(LAST_PAGE) *
                                PARALLAX_DISTANCE_DP.dp.toPx() * 0.2f
                        }
                ) {
                    LoginPage(onSession = onSession)
                }
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            for (i in 0..LAST_PAGE) {
                val selected = pagerState.currentPage == i
                val dotHeight by animateDpAsState(
                    targetValue = if (selected) 28.dp else 6.dp,
                    label = "dotHeight"
                )
                val dotColor by animateColorAsState(
                    targetValue = if (selected) OnbGold else Color(0xFF5A5A5A),
                    label = "dotColor"
                )
                Box(
                    modifier = Modifier
                        .width(6.dp)
                        .height(dotHeight)
                        .clip(CircleShape)
                        .background(dotColor)
                )
            }
        }

        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 28.dp)
                .graphicsLayer {
                    alpha = hintAlpha
                    translationY = -sin(hintBob.value * 2f * PI.toFloat()) * 5.dp.toPx()
                },
            verticalAlignment = Alignment.CenterVertically
        ) {
            Canvas(modifier = Modifier.size(width = 16.dp, height = 9.dp)) {
                val chevron = Path().apply {
                    moveTo(0f, size.height)
                    lineTo(size.width / 2f, 0f)
                    lineTo(size.width, size.height)
                }
                drawPath(
                    chevron,
                    OnbGold,
                    style = Stroke(
                        width = 2.5.dp.toPx(),
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round
                    )
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = "Swipe ke atas untuk lanjut",
                color = Color(0xFF9E9E9E),
                fontSize = 16.sp
            )
        }
    }
}

@Composable
private fun WelcomePage(state: PagerState) {
    val bob = rememberInfiniteTransition(label = "mascot").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(3400, easing = LinearEasing), RepeatMode.Restart),
        label = "mascotBob"
    )
    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer { alpha = state.fade(0) }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 36.dp)
                .padding(bottom = 56.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Image(
                painter = painterResource(R.drawable.mascot),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .size(290.dp)
                    .parallax(state, 0, 0.35f)
                    .graphicsLayer {
                        val wave = sin(bob.value * 2f * PI.toFloat())
                        translationY = wave * 10.dp.toPx()
                        rotationZ = wave * 1.5f
                    }
            )
            Spacer(modifier = Modifier.height(24.dp))
            Column(
                modifier = Modifier.parallax(state, 0, 0.12f),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Selamat datang di Reikuro Anime",
                    color = Color.White,
                    fontSize = 30.sp,
                    lineHeight = 36.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(12.dp))
                Box(
                    modifier = Modifier
                        .width(56.dp)
                        .height(3.dp)
                        .background(OnbGold)
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "Temukan, tonton, dan pantau anime favoritmu dalam satu tempat.",
                    color = Color(0xFFB0B0B0),
                    fontSize = 17.sp,
                    lineHeight = 25.sp,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun DisclaimerPage(state: PagerState) {
    val bodyColor = Color(0xFFD0D0D0)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer { alpha = state.fade(1) }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(start = 28.dp, end = 40.dp)
                .padding(bottom = 56.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            WarningIcon(modifier = Modifier.parallax(state, 1, 0.35f))
            Spacer(modifier = Modifier.height(20.dp))
            Column(
                modifier = Modifier.parallax(state, 1, 0.12f),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Before You Begin",
                    color = Color.White,
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(18.dp))
                Text(
                    text = "Reikuro Anime adalah aplikasi tidak resmi yang menautkan ke konten anime yang tersedia di internet. Kami tidak menyimpan atau mengunggah video apa pun dan tidak bertanggung jawab atas keabsahan maupun keakuratannya. Semua merek dagang milik pemiliknya masing-masing.",
                    color = bodyColor,
                    fontSize = 15.sp,
                    lineHeight = 22.sp
                )
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = buildAnnotatedString {
                        append("Jika kamu pemilik hak cipta dan keberatan dengan suatu konten, hubungi kami di ")
                        withStyle(SpanStyle(color = OnbGold, fontWeight = FontWeight.Bold)) {
                            append("admin@reikuroanime.my.id")
                        }
                        append(". Permintaan yang sah akan kami tindak lanjuti.")
                    },
                    color = bodyColor,
                    fontSize = 15.sp,
                    lineHeight = 22.sp
                )
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "Dengan memakai aplikasi ini, kamu menyetujui pernyataan ini. Jika tidak setuju, silakan berhenti menggunakan aplikasi.",
                    color = bodyColor,
                    fontSize = 15.sp,
                    lineHeight = 22.sp
                )
            }
        }
    }
}

@Composable
private fun WarningIcon(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(84.dp)
            .clip(CircleShape)
            .background(OnbGold.copy(alpha = 0.18f)),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(40.dp)) {
            val path = Path().apply {
                moveTo(size.width / 2f, 0f)
                lineTo(size.width, size.height)
                lineTo(0f, size.height)
                close()
            }
            drawPath(path, OnbGold)
            drawPath(path, OnbGold, style = Stroke(width = 4.dp.toPx(), join = StrokeJoin.Round))
        }
        Text(
            text = "!",
            color = Color(0xFF1A1208),
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.offset(y = 5.dp)
        )
    }
}
