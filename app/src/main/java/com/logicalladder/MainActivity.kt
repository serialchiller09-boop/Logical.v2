package com.logicalladder

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.ViewModelProvider
import com.logicalladder.data.local.LogicalDatabase
import com.logicalladder.data.repository.ProgressRepository
import com.logicalladder.data.repository.RoomSandboxProgramRepository
import com.logicalladder.ui.LogicalApp
import com.logicalladder.ui.theme.LogicalTheme
import com.logicalladder.ui.viewmodel.CertificationViewModel
import com.logicalladder.ui.viewmodel.LessonViewModel
import com.logicalladder.ui.viewmodel.LogicalViewModelFactory
import com.logicalladder.ui.viewmodel.MainViewModel
import com.logicalladder.ui.viewmodel.SandboxViewModel
import com.logicalladder.ui.viewmodel.TroubleshootingViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )

        val database = LogicalDatabase.getInstance(applicationContext)
        val dao = database.logicalDao()
        val repository = ProgressRepository(dao, database)
        val sandboxRepository = RoomSandboxProgramRepository(dao)
        val factory = LogicalViewModelFactory(repository, sandboxRepository)

        val mainViewModel = ViewModelProvider(this, factory)[MainViewModel::class.java]
        val lessonViewModel = ViewModelProvider(this, factory)[LessonViewModel::class.java]
        val sandboxViewModel = ViewModelProvider(this, factory)[SandboxViewModel::class.java]
        val troubleshootingViewModel = ViewModelProvider(this, factory)[TroubleshootingViewModel::class.java]
        val certificationViewModel = ViewModelProvider(this, factory)[CertificationViewModel::class.java]

        setContent {
            LogicalTheme {
                LogicalApp(
                    mainViewModel = mainViewModel,
                    lessonViewModel = lessonViewModel,
                    sandboxViewModel = sandboxViewModel,
                    troubleshootingViewModel = troubleshootingViewModel,
                    certificationViewModel = certificationViewModel
                )
            }
        }
    }
}
