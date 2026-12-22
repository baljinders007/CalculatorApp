package com.example.calculator

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.lifecycleScope
import com.google.android.gms.ads.MobileAds
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

// रंगों की थीम (BSB Modern Dark Palette)
private val BackgroundColor = Color(0xFF121214)
private val SurfaceElevatedColor = Color(0xFF1C1C20)
private val NumberButtonColor = Color(0xFF26262B)
private val SciButtonColor = Color(0xFF1E1E24)
private val ActionButtonColor = Color(0xFF3A3A42)
private val OperatorButtonColor = Color(0xFFFF9F0A)
private val ErrorColor = Color(0xFFFF5A5F)
private val SecondaryTextColor = Color(0xFF9A9AA3)
private val DividerColor = Color(0xFF2E2E35)

class MainActivity : ComponentActivity() {
    private var adsInitialized by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Google Mobile Ads SDK को background thread पर initialize करें
        lifecycleScope.launch(Dispatchers.IO) {
            MobileAds.initialize(this@MainActivity) {
                runOnUiThread {
                    adsInitialized = true
                }
            }
        }

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )

        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    background = BackgroundColor,
                    surface = SurfaceElevatedColor,
                    primary = OperatorButtonColor,
                    onBackground = Color.White,
                    onSurface = Color.White
                )
            ) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = BackgroundColor
                ) {
                    CalculatorScreen(showAdBanner = adsInitialized)
                }
            }
        }
    }
}

