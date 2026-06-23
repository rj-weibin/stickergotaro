package com.stickergo.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.lifecycleScope
import com.stickergo.app.data.DefaultData
import com.stickergo.app.data.HistoryImporter
import com.stickergo.app.data.db.FamilyMemberDao
import com.stickergo.app.ui.navigation.StickerGoAppRoot
import com.stickergo.app.ui.theme.StickerGoTheme
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject lateinit var historyImporter: HistoryImporter
    @Inject lateinit var familyMemberDao: FamilyMemberDao

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        lifecycleScope.launch {
            historyImporter.importIfNeeded()
            ensureDefaultFamilyMembers()
        }

        setContent {
            StickerGoTheme {
                StickerGoAppRoot()
            }
        }
    }

    private suspend fun ensureDefaultFamilyMembers() {
        if (familyMemberDao.getCount() == 0) {
            familyMemberDao.upsertAll(DefaultData.defaultFamilyMembers)
        }
    }
}
