package com.emy.botserver.ui.screens

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.emy.botserver.ui.ScreenHeader
import com.emy.botserver.whatsapp.WaManager
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter

private fun qrBitmap(text: String): Bitmap {
    val n = 600
    val m = QRCodeWriter().encode(text, BarcodeFormat.QR_CODE, n, n)
    val px = IntArray(n * n) { if (m[it % n, it / n]) -0x1000000 else -1 }
    return Bitmap.createBitmap(px, n, n, Bitmap.Config.ARGB_8888)
}

@Composable
fun WaScreen(wa: WaManager, id: Long, onBack: () -> Unit) {
    val s by wa.state(id).collectAsStateWithLifecycle()
    var phone by remember { mutableStateOf("") }
    val digits = phone.filter { it.isDigit() }
    val valid = digits.length in 8..15 && !digits.startsWith("0")
    Column(Modifier.fillMaxSize()) {
        ScreenHeader("Tautkan WhatsApp", onBack)
        Column(Modifier.verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Status: ${s.status}")
            Button(onClick = { wa.start(id, "") }, enabled = !s.busy) { Text("Hubungkan / tampilkan QR") }
            OutlinedTextField(phone, { phone = it }, label = { Text("Nomor, contoh 62812...") }, singleLine = true)
            Button(onClick = { wa.start(id, digits) }, enabled = !s.busy && valid) { Text("Minta pairing code") }
            TextButton(onClick = { wa.stop(id) }) { Text("Putuskan") }
            s.qr?.let { q -> Image(remember(q) { qrBitmap(q).asImageBitmap() }, "QR WhatsApp", Modifier.size(280.dp)) }
            s.code?.let { Text(it, style = MaterialTheme.typography.displaySmall) }
        }
    }
}