private data class CalcButton(
    val label: String,
    val background: Color,
    val contentColor: Color = Color.White,
    val weight: Float = 1f,
    val action: (CalculatorState) -> CalculatorState
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalculatorScreen(showAdBanner: Boolean) {
    val context = LocalContext.current
    var state by remember {
        mutableStateOf(CalculatorState(historyList = HistoryStorage.load(context)))
    }
    var showScientific by remember { mutableStateOf(false) }
    var showHistorySheet by remember { mutableStateOf(false) }
    val scrollState = rememberScrollState()

    // जब भी History बदले, फोन में सेव करें
    LaunchedEffect(state.historyList) {
        HistoryStorage.save(context, state.historyList)
    }

    // लंबा नंबर टाइप होने पर display अपने आप दाईं ओर scroll हो
    LaunchedEffect(state.displayText) {
        scrollState.animateScrollTo(scrollState.maxValue)
    }

    val scientificRows = remember {
        listOf(
            listOf(
                CalcButton("(", SciButtonColor, OperatorButtonColor) { CalculatorEngine.onOpenParen(it) },
                CalcButton(")", SciButtonColor, OperatorButtonColor) { CalculatorEngine.onCloseParen(it) },
                CalcButton("√", SciButtonColor) { CalculatorEngine.onFunction(it, "√(") },
                CalcButton("x²", SciButtonColor) { CalculatorEngine.onSquare(it) },
                CalcButton("^", SciButtonColor) { CalculatorEngine.onOperator(it, '^') },
                CalcButton("π", SciButtonColor) { CalculatorEngine.onConstantPi(it) }
            ),
            listOf(
                CalcButton("sin", SciButtonColor) { CalculatorEngine.onFunction(it, "sin(") },
                CalcButton("cos", SciButtonColor) { CalculatorEngine.onFunction(it, "cos(") },
                CalcButton("tan", SciButtonColor) { CalculatorEngine.onFunction(it, "tan(") },
                CalcButton("log", SciButtonColor) { CalculatorEngine.onFunction(it, "log(") },
                CalcButton("ln", SciButtonColor) { CalculatorEngine.onFunction(it, "ln(") },
                CalcButton("!", SciButtonColor) { CalculatorEngine.onFactorial(it) }
            )
        )
    }

    val mainRows = remember {
        listOf(
            listOf(
                CalcButton("AC", ActionButtonColor) { CalculatorEngine.onClear(it) },
                CalcButton("⌫", ActionButtonColor) { CalculatorEngine.onBackspace(it) },
                CalcButton("%", ActionButtonColor) { CalculatorEngine.onPercent(it) },
                CalcButton("÷", OperatorButtonColor) { CalculatorEngine.onOperator(it, '÷') }
            ),
            listOf(
                CalcButton("7", NumberButtonColor) { CalculatorEngine.onDigit(it, "7") },
                CalcButton("8", NumberButtonColor) { CalculatorEngine.onDigit(it, "8") },
                CalcButton("9", NumberButtonColor) { CalculatorEngine.onDigit(it, "9") },
                CalcButton("×", OperatorButtonColor) { CalculatorEngine.onOperator(it, '×') }
            ),
            listOf(
                CalcButton("4", NumberButtonColor) { CalculatorEngine.onDigit(it, "4") },
                CalcButton("5", NumberButtonColor) { CalculatorEngine.onDigit(it, "5") },
                CalcButton("6", NumberButtonColor) { CalculatorEngine.onDigit(it, "6") },
                CalcButton("−", OperatorButtonColor) { CalculatorEngine.onOperator(it, '−') }
            ),
            listOf(
                CalcButton("1", NumberButtonColor) { CalculatorEngine.onDigit(it, "1") },
                CalcButton("2", NumberButtonColor) { CalculatorEngine.onDigit(it, "2") },
                CalcButton("3", NumberButtonColor) { CalculatorEngine.onDigit(it, "3") },
                CalcButton("+", OperatorButtonColor) { CalculatorEngine.onOperator(it, '+') }
            ),
            listOf(
                CalcButton("0", NumberButtonColor, weight = 2f) { CalculatorEngine.onDigit(it, "0") },
                CalcButton(".", NumberButtonColor) { CalculatorEngine.onDecimal(it) },
                CalcButton("=", OperatorButtonColor) { CalculatorEngine.onEquals(it) }
            )
        )
    }

    // नंबर की लंबाई और Scientific mode के हिसाब से font size बदलें
    val displayFontSize = when {
        state.displayText.length <= 8 -> if (showScientific) 54.sp else 64.sp
        state.displayText.length <= 12 -> 42.sp
        state.displayText.length <= 18 -> 32.sp
        else -> 26.sp
    }

    val mainButtonHeight = if (showScientific) 58.dp else 68.dp
    val mainRowSpacing = if (showScientific) 8.dp else 10.dp

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundColor)
            .safeDrawingPadding(),
        verticalArrangement = Arrangement.Bottom
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.Bottom
        ) {
        // ऊपर की Bar: BSB Logo + Scientific और History बटन
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            BsbLogoBadge()

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TopPillButton(
                    label = if (showScientific) "Sci ●" else "Sci",
                    active = showScientific,
                    onClick = { showScientific = !showScientific }
                )
                TopPillButton(
                    label = if (state.historyList.isEmpty()) "History" else "History (${state.historyList.size})",
                    active = false,
                    onClick = { showHistorySheet = true }
                )
            }
        }

        // Display एरिया (History line + मुख्य संख्या + Live Preview)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.Bottom,
            horizontalAlignment = Alignment.End
        ) {
            if (state.history.isNotEmpty()) {
                Text(
                    text = state.history,
                    color = SecondaryTextColor,
                    fontSize = 20.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.End
                )
                Spacer(modifier = Modifier.height(6.dp))
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(scrollState),
                contentAlignment = Alignment.CenterEnd
            ) {
                Text(
                    text = state.displayText,
                    color = if (state.isError) ErrorColor else Color.White,
                    fontSize = displayFontSize,
                    fontWeight = FontWeight.Light,
                    maxLines = 1,
                    softWrap = false,
                    textAlign = TextAlign.End
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = if (state.preview.isNotEmpty()) "= ${state.preview}" else "",
                color = SecondaryTextColor,
                fontSize = 24.sp,
                fontWeight = FontWeight.Normal,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.End,
                modifier = Modifier.height(32.dp)
            )
        }

        // Scientific Mode की extra rows (खुलने और बंद होने पर smooth animation)
        AnimatedVisibility(
            visible = showScientific,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                scientificRows.forEach { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        row.forEach { button ->
                            CalculatorKey(
                                button = button,
                                modifier = Modifier
                                    .weight(button.weight)
                                    .height(46.dp),
                                fontSize = 16.sp,
                                cornerRadius = 16.dp,
                                onClick = { state = button.action(state) }
                            )
                        }
                    }
                }
            }
        }

        // मुख्य Keypad
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(mainRowSpacing)
        ) {
            mainRows.forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    row.forEach { button ->
                        CalculatorKey(
                            button = button,
                            modifier = Modifier
                                .weight(button.weight)
                                .height(mainButtonHeight),
                            fontSize = 28.sp,
                            cornerRadius = mainButtonHeight / 2,
                            onClick = { state = button.action(state) }
                        )
                    }
                }
            }
        }
        }

        // सबसे नीचे Google AdMob Test Banner Ad (buttons से अलग रखा गया)
        if (showAdBanner) {
            AdMobBanner()
        } else {
            Spacer(modifier = Modifier.height(54.dp))
        }
    }

    // History Bottom Sheet
    if (showHistorySheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showHistorySheet = false },
            sheetState = sheetState,
            containerColor = SurfaceElevatedColor,
            contentColor = Color.White
        ) {
            HistorySheetContent(
                entries = state.historyList,
                onSelect = { result ->
                    state = CalculatorEngine.onUseHistoryResult(state, result)
                    showHistorySheet = false
                },
                onClearAll = {
                    state = CalculatorEngine.onClearHistory(state)
                }
            )
        }
    }
}

