package de.fra_uas.fb2.mobiledevices.canariesadvisor

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Preview(showBackground = true)
@Composable
fun MainScreenPreview() {
    val labels = listOf(
        "... a quick arrival",
        "... a beach holiday",
        "... mountain biking",
        "... nightlife",
        "... tranquility",
        "... doing a circuit tour",
        "... surfing",
        "... diving",
        "... hiking"
    )
    val states = labels.mapIndexed { index, label ->
        QueryAttributeState(label = label, use = index != 2, value = if (index == 1) 4 else 1)
    }
    MaterialTheme {
        MainScreen(
            queryStates = states,
            recentIslandAdvice = "Recent Island Advice: none",
            onUseChanged = { _, _ -> },
            onValueChanged = { _, _ -> },
            onDoubleChanged = { _, _ -> },
            onReset = {},
            onStartRetrieval = {}
        )
    }
}

data class QueryAttributeState(
    val label: String,
    val use: Boolean = true,
    val value: Int = 1,
    val doubleWeight: Boolean = false
)

class MainActivity : ComponentActivity() {

    private val attributeLabels = listOf(
        "... a quick arrival",
        "... a beach holiday",
        "... mountain biking",
        "... nightlife",
        "... tranquility",
        "... doing a circuit tour",
        "... surfing",
        "... diving",
        "... hiking"
    )

    private lateinit var queryStates: SnapshotStateList<QueryAttributeState>
    private var recentIslandAdvice by mutableStateOf("")

    private val retrievalLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == Activity.RESULT_OK) {
                val bestIslandName = result.data?.getStringExtra("bestIslandName")
                if (!bestIslandName.isNullOrBlank()) {
                    recentIslandAdvice = "Recent Island Advice: $bestIslandName"
                }
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        queryStates = mutableStateListOf<QueryAttributeState>().apply {
            addAll(attributeLabels.map { QueryAttributeState(label = it) })
        }

        recentIslandAdvice = getString(R.string.recent_island_advice_none)

        setContent {
            MaterialTheme {
                MainScreen(
                    queryStates = queryStates,
                    recentIslandAdvice = recentIslandAdvice,
                    onUseChanged = { index, checked ->
                        val current = queryStates[index]
                        queryStates[index] = if (checked) {
                            current.copy(use = true)
                        } else {
                            current.copy(use = false, value = 1, doubleWeight = false)
                        }
                    },
                    onValueChanged = { index, value ->
                        val current = queryStates[index]
                        queryStates[index] = current.copy(value = value)
                    },
                    onDoubleChanged = { index, checked ->
                        val current = queryStates[index]
                        if (current.use) {
                            queryStates[index] = current.copy(doubleWeight = checked)
                        }
                    },
                    onReset = {
                        queryStates.clear()
                        queryStates.addAll(attributeLabels.map { QueryAttributeState(label = it) })
                    },
                    //Intent erstellen, Query-Werte als Extras hineingelegen, RetrieveAndResultActivity starten
                    onStartRetrieval = {
                        val intent = Intent(this, RetrieveAndResultActivity::class.java)
                        queryStates.forEachIndexed { index, state ->
                            intent.putExtra("attribute_${index}_use", state.use)
                            intent.putExtra("attribute_${index}_value", state.value)
                            intent.putExtra("attribute_${index}_double", state.doubleWeight)
                        }
                        //intent erstellt
                        retrievalLauncher.launch(intent)
                    }
                )
            }
        }
    }
}

