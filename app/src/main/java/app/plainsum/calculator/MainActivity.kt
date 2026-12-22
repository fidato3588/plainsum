package app.plainsum.calculator

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(SystemBarStyle.dark(Color.TRANSPARENT), SystemBarStyle.dark(Color.TRANSPARENT))
        val saved = getSharedPreferences("calculator", MODE_PRIVATE)
        setContent {
            var state by remember { mutableStateOf(Calculator.decode(saved.getString("state", null))) }
            CalculatorScreen(state) {
                state = it
                saved.edit().putString("state", it.encode()).apply()
            }
        }
    }
}