/**
 * App के ऊपर दिखने वाला BSB Brand Logo Badge
 */
@Composable
private fun BsbLogoBadge() {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .background(SurfaceElevatedColor)
            .border(1.dp, OperatorButtonColor.copy(alpha = 0.65f), RoundedCornerShape(14.dp))
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(6.dp))
                .background(OperatorButtonColor)
                .padding(horizontal = 7.dp, vertical = 2.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "BSB",
                color = BackgroundColor,
                fontSize = 14.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 1.sp
            )
        }
        Spacer(modifier = Modifier.width(7.dp))
        Text(
            text = "CALC",
            color = Color.White.copy(alpha = 0.85f),
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 1.2.sp
        )
    }
}

@Composable
private fun TopPillButton(
    label: String,
    active: Boolean,
    onClick: () -> Unit
) {
    val bg = if (active) OperatorButtonColor else SurfaceElevatedColor
    val fg = if (active) BackgroundColor else Color.White
    val borderColor = if (active) OperatorButtonColor else DividerColor

    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(20.dp))
            .background(bg)
            .border(1.dp, borderColor, RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = fg,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
    }
}

@Composable
private fun HistorySheetContent(
    entries: List<HistoryEntry>,
    onSelect: (String) -> Unit,
    onClearAll: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(bottom = 28.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = "History",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Text(
                    text = "किसी भी हिसाब पर tap करके result दोबारा इस्तेमाल करें",
                    fontSize = 12.sp,
                    color = SecondaryTextColor
                )
            }

            if (entries.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(ErrorColor.copy(alpha = 0.16f))
                        .clickable(onClick = onClearAll)
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "Clear",
                        color = ErrorColor,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        HorizontalDivider(color = DividerColor)

        if (entries.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "अभी कोई History नहीं है",
                    color = SecondaryTextColor,
                    fontSize = 15.sp
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 360.dp)
            ) {
                items(entries) { entry ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelect(entry.result) }
                            .padding(vertical = 12.dp),
                        horizontalAlignment = Alignment.End
                    ) {
                        Text(
                            text = entry.expression,
                            color = SecondaryTextColor,
                            fontSize = 16.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "= ${entry.result}",
                            color = OperatorButtonColor,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    HorizontalDivider(color = DividerColor.copy(alpha = 0.6f))
                }
            }
        }
    }
}

@Composable
private fun CalculatorKey(
    button: CalcButton,
    modifier: Modifier = Modifier,
    fontSize: TextUnit,
    cornerRadius: Dp,
    onClick: () -> Unit
) {
    val haptic = LocalHapticFeedback.current

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(cornerRadius))
            .background(button.background)
            .clickable {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            },
        contentAlignment = if (button.label == "0") Alignment.CenterStart else Alignment.Center
    ) {
        Text(
            text = button.label,
            color = button.contentColor,
            fontSize = fontSize,
            fontWeight = FontWeight.Medium,
            modifier = if (button.label == "0") Modifier.padding(start = 30.dp) else Modifier
        )
    }
}