@Composable
fun SquareToggle(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    color: Color,
    enabled: Boolean = true
) {
    val alpha = if (enabled) 1f else 0.4f
    Box(
        modifier = Modifier
            .size(18.dp)
            .border(2.dp, color.copy(alpha = alpha), RoundedCornerShape(2.dp))
            .background(if (checked) color.copy(alpha = alpha) else Color.Transparent, RoundedCornerShape(2.dp))
            .clickable(enabled = enabled) { onCheckedChange(!checked) }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@androidx.compose.runtime.Composable
fun MainScreen(
    queryStates: List<QueryAttributeState>,
    recentIslandAdvice: String,
    onUseChanged: (Int, Boolean) -> Unit,
    onValueChanged: (Int, Int) -> Unit,
    onDoubleChanged: (Int, Boolean) -> Unit,
    onReset: () -> Unit,
    onStartRetrieval: () -> Unit
) {
    val backgroundColor = Color(0xFFF1B92B)
    val titleColor = Color(0xFF0078D7)
    val useColor = Color(0xFF0078D7)
    val weightColor = Color(0xFFD81B60)
    val sliderActive = Color(0xFF6C56C9)
    val sliderInactive = Color(0xFF9E9E9E).copy(alpha = 0.5f)
    val resetColor = Color(0xFF8E8E93)
    val anySelected = queryStates.any { it.use }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundColor)
            .padding(horizontal = 16.dp)
            .navigationBarsPadding(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(48.dp))

        Text(
            text = stringResource(R.string.app_name),
            color = titleColor,
            fontSize = 40.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = stringResource(R.string.main_subtitle),
            color = Color.Black.copy(alpha = 0.7f),
            fontSize = 14.sp,
            textAlign = TextAlign.Start,
            lineHeight = 18.sp,
            modifier = Modifier.fillMaxWidth().padding(start = 56.dp)
        )

        Spacer(modifier = Modifier.height(16.dp))

        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.use_or_ignore),
                color = useColor,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.width(80.dp),
                textAlign = TextAlign.Start
            )
            Text(
                text = stringResource(R.string.double_weighted),
                color = weightColor,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.width(100.dp),
                textAlign = TextAlign.End
            )
        }

        Spacer(modifier = Modifier.height(4.dp))

        queryStates.forEachIndexed { index, state ->
            QueryAttributeRow(
                state = state,
                useColor = useColor,
                weightColor = weightColor,
                sliderActive = sliderActive,
                sliderInactive = sliderInactive,
                backgroundColor = backgroundColor,
                onUseChanged = { onUseChanged(index, it) },
                onValueChanged = { onValueChanged(index, it) },
                onDoubleChanged = { onDoubleChanged(index, it) }
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = recentIslandAdvice,
            color = titleColor,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(16.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 8.dp, end = 8.dp, bottom = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(
                onClick = onReset,
                colors = ButtonDefaults.buttonColors(
                    containerColor = resetColor,
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .weight(1f)
                    .height(42.dp),
                shape = RoundedCornerShape(24.dp)
            ) {
                Text(text = stringResource(R.string.reset), fontSize = 16.sp, fontWeight = FontWeight.Medium)
            }
            //klick wird ausgelöst
            Button(
                onClick = onStartRetrieval,
                enabled = anySelected,
                colors = ButtonDefaults.buttonColors(
                    containerColor = sliderActive,
                    contentColor = Color.White,
                    disabledContainerColor = Color.Gray.copy(alpha = 0.5f),
                    disabledContentColor = Color.White
                ),
                modifier = Modifier
                    .weight(1f)
                    .height(42.dp),
                shape = RoundedCornerShape(24.dp)
            ) {
                Text(text = stringResource(R.string.start_retrieval), fontSize = 16.sp, fontWeight = FontWeight.Medium)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@androidx.compose.runtime.Composable
fun QueryAttributeRow(
    state: QueryAttributeState,
    useColor: Color,
    weightColor: Color,
    sliderActive: Color,
    sliderInactive: Color,
    backgroundColor: Color,
    onUseChanged: (Boolean) -> Unit,
    onValueChanged: (Int) -> Unit,
    onDoubleChanged: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 1.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        //links box blau
        Box(modifier = Modifier.size(38.dp), contentAlignment = Alignment.Center) {
            SquareToggle(
                checked = state.use,
                onCheckedChange = onUseChanged,
                color = useColor
            )
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 4.dp)
        ) {
            Text(
                text = state.label,
                fontSize = 15.sp,
                color = if (state.use) Color.Black.copy(alpha = 0.7f) else Color.Black.copy(alpha = 0.3f)
            )
            //Festlegen bis vohin Slider geht
            Slider(
                value = state.value.toFloat(),
                onValueChange = { onValueChanged(it.toInt().coerceIn(1, 5)) },
                valueRange = 1f..5f,
                enabled = state.use,
                thumb = {
                    Box(
                        modifier = Modifier.size(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            Modifier
                                .size(if (state.use) 12.dp else 8.dp)
                                .background(backgroundColor, CircleShape)
                                .background(if (state.use) sliderActive else Color.Transparent, CircleShape)
                                .then(if (!state.use) Modifier.border(1.dp, sliderInactive, CircleShape) else Modifier)
                        )
                    }
                },
                track = { sliderState ->
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(24.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        // Inactive track
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(1.dp)
                                .background(Color.Black.copy(alpha = 0.05f))
                        )
                        // Active track
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(fraction = (sliderState.value - sliderState.valueRange.start) / (sliderState.valueRange.endInclusive - sliderState.valueRange.start))
                                .height(1.dp)
                                .background(if (state.use) sliderActive else Color.Transparent)
                        )
                    }
                },
                modifier = Modifier
                    .height(24.dp)
                    .fillMaxWidth()
            )
        }
        //box rot double
        Box(modifier = Modifier.size(38.dp), contentAlignment = Alignment.Center) {
            SquareToggle(
                checked = state.doubleWeight,
                onCheckedChange = onDoubleChanged,
                enabled = state.use,
                color = weightColor
            )
        }
    }
}
