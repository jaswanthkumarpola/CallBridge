package com.example.callbridge

import android.Manifest
import android.app.*
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.database.Cursor
import android.net.Uri
import android.os.Build
import android.os.IBinder
import android.provider.ContactsContract
import android.telephony.TelephonyManager
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import java.io.PrintWriter
import java.net.InetSocketAddress
import java.net.Socket

class CallBridgeService : Service() {

    private var phoneStateReceiver: BroadcastReceiver? = null

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        
        val notification = createNotification("CallBridge is active")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NOTIFICATION_ID, 
                notification, 
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
        
        registerPhoneStateReceiver()
        Log.d(TAG, "Service Started")
    }

    private fun registerPhoneStateReceiver() {
        phoneStateReceiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                if (intent.action == TelephonyManager.ACTION_PHONE_STATE_CHANGED) {
                    val state = intent.getStringExtra(TelephonyManager.EXTRA_STATE)
                    // EXTRA_INCOMING_NUMBER is available if app has READ_CALL_LOG permission
                    val number = intent.getStringExtra(TelephonyManager.EXTRA_INCOMING_NUMBER)
                    
                    Log.d(TAG, "Phone State Changed: $state, Number: $number")

                    when (state) {
                        TelephonyManager.EXTRA_STATE_RINGING -> {
                            val callerName = getContactName(number)
                            val msg = "Incoming call from: $callerName"
                            Log.d(TAG, msg)
                            sendToMac(msg)
                            updateNotification(msg)
                        }
                        TelephonyManager.EXTRA_STATE_OFFHOOK -> {
                            sendToMac("Call answered")
                            updateNotification("Active Call...")
                        }
                        TelephonyManager.EXTRA_STATE_IDLE -> {
                            sendToMac("Call ended")
                            updateNotification("Waiting for calls...")
                        }
                    }
                }
            }
        }
        
        val filter = IntentFilter(TelephonyManager.ACTION_PHONE_STATE_CHANGED)
        // System broadcasts like this don't strictly require RECEIVER_EXPORTED, but it's good practice for API 34+
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(phoneStateReceiver, filter, RECEIVER_EXPORTED)
        } else {
            registerReceiver(phoneStateReceiver, filter)
        }
    }

    private fun getContactName(phoneNumber: String?): String {
        if (phoneNumber.isNullOrEmpty()) return "Unknown Number"
        
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_CONTACTS) != PackageManager.PERMISSION_GRANTED) {
            Log.d(TAG, "Missing READ_CONTACTS permission")
            return phoneNumber
        }

        val uri = Uri.withAppendedPath(ContactsContract.PhoneLookup.CONTENT_FILTER_URI, Uri.encode(phoneNumber))
        val projection = arrayOf(ContactsContract.PhoneLookup.DISPLAY_NAME)
        
        return try {
            contentResolver.query(uri, projection, null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    cursor.getString(cursor.getColumnIndexOrThrow(ContactsContract.PhoneLookup.DISPLAY_NAME))
                } else {
                    phoneNumber
                }
            } ?: phoneNumber
        } catch (e: Exception) {
            Log.e(TAG, "Contact lookup error: ${e.message}")
            phoneNumber
        }
    }

    private fun sendToMac(message: String) {
        val prefs = getSharedPreferences("CallBridgePrefs", Context.MODE_PRIVATE)
        val ip = prefs.getString("ip_address", "10.21.0.159") ?: "10.21.0.159"
        val port = prefs.getInt("port", 5050)

        Thread {
            try {
                val socket = Socket()
                socket.connect(InetSocketAddress(ip, port), 3000)
                val writer = PrintWriter(socket.getOutputStream(), true)
                writer.println(message)
                socket.close()
                Log.d(TAG, "Sent to Mac: $message")
            } catch (e: Exception) {
                Log.e(TAG, "Failed to send to Mac: ${e.message}")
            }
        }.start()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "CallBridge Service Channel",
                NotificationManager.IMPORTANCE_LOW
            )
            val manager = getSystemService(NotificationManager::class.java)
            manager?.createNotificationChannel(channel)
        }
    }

    private fun createNotification(content: String): Notification {
        val notificationIntent = Intent(this, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            this, 0, notificationIntent,
            PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("CallBridge Active")
            .setContentText(content)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentIntent(pendingIntent)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setOngoing(true)
            .build()
    }

    private fun updateNotification(content: String) {
        val notification = createNotification(content)
        val manager = getSystemService(NotificationManager::class.java)
        manager?.notify(NOTIFICATION_ID, notification)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int = START_STICKY
    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        phoneStateReceiver?.let { unregisterReceiver(it) }
        super.onDestroy()
    }

    companion object {
        private const val TAG = "CallBridgeService"
        private const val CHANNEL_ID = "CallBridgeChannel"
        private const val NOTIFICATION_ID = 1
    }
}
