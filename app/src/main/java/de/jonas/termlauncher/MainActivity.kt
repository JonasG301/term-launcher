package de.jonas.termlauncher

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import de.jonas.termlauncher.ui.LauncherScreen

class MainActivity : ComponentActivity() {

    private val vm: LauncherViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)
        setContent { LauncherScreen(vm) }
    }

    /** Home-Taste, während der Launcher schon offen ist. */
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        vm.reset()
    }

    override fun onResume() {
        super.onResume()
        vm.onResume()
    }

    /** Beim Verlassen aufräumen, damit man immer auf einen leeren Homescreen zurückkommt. */
    override fun onStop() {
        super.onStop()
        vm.reset()
    }
}
