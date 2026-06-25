package de.fra_uas.fb2.mobiledevices.canariesadvisor

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.pow

// Beschreibt einen Fall aus der Case Base mit Namen, Attributwerten und Bild.
data class IslandCase(
    val name: String,
    val values: IntArray,
    @DrawableRes val imageResId: Int
)

// Speichert das Ergebnis des Retrievals mit Fall und Ähnlichkeitswert.
data class RetrievalResult(
    val islandCase: IslandCase,
    val similarity: Double
)

// Activity für Retrieval-Berechnung und Ergebnisanzeige.
class RetrieveAndResultActivity : ComponentActivity() {

    // Feste Case Base mit den sieben Kanareninseln und ihren Attributwerten.
    private val caseBase = listOf(
        IslandCase("Tenerife", intArrayOf(5, 5, 4, 5, 2, 4, 3, 3, 5), R.drawable.tenerife),
        IslandCase("Gran Canaria", intArrayOf(5, 5, 3, 5, 3, 4, 3, 3, 4), R.drawable.gran_canaria),
        IslandCase("Fuerteventura", intArrayOf(4, 5, 2, 2, 4, 2, 5, 3, 2), R.drawable.fuerteventura),
        IslandCase("Lanzarote", intArrayOf(4, 4, 2, 2, 4, 5, 4, 3, 3), R.drawable.lanzarote),
        IslandCase("La Palma", intArrayOf(2, 3, 2, 1, 5, 3, 2, 2, 5), R.drawable.la_palma),
        IslandCase("La Gomera", intArrayOf(1, 2, 1, 1, 5, 3, 1, 1, 5), R.drawable.la_gomera),
        IslandCase("El Hierro", intArrayOf(1, 2, 1, 1, 5, 2, 2, 5, 4), R.drawable.el_hierro)
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Arrays für die vom Hauptbildschirm übergebenen Query-Werte.
        val queryValues = IntArray(9)
        val queryUse = BooleanArray(9)
        val queryDouble = BooleanArray(9)

        // Liest alle neun Query-Attribute aus dem Intent aus.
        for (i in 0 until 9) {
            queryUse[i] = intent.getBooleanExtra("attribute_${i}_use", true)
            queryValues[i] = intent.getIntExtra("attribute_${i}_value", 1)
            queryDouble[i] = intent.getBooleanExtra("attribute_${i}_double", false)
        }

        // Berechnet für jeden Fall die globale Similarity und sortiert absteigend.
        //Query werden mit allen Inseln verglichen
        val results = caseBase.map { island ->
            RetrievalResult(
                islandCase = island,
                //hier vergleichen
                similarity = calculateGlobalSimilarity(
                    queryValues = queryValues,
                    queryUse = queryUse,
                    queryDouble = queryDouble,
                    caseValues = island.values
                )
            )
        }.sortedByDescending { it.similarity }

        // Bestimmt die höchste Similarity.
        val topSimilarity = results.first().similarity

        // Berücksichtigt Gleichstände, falls mehrere Inseln gleich gut passen.
        val bestResults = results.filter { it.similarity == topSimilarity }

        setContent {
            MaterialTheme {
                ResultScreen(
                    bestResults = bestResults,
                    results = results,
                    onDone = {
                        // Übergibt den Namen oder die Namen der besten Insel(n) zurück.
                        val bestNames = bestResults.joinToString(" or ") { it.islandCase.name }
                        val resultIntent = Intent()
                        resultIntent.putExtra("bestIslandName", bestNames)
                        setResult(Activity.RESULT_OK, resultIntent)
                        finish()
                    }
                )
            }
        }
    }


    //Berechnet die globale Similarity als gewichteten Durchschnitt aller aktiven Attribute.
    private fun calculateGlobalSimilarity(
        queryValues: IntArray,
        queryUse: BooleanArray,
        queryDouble: BooleanArray,
        caseValues: IntArray
    ): Double {
        var weightedSum = 0.0
        var weightSum = 0.0

        for (i in queryValues.indices) {
            // Ignorierte Attribute gehen nicht in die Berechnung ein.
            if (!queryUse[i]) continue

            // Für Attribut 2 und 3 gilt symmetrische Similarity, sonst Mindestanforderung.
            val localSimilarity = when (i) {
                //symmetric misst die Näche zwischen Inselwert und Query-Wert
                2, 3 -> symmetricSimilarity(queryValues[i], caseValues[i])
                //minimal erfüllt die Anforderung oder nicht
                else -> minimalRequirementSimilarity(queryValues[i], caseValues[i])
            }

            // Doppelt gewichtete Attribute zählen mit Gewicht 2.
            val weight = if (queryDouble[i]) 2.0 else 1.0
            weightedSum += weight * localSimilarity
            weightSum += weight
        }

        return if (weightSum == 0.0) 0.0 else weightedSum / weightSum
    }

