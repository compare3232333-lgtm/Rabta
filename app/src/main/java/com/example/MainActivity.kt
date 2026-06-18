package com.example

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import com.example.data.database.RabitaDatabase
import com.example.data.repository.RabitaRepository
import com.example.ui.RabitaApp
import com.example.ui.RabitaViewModel
import com.example.ui.theme.MyApplicationTheme

class MainActivity : ComponentActivity() {

    companion object {
        lateinit var currentContext: Context
            private set
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        currentContext = applicationContext
        enableEdgeToEdge()

        // Room Database & DAOs wiring
        val db = RabitaDatabase.getDatabase(applicationContext)
        val repository = RabitaRepository(
            contactDao = db.contactDao(),
            chatDao = db.chatDao(),
            messageDao = db.messageDao(),
            statusDao = db.statusDao(),
            channelDao = db.channelDao(),
            callHistoryDao = db.callHistoryDao()
        )
        val viewModel = RabitaViewModel(repository)

        setContent {
            // Theme state controller managed inside session
            var isDarkTheme by remember { mutableStateOf(true) }

            MyApplicationTheme(darkTheme = isDarkTheme) {
                Surface(
                    modifier = Modifier.fillMaxSize()
                ) {
                    RabitaApp(
                        viewModel = viewModel,
                        isDarkTheme = isDarkTheme,
                        onThemeToggle = { isDarkTheme = !isDarkTheme }
                    )
                }
            }
        }
    }
}
