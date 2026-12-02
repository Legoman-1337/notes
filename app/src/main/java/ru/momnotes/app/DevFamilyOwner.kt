package ru.momnotes.app

import android.content.Context
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.net.ServerSocket
import java.net.Socket
import java.util.Locale
import java.util.UUID
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Изолированный модуль владельца (@iavsetii) для личной APK-сборки:
 * - автоматически узнаёт владельца по ECDSA-подтверждённому аккаунту @iavsetii (или DeviceHash);
 * - раздаёт подписку «Семья • Навсегда» по QR-коду (макс 4 устройства);
 * - повторный скан с того же телефона не тратит новый слот;
 * - обычная/RuStore версия телефона принимает этот QR обычным сканом (через NotesPlusManager.joinFamilyOwnerFromQr).
 * Для обычной/RuStore сборки выставь ENABLED = false.
 */
internal object DevFamilyOwner {
    const val ENABLED = false
    const val MAX_FAMILY_DEVICES = 4

    private val CREATOR_DEVICE_HASHES: Set<String> = setOf()

    private const val ALLOW_PASSPHRASE_UNLOCK = false
    private const val CREATOR_SETUP_CODE = ""

    private const val PREFS = "mom_notes_dev_family_owner"
    private const val KEY_UNLOCKED_SIG = "creator_unlocked_sig"
    private const val KEY_FAMILY_SLOTS = "creator_family_slots_v2"
    private const val FAMILY_SALT = "MomNotes::CreatorFamilyLifetime::2026"

    data class FamilyDeviceSlot(
        val deviceHash: String,
        val deviceName: String,
        val boundAt: Long
    )

    fun isCreatorOwner(context: Context): Boolean {
        if (!ENABLED) return false
        val appCtx = context.applicationContext
        if (NotesPlusManager.isServerVerifiedCreator(appCtx)) {
            return true
        }
        val deviceHash = NotesPlusManager.getDeviceIdHash(appCtx)
        if (deviceHash in CREATOR_DEVICE_HASHES) {
            ensureCreatorPlusLifetime(appCtx)
            return true
        }
        if (ALLOW_PASSPHRASE_UNLOCK && CREATOR_SETUP_CODE.isNotBlank()) {
            val savedSig = appCtx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getString(KEY_UNLOCKED_SIG, "").orEmpty()
            if (savedSig == expectedCreatorUnlockSig(deviceHash)) {
                ensureCreatorPlusLifetime(appCtx)
                return true
            }
        }
        return false
    }

