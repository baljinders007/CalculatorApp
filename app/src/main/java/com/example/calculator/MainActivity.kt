package com.example.calculator

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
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
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// रंगों की थीम (Modern Dark Palette)
private val BackgroundColor = Color(0xFF121214)
private val NumberButtonColor = Color(0xFF26262B)
private val ActionButtonColor = Color(0xFF3A3A42)
private val OperatorButtonColor = Color(0xFFFF9F0A)
private val ErrorColor = Color(0xFFFF5A5F)
private val SecondaryTextColor = Color(0xFF9A9AA3)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Status bar और navigation bar के साथ साफ edge-to-edge layout
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )

        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    background = BackgroundColor,
                    surface = BackgroundColor,
                    primary = OperatorButtonColor,
                    onBackground = Color.White,
                    onSurface = Color.White
                )
            ) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = BackgroundColor
                ) {
                    CalculatorScreen()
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

@Composable
fun CalculatorScreen() {
    var state by remember { mutableStateOf(CalculatorState()) }
    val scrollState = rememberScrollState()

    // लंबा नंबर टाइप होने पर display अपने आप दाईं ओर scroll हो
    LaunchedEffect(state.displayText) {
        scrollState.animateScrollTo(scrollState.maxValue)
    }

    val rows = remember {
        listOf(
            listOf(
                CalcButton("AC", ActionButtonColor) { CalculatorEngine.onClear() },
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

    // नंबर की लंबाई के हिसाब से font size छोटा/बड़ा करें
    val displayFontSize = when {
        state.displayText.length <= 8 -> 68.sp
        state.displayText.length <= 12 -> 50.sp
        state.displayText.length <= 16 -> 38.sp
        else -> 32.sp
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundColor)
            .safeDrawingPadding()
            .padding(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.Bottom
    ) {
        // ऊपर का Display एरिया (History + मुख्य संख्या + Live Preview)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(horizontal = 8.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.Bottom,
            horizontalAlignment = Alignment.End
        ) {
            if (state.history.isNotEmpty()) {
                Text(
                    text = state.history,
                    color = SecondaryTextColor,
                    fontSize = 24.sp,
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

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = state.preview,
                color = SecondaryTextColor,
                fontSize = 28.sp,
                fontWeight = FontWeight.Normal,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.End,
                modifier = Modifier.height(38.dp)
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        // नीचे का Keypad
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            rows.forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    row.forEach { button ->
                        CalculatorKey(
                            button = button,
                            modifier = Modifier
                                .weight(button.weight)
                                .height(78.dp),
                            onClick = { state = button.action(state) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CalculatorKey(
    button: CalcButton,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val haptic = LocalHapticFeedback.current

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(39.dp))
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
            fontSize = 30.sp,
            fontWeight = FontWeight.Medium,
            modifier = if (button.label == "0") Modifier.padding(start = 32.dp) else Modifier
        )
    }
}
