package com.example.bettingassistant

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.exp
import kotlin.math.pow

// --- DATA MODELS ---
enum class SportType(val displayName: String, val icon: String) {
    FOOTBALL("Football", "⚽"),
    BASKETBALL("Basketball", "🏀"),
    TENNIS("Tennis", "🎾"),
    AMERICAN_FOOTBALL("NFL", "🏈")
}

data class Team(
    val id: String,
    val name: String,
    val attackRating: Double,
    val defenseRating: Double
)

data class Fixture(
    val id: String,
    val sport: SportType,
    val homeTeam: Team,
    val awayTeam: Team,
    val matchTime: String,
    val leagueName: String
)

data class PredictionResult(
    val homeWinProbability: Float,
    val drawProbability: Float,
    val awayWinProbability: Float,
    val valueBetSuggestion: String
)

// --- PREDICTION ENGINE ---
object PredictionEngine {
    fun generatePrediction(fixture: Fixture): PredictionResult {
        return if (fixture.sport == SportType.FOOTBALL) {
            calculatePoisson(fixture)
        } else {
            calculateElo(fixture)
        }
    }

    private fun calculatePoisson(fixture: Fixture): PredictionResult {
        val homeXG = fixture.homeTeam.attackRating * fixture.awayTeam.defenseRating * 1.35
        val awayXG = fixture.awayTeam.attackRating * fixture.homeTeam.defenseRating * 1.35

        var homeWinProb = 0.0
        var drawProb = 0.0
        var awayWinProb = 0.0

        for (h in 0..5) {
            for (a in 0..5) {
                val pHome = (homeXG.pow(h) * exp(-homeXG)) / factorial(h)
                val pAway = (awayXG.pow(a) * exp(-awayXG)) / factorial(a)
                val jointProb = pHome * pAway

                when {
                    h > a -> homeWinProb += jointProb
                    h == a -> drawProb += jointProb
                    else -> awayWinProb += jointProb
                }
            }
        }

        val tip = when {
            homeWinProb > 0.55 -> "Value: Home Win"
            awayWinProb > 0.55 -> "Value: Away Win"
            drawProb > 0.30 -> "Value: Draw"
            else -> "High Risk"
        }

        return PredictionResult(homeWinProb.toFloat(), drawProb.toFloat(), awayWinProb.toFloat(), tip)
    }

    private fun calculateElo(fixture: Fixture): PredictionResult {
        val homeExp = fixture.homeTeam.attackRating / (fixture.homeTeam.attackRating + fixture.awayTeam.defenseRating)
        val awayExp = 1.0 - homeExp
        return PredictionResult(
            homeExp.toFloat(), 
            0.0f, 
            awayExp.toFloat(), 
            if (homeExp > 0.52) "Edge: Home" else "Edge: Away"
        )
    }

    private fun factorial(n: Int): Double {
        var fact = 1.0
        for (i in 1..n) fact *= i
        return fact
    }
}

// --- MAIN ACTIVITY & UI LAYOUT ---
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            BettingAppDashboard()
        }
    }
}

@Composable
fun BettingAppDashboard() {
    var selectedSport by remember { mutableStateOf(SportType.FOOTBALL) }

    val mockFixtures = remember {
        listOf(
            Fixture("1", SportType.FOOTBALL, Team("h1", "Arsenal", 1.4, 0.7), Team("a1", "Chelsea", 1.1, 1.0), "20:00", "Premier League"),
            Fixture("2", SportType.FOOTBALL, Team("h2", "Real Madrid", 1.6, 0.6), Team("a2", "Barcelona", 1.5, 0.8), "21:00", "La Liga"),
            Fixture("3", SportType.BASKETBALL, Team("h3", "Lakers", 1.1, 0.95), Team("a3", "Celtics", 1.2, 0.85), "01:30", "NBA"),
            Fixture("4", SportType.TENNIS, Team("h4", "Alcaraz", 1.3, 0.8), Team("a4", "Sinner", 1.25, 0.85), "15:00", "ATP Finals")
        )
    }

    val filteredList = mockFixtures.filter { it.sport == selectedSport }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0F172A))
            .padding(16.dp)
    ) {
        Text(
            text = "AI Betting Analytics",
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            modifier = Modifier.padding(bottom = 16.dp)
        )

        // Sport Category Selector
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(SportType.values()) { sport ->
                FilterChip(
                    selected = selectedSport == sport,
                    onClick = { selectedSport = sport },
                    label = { Text("${sport.icon} ${sport.displayName}") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = Color(0xFF2563EB),
                        selectedLabelColor = Color.White,
                        containerColor = Color(0xFF1E293B),
                        labelColor = Color.LightGray
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Fixture Cards List
        LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            items(filteredList) { fixture ->
                MatchCard(fixture = fixture)
            }
        }
    }
}

@Composable
fun MatchCard(fixture: Fixture) {
    val prediction = remember(fixture) { PredictionEngine.generatePrediction(fixture) }

    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(fixture.leagueName, color = Color.Gray, fontSize = 12.sp)
                Text(fixture.matchTime, color = Color(0xFF38BDF8), fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(fixture.homeTeam.name, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Text("VS", color = Color.Gray, fontSize = 12.sp)
                Text(fixture.awayTeam.name, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Probability Distribution Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .background(Color.DarkGray, RoundedCornerShape(4.dp))
            ) {
                Box(modifier = Modifier.fillMaxHeight().weight(prediction.homeWinProbability).background(Color(0xFF22C55E)))
                if (prediction.drawProbability > 0) {
                    Box(modifier = Modifier.fillMaxHeight().weight(prediction.drawProbability).background(Color(0xFFEAB308)))
                }
                Box(modifier = Modifier.fillMaxHeight().weight(prediction.awayWinProbability).background(Color(0xFFEF4444)))
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("${(prediction.homeWinProbability * 100).toInt()}% 1", color = Color(0xFF22C55E), fontSize = 11.sp)
                if (prediction.drawProbability > 0) {
                    Text("${(prediction.drawProbability * 100).toInt()}% X", color = Color(0xFFEAB308), fontSize = 11.sp)
                }
                Text("${(prediction.awayWinProbability * 100).toInt()}% 2", color = Color(0xFFEF4444), fontSize = 11.sp)
            }

            Spacer(modifier = Modifier.height(10.dp))

            Surface(color = Color(0xFF334155), shape = RoundedCornerShape(6.dp)) {
                Text(
                    text = "Tip: ${prediction.valueBetSuggestion}",
                    color = Color.White,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }
    }
}