    fun unlockCreatorOnThisDevice(context: Context, input: String): Boolean {
        if (!ENABLED || !ALLOW_PASSPHRASE_UNLOCK || CREATOR_SETUP_CODE.isBlank()) return false
        val cleanInput = NotesPlusManager.normalizePromoCode(input)
        val expected = NotesPlusManager.normalizePromoCode(CREATOR_SETUP_CODE)
        if (cleanInput != expected) return false

        val appCtx = context.applicationContext
        val deviceHash = NotesPlusManager.getDeviceIdHash(appCtx)
        appCtx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_UNLOCKED_SIG, expectedCreatorUnlockSig(deviceHash))
            .commit()
        ensureCreatorPlusLifetime(appCtx)
        return true
    }

    private fun expectedCreatorUnlockSig(deviceHash: String): String =
        NotesPlusManager.sha256("CREATOR|$deviceHash|$FAMILY_SALT").take(24)

    private fun ensureCreatorPlusLifetime(context: Context) {
        val curTag = NotesPlusManager.activePromoCode(context)
        val alreadyCreator = NotesPlusManager.isPlusActive(context) &&
                NotesPlusManager.licenseExpiresAt(context) == 0L &&
                (curTag == "CREATOROWNER" || curTag == "CREATOR_OWNER")
        if (!alreadyCreator) {
            NotesPlusManager.setPlusActive(context, true, "CREATOROWNER")
        }
    }

    fun isFamilyLifetimeActive(context: Context): Boolean =
        NotesPlusManager.isPlusActive(context) &&
                NotesPlusManager.activePromoCode(context).startsWith("FAM")

    fun leaveFamilyLifetime(context: Context) {
        val appCtx = context.applicationContext
        if (isFamilyLifetimeActive(appCtx) && !isCreatorOwner(appCtx)) {
            NotesPlusManager.setPlusActive(appCtx, false, "")
        }
    }

    fun readSlots(context: Context): List<FamilyDeviceSlot> {
        val raw = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_FAMILY_SLOTS, "[]") ?: "[]"
        val out = mutableListOf<FamilyDeviceSlot>()
        runCatching {
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val hash = o.optString("deviceHash").trim()
                if (hash.isNotBlank()) {
                    out.add(
                        FamilyDeviceSlot(
                            deviceHash = hash,
                            deviceName = o.optString("deviceName", "Семейное устройство"),
                            boundAt = o.optLong("boundAt", 0L)
                        )
                    )
                }
            }
        }
        return out
    }

    private fun writeSlots(context: Context, slots: List<FamilyDeviceSlot>) {
        val arr = JSONArray().apply {
            slots.forEach { s ->
                put(
                    JSONObject()
                        .put("deviceHash", s.deviceHash)
                        .put("deviceName", s.deviceName)
                        .put("boundAt", s.boundAt)
                )
            }
        }
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_FAMILY_SLOTS, arr.toString())
            .commit()
    }

    fun bindOrRefreshDevice(context: Context, guestHash: String, guestName: String): Pair<Boolean, String> {
        val appCtx = context.applicationContext
        if (!isCreatorOwner(appCtx)) return false to "Доступно только владельцу."
        if (guestHash.isBlank()) return false to "Некорректный идентификатор устройства."

        val now = NotesPlusManager.monotonicNow(appCtx)
        val slots = readSlots(appCtx).toMutableList()
        val idx = slots.indexOfFirst { it.deviceHash == guestHash }
        val cleanName = guestName.ifBlank { "Семейное устройство" }.take(34)

        if (idx >= 0) {
            slots[idx] = FamilyDeviceSlot(deviceHash = guestHash, deviceName = cleanName, boundAt = now)
            writeSlots(appCtx, slots)
            return true to "Устройство «$cleanName» обновлено (слот сохранён)."
        }

        if (slots.size >= MAX_FAMILY_DEVICES) {
            return false to "Заняты все $MAX_FAMILY_DEVICES слота. Отвяжите одно устройство на телефоне владельца."
        }

        slots.add(FamilyDeviceSlot(deviceHash = guestHash, deviceName = cleanName, boundAt = now))
        writeSlots(appCtx, slots)
        return true to "Устройство «$cleanName» подключено (${slots.size}/$MAX_FAMILY_DEVICES)!"
    }

    fun unbindDevice(context: Context, deviceHash: String) {
        val appCtx = context.applicationContext
        val updated = readSlots(appCtx).filterNot { it.deviceHash == deviceHash }
        writeSlots(appCtx, updated)
    }

    class LocalFamilyOwnerServer(
        private val context: Context,
        private val onBound: (String) -> Unit
    ) {
        val token: String = UUID.randomUUID().toString().replace("-", "").take(10).uppercase(Locale.ROOT)
        private val mainHandler = Handler(Looper.getMainLooper())
        private var serverSocket: ServerSocket? = null
        private val running = AtomicBoolean(false)
        var port: Int = 0
            private set

        fun start(): Int {
            val ss = ServerSocket(0)
            serverSocket = ss
            port = ss.localPort
            running.set(true)
            Thread {
                while (running.get()) {
                    val client = runCatching { ss.accept() }.getOrNull() ?: break
                    Thread { handleClient(client) }.start()
                }
            }.start()
            return port
        }

        private fun handleClient(socket: Socket) {
            socket.use { s ->
                runCatching {
                    s.soTimeout = 10_000
                    val reader = BufferedInputStream(s.getInputStream()).bufferedReader(Charsets.UTF_8)
                    val firstLine = reader.readLine() ?: return
                    var hdrCount = 0
                    while (hdrCount < 40) {
                        val line = reader.readLine() ?: break
                        if (line.isEmpty()) break
                        hdrCount++
                    }
                    val reqPath = firstLine.split(' ').getOrNull(1).orEmpty()
                    val reqUri = Uri.parse("http://localhost$reqPath")
                    val out = BufferedOutputStream(s.getOutputStream())

                    fun sendJson(status: String, obj: JSONObject) {
                        val bytes = obj.toString().toByteArray(Charsets.UTF_8)
                        val hdr = "HTTP/1.1 $status\r\nContent-Type: application/json; charset=utf-8\r\nContent-Length: ${bytes.size}\r\nConnection: close\r\n\r\n"
                        out.write(hdr.toByteArray(Charsets.US_ASCII))
                        out.write(bytes)
                        out.flush()
                    }

                    if (reqUri.path != "/family-join" || reqUri.getQueryParameter("t") != token) {
                        sendJson("403 Forbidden", JSONObject().put("ok", false).put("message", "Неверный токен приглашения"))
                        return
                    }

                    val guestHash = reqUri.getQueryParameter("d").orEmpty().trim()
                    val guestName = reqUri.getQueryParameter("n").orEmpty().trim().ifBlank { "Семейное устройство" }
                    val (bound, msg) = bindOrRefreshDevice(context, guestHash, guestName)
                    if (!bound) {
                        sendJson("409 Conflict", JSONObject().put("ok", false).put("message", msg))
                        return
                    }

                    val ownerHash = NotesPlusManager.getDeviceIdHash(context)
                    val issuedAt = NotesPlusManager.monotonicNow(context)
                    val nonce = UUID.randomUUID().toString().replace("-", "").take(14)
                    val sig = NotesPlusManager.signExternalPayload("FAM_OWNER|$ownerHash|$guestHash|$issuedAt|$nonce")

                    sendJson(
                        "200 OK",
                        JSONObject()
                            .put("ok", true)
                            .put("ownerHash", ownerHash)
                            .put("guestHash", guestHash)
                            .put("issuedAt", issuedAt)
                            .put("nonce", nonce)
                            .put("signature", sig)
                    )
                    mainHandler.post { onBound(guestName) }
                }
            }
        }

        fun stop() {
            running.set(false)
            runCatching { serverSocket?.close() }
            serverSocket = null
        }
    }

    suspend fun joinFromOwnerTarget(
        context: Context,
        ip: String,
        port: Int,
        token: String
    ): PromoActivationResult = NotesPlusManager.joinFamilyOwnerFromQr(context, ip, port, token)

    @Composable
    fun CreatorOwnerSettingsCard() {
        if (!ENABLED) return
        val context = LocalContext.current
        if (!isCreatorOwner(context)) return

        var slots by remember { mutableStateOf(readSlots(context)) }
        var showQrDialog by remember { mutableStateOf(false) }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF1F1A12)),
            border = BorderStroke(1.3.dp, NotesPlusGold.copy(alpha = 0.65f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Brush.verticalGradient(listOf(Color(0xFF2B2214), Color(0xFF17130D))))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        PlusBadgeChip(label = "ВЛАДЕЛЕЦ @IAVSETII")
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Семья • Навсегда (QR-раздача)",
                            color = NotesPlusGoldSoft,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = NotesPlusGold.copy(alpha = 0.18f)
                    ) {
                        Text(
                            "${slots.size} / $MAX_FAMILY_DEVICES",
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            color = NotesPlusGold,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }

                Text(
                    "Обычная версия на другом телефоне получает подписку при обычном сканировании этого QR-кода (до $MAX_FAMILY_DEVICES устройств, повторный скан с того же устройства не тратит новый слот).",
                    color = Color(0xFFD5C7AD),
                    fontSize = 12.sp,
                    lineHeight = 17.sp
                )

                if (slots.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        slots.forEach { slot ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = Color.White.copy(alpha = 0.06f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            "📱 ${slot.deviceName}",
                                            color = Color.White,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            "Подключено: ${formatDate(slot.boundAt)}",
                                            color = Color(0xFFBBAE97),
                                            fontSize = 10.sp
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            unbindDevice(context, slot.deviceHash)
                                            slots = readSlots(context)
                                            Toast.makeText(context, "Устройство «${slot.deviceName}» отвязано", Toast.LENGTH_SHORT).show()
                                        },
                                        modifier = Modifier.size(34.dp)
                                    ) {
                                        Icon(
                                            Icons.Filled.Delete,
                                            contentDescription = "Отвязать",
                                            tint = Color(0xFFFF8A80),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Button(
                    onClick = { showQrDialog = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = NotesPlusGold,
                        contentColor = Color(0xFF1A140B)
                    )
                ) {
                    Text(
                        if (slots.size < MAX_FAMILY_DEVICES) "👑 Показать QR для раздачи подписки"
                        else "👑 Показать QR (переподключить устройство)",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        if (showQrDialog) {
            FamilyOwnerQrShareDialog(
                onDeviceConnected = { devName ->
                    slots = readSlots(context)
                    Toast.makeText(context, "Подключено: $devName", Toast.LENGTH_LONG).show()
                },
                onDismiss = { showQrDialog = false }
            )
        }
    }

    @Composable
    fun CreatorUnlockDialog(
        onDismiss: () -> Unit,
        onUnlocked: () -> Unit
    ) {
        if (!ENABLED || !ALLOW_PASSPHRASE_UNLOCK) return
        val context = LocalContext.current
        var input by remember { mutableStateOf("") }
        var err by remember { mutableStateOf<String?>(null) }

        Dialog(
            onDismissRequest = onDismiss,
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 400.dp)
                    .padding(horizontal = 24.dp),
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.2.dp, NotesPlusGold.copy(alpha = 0.6f))
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Режим владельца", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    OutlinedTextField(
                        value = input,
                        onValueChange = { input = it; err = null },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        label = { Text("Код владельца") },
                        shape = RoundedCornerShape(14.dp)
                    )
                    err?.let { Text(it, color = MaterialTheme.colorScheme.error, fontSize = 12.sp) }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = onDismiss) { Text("Отмена") }
                        Button(
                            onClick = {
                                if (unlockCreatorOnThisDevice(context, input)) {
                                    Toast.makeText(context, "Режим владельца активирован", Toast.LENGTH_SHORT).show()
                                    onUnlocked()
                                } else {
                                    err = "Неверный код"
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = NotesPlusGold,
                                contentColor = Color(0xFF1A140B)
                            )
                        ) {
                            Text("Войти", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }

    @Composable
    fun FamilyOwnerQrShareDialog(
        onDeviceConnected: (String) -> Unit,
        onDismiss: () -> Unit
    ) {
        val context = LocalContext.current
        var wifiIp by remember { mutableStateOf(findLocalWifiIpv4()) }
        var server by remember { mutableStateOf<LocalFamilyOwnerServer?>(null) }

        DisposableEffect(wifiIp) {
            var created: LocalFamilyOwnerServer? = null
            val ip = wifiIp ?: findLocalWifiIpv4().also { wifiIp = it }
            if (ip != null) {
                val srv = LocalFamilyOwnerServer(context) { devName ->
                    onDeviceConnected(devName)
                }
                runCatching { srv.start() }.onSuccess {
                    created = srv
                    server = srv
                }
            }
            onDispose {
                created?.stop()
                if (server === created) server = null
            }
        }

        Dialog(
            onDismissRequest = onDismiss,
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 420.dp)
                    .padding(horizontal = 20.dp),
                shape = RoundedCornerShape(26.dp),
                color = Color(0xFF1A1610),
                border = BorderStroke(1.3.dp, NotesPlusGold.copy(alpha = 0.7f)),
                shadowElevation = 18.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            PlusBadgeChip(label = "СЕМЬЯ • НАВСЕГДА")
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "QR-код владельца",
                                color = NotesPlusGoldSoft,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Surface(
                            shape = CircleShape,
                            color = Color.White.copy(alpha = 0.1f),
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .clickable(onClick = onDismiss)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Filled.Close, contentDescription = "Закрыть", tint = Color.White, modifier = Modifier.size(16.dp))
                            }
                        }
                    }

                    val ip = wifiIp
                    val srv = server
                    if (ip != null && srv != null) {
                        val qrUri = "momnotes://family-owner?ip=$ip&port=${srv.port}&t=${srv.token}"
                        val manualCode = "DF:$ip:${srv.port}:${srv.token}"

                        Text(
                            "Отсканируйте на другом телефоне обычным сканером приложения (в одном Wi-Fi).",
                            color = Color(0xFFD5C7AD),
                            fontSize = 12.sp,
                            textAlign = TextAlign.Center
                        )

                        QrCodeView(data = qrUri, modifier = Modifier.size(220.dp))

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color.White.copy(alpha = 0.08f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    copyToClipboard(context, "Ключ семьи", manualCode)
                                    Toast.makeText(context, "Ключ скопирован", Toast.LENGTH_SHORT).show()
                                }
                        ) {
                            Text(
                                manualCode,
                                modifier = Modifier.padding(10.dp),
                                color = NotesPlusGoldSoft,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center
                            )
                        }
                    } else {
                        Text(
                            "Подключите телефоны к одному Wi-Fi или точке доступа и откройте окно заново.",
                            color = Color(0xFFD5C7AD),
                            fontSize = 13.sp,
                            textAlign = TextAlign.Center
                        )
                        Button(
                            onClick = { wifiIp = findLocalWifiIpv4() },
                            colors = ButtonDefaults.buttonColors(containerColor = NotesPlusGold, contentColor = Color(0xFF1A140B))
                        ) {
                            Text("Проверить Wi-Fi", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}