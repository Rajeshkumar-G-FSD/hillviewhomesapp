package com.hillviewhomes

import android.app.Application
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.hillviewhomes.ui.HillviewRoot
import com.hillviewhomes.ui.HillviewTheme

class HillviewApp : Application() {
    override fun onCreate() {
        super.onCreate()
        if (BuildConfig.FIREBASE_EMULATOR.isNotEmpty()) {
            FirebaseAuth.getInstance().useEmulator(BuildConfig.FIREBASE_EMULATOR, 9099)
            FirebaseFirestore.getInstance().useEmulator(BuildConfig.FIREBASE_EMULATOR, 8080)
        }
    }
}

class MainActivity : ComponentActivity() {
    private val vm: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen().setKeepOnScreenCondition { !vm.state.value.authKnown }
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { HillviewTheme { HillviewRoot(vm) } }
    }

    override fun onResume() {
        super.onResume()
        vm.refreshToday()
    }
}
