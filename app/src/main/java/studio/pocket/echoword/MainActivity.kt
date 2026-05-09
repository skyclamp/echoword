package studio.pocket.echoword

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import studio.pocket.echoword.ui.EchoWordApp
import studio.pocket.echoword.ui.theme.EchoWordTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
                EchoWordTheme {
                    EchoWordApp((application as EchoWordApplication).container)
                }
            }
        }
}
