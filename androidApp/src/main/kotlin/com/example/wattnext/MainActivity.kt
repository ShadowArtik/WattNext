package com.example.wattnext

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.wattnext.data.DatabaseDriverFactory

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        // На Android драйверу бази потрібен Context застосунку
        val driverFactory = DatabaseDriverFactory(applicationContext)

        setContent {
            App(driverFactory)
        }
    }
}
