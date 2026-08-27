package com.dynamic.island

import android.content.ClipData
import android.content.ClipboardManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.View
import android.widget.Button
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.NotificationManagerCompat
import com.dynamic.island.databinding.ActivityMainBinding
import com.dynamic.island.engine.SystemIconController
import com.dynamic.island.service.DynamicIslandService
import com.dynamic.island.service.IslandNotificationListener

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupPermissionsUI()
        setupMasterSwitch()
        setupCalibrationSliders()
        setupTestScenarios()
    }

    override fun onResume() {
        super.onResume()
        updatePermissionStatuses()
    }

    private fun setupPermissionsUI() {
        binding.btnPermissionOverlay.setOnClickListener {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                if (!Settings.canDrawOverlays(this)) {
                    val intent = Intent(
                        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:$packageName")
                    )
                    startActivity(intent)
                } else {
                    Toast.makeText(this, "Izin Overlay sudah aktif!", Toast.LENGTH_SHORT).show()
                }
            }
        }

        binding.btnPermissionNotif.setOnClickListener {
            if (!isNotificationServiceEnabled()) {
                val intent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
                startActivity(intent)
            } else {
                Toast.makeText(this, "Izin Akses Notifikasi sudah aktif!", Toast.LENGTH_SHORT).show()
            }
        }

        // Copy ADB command to clipboard
        binding.btnCopyAdbCommand.setOnClickListener {
            val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            val clip = ClipData.newPlainText("ADB Command", binding.tvAdbCommand.text)
            clipboard.setPrimaryClip(clip)
            Toast.makeText(this, "Perintah ADB berhasil disalin ke clipboard!", Toast.LENGTH_SHORT).show()
        }

        // Emergency Reset Icons
        binding.btnEmergencyResetIcons.setOnClickListener {
            if (SystemIconController.emergencyReset(this)) {
                Toast.makeText(this, "Semua ikon asli HP berhasil dipulihkan normal!", Toast.LENGTH_LONG).show()
            } else {
                Toast.makeText(this, "Izin ADB belum aktif untuk memulihkan.", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun updatePermissionStatuses() {
        val hasOverlay = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            Settings.canDrawOverlays(this)
        } else true

        val hasNotif = isNotificationServiceEnabled()
        val hasSecureSettings = SystemIconController.hasPermission(this)

        if (hasOverlay) {
            binding.btnPermissionOverlay.text = getString(R.string.btn_granted)
            binding.btnPermissionOverlay.setBackgroundColor(getColor(R.color.ios_green))
        } else {
            binding.btnPermissionOverlay.text = getString(R.string.btn_grant_permission)
            binding.btnPermissionOverlay.setBackgroundColor(getColor(R.color.ios_blue))
        }

        if (hasNotif) {
            binding.btnPermissionNotif.text = getString(R.string.btn_granted)
            binding.btnPermissionNotif.setBackgroundColor(getColor(R.color.ios_green))
        } else {
            binding.btnPermissionNotif.text = getString(R.string.btn_grant_permission)
            binding.btnPermissionNotif.setBackgroundColor(getColor(R.color.ios_blue))
        }

        if (hasSecureSettings) {
            binding.tvSecureSettingsStatus.text = "AKTIF (SIAP) ✓"
            binding.tvSecureSettingsStatus.setTextColor(getColor(R.color.ios_green))
            binding.layoutAdbGuide.visibility = View.GONE
        } else {
            binding.tvSecureSettingsStatus.text = "BUTUH IZIN ADB"
            binding.tvSecureSettingsStatus.setTextColor(getColor(R.color.ios_orange))
            binding.layoutAdbGuide.visibility = View.VISIBLE
        }
    }

    private fun isNotificationServiceEnabled(): Boolean {
        val cn = ComponentName(this, IslandNotificationListener::class.java)
        val flat = Settings.Secure.getString(contentResolver, "enabled_notification_listeners")
        return flat != null && flat.contains(cn.flattenToString())
    }

    private fun setupMasterSwitch() {
        binding.switchMasterService.setOnCheckedChangeListener { _, isChecked ->
            if (isChecked) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.canDrawOverlays(this)) {
                    Toast.makeText(
                        this,
                        "Wajib aktifkan izin overlay terlebih dahulu!",
                        Toast.LENGTH_LONG
                    ).show()
                    binding.switchMasterService.isChecked = false
                    return@setOnCheckedChangeListener
                }

                val intent = Intent(this, DynamicIslandService::class.java)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    startForegroundService(intent)
                } else {
                    startService(intent)
                }
                binding.tvServiceStatusBadge.text = "AKTIF (RUNNING)"
                binding.tvServiceStatusBadge.setTextColor(getColor(R.color.ios_green))
            } else {
                val intent = Intent(this, DynamicIslandService::class.java)
                stopService(intent)
                binding.tvServiceStatusBadge.text = "STANDBY"
                binding.tvServiceStatusBadge.setTextColor(getColor(R.color.text_secondary))
            }
        }
    }

    private fun setupCalibrationSliders() {
        val prefs = getSharedPreferences("dynamic_prefs", Context.MODE_PRIVATE)

        // Offset Y
        binding.seekOffsetY.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                binding.tvOffsetYVal.text = "$progress dp"
                if (fromUser) sendCalibration(offsetY = progress)
            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {
                prefs.edit().putInt("offset_y", binding.seekOffsetY.progress).apply()
            }
        })

        // Width
        binding.seekWidth.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                binding.tvWidthVal.text = "$progress dp"
                if (fromUser) sendCalibration(width = progress)
            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {
                prefs.edit().putInt("width", binding.seekWidth.progress).apply()
            }
        })

        // Height
        binding.seekHeight.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                binding.tvHeightVal.text = "$progress dp"
                if (fromUser) sendCalibration(height = progress)
            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {
                prefs.edit().putInt("height", binding.seekHeight.progress).apply()
            }
        })
    }

    private fun sendCalibration(offsetY: Int = -1, width: Int = -1, height: Int = -1) {
        val intent = Intent(DynamicIslandService.ACTION_UPDATE_CALIBRATION).apply {
            putExtra(DynamicIslandService.EXTRA_OFFSET_Y, offsetY)
            putExtra(DynamicIslandService.EXTRA_WIDTH, width)
            putExtra(DynamicIslandService.EXTRA_HEIGHT, height)
            setPackage(packageName)
        }
        sendBroadcast(intent)
    }

    private fun setupTestScenarios() {
        binding.btnTestMusic.setOnClickListener { triggerScenario("music") }
        binding.btnTestCall.setOnClickListener { triggerScenario("call") }
        binding.btnTestTimer.setOnClickListener { triggerScenario("timer") }
        binding.btnTestCharging.setOnClickListener { triggerScenario("charging") }
        binding.btnTestReset.setOnClickListener { triggerScenario("idle") }
    }

    private fun triggerScenario(scenarioName: String) {
        val intent = Intent(DynamicIslandService.ACTION_TRIGGER_SCENARIO).apply {
            putExtra(DynamicIslandService.EXTRA_SCENARIO, scenarioName)
            setPackage(packageName)
        }
        sendBroadcast(intent)
    }
}
