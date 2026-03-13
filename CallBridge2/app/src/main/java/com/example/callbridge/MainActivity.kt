package com.example.callbridge

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.telephony.TelephonyCallback
import android.telephony.TelephonyManager
import android.util.Log
import android.widget.TextView
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.app.ActivityCompat

class MainActivity : ComponentActivity() {

    private lateinit var telephonyManager: TelephonyManager

    private val requestPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { isGranted ->
            if (isGranted) {
                startCallListener()
            }
        }

    private val callStateListener by lazy {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            object : TelephonyCallback(), TelephonyCallback.CallStateListener {
                override fun onCallStateChanged(state: Int) {
                    when (state) {
                        TelephonyManager.CALL_STATE_RINGING -> {
                            Log.d("CALL_TEST", "Phone is ringing!")
                            sendToMac("Phone is ringing!")
                        }

                        TelephonyManager.CALL_STATE_OFFHOOK -> {
                            Log.d("CALL_TEST", "Call answered")
                            sendToMac("Call answered")
                        }

                        TelephonyManager.CALL_STATE_IDLE -> {
                            Log.d("CALL_TEST", "Call ended")
                            sendToMac("Call ended")
                        }
                    }
                }
            }
        } else {
            null
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Log.d("CALL_TEST", "App started")

        val textView = TextView(this).apply {
            text = getString(R.string.running_text)
            textSize = 24f
            setPadding(60, 200, 60, 60)
        }
        setContentView(textView)

        telephonyManager = getSystemService(TELEPHONY_SERVICE) as TelephonyManager

        if (ActivityCompat.checkSelfPermission(
                this,
                Manifest.permission.READ_PHONE_STATE
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissionLauncher.launch(Manifest.permission.READ_PHONE_STATE)
        } else {
            startCallListener()
        }
    }

    private fun startCallListener() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            callStateListener?.let {
                telephonyManager.registerTelephonyCallback(mainExecutor, it)
            }
        }
    }
    private fun sendToMac(message: String) {
        Thread {
            try {
                Log.d("CALL_TEST", "Sending to Mac: $message")
                val socket = java.net.Socket("10.21.0.159", 5050)
                val writer = java.io.PrintWriter(socket.getOutputStream(), true)
                writer.println(message)
                socket.close()
                Log.d("CALL_TEST", "Sent successfully")
            } catch (e: Exception) {
                Log.e("CALL_TEST", "Send failed: ${e.message}", e)
            }
        }.start()
    }
}