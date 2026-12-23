package com.jafarishare

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.net.wifi.WifiManager
import android.os.Build
import android.os.Bundle
import android.text.format.Formatter
import android.view.View
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.*
import java.net.ServerSocket
import java.net.Socket

class MainActivity : AppCompatActivity() {

    private lateinit var binding: com.jafarishare.databinding.ActivityMainBinding
    private var serverSocket: ServerSocket? = null
    private var clientSocket: Socket? = null
    private var isServerMode = false
    private var selectedFileUri: Uri? = null
    private val port = 8888

    private val pickFileLauncher = registerForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let {
            selectedFileUri = it
            val fileName = getFileName(it)
            binding.tvStatus.text = "فایل انتخاب شد: $fileName"
            binding.layoutIpInput.visibility = View.VISIBLE
            binding.btnConnect.visibility = View.VISIBLE
        }
    }

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val allGranted = permissions.values.all { it }
        if (!allGranted) {
            Toast.makeText(this, "دسترسی‌های لازم داده نشد", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = com.jafarishare.databinding.ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        checkPermissions()
        setupListeners()
    }

    private fun checkPermissions() {
        val permissions = mutableListOf<String>()
        
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            permissions.add(Manifest.permission.READ_MEDIA_IMAGES)
            permissions.add(Manifest.permission.READ_MEDIA_VIDEO)
            permissions.add(Manifest.permission.READ_MEDIA_AUDIO)
        } else {
            permissions.add(Manifest.permission.READ_EXTERNAL_STORAGE)
        }

        val neededPermissions = permissions.filter {
            ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
        }

        if (neededPermissions.isNotEmpty()) {
            permissionLauncher.launch(neededPermissions.toTypedArray())
        }
    }

    private fun setupListeners() {
        binding.btnSendMode.setOnClickListener {
            isServerMode = false
            showSendMode()
        }

        binding.btnReceiveMode.setOnClickListener {
            isServerMode = true
            showReceiveMode()
        }

        binding.btnSelectFile.setOnClickListener {
            pickFileLauncher.launch("*/*")
        }

        binding.btnConnect.setOnClickListener {
            val ip = binding.etIpAddress.text.toString().trim()
            if (ip.isEmpty()) {
                Toast.makeText(this, "لطفاً آدرس IP را وارد کنید", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            selectedFileUri?.let { uri ->
                sendFile(ip, uri)
            }
        }

        binding.btnCancel.setOnClickListener {
            stopAll()
            resetUI()
        }
    }

    private fun showSendMode() {
        binding.layoutMode.visibility = View.GONE
        binding.btnSelectFile.visibility = View.VISIBLE
        binding.btnCancel.visibility = View.VISIBLE
        binding.tvStatus.text = "لطفاً فایل را انتخاب کنید"
    }

    private fun showReceiveMode() {
        binding.layoutMode.visibility = View.GONE
        binding.cardInfo.visibility = View.VISIBLE
        binding.btnCancel.visibility = View.VISIBLE
        
        val ipAddress = getIPAddress()
        binding.tvIpAddress.text = "آدرس IP: $ipAddress\nپورت: $port"
        binding.tvIpAddress.visibility = View.VISIBLE
        binding.tvStatus.text = "در انتظار اتصال…"
        
        startServer()
    }

    private fun startServer() {
        lifecycleScope.launch(Dispatchers.IO) {
            try {
                serverSocket = ServerSocket(port)
                withContext(Dispatchers.Main) {
                    binding.tvStatus.text = "در انتظار اتصال…"
                }

                val socket = serverSocket?.accept()
                clientSocket = socket

                withContext(Dispatchers.Main) {
                    binding.tvStatus.text = "متصل شد! در حال دریافت…"
                    binding.progressBar.visibility = View.VISIBLE
                    binding.tvProgress.visibility = View.VISIBLE
                }

                socket?.let { receiveFile(it) }

            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    if (!e.message.contains("Socket closed")) {
                        binding.tvStatus.text = "خطا: ${e.message}"
                        Toast.makeText(this@MainActivity, "خطا: ${e.message}", Toast.LENGTH_LONG).show()
                    }
                }
            }
        }
    }

    private suspend fun receiveFile(socket: Socket) {
        withContext(Dispatchers.IO) {
            try {
                val input = DataInputStream(socket.getInputStream())
                
                // دریافت نام فایل
                val fileNameLength = input.readInt()
                val fileNameBytes = ByteArray(fileNameLength)
                input.readFully(fileNameBytes)
                val fileName = String(fileNameBytes, Charsets.UTF_8)
                
                // دریافت سایز فایل
                val fileSize = input.readLong()
                
                // ذخیره فایل در Downloads
                val downloadsDir = android.os.Environment.getExternalStoragePublicDirectory(
                    android.os.Environment.DIRECTORY_DOWNLOADS
                )
                val file = File(downloadsDir, "JafariShare_$fileName")
                val output = FileOutputStream(file)
                
                val buffer = ByteArray(8192)
                var bytesRead: Int
                var totalRead = 0L
                
                while (totalRead < fileSize) {
                    bytesRead = input.read(buffer, 0, minOf(buffer.size.toLong(), fileSize - totalRead).toInt())
                    if (bytesRead == -1) break
                    output.write(buffer, 0, bytesRead)
                    totalRead += bytesRead
                    
                    val progress = ((totalRead * 100) / fileSize).toInt()
                    withContext(Dispatchers.Main) {
                        binding.progressBar.progress = progress
                        binding.tvProgress.text = "$progress%"
                    }
                }
                
                output.close()
                input.close()
                socket.close()
                
                withContext(Dispatchers.Main) {
                    binding.tvStatus.text = "دریافت موفق!"
                    Toast.makeText(this@MainActivity, "فایل ذخیره شد: ${file.absolutePath}", Toast.LENGTH_LONG).show()
                    
                    MaterialAlertDialogBuilder(this@MainActivity)
                        .setTitle("موفق!")
                        .setMessage("فایل با موفقیت دریافت شد:\n${file.absolutePath}")
                        .setPositiveButton("باشه") { _, _ ->
                            resetUI()
                        }
                        .show()
                }
                
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    binding.tvStatus.text = "خطا در دریافت: ${e.message}"
                    Toast.makeText(this@MainActivity, "خطا: ${e.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    private fun sendFile(ip: String, fileUri: Uri) {
        binding.tvStatus.text = "در حال اتصال…"
        binding.progressBar.visibility = View.VISIBLE
        binding.tvProgress.visibility = View.VISIBLE
        binding.btnConnect.isEnabled = false
        
        lifecycleScope.launch(Dispatchers.IO) {
            try {
                val socket = Socket(ip, port)
                clientSocket = socket
                
                withContext(Dispatchers.Main) {
                    binding.tvStatus.text = "متصل شد! در حال ارسال…"
                }
                
                val output = DataOutputStream(socket.getOutputStream())
                val input = contentResolver.openInputStream(fileUri)
                
                if (input == null) {
                    throw IOException("نمی‌توان فایل را خواند")
                }
                
                // ارسال نام فایل
                val fileName = getFileName(fileUri)
                val fileNameBytes = fileName.toByteArray(Charsets.UTF_8)
                output.writeInt(fileNameBytes.size)
                output.write(fileNameBytes)
                
                // ارسال سایز فایل
                val fileSize = getFileSize(fileUri)
                output.writeLong(fileSize)
                
                // ارسال محتوای فایل
                val buffer = ByteArray(8192)
                var bytesRead: Int
                var totalSent = 0L
                
                while (input.read(buffer).also { bytesRead = it } != -1) {
                    output.write(buffer, 0, bytesRead)
                    totalSent += bytesRead
                    
                    val progress = ((totalSent * 100) / fileSize).toInt()
                    withContext(Dispatchers.Main) {
                        binding.progressBar.progress = progress
                        binding.tvProgress.text = "$progress%"
                    }
                }
                
                input.close()
                output.close()
                socket.close()
                
                withContext(Dispatchers.Main) {
                    binding.tvStatus.text = "ارسال موفق!"
                    binding.btnConnect.isEnabled = true
                    Toast.makeText(this@MainActivity, "فایل با موفقیت ارسال شد!", Toast.LENGTH_LONG).show()
                    
                    MaterialAlertDialogBuilder(this@MainActivity)
                        .setTitle("موفق!")
                        .setMessage("فایل با موفقیت ارسال شد")
                        .setPositiveButton("باشه") { _, _ ->
                            resetUI()
                        }
                        .show()
                }
                
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    binding.tvStatus.text = "خطا در ارسال: ${e.message}"
                    binding.btnConnect.isEnabled = true
                    Toast.makeText(this@MainActivity, "خطا: ${e.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    private fun getIPAddress(): String {
        val wifiManager = applicationContext.getSystemService(WIFI_SERVICE) as WifiManager
        val ipAddress = wifiManager.connectionInfo.ipAddress
        return Formatter.formatIpAddress(ipAddress)
    }

    private fun getFileName(uri: Uri): String {
        var result = "file"
        val cursor = contentResolver.query(uri, null, null, null, null)
        cursor?.use {
            if (it.moveToFirst()) {
                val nameIndex = it.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                if (nameIndex != -1) {
                    result = it.getString(nameIndex)
                }
            }
        }
        return result
    }

    private fun getFileSize(uri: Uri): Long {
        var result = 0L
        val cursor = contentResolver.query(uri, null, null, null, null)
        cursor?.use {
            if (it.moveToFirst()) {
                val sizeIndex = it.getColumnIndex(android.provider.OpenableColumns.SIZE)
                if (sizeIndex != -1) {
                    result = it.getLong(sizeIndex)
                }
            }
        }
        return result
    }

    private fun stopAll() {
        try {
            clientSocket?.close()
            serverSocket?.close()
        } catch (e: Exception) {
            // Ignore
        }
    }

    private fun resetUI() {
        binding.layoutMode.visibility = View.VISIBLE
        binding.btnSelectFile.visibility = View.GONE
        binding.layoutIpInput.visibility = View.GONE
        binding.btnConnect.visibility = View.GONE
        binding.btnCancel.visibility = View.GONE
        binding.tvIpAddress.visibility = View.GONE
        binding.progressBar.visibility = View.GONE
        binding.tvProgress.visibility = View.GONE
        binding.tvStatus.text = "آماده"
        binding.progressBar.progress = 0
        binding.etIpAddress.text?.clear()
        selectedFileUri = null
        stopAll()
    }

    override fun onDestroy() {
        super.onDestroy()
        stopAll()
    }
}
