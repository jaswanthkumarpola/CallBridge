package com.example.callbridge
import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import java.io.PrintWriter
import java.net.Socket

class MainActivity : ComponentActivity() {

    private lateinit var editIp: EditText
    private lateinit var editPort: EditText
    private lateinit var statusText: TextView
    private lateinit var lastLog: TextView

    private val requiredPermissions = mutableListOf(
        Manifest.permission.READ_PHONE_STATE,
        Manifest.permission.READ_CALL_LOG,
        Manifest.permission.READ_CONTACTS,
        Manifest.permission.INTERNET
    ).apply {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            add(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val allGranted = permissions.entries.all { it.value }
        if (allGranted) {
            startBridgeService()
        } else {
            Toast.makeText(this, getString(R.string.permissions_required), Toast.LENGTH_LONG).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        editIp = findViewById(R.id.editIp)
        editPort = findViewById(R.id.editPort)
        statusText = findViewById(R.id.statusText)
        lastLog = findViewById(R.id.lastLog)

        val prefs = getSharedPreferences("CallBridgePrefs", MODE_PRIVATE)
        editIp.setText(prefs.getString("ip_address", "10.21.0.159"))
        editPort.setText(prefs.getInt("port", 5050).toString())

        findViewById<Button>(R.id.btnSave).setOnClickListener {
            saveSettings()
            checkPermissionsAndStart()
        }

        findViewById<Button>(R.id.btnTest).setOnClickListener {
            testConnection()
        }
        
        updateStatus()
    }

    private fun saveSettings() {
        val ip = editIp.text.toString().trim()
        val port = editPort.text.toString().toIntOrNull() ?: 5050
        
        getSharedPreferences("CallBridgePrefs", MODE_PRIVATE).edit().apply {
            putString("ip_address", ip)
            putInt("port", port)
            apply()
        }
        Toast.makeText(this, getString(R.string.settings_saved), Toast.LENGTH_SHORT).show()
    }

    private fun checkPermissionsAndStart() {
        val missingPermissions = requiredPermissions.filter {
            ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
        }

        if (missingPermissions.isEmpty()) {
            startBridgeService()
        } else {
            permissionLauncher.launch(missingPermissions.toTypedArray())
        }
    }

    private fun startBridgeService() {
        val intent = Intent(this, CallBridgeService::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(intent)
        } else {
            startService(intent)
        }
        updateStatus()
    }

    private fun updateStatus() {
        statusText.text = getString(R.string.status_running)
        lastLog.text = getString(R.string.listening)
    }

    private fun testConnection() {
        val ip = editIp.text.toString().trim()
        val port = editPort.text.toString().toIntOrNull() ?: 5050
        
        lastLog.text = getString(R.string.testing_connection, ip)
        
        Thread {
            try {
                val socket = Socket(ip, port)
                val writer = PrintWriter(socket.getOutputStream(), true)
                writer.println("Test: Connection successful from Android!")
                socket.close()
                runOnUiThread {
                    lastLog.text = getString(R.string.connection_success)
                    Toast.makeText(this, getString(R.string.test_successful), Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                runOnUiThread {
                    lastLog.text = getString(R.string.connection_error, e.message ?: "Unknown error")
                    Toast.makeText(this, getString(R.string.test_failed), Toast.LENGTH_SHORT).show()
                }
            }
        }.start()
    }
}