    // Lokale Similarity für symmetrische Attribute: je kleiner die Differenz, desto besser.
    //bewertet wie nah Inselwert und Query-Wert beieinander liegen
    private fun symmetricSimilarity(query: Int, caseValue: Int): Double {
        val diff = abs(query - caseValue).toDouble()
        return max(0.0, 1.0 - diff / 4.0)
    }

    // Lokale Similarity für Mindestanforderungen:
    // Erfüllt der Fall die Anforderung, ist die Similarity 1.0, sonst fällt sie exponentiell ab.
    //gibt volle Ähnlichket wenn der Inselwert mindestens den Query-Wert efüllt
    private fun minimalRequirementSimilarity(query: Int, caseValue: Int): Double {
        return if (caseValue >= query) {
            1.0
        } else {
            0.5.pow((query - caseValue).toDouble())
        }
    }
}

// Baut den Ergebnisbildschirm mit bester Empfehlung und vollständiger Ergebnisliste auf.
@Composable
fun ResultScreen(
    bestResults: List<RetrievalResult>,
    results: List<RetrievalResult>,
    onDone: () -> Unit
) {
    val backgroundColor = Color(0xFF0078D7)
    val titleColor = Color(0xFFF1B92B)

    // Erster bester Fall für Score und Bildanzeige.
    val best = bestResults.first()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundColor)
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(48.dp))

        // Kurze Einleitung über dem Ergebnis.
        Text(
            text = stringResource(R.string.result_intro),
            color = Color.Black.copy(alpha = 0.3f),
            fontSize = 12.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(bottom = 16.dp)
        )

        // Gibt den Namen der besten Insel oder mehrere Namen bei Gleichstand aus.
        val namesText = bestResults.joinToString(" or ") { it.islandCase.name }
        Text(
            text = namesText,
            color = titleColor,
            fontSize = 32.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Überschrift für den Similarity-Score.
        Text(
            text = stringResource(R.string.score_label),
            color = titleColor,
            fontSize = 18.sp
        )

        // Zeigt den Score der besten Lösung in Prozent an.
        Text(
            text = String.format("%.1f%%", best.similarity * 100.0),
            color = titleColor,
            fontSize = 32.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(24.dp))

        // Zeigt das Bild der am besten passenden Insel.
        Surface(
            shape = RoundedCornerShape(0.dp),
            modifier = Modifier.size(220.dp),
            color = Color.Transparent
        ) {
            Image(
                painter = painterResource(id = best.islandCase.imageResId),
                contentDescription = stringResource(R.string.island_image_desc),
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Fit
            )
        }

        Spacer(modifier = Modifier.height(32.dp))

        // Bereich mit allen berechneten Ergebnissen und ihren Similarity-Werten.
        Surface(
            color = Color.White.copy(alpha = 0.3f),
            shape = RoundedCornerShape(0.dp),
            modifier = Modifier.width(280.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = stringResource(R.string.detailed_results),
                    color = Color.Black.copy(alpha = 0.6f),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Normal
                )

                Spacer(modifier = Modifier.height(4.dp))

                // Gibt alle Inseln mit ihrem jeweiligen Score aus.
                results.forEach {
                    Text(
                        text = "${it.islandCase.name}: ${String.format("%.1f%%", it.similarity * 100.0)}",
                        color = Color.Black.copy(alpha = 0.6f),
                        fontSize = 16.sp,
                        lineHeight = 22.sp
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(40.dp))

        // Button zum Abschließen und Zurückkehren zum Hauptbildschirm.
        Button(
            onClick = onDone,
            colors = ButtonDefaults.buttonColors(
                containerColor = Color(0xFF6C56C9),
                contentColor = Color.White
            ),
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier.width(150.dp).height(48.dp)
        ) {
            Text(
                text = stringResource(R.string.done),
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium
            )
        }

        Spacer(modifier = Modifier.height(24.dp))
    }
}