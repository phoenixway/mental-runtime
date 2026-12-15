package ua.mentalruntime

import ua.mentalruntime.ui.MentalApp
import ua.mentalruntime.ui.MentalRuntimeTheme
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModelProvider
import android.app.Application

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val store = ViewModelProvider(this)[RuntimeViewModel::class.java].store
        setContent { MentalRuntimeTheme { MentalApp(store) } }
    }
}

class RuntimeViewModel(application: Application) : AndroidViewModel(application) {
    val store = Store(application)
}
