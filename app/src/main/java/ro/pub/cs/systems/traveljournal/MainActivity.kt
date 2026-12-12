// Android launches the application through this Activity.
// It only prepares Compose and delegates the actual UI to TravelJournalApp.
package ro.pub.cs.systems.traveljournal

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import dagger.hilt.android.AndroidEntryPoint
import ro.pub.cs.systems.traveljournal.ui.TravelJournalApp
import ro.pub.cs.systems.traveljournal.ui.theme.TravelJournalTheme

// Hosts the Compose content; screen state and application logic belong outside the Activity.
@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            TravelJournalTheme {
                TravelJournalApp()
            }
        }
    }
}
