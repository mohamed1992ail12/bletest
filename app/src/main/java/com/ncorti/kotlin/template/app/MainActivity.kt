package com.ncorti.kotlin.template.app   // ← اترك اسم الـ package كما هو إذا كان مختلفاً عندك

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanResult
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat

class MainActivity : AppCompatActivity() {

    private lateinit var statusText: TextView
    private lateinit var devicesText: TextView
    private lateinit var btnScan: Button
    private lateinit var btnStop: Button

    private var bluetoothAdapter: BluetoothAdapter? = null
    private val foundDevices = mutableMapOf<String, String>()

    private val scanCallback = object : ScanCallback() {
        @SuppressLint("MissingPermission")
        override fun onScanResult(callbackType: Int, result: ScanResult) {
            val device = result.device
            val name = device.name ?: "Unknown"
            val address = device.address
            val rssi = result.rssi

            foundDevices[address] = "$name  |  $address  |  RSSI: $rssi"
            updateDevicesList()
        }

        override fun onScanFailed(errorCode: Int) {
            runOnUiThread {
                statusText.text = "فشل المسح: $errorCode"
                btnScan.isEnabled = true
                btnStop.isEnabled = false
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        statusText = findViewById(R.id.statusText)
        devicesText = findViewById(R.id.devicesText)
        btnScan = findViewById(R.id.btnScan)
        btnStop = findViewById(R.id.btnStop)

        val bluetoothManager = getSystemService(BluetoothManager::class.java)
        bluetoothAdapter = bluetoothManager?.adapter

        btnScan.setOnClickListener { startScan() }
        btnStop.setOnClickListener { stopScan() }

        checkPermissions()
    }

    private fun checkPermissions() {
        val permissions = mutableListOf(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION
        )

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            permissions.add(Manifest.permission.BLUETOOTH_SCAN)
            permissions.add(Manifest.permission.BLUETOOTH_CONNECT)
        }

        val missing = permissions.filter {
            ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
        }

        if (missing.isNotEmpty()) {
            ActivityCompat.requestPermissions(this, missing.toTypedArray(), 1001)
        }
    }

    @SuppressLint("MissingPermission")
    private fun startScan() {
        if (bluetoothAdapter == null || !bluetoothAdapter!!.isEnabled) {
            Toast.makeText(this, "فعّل البلوتوث أولاً", Toast.LENGTH_LONG).show()
            return
        }

        foundDevices.clear()
        devicesText.text = "جاري المسح..."
        statusText.text = "المسح جارٍ..."

        bluetoothAdapter?.bluetoothLeScanner?.startScan(scanCallback)

        btnScan.isEnabled = false
        btnStop.isEnabled = true
    }

    @SuppressLint("MissingPermission")
    private fun stopScan() {
        bluetoothAdapter?.bluetoothLeScanner?.stopScan(scanCallback)
        statusText.text = "توقف المسح • وجد ${foundDevices.size} جهاز"
        btnScan.isEnabled = true
        btnStop.isEnabled = false
    }

    private fun updateDevicesList() {
        runOnUiThread {
            devicesText.text = foundDevices.values.sorted().joinToString("\n\n")
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        stopScan()
    }
}
