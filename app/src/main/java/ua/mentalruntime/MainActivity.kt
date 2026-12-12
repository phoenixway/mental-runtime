package ua.mentalruntime

import ua.mentalruntime.ui.MentalApp
import ua.mentalruntime.ui.MentalRuntimeTheme
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val store = Store(applicationContext)
        setContent { MentalRuntimeTheme { MentalApp(store) } }
    }
}
