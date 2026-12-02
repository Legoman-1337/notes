package ru.momnotes.app

import android.annotation.SuppressLint
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.SystemClock
import android.provider.Settings
import android.util.Base64
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.zIndex
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.KeyFactory
import java.security.MessageDigest
import java.security.SecureRandom
import java.security.Signature
import java.security.spec.X509EncodedKeySpec
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

internal object NotesPlusConfig {
    const val BILLING_CONNECTED = false
    const val FREE_LOCKED_NOTES_LIMIT = 3
    const val PROMO_SERVER_URL = "https://udobnizamenkiibot.artem-pshenitsa-11.workers.dev"

    const val LICENSE_PUBLIC_KEY_B64 =
        "MFkwEwYHKoZIzj0CAQYIKoZIzj0DAQcDQgAEne+XVABtAicdtffgbjDGheqSXE0IoBK34U4CsFGpchkfeU2LiBG8yk6RV1KvMaS1st7ZQtjMKgBuzWaJldtUBg=="

    const val FAMILY_PROMO_CODE = "1QYD-JSG"
    const val EXAMPLE_PROMO_CODE = "MN1...."
    const val FAMILY_PROMO_MAX_USES = 1
    const val TRIAL_PROMO_DAYS = 14

    const val MAX_FAMILY_DEVICES = 3
    const val UNBIND_CONFIRM_SECONDS = 0
    const val SLOT_UNBIND_COOLDOWN_MS = 0L
    const val MAX_UNBINDS_PER_30_DAYS = 999
    const val QR_TICKET_TTL_MS = 3L * 60L * 1000L
    const val PROMO_MAX_FAILED_ATTEMPTS = 5
    const val PROMO_LOCKOUT_MS = 15_000L

    val PLUS_THEME_IDS: Set<String> = setOf(
        "tokyo_rain",
        "secret_library",
        "coral_reef",
        "golden_compass",
        "cozy_fireplace",
        "zen_koi",
        "silk_sand",
        "white_jasmine"
    )

    val PLUS_PLUGIN_IDS: Set<String> = emptySet()
}

internal enum class PlusLicenseRole {
    NONE,
    OWNER,         // Полный доступ: до 3 устройств
    PROMO_SINGLE,  // Промо / триал: телефон + 1 свой ПК
    GUEST          // Подключённое устройство от владельца
}

internal enum class NotesPlusUnlockSource {
    PROMO_CODE,
    BILLING_PURCHASE,
    FAMILY_QR
}

internal data class NotesPlusUnlockEvent(
    val source: NotesPlusUnlockSource,
    val detail: String = "",
    val id: Long = System.nanoTime()
)

internal enum class AccountRestoreStatus {
    NO_ACCOUNT_DATA,
    RESTORED_WITH_PLUS,
    RESTORED_FREE,
    NEEDS_RECOVERY_KEY,
    INVALID_RECOVERY_KEY,
    INVALID_SIGNATURE
}

internal data class AccountRestoreOutcome(
    val status: AccountRestoreStatus,
    val accountId: String = "",
    val exportedAt: Long = 0L,
    val rawAccountJson: String = "",
    val message: String = ""
)

internal data class FamilyDeviceSlot(
    val slotId: String,
    val deviceHash: String,
    val deviceName: String,
    val boundAt: Long,
    val isOwner: Boolean = false,
    val cooldownUntil: Long = 0L
) {
    val isActive: Boolean get() = deviceHash.isNotBlank()
}

internal data class NotesPlusPerk(
    val icon: String,
    val title: String,
    val description: String,
    val freeText: String,
    val plusText: String
)

internal data class PromoActivationResult(
    val success: Boolean,
    val message: String,
    val remainingUses: Int? = null
)

internal data class CloudNotesBackupResult(
    val success: Boolean,
    val accountId: String = "",
    val updatedAt: Long = 0L,
    val categories: List<String> = emptyList(),
    val notesJson: JSONArray? = null,
    val notesPinCode: String = "",
    val message: String = ""
)

internal object NotesPlusManager {
    private const val PREFS = "mom_notes_plus"
    private const val KEY_ACTIVE = "plus_active"
    private const val KEY_ROLE = "plus_role"
    private const val KEY_OWNER_HASH = "plus_owner_hash"
    private const val KEY_PROMO_CODE = "plus_promo_code"
    private const val KEY_ACTIVATED_AT = "plus_activated_at"
    private const val KEY_EXPIRES_AT = "plus_expires_at"
    private const val KEY_SIGNATURE = "plus_signature"
    private const val KEY_DEVICE_HASH = "plus_device_hash"
    private const val KEY_ACCOUNT_ID = "plus_account_id_v1"
    private const val KEY_ACCOUNT_CREATED_AT = "plus_account_created_at_v1"
    private const val KEY_ACCOUNT_RECOVERY_KEY = "plus_account_recovery_key_v1"
    private const val KEY_USED_KEY_IDS = "plus_used_key_ids_v1"
    private const val KEY_LAST_WORKER_SYNC = "plus_last_worker_sync_v1"
    private const val KEY_LOCAL_PROMO_USES = "plus_local_promo_uses"
    private const val KEY_FAMILY_SLOTS = "plus_family_slots_v1"
    private const val KEY_REVOKED_HASHES = "plus_revoked_hashes_v1"
    private const val KEY_USED_NONCES = "plus_used_nonces_v1"
    private const val KEY_MONO_EPOCH = "plus_mono_epoch"
    private const val KEY_MONO_ELAPSED = "plus_mono_elapsed"
    private const val KEY_PROMO_FAILS = "plus_promo_fails"
    private const val KEY_PROMO_LOCK_UNTIL = "plus_promo_lock_until"
    private const val LICENSE_FILE_NAME = "plus_license_v2.json"
    private const val LICENSE_SALT = "MomNotesPlus::2026::FamilyLicense"
    private const val RECOVERY_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
    private const val DAY_MS = 24L * 60L * 60L * 1000L
    private const val WORKER_SYNC_INTERVAL_MS = 15L * 60L * 1000L
    private const val FREE_RESUME_SYNC_INTERVAL_MS = 15_000L

    @Volatile
    private var syncInFlight = false
    private val plusState = mutableStateOf<Boolean?>(null)
    private val roleState = mutableStateOf(PlusLicenseRole.NONE)
    private val expiresAtState = mutableStateOf(0L)
    private val promoTagState = mutableStateOf<String?>(null)
    val hasCloudNotesBackup = mutableStateOf(false)
    val pendingCelebration = mutableStateOf<NotesPlusUnlockEvent?>(null)

    fun triggerCelebration(source: NotesPlusUnlockSource, detail: String = "") {
        pendingCelebration.value = NotesPlusUnlockEvent(source = source, detail = detail)
    }

    fun consumeCelebration() {
        pendingCelebration.value = null
    }

    val perks: List<NotesPlusPerk> = listOf(
        NotesPlusPerk(
            icon = "🖼️",
            title = "Свои фото, GIF и видео на фон",
            description = "Загружайте фото, анимации и короткие видео на главный экран и в заметки.",
            freeText = "Готовые темы",
            plusText = "Свои фоны"
        ),
        NotesPlusPerk(
            icon = "🔒",
            title = "Безлимит заметок под ПИН-кодом",
            description = "Защищайте личные записи, пароли и документы 4-значным кодом.",
            freeText = "До 3 заметок",
            plusText = "Безлимит"
        ),
        NotesPlusPerk(
            icon = "✨",
            title = "Живые анимированные фоны",
            description = "Северное сияние, волны озера, падающие лепестки, огонь камина и светлячки.",
            freeText = "Статично",
            plusText = "Анимация"
        ),
        NotesPlusPerk(
            icon = "⌨️",
            title = "Анимация «клавиатура → заметки»",
            description = "Нажатые буквы эффектно прилетают с клавиши прямо в текст заметки.",
            freeText = "Выкл",
            plusText = "Вкл"
        ),
        NotesPlusPerk(
            icon = "🎨",
            title = "Эксклюзивные детальные темы",
            description = "«Ночной Токио», «Библиотека», «Коралловый риф», «Обсерватория», «Камин», «Пруд Кои», «Жемчужный шёлк», «Белые цветы».",
            freeText = "Базовые",
            plusText = "Все темы"
        ),
        NotesPlusPerk(
            icon = "💻",
            title = "Подключение ПК и других устройств",
            description = "Бесплатно — 1 свой ПК; в расширенной версии — телефон, ПК и ещё устройства (до 3).",
            freeText = "1 ПК",
            plusText = "До 3 устройств"
        )
    )

    fun normalizePromoCode(raw: String): String =
        raw.uppercase(Locale.ROOT).filter { it.isLetterOrDigit() }

    fun monotonicNow(context: Context): Long {
        val prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val wall = System.currentTimeMillis()
        val elapsed = SystemClock.elapsedRealtime()
        val lastEpoch = prefs.getLong(KEY_MONO_EPOCH, 0L)
        val lastElapsed = prefs.getLong(KEY_MONO_ELAPSED, 0L)
        val estimated = if (lastEpoch > 0L && elapsed >= lastElapsed) {
            lastEpoch + (elapsed - lastElapsed)
        } else {
            lastEpoch
        }
        val safeNow = maxOf(wall, estimated)
        prefs.edit()
            .putLong(KEY_MONO_EPOCH, safeNow)
            .putLong(KEY_MONO_ELAPSED, elapsed)
            .apply()
        return safeNow
    }

    fun currentDeviceDisplayName(): String {
        val mfg = Build.MANUFACTURER.orEmpty().trim()
        val model = Build.MODEL.orEmpty().trim()
        return when {
            model.isBlank() -> "Android"
            mfg.isNotBlank() && !model.lowercase(Locale.ROOT).startsWith(mfg.lowercase(Locale.ROOT)) ->
                "${mfg.replaceFirstChar { it.uppercase() }} $model"
            else -> model
        }.take(34)
    }

    @SuppressLint("HardwareIds")
    fun getDeviceIdHash(context: Context): String {
        val prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val androidId = runCatching {
            Settings.Secure.getString(context.contentResolver, Settings.Secure.ANDROID_ID)
        }.getOrNull().orEmpty()
        val seed = if (androidId.isNotBlank() && androidId != "9774d56d682e549c") {
            "aid:$androidId"
        } else {
            val saved = prefs.getString(KEY_DEVICE_HASH, "").orEmpty()
            if (saved.isNotBlank()) return saved
            "rnd:${System.currentTimeMillis()}:${context.packageName}"
        }
        val hash = sha256("$seed|$LICENSE_SALT").take(32)
        if (prefs.getString(KEY_DEVICE_HASH, "") != hash) {
            prefs.edit().putString(KEY_DEVICE_HASH, hash).commit()
        }
        return hash
    }

    // ---------- МИНИ-АККАУНТ И НЕУДАЛЯЕМЫЙ КОНФИГ (.mnplus) ----------

    fun getOrCreateAccountId(context: Context): String {
        val appCtx = context.applicationContext
        val prefs = appCtx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val existing = prefs.getString(KEY_ACCOUNT_ID, "").orEmpty()
        if (existing.isNotBlank()) return existing

        val hex = sha256("ACC|${getDeviceIdHash(appCtx)}|$LICENSE_SALT")
            .take(12).uppercase(Locale.ROOT)
        val generated = "MN-${hex.substring(0, 4)}-${hex.substring(4, 8)}-${hex.substring(8, 12)}"
        val now = monotonicNow(appCtx)
        prefs.edit()
            .putString(KEY_ACCOUNT_ID, generated)
            .putLong(KEY_ACCOUNT_CREATED_AT, now)
            .commit()
        return generated
    }

    fun getAccountCreatedAt(context: Context): Long {
        val appCtx = context.applicationContext
        getOrCreateAccountId(appCtx)
        val prefs = appCtx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val saved = prefs.getLong(KEY_ACCOUNT_CREATED_AT, 0L)
        if (saved > 0L) return saved
        val now = monotonicNow(appCtx)
        prefs.edit().putLong(KEY_ACCOUNT_CREATED_AT, now).commit()
        return now
    }

    fun getOrCreateRecoveryKey(context: Context): String {
        val appCtx = context.applicationContext
        val prefs = appCtx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val existing = prefs.getString(KEY_ACCOUNT_RECOVERY_KEY, "").orEmpty()
        if (existing.length == 6) return existing

        val rng = SecureRandom()
        val key = buildString(6) {
            repeat(6) { append(RECOVERY_ALPHABET[rng.nextInt(RECOVERY_ALPHABET.length)]) }
        }
        prefs.edit().putString(KEY_ACCOUNT_RECOVERY_KEY, key).commit()
        return key
    }

    private fun computeRecoveryVerifier(accountId: String, recoveryKey: String): String =
        sha256("REC|${accountId.trim().uppercase(Locale.ROOT)}|${normalizePromoCode(recoveryKey)}|$LICENSE_SALT").take(28)

    fun exportAccountSnapshotJson(context: Context): JSONObject {
        val appCtx = context.applicationContext
        ensureLoaded(appCtx)
        val accountId = getOrCreateAccountId(appCtx)
        val createdAt = getAccountCreatedAt(appCtx)
        val exportedAt = monotonicNow(appCtx)
        val originDeviceHash = getDeviceIdHash(appCtx)
        val recoveryVerifier = computeRecoveryVerifier(accountId, getOrCreateRecoveryKey(appCtx))

        val plusActive = isPlusActive(appCtx)
        val plusRole = if (plusActive) licenseRole(appCtx) else PlusLicenseRole.NONE
        val prefs = appCtx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val plusOwnerHash = if (plusActive) prefs.getString(KEY_OWNER_HASH, originDeviceHash).orEmpty().ifBlank { originDeviceHash } else ""
        val plusTag = if (plusActive) activePromoCode(appCtx) else ""
        val plusActivatedAt = if (plusActive) prefs.getLong(KEY_ACTIVATED_AT, exportedAt) else 0L
        val plusExpiresAt = if (plusActive) prefs.getLong(KEY_EXPIRES_AT, 0L) else 0L

        val signPayload = "$accountId|$createdAt|$exportedAt|$originDeviceHash|$plusActive|${plusRole.name}|$plusOwnerHash|$plusTag|$plusActivatedAt|$recoveryVerifier"
        val signature = signExternalPayload(signPayload)
        val expirySig = signExternalPayload("$accountId|$plusExpiresAt|$plusActivatedAt|$plusRole")

        val slotsArr = JSONArray().apply {
            if (plusActive && plusRole == PlusLicenseRole.OWNER) {
                readFamilySlots(appCtx).forEach { s ->
                    put(
                        JSONObject()
                            .put("slotId", s.slotId)
                            .put("deviceHash", s.deviceHash)
                            .put("deviceName", s.deviceName)
                            .put("boundAt", s.boundAt)
                            .put("isOwner", s.isOwner)
                            .put("cooldownUntil", s.cooldownUntil)
                    )
                }
            }
        }

        return JSONObject().apply {
            put("format", "mom_notes_license_v1")
            put("accountId", accountId)
            put("accountCreatedAt", createdAt)
            put("exportedAt", exportedAt)
            put("originDeviceHash", originDeviceHash)
            put("plusActive", plusActive)
            put("plusRole", plusRole.name)
            put("plusOwnerHash", plusOwnerHash)
            put("plusTag", plusTag)
            put("plusActivatedAt", plusActivatedAt)
            put("plusExpiresAt", plusExpiresAt)
            put("plusMetaSig", expirySig)
            put("recoveryVerifier", recoveryVerifier)
            put("familySlots", slotsArr)
            put("signature", signature)
        }
    }

    fun exportStandaloneLicenseJson(context: Context): String =
        exportAccountSnapshotJson(context).toString(2)

    fun importStandaloneLicenseJson(
        context: Context,
        rawJson: String,
        recoveryKeyInput: String? = null
    ): AccountRestoreOutcome {
        val obj = runCatching { JSONObject(rawJson) }.getOrNull()
            ?: return AccountRestoreOutcome(
                status = AccountRestoreStatus.INVALID_SIGNATURE,
                message = "Файл конфигурации повреждён или имеет неверный формат."
            )
        val target = obj.optJSONObject("account") ?: obj
        return restoreAccountFromSnapshot(context, target, recoveryKeyInput)
    }

    fun restoreAccountFromSnapshot(
        context: Context,
        accountObj: JSONObject,
        recoveryKeyInput: String? = null
    ): AccountRestoreOutcome {
        val appCtx = context.applicationContext
        val accountId = accountObj.optString("accountId").trim()
        val createdAt = accountObj.optLong("accountCreatedAt", 0L)
        val exportedAt = accountObj.optLong("exportedAt", 0L)
        val originDeviceHash = accountObj.optString("originDeviceHash").trim()
        val plusActive = accountObj.optBoolean("plusActive", false)
        val plusRoleName = accountObj.optString("plusRole", PlusLicenseRole.NONE.name)
        val plusRole = runCatching { PlusLicenseRole.valueOf(plusRoleName) }.getOrDefault(PlusLicenseRole.NONE)
        val plusOwnerHash = accountObj.optString("plusOwnerHash").trim()
        val plusTag = accountObj.optString("plusTag").trim()
        val plusActivatedAt = accountObj.optLong("plusActivatedAt", 0L)
        val plusExpiresAt = accountObj.optLong("plusExpiresAt", 0L)
        val plusMetaSig = accountObj.optString("plusMetaSig").trim()
        val recoveryVerifier = accountObj.optString("recoveryVerifier").trim()
        val signature = accountObj.optString("signature").trim()

        if (accountId.isBlank() || signature.isBlank()) {
            return AccountRestoreOutcome(AccountRestoreStatus.NO_ACCOUNT_DATA)
        }

        val signPayload = "$accountId|$createdAt|$exportedAt|$originDeviceHash|$plusActive|${plusRole.name}|$plusOwnerHash|$plusTag|$plusActivatedAt|$recoveryVerifier"
        if (signature != signExternalPayload(signPayload)) {
            return AccountRestoreOutcome(
                status = AccountRestoreStatus.INVALID_SIGNATURE,
                accountId = accountId,
                exportedAt = exportedAt,
                message = "Подпись профиля повреждёна — подписка не восстановлена."
            )
        }

        if (plusExpiresAt > 0L && plusMetaSig != signExternalPayload("$accountId|$plusExpiresAt|$plusActivatedAt|$plusRole")) {
            return AccountRestoreOutcome(
                status = AccountRestoreStatus.INVALID_SIGNATURE,
                accountId = accountId,
                exportedAt = exportedAt,
                message = "Подпись срока действия повреждена."
            )
        }

        val currentDeviceHash = getDeviceIdHash(appCtx)
        val prefs = appCtx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val now = monotonicNow(appCtx)

        if (!isPlusActive(appCtx) || originDeviceHash == currentDeviceHash || !recoveryKeyInput.isNullOrBlank()) {
            prefs.edit()
                .putString(KEY_ACCOUNT_ID, accountId)
                .putLong(KEY_ACCOUNT_CREATED_AT, if (createdAt > 0L) createdAt else now)
                .commit()
        }

        if (!plusActive || plusRole == PlusLicenseRole.NONE || (plusExpiresAt > 0L && now >= plusExpiresAt)) {
            val expiredMsg = if (plusExpiresAt > 0L && now >= plusExpiresAt) {
                "Профиль $accountId восстановлен, но срок действия «Заметки +» уже закончился."
            } else {
                "Профиль $accountId восстановлен."
            }
            return AccountRestoreOutcome(
                status = AccountRestoreStatus.RESTORED_FREE,
                accountId = accountId,
                exportedAt = exportedAt,
                message = expiredMsg
            )
        }

        val sameDevice = originDeviceHash.isNotBlank() && originDeviceHash == currentDeviceHash
        if (!sameDevice) {
            if (recoveryKeyInput.isNullOrBlank()) {
                return AccountRestoreOutcome(
                    status = AccountRestoreStatus.NEEDS_RECOVERY_KEY,
                    accountId = accountId,
                    exportedAt = exportedAt,
                    rawAccountJson = accountObj.toString(),
                    message = "Для переноса «Заметки +» на это устройство введите 6-символьный ключ мини-аккаунта."
                )
            }
            val cleanInput = normalizePromoCode(recoveryKeyInput)
            if (recoveryVerifier.isBlank() || computeRecoveryVerifier(accountId, cleanInput) != recoveryVerifier) {
                return AccountRestoreOutcome(
                    status = AccountRestoreStatus.INVALID_RECOVERY_KEY,
                    accountId = accountId,
                    exportedAt = exportedAt,
                    rawAccountJson = accountObj.toString(),
                    message = "Неверный 6-символьный ключ восстановления аккаунта."
                )
            }
            prefs.edit().putString(KEY_ACCOUNT_RECOVERY_KEY, cleanInput).commit()
        }

        val effectiveOwnerHash = if (plusRole == PlusLicenseRole.OWNER) currentDeviceHash else plusOwnerHash.ifBlank { originDeviceHash }
        val effectiveTime = if (plusActivatedAt > 0L) plusActivatedAt else now
        writeSignedLicense(
            context = appCtx,
            active = true,
            licenseTag = plusTag.ifBlank { "RESTORED" },
            activatedAt = effectiveTime,
            expiresAt = plusExpiresAt,
            role = plusRole,
            ownerHash = effectiveOwnerHash
        )

        if (plusRole == PlusLicenseRole.OWNER) {
            val slotsArr = accountObj.optJSONArray("familySlots")
            if (slotsArr != null && slotsArr.length() > 0) {
                val restoredSlots = mutableListOf<FamilyDeviceSlot>()
                for (i in 0 until slotsArr.length()) {
                    val o = slotsArr.optJSONObject(i) ?: continue
                    val isOwn = o.optBoolean("isOwner", false)
                    restoredSlots.add(
                        FamilyDeviceSlot(
                            slotId = o.optString("slotId", UUID.randomUUID().toString()),
                            deviceHash = if (isOwn) currentDeviceHash else o.optString("deviceHash"),
                            deviceName = if (isOwn) "${currentDeviceDisplayName()} (Вы)" else o.optString("deviceName", "Устройство"),
                            boundAt = o.optLong("boundAt", effectiveTime),
                            isOwner = isOwn,
                            cooldownUntil = 0L
                        )
                    )
                }
                if (restoredSlots.isNotEmpty()) {
                    writeFamilySlots(appCtx, restoredSlots.take(NotesPlusConfig.MAX_FAMILY_DEVICES))
                }
            }
        }

        triggerCelebration(NotesPlusUnlockSource.BILLING_PURCHASE, "Профиль $accountId восстановлен")
        return AccountRestoreOutcome(
            status = AccountRestoreStatus.RESTORED_WITH_PLUS,
            accountId = accountId,
            exportedAt = exportedAt,
            message = "Аккаунт $accountId и «Заметки +» восстановлены!"
        )
    }

    // ---------- ПОДПИСАННОЕ ЛОКАЛЬНОЕ ХРАНИЛИЩЕ И ПРОВЕРКА СРОКА ----------

    private fun computeSignature(
        deviceHash: String,
        licenseTag: String,
        activatedAt: Long,
        expiresAt: Long,
        role: PlusLicenseRole,
        ownerHash: String
    ): String = sha256("$deviceHash|${normalizePromoCode(licenseTag)}|$activatedAt|$expiresAt|${role.name}|$ownerHash|$LICENSE_SALT")

    internal fun signExternalPayload(payload: String): String =
        sha256("$payload|$LICENSE_SALT").take(24)

    internal fun sha256(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    private fun licenseMirrorFiles(context: Context): List<File> = listOf(
        File(context.filesDir, LICENSE_FILE_NAME),
        File(context.noBackupFilesDir, LICENSE_FILE_NAME)
    )

    private fun writeSignedLicense(
        context: Context,
        active: Boolean,
        licenseTag: String,
        activatedAt: Long,
        expiresAt: Long = 0L,
        role: PlusLicenseRole,
        ownerHash: String
    ) {
        val appCtx = context.applicationContext
        val deviceHash = getDeviceIdHash(appCtx)
        val normalized = normalizePromoCode(licenseTag)
        val effectiveRole = if (active) role else PlusLicenseRole.NONE
        val effectiveOwner = if (active) ownerHash.ifBlank { deviceHash } else ""
        val effectiveExp = if (active) expiresAt else 0L
        val signature = if (active) computeSignature(deviceHash, normalized, activatedAt, effectiveExp, effectiveRole, effectiveOwner) else ""

        appCtx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putBoolean(KEY_ACTIVE, active)
            .putString(KEY_ROLE, effectiveRole.name)
            .putString(KEY_OWNER_HASH, effectiveOwner)
            .putString(KEY_PROMO_CODE, normalized)
            .putLong(KEY_ACTIVATED_AT, activatedAt)
            .putLong(KEY_EXPIRES_AT, effectiveExp)
            .putString(KEY_SIGNATURE, signature)
            .commit()

        val payload = JSONObject().apply {
            put("active", active)
            put("role", effectiveRole.name)
            put("ownerHash", effectiveOwner)
            put("code", normalized)
            put("activatedAt", activatedAt)
            put("expiresAt", effectiveExp)
            put("deviceHash", deviceHash)
            put("signature", signature)
        }.toString()

        licenseMirrorFiles(appCtx).forEach { file ->
            runCatching {
                if (active) file.writeText(payload, Charsets.UTF_8) else file.delete()
            }
        }
        if (active && effectiveRole == PlusLicenseRole.OWNER) {
            ensureOwnerSlotInitialized(appCtx, deviceHash, activatedAt)
        }
        plusState.value = active
        roleState.value = effectiveRole
        expiresAtState.value = effectiveExp
        promoTagState.value = normalized
    }

    private data class LicenseRecord(
        val code: String,
        val activatedAt: Long,
        val expiresAt: Long,
        val role: PlusLicenseRole,
        val ownerHash: String
    )

    private fun verifyMirrorFile(file: File, expectedDeviceHash: String): LicenseRecord? {
        if (!file.isFile) return null
        return runCatching {
            val obj = JSONObject(file.readText(Charsets.UTF_8))
            if (!obj.optBoolean("active", false)) return null
            val code = normalizePromoCode(obj.optString("code"))
            val activatedAt = obj.optLong("activatedAt", 0L)
            val expiresAt = obj.optLong("expiresAt", 0L)
            val deviceHash = obj.optString("deviceHash").ifBlank { expectedDeviceHash }
            val role = runCatching {
                PlusLicenseRole.valueOf(obj.optString("role", PlusLicenseRole.OWNER.name))
            }.getOrDefault(PlusLicenseRole.OWNER)
            val ownerHash = obj.optString("ownerHash", deviceHash)
            val signature = obj.optString("signature")
            val sigNew = computeSignature(deviceHash, code, activatedAt, expiresAt, role, ownerHash)
            val sigPrev = sha256("$deviceHash|$code|$activatedAt|${role.name}|$ownerHash|$LICENSE_SALT")
            if (deviceHash == expectedDeviceHash && (signature == sigNew || (expiresAt == 0L && signature == sigPrev)) && code.isNotBlank()) {
                LicenseRecord(code, activatedAt, expiresAt, role, ownerHash)
            } else {
                null
            }
        }.getOrNull()
    }

    fun ensureLoaded(context: Context): Boolean {
        val appCtx = context.applicationContext
        getOrCreateAccountId(appCtx)
        val prefs = appCtx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val deviceHash = getDeviceIdHash(appCtx)
        val now = monotonicNow(appCtx)

        val prefActive = prefs.getBoolean(KEY_ACTIVE, false)
        val prefCode = normalizePromoCode(prefs.getString(KEY_PROMO_CODE, "").orEmpty())
        val prefTime = prefs.getLong(KEY_ACTIVATED_AT, 0L)
        val prefExp = prefs.getLong(KEY_EXPIRES_AT, 0L)
        val prefSig = prefs.getString(KEY_SIGNATURE, "").orEmpty()
        val prefRole = runCatching {
            PlusLicenseRole.valueOf(prefs.getString(KEY_ROLE, PlusLicenseRole.OWNER.name).orEmpty())
        }.getOrDefault(PlusLicenseRole.OWNER)
        val prefOwner = prefs.getString(KEY_OWNER_HASH, deviceHash).orEmpty().ifBlank { deviceHash }

        val sigNew = computeSignature(deviceHash, prefCode, prefTime, prefExp, prefRole, prefOwner)
        val sigPrev = sha256("$deviceHash|$prefCode|$prefTime|${prefRole.name}|$prefOwner|$LICENSE_SALT")
        val sigLegacy = sha256("$deviceHash|$prefCode|$prefTime|$LICENSE_SALT")
        val prefValid = prefActive && (
                prefSig == sigNew ||
                        (prefExp == 0L && (prefSig == sigPrev || prefSig == sigLegacy)) ||
                        (prefSig.isBlank() && prefCode.isBlank() && prefTime == 0L)
                )

        if (prefValid) {
            if (prefExp > 0L && now >= prefExp) {
                writeSignedLicense(appCtx, false, "", 0L, 0L, PlusLicenseRole.NONE, "")
                return false
            }
            if (prefSig != sigNew || licenseMirrorFiles(appCtx).any { !it.isFile }) {
                val safeTime = if (prefTime > 0L) prefTime else now
                writeSignedLicense(appCtx, true, prefCode.ifBlank { "LEGACY" }, safeTime, prefExp, prefRole, prefOwner)
            } else {
                if (prefRole == PlusLicenseRole.OWNER) ensureOwnerSlotInitialized(appCtx, deviceHash, prefTime)
                plusState.value = true
                roleState.value = prefRole
                expiresAtState.value = prefExp
                promoTagState.value = prefCode
            }
            return true
        }

        val recovered = licenseMirrorFiles(appCtx).firstNotNullOfOrNull { verifyMirrorFile(it, deviceHash) }
        if (recovered != null) {
            if (recovered.expiresAt > 0L && now >= recovered.expiresAt) {
                writeSignedLicense(appCtx, false, "", 0L, 0L, PlusLicenseRole.NONE, "")
                return false
            }
            writeSignedLicense(appCtx, true, recovered.code, recovered.activatedAt, recovered.expiresAt, recovered.role, recovered.ownerHash)
            return true
        }

        plusState.value = false
        roleState.value = PlusLicenseRole.NONE
        expiresAtState.value = 0L
        promoTagState.value = ""
        return false
    }

    fun isPlusActive(context: Context): Boolean {
        val active = plusState.value ?: ensureLoaded(context)
        if (!active) return false
        val exp = expiresAtState.value
        if (exp > 0L && monotonicNow(context) >= exp) {
            writeSignedLicense(context, false, "", 0L, 0L, PlusLicenseRole.NONE, "")
            return false
        }
        return true
    }

    fun licenseRole(context: Context): PlusLicenseRole {
        if (plusState.value == null) ensureLoaded(context)
        return if (isPlusActive(context)) roleState.value else PlusLicenseRole.NONE
    }

    fun isOwner(context: Context): Boolean =
        isPlusActive(context) && licenseRole(context) == PlusLicenseRole.OWNER

    fun isServerVerifiedCreator(context: Context): Boolean =
        isOwner(context) &&
                licenseExpiresAt(context) == 0L &&
                activePromoCode(context) == "CREATOROWNER"

    fun licenseExpiresAt(context: Context): Long {
        if (plusState.value == null) ensureLoaded(context)
        return if (isPlusActive(context)) expiresAtState.value else 0L
    }

    fun remainingDays(context: Context): Int? {
        val exp = licenseExpiresAt(context)
        if (exp <= 0L) return null
        val diff = (exp - monotonicNow(context)).coerceAtLeast(0L)
        return ((diff + DAY_MS - 1L) / DAY_MS).toInt()
    }

    fun remainingHours(context: Context): Long? {
        val exp = licenseExpiresAt(context)
        if (exp <= 0L) return null
        val diff = (exp - monotonicNow(context)).coerceAtLeast(0L)
        return ((diff + 3600_000L - 1L) / 3600_000L)
    }

    fun activePromoCode(context: Context): String {
        val cached = promoTagState.value
        if (cached != null) return cached
        val saved = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_PROMO_CODE, "").orEmpty()
        promoTagState.value = saved
        return saved
    }

    fun setPlusActive(context: Context, active: Boolean, promoCode: String = "") {
        val appCtx = context.applicationContext
        val now = if (active) monotonicNow(appCtx) else 0L
        val role = if (active) PlusLicenseRole.OWNER else PlusLicenseRole.NONE
        writeSignedLicense(appCtx, active, promoCode, now, 0L, role, getDeviceIdHash(appCtx))
    }

    fun activateFromStorePurchase(
        context: Context,
        orderOrPurchaseToken: String,
        planTitle: String = "Подписка «Заметки +»"
    ) {
        val appCtx = context.applicationContext
        val cleanToken = normalizePromoCode(orderOrPurchaseToken).ifBlank { "STOREPLUS" }.take(20)
        val now = monotonicNow(appCtx)
        writeSignedLicense(
            context = appCtx,
            active = true,
            licenseTag = "STORE_$cleanToken",
            activatedAt = now,
            expiresAt = now + 30L * DAY_MS,
            role = PlusLicenseRole.OWNER,
            ownerHash = getDeviceIdHash(appCtx)
        )
        triggerCelebration(NotesPlusUnlockSource.BILLING_PURCHASE, planTitle)
    }

    // ---------- ПОДКЛЮЧЁННЫЕ УСТРОЙСТВА И ПРИЁМ ПО QR ОТ ВЛАДЕЛЬЦА ----------

    private fun ensureOwnerSlotInitialized(context: Context, ownerHash: String, activatedAt: Long) {
        val current = readFamilySlots(context)
        if (current.none { it.isOwner }) {
            val updated = listOf(
                FamilyDeviceSlot(
                    slotId = "slot_owner",
                    deviceHash = ownerHash,
                    deviceName = "${currentDeviceDisplayName()} (Вы)",
                    boundAt = if (activatedAt > 0L) activatedAt else monotonicNow(context),
                    isOwner = true
                )
            ) + current.filter { !it.isOwner }
            writeFamilySlots(context, updated.take(NotesPlusConfig.MAX_FAMILY_DEVICES))
        }
    }

    fun readFamilySlots(context: Context): List<FamilyDeviceSlot> {
        val raw = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_FAMILY_SLOTS, "[]") ?: "[]"
        val out = mutableListOf<FamilyDeviceSlot>()
        runCatching {
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                out.add(
                    FamilyDeviceSlot(
                        slotId = o.optString("slotId", UUID.randomUUID().toString()),
                        deviceHash = o.optString("deviceHash"),
                        deviceName = o.optString("deviceName", "Устройство"),
                        boundAt = o.optLong("boundAt", 0L),
                        isOwner = o.optBoolean("isOwner", false),
                        cooldownUntil = o.optLong("cooldownUntil", 0L)
                    )
                )
            }
        }
        return out
    }

    private fun writeFamilySlots(context: Context, slots: List<FamilyDeviceSlot>) {
        val arr = JSONArray().apply {
            slots.forEach { s ->
                put(
                    JSONObject()
                        .put("slotId", s.slotId)
                        .put("deviceHash", s.deviceHash)
                        .put("deviceName", s.deviceName)
                        .put("boundAt", s.boundAt)
                        .put("isOwner", s.isOwner)
                        .put("cooldownUntil", s.cooldownUntil)
                )
            }
        }
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY_FAMILY_SLOTS, arr.toString()).commit()
    }

    fun remainingMonthlyUnbinds(context: Context): Int = NotesPlusConfig.MAX_UNBINDS_PER_30_DAYS

    fun activeSlotsCount(context: Context): Int {
        val slots = readFamilySlots(context)
        if (slots.isEmpty() && isOwner(context)) return 1
        return slots.count { it.isActive }
    }

    fun canBindNewFamilyDevice(context: Context): Pair<Boolean, String?> {
        if (!isOwner(context)) {
            return false to "Подключать дополнительные устройства можно с расширенным доступом «Заметки +»."
        }
        val active = readFamilySlots(context).count { it.isActive }
        if (active >= NotesPlusConfig.MAX_FAMILY_DEVICES) {
            return false to "Подключено максимум устройств ($active/${NotesPlusConfig.MAX_FAMILY_DEVICES}). Отвяжите одно из устройств."
        }
        return true to null
    }

    fun bindGuestDevice(context: Context, guestDeviceHash: String, guestDeviceName: String): Pair<Boolean, String> {
        val appCtx = context.applicationContext
        if (!isOwner(appCtx)) {
            return false to "Подключать дополнительные устройства можно только с активным доступом владельца."
        }
        if (guestDeviceHash.isBlank()) return false to "Некорректный идентификатор устройства."

        val now = monotonicNow(appCtx)
        ensureOwnerSlotInitialized(appCtx, getDeviceIdHash(appCtx), now)
        val refreshed = readFamilySlots(appCtx).toMutableList()

        val existingIdx = refreshed.indexOfFirst { it.deviceHash == guestDeviceHash }
        if (existingIdx >= 0) {
            val cur = refreshed[existingIdx]
            refreshed[existingIdx] = cur.copy(
                deviceName = guestDeviceName.ifBlank { cur.deviceName },
                boundAt = now,
                cooldownUntil = 0L
            )
            writeFamilySlots(appCtx, refreshed)
            removeRevokedHash(appCtx, guestDeviceHash)
            return true to "Устройство переподключено."
        }

        val (canBind, err) = canBindNewFamilyDevice(appCtx)
        if (!canBind) return false to (err ?: "Лимит устройств исчерпан.")

        val newSlot = FamilyDeviceSlot(
            slotId = "slot_${UUID.randomUUID().toString().take(8)}",
            deviceHash = guestDeviceHash,
            deviceName = guestDeviceName.ifBlank { "Устройство" },
            boundAt = now,
            isOwner = false,
            cooldownUntil = 0L
        )
        val emptyIdx = refreshed.indexOfFirst { !it.isActive }
        if (emptyIdx >= 0) refreshed[emptyIdx] = newSlot else refreshed.add(newSlot)
        writeFamilySlots(appCtx, refreshed.take(NotesPlusConfig.MAX_FAMILY_DEVICES))
        removeRevokedHash(appCtx, guestDeviceHash)
        return true to "Устройство «${newSlot.deviceName}» подключено!"
    }

    fun unbindFamilySlot(context: Context, slotId: String): PromoActivationResult {
        val appCtx = context.applicationContext
        if (!isOwner(appCtx)) {
            return PromoActivationResult(false, "Управлять устройствами может только владелец.")
        }
        val slots = readFamilySlots(appCtx).toMutableList()
        val idx = slots.indexOfFirst { it.slotId == slotId && !it.isOwner }
        if (idx < 0) return PromoActivationResult(false, "Устройство не найдено.")

        val removed = slots[idx]
        if (removed.deviceHash.isNotBlank()) addRevokedHash(appCtx, removed.deviceHash)
        slots.removeAt(idx)
        writeFamilySlots(appCtx, slots)
        return PromoActivationResult(true, "Устройство «${removed.deviceName}» отвязано.")
    }

    fun isDeviceRevoked(context: Context, deviceHash: String): Boolean {
        val raw = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_REVOKED_HASHES, "[]") ?: "[]"
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).any { arr.optString(it) == deviceHash }
        }.getOrDefault(false)
    }

    private fun addRevokedHash(context: Context, deviceHash: String) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val arr = runCatching { JSONArray(prefs.getString(KEY_REVOKED_HASHES, "[]") ?: "[]") }.getOrDefault(JSONArray())
        val set = (0 until arr.length()).map { arr.optString(it) }.toMutableSet().apply { add(deviceHash) }
        prefs.edit().putString(KEY_REVOKED_HASHES, JSONArray(set.toList()).toString()).commit()
    }

    private fun removeRevokedHash(context: Context, deviceHash: String) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val arr = runCatching { JSONArray(prefs.getString(KEY_REVOKED_HASHES, "[]") ?: "[]") }.getOrDefault(JSONArray())
        val list = (0 until arr.length()).map { arr.optString(it) }.filter { it != deviceHash }
        prefs.edit().putString(KEY_REVOKED_HASHES, JSONArray(list).toString()).commit()
    }

    fun isNonceUsed(context: Context, nonce: String): Boolean {
        val raw = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_USED_NONCES, "[]") ?: "[]"
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).any { arr.optString(it) == nonce }
        }.getOrDefault(false)
    }

    fun markNonceUsed(context: Context, nonce: String) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val arr = runCatching { JSONArray(prefs.getString(KEY_USED_NONCES, "[]") ?: "[]") }.getOrDefault(JSONArray())
        val list = (0 until arr.length()).map { arr.optString(it) }.takeLast(40).toMutableList()
        if (nonce !in list) list.add(nonce)
        prefs.edit().putString(KEY_USED_NONCES, JSONArray(list).toString()).commit()
    }

    fun activateGuestFromOwnerGrant(
        context: Context,
        ownerHash: String,
        promoCode: String = "",
        issuedAt: Long,
        nonce: String,
        signature: String
    ): PromoActivationResult {
        val appCtx = context.applicationContext
        if (isOwner(appCtx)) {
            return PromoActivationResult(true, "На этом устройстве уже активна «Заметки +».")
        }
        if (issuedAt <= 0L || ownerHash.isBlank() || nonce.isBlank() || isNonceUsed(appCtx, nonce)) {
            return PromoActivationResult(false, "Это приглашение уже использовано или повреждено.")
        }
        val expectedSig = signExternalPayload("$ownerHash|$issuedAt|$nonce")
        val legacySig = signExternalPayload("$ownerHash|$promoCode|$issuedAt|$nonce")
        if (signature != expectedSig && signature != legacySig) {
            return PromoActivationResult(false, "Подпись приглашения недействительна.")
        }
        markNonceUsed(appCtx, nonce)
        writeSignedLicense(
            context = appCtx,
            active = true,
            licenseTag = "DEVICE",
            activatedAt = monotonicNow(appCtx),
            expiresAt = 0L,
            role = PlusLicenseRole.GUEST,
            ownerHash = ownerHash
        )
        triggerCelebration(NotesPlusUnlockSource.FAMILY_QR, "Устройство подключено к «Заметки +»")
        return PromoActivationResult(true, "Подписка «Заметки +» подключена к этому устройству!")
    }

    suspend fun joinFamilyOwnerFromQr(
        context: Context,
        ip: String,
        port: Int,
        token: String
    ): PromoActivationResult = withContext(Dispatchers.IO) {
        val appCtx = context.applicationContext
        val myHash = getDeviceIdHash(appCtx)
        val myName = currentDeviceDisplayName()
        val url = URL("http://${ip.trim()}:$port/family-join?t=${Uri.encode(token)}&d=${Uri.encode(myHash)}&n=${Uri.encode(myName)}")
        val conn = (url.openConnection() as HttpURLConnection).apply {
            connectTimeout = 6000
            readTimeout = 8000
        }
        try {
            val stream = if (conn.responseCode in 200..299) conn.inputStream else conn.errorStream
            val raw = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            val json = JSONObject(raw)
            if (!json.optBoolean("ok", false)) {
                return@withContext PromoActivationResult(false, json.optString("message", "Владелец отклонил подключение"))
            }
            val ownerHash = json.optString("ownerHash")
            val guestHash = json.optString("guestHash")
            val issuedAt = json.optLong("issuedAt")
            val nonce = json.optString("nonce")
            val sig = json.optString("signature")
            val expectedSig = signExternalPayload("FAM_OWNER|$ownerHash|$guestHash|$issuedAt|$nonce")
            if (guestHash != myHash || sig != expectedSig || nonce.isBlank() || isNonceUsed(appCtx, nonce)) {
                return@withContext PromoActivationResult(false, "Неверная подпись приглашения.")
            }
            markNonceUsed(appCtx, nonce)
            setPlusActive(appCtx, true, "FAM${ownerHash.take(8)}")
            triggerCelebration(NotesPlusUnlockSource.FAMILY_QR, "Подписка «Заметки +» подключена")
            PromoActivationResult(true, "Подписка «Заметки +» активирована!")
        } catch (_: Exception) {
            PromoActivationResult(false, "Не удалось подключиться. Проверьте, что оба телефона в одном Wi-Fi.")
        } finally {
            conn.disconnect()
        }
    }

    fun revokeLocalGuestLicense(context: Context) {
        val appCtx = context.applicationContext
        if (licenseRole(appCtx) == PlusLicenseRole.GUEST) {
            writeSignedLicense(appCtx, false, "", 0L, 0L, PlusLicenseRole.NONE, "")
        }
    }

    // ---------- СИНХРОНИЗАЦИЯ, ВЫГРУЗКА/ВОССТАНОВЛЕНИЕ ЗАМЕТОК И УДАЛЕНИЕ ПРОФИЛЯ ----------

    private fun postWorkerJson(endpointPath: String, body: JSONObject, timeoutMs: Int = 8000): Pair<Int, JSONObject?> {
        val baseUrl = NotesPlusConfig.PROMO_SERVER_URL.trim().trimEnd('/')
        if (baseUrl.isBlank()) return 0 to null
        return runCatching {
            val conn = (URL("$baseUrl$endpointPath").openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 6000
                readTimeout = timeoutMs
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=utf-8")
            }
            try {
                conn.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
                val code = conn.responseCode
                val stream = if (code in 200..299) conn.inputStream else conn.errorStream
                val raw = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
                code to runCatching { JSONObject(raw) }.getOrNull()
            } finally {
                conn.disconnect()
            }
        }.getOrElse { 0 to null }
    }

    suspend fun syncFromWorker(context: Context, force: Boolean = false): PromoActivationResult =
        withContext(Dispatchers.IO) {
            val appCtx = context.applicationContext
            if (NotesPlusConfig.PROMO_SERVER_URL.isBlank()) {
                return@withContext PromoActivationResult(false, "Сервер не настроен.")
            }

            ensureLoaded(appCtx)
            val prefs = appCtx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            val now = monotonicNow(appCtx)
            val lastSync = prefs.getLong(KEY_LAST_WORKER_SYNC, 0L)
            val activeNow = isPlusActive(appCtx)
            val syncInterval = if (activeNow) WORKER_SYNC_INTERVAL_MS else FREE_RESUME_SYNC_INTERVAL_MS
            if (!force && lastSync > 0L && abs(now - lastSync) < syncInterval) {
                return@withContext PromoActivationResult(activeNow, "Синхронизировано недавно.")
            }
            if (syncInFlight) {
                return@withContext PromoActivationResult(activeNow, "Проверка уже выполняется.")
            }

            syncInFlight = true
            var accountId = getOrCreateAccountId(appCtx)
            val deviceHash = getDeviceIdHash(appCtx)
            val (_, responseJson) = try {
                postWorkerJson(
                    "/api/sync-status",
                    JSONObject().put("accountId", accountId).put("deviceHash", deviceHash)
                )
            } finally {
                syncInFlight = false
            }
            if (responseJson == null) {
                return@withContext PromoActivationResult(false, "Нет связи с сервером.")
            }

            prefs.edit().putLong(KEY_LAST_WORKER_SYNC, now).apply()

            if (!responseJson.optBoolean("ok", false)) {
                return@withContext PromoActivationResult(false, responseJson.optString("message", "Ошибка проверки."))
            }

            hasCloudNotesBackup.value = responseJson.optBoolean("hasNotesBackup", false)

            if (!responseJson.optBoolean("linked", false)) {
                return@withContext PromoActivationResult(
                    false,
                    "ID профиля $accountId ещё не привязан."
                )
            }

            val restoredAcc = responseJson.optString("restoredAccountId").trim()
            if (restoredAcc.isNotBlank() && restoredAcc != accountId) {
                prefs.edit().putString(KEY_ACCOUNT_ID, restoredAcc).commit()
                accountId = restoredAcc
            }

            val ownerSubPaused = responseJson.optBoolean("ownerSubPaused", false)
            if (!responseJson.optBoolean("hasPlus", false)) {
                val curTag = activePromoCode(appCtx)
                if (ownerSubPaused || curTag == "CREATOROWNER" || curTag == "CREATOR_OWNER") {
                    writeSignedLicense(appCtx, false, "", 0L, 0L, PlusLicenseRole.NONE, "")
                }
                return@withContext PromoActivationResult(
                    false,
                    if (ownerSubPaused) "Тестовый Free-режим: подписка владельца временно отключена."
                    else "На профиле $accountId нет активного доступа."
                )
            }

            val signedKey = responseJson.optString("signedKey").trim()
            val grantNotice = responseJson.optString("grantNotice").trim()
            if (signedKey.isBlank()) {
                return@withContext PromoActivationResult(false, "Подпись доступа не получена.")
            }

            val serverIsCreator = responseJson.optBoolean("isCreatorOwner", false)
            val needCreatorUpgrade = serverIsCreator && !isServerVerifiedCreator(appCtx)

            val curTag = activePromoCode(appCtx)
            if ((curTag == "CREATOROWNER" || curTag == "CREATOR_OWNER" || curTag.startsWith("FAM")) && !needCreatorUpgrade) {
                return@withContext PromoActivationResult(true, "Активен постоянный доступ.")
            }

            val wasActive = isPlusActive(appCtx)
            val prevExp = licenseExpiresAt(appCtx)
            val serverExp = responseJson.optLong("expiresAtMs", 0L)

            if (!wasActive || needCreatorUpgrade || abs(serverExp - prevExp) > 60_000L || grantNotice.isNotBlank()) {
                val res = verifySignedOfflineKey(
                    context = appCtx,
                    rawCandidate = signedKey,
                    now = now,
                    suppressCelebration = true
                ) ?: return@withContext PromoActivationResult(false, "Неверный формат ответа сервера.")

                if (res.success) {
                    if (grantNotice.isNotBlank()) {
                        triggerCelebration(NotesPlusUnlockSource.PROMO_CODE, grantNotice)
                    } else if (!wasActive || needCreatorUpgrade) {
                        triggerCelebration(NotesPlusUnlockSource.PROMO_CODE, res.message)
                    }
                }
                return@withContext res
            }

            PromoActivationResult(true, "Доступ «Заметки +» актуален.")
        }

    suspend fun uploadNotesBackupToBot(
        context: Context,
        notes: List<Note>,
        categories: List<String>
    ): PromoActivationResult = withContext(Dispatchers.IO) {
        val appCtx = context.applicationContext
        val accountId = getOrCreateAccountId(appCtx)
        val deviceHash = getDeviceIdHash(appCtx)

        val activeNotes = notes.filter { !it.isDeleted }
        val notesArr = JSONArray().apply {
            activeNotes.forEach { n ->
                val checklistArr = JSONArray().apply {
                    n.checklist.forEach { item ->
                        put(JSONObject().put("text", item.text).put("checked", item.checked))
                    }
                }
                val tablesArr = JSONArray().apply {
                    n.tables.forEach { t ->
                        val rows = JSONArray().apply {
                            t.cells.forEach { row ->
                                put(JSONArray().apply { row.forEach { cell -> put(RichTextDocument.plainText(cell)) } })
                            }
                        }
                        put(JSONObject().put("cells", rows))
                    }
                }
                put(
                    JSONObject()
                        .put("category", n.category)
                        .put("title", n.title)
                        .put("body", n.plainBody)
                        .put("updatedAt", n.updatedAt)
                        .put("isFavorite", n.isFavorite)
                        .put("isLocked", n.isLocked)
                        .put("themeId", n.themeId)
                        .put("checklist", checklistArr)
                        .put("tables", tablesArr)
                )
            }
        }

        val savedPin = readAppSettings(appCtx).notesPinCode
        val payload = JSONObject()
            .put("accountId", accountId)
            .put("deviceHash", deviceHash)
            .put("categories", JSONArray(categories))
            .put("notesPinCode", savedPin)
            .put("notes", notesArr)

        if (payload.toString().toByteArray(Charsets.UTF_8).size > 480_000) {
            return@withContext PromoActivationResult(false, "Текста заметок больше 480 КБ — используйте локальный экспорт JSON.")
        }

        val (code, json) = postWorkerJson("/api/save-notes", payload, timeoutMs = 15000)
        if (json == null) {
            return@withContext PromoActivationResult(
                false,
                if (code == 413) "Объём текста слишком велик для облака." else "Не удалось связаться с сервером."
            )
        }
        val ok = json.optBoolean("ok", false)
        if (ok) hasCloudNotesBackup.value = true
        PromoActivationResult(
            success = ok,
            message = json.optString("message").ifBlank { "Не удалось сохранить заметки." }
        )
    }

    suspend fun fetchCloudNotesBackup(context: Context): CloudNotesBackupResult = withContext(Dispatchers.IO) {
        val appCtx = context.applicationContext
        val accountId = getOrCreateAccountId(appCtx)
        val deviceHash = getDeviceIdHash(appCtx)
        val (_, json) = postWorkerJson(
            "/api/restore-notes",
            JSONObject().put("accountId", accountId).put("deviceHash", deviceHash),
            timeoutMs = 15000
        )
        if (json == null) {
            return@withContext CloudNotesBackupResult(false, message = "Не удалось связаться с сервером.")
        }
        if (!json.optBoolean("ok", false)) {
            return@withContext CloudNotesBackupResult(false, message = json.optString("message", "Копия не найдена."))
        }
        val catArr = json.optJSONArray("categories") ?: JSONArray()
        val cats = (0 until catArr.length()).mapNotNull { catArr.optString(it).takeIf(String::isNotBlank) }
        CloudNotesBackupResult(
            success = true,
            accountId = json.optString("accountId", accountId),
            updatedAt = json.optLong("updatedAt", 0L),
            categories = cats,
            notesJson = json.optJSONArray("notes"),
            notesPinCode = json.optString("notesPinCode", "")
                .takeIf { it.length == 4 && it.all(Char::isDigit) }.orEmpty(),
            message = "Облачная копия получена."
        )
    }

    suspend fun deleteCloudAccount(context: Context): PromoActivationResult = withContext(Dispatchers.IO) {
        val appCtx = context.applicationContext
        val accountId = getOrCreateAccountId(appCtx)
        val deviceHash = getDeviceIdHash(appCtx)
        val (_, json) = postWorkerJson(
            "/api/delete-account",
            JSONObject().put("accountId", accountId).put("deviceHash", deviceHash)
        )
        if (json == null) {
            return@withContext PromoActivationResult(false, "Не удалось связаться с сервером.")
        }
        val ok = json.optBoolean("ok", false)
        if (ok) {
            hasCloudNotesBackup.value = false
            val prefs = appCtx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            prefs.edit()
                .remove(KEY_ACCOUNT_ID)
                .remove(KEY_ACCOUNT_CREATED_AT)
                .remove(KEY_LAST_WORKER_SYNC)
                .commit()
            val curTag = activePromoCode(appCtx)
            if (curTag != "CREATOROWNER" && curTag != "CREATOR_OWNER") {
                writeSignedLicense(appCtx, false, "", 0L, 0L, PlusLicenseRole.NONE, "")
            }
        }
        PromoActivationResult(
            success = ok,
            message = json.optString("message").ifBlank {
                if (ok) "Облачный профиль и архивы удалены." else "Ошибка удаления."
            }
        )
    }

    // ---------- ПРОВЕРКА ОФФЛАЙН-КЛЮЧЕЙ ECDSA (MN1.<payload>.<sig>) И ПРОМОКОДОВ ----------

    private fun extractKeyCandidate(raw: String): String {
        val trimmed = raw.trim()
        val idx = trimmed.indexOf("MN1.")
        return if (idx >= 0) {
            trimmed.substring(idx).takeWhile { !it.isWhitespace() }
        } else {
            trimmed
        }
    }

    private fun isKeyIdAlreadyUsed(context: Context, keyId: String): Boolean {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_USED_KEY_IDS, "[]") ?: "[]"
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).any { arr.optString(it) == keyId }
        }.getOrDefault(false)
    }

    private fun markKeyIdUsed(context: Context, keyId: String) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val arr = runCatching { JSONArray(prefs.getString(KEY_USED_KEY_IDS, "[]") ?: "[]") }.getOrDefault(JSONArray())
        val list = (0 until arr.length()).map { arr.optString(it) }.takeLast(80).toMutableList()
        if (keyId !in list) list.add(keyId)
        prefs.edit().putString(KEY_USED_KEY_IDS, JSONArray(list).toString()).commit()
    }

    private fun verifySignedOfflineKey(
        context: Context,
        rawCandidate: String,
        now: Long,
        suppressCelebration: Boolean = false
    ): PromoActivationResult? {
        if (!rawCandidate.startsWith("MN1.")) return null
        val pubB64 = NotesPlusConfig.LICENSE_PUBLIC_KEY_B64.trim()
        if (pubB64.isBlank()) {
            return PromoActivationResult(false, "В этой сборке ещё не задан публичный ключ проверки.")
        }

        val parts = rawCandidate.split('.')
        if (parts.size != 3) {
            return PromoActivationResult(false, "Неверный формат ключа активации.")
        }

        val flags = Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING
        val payloadBytes = runCatching { Base64.decode(parts[1], flags) }.getOrNull()
            ?: return PromoActivationResult(false, "Повреждённый ключ активации.")
        val sigBytes = runCatching { Base64.decode(parts[2], flags) }.getOrNull()
            ?: return PromoActivationResult(false, "Повреждённая подпись ключа.")

        val validSig = runCatching {
            val pubBytes = Base64.decode(pubB64, Base64.DEFAULT)
            val pubKey = KeyFactory.getInstance("EC").generatePublic(X509EncodedKeySpec(pubBytes))
            Signature.getInstance("SHA256withECDSA").run {
                initVerify(pubKey)
                update(payloadBytes)
                verify(sigBytes)
            }
        }.getOrDefault(false)

        if (!validSig) {
            return PromoActivationResult(false, "Ключ недействителен или подделан.")
        }

        val fields = String(payloadBytes, Charsets.UTF_8).split('|')
        if (fields.size < 5 || fields[0] != "1") {
            return PromoActivationResult(false, "Неподдерживаемая версия ключа.")
        }

        val keyId = normalizePromoCode(fields[1])
        val tier = fields[2].trim().uppercase(Locale.ROOT)
        val expSec = fields[3].trim().toLongOrNull() ?: -1L
        val boundAcc = normalizePromoCode(fields[4])
        if (keyId.isBlank() || expSec < 0L) {
            return PromoActivationResult(false, "Некорректные данные внутри ключа.")
        }

        val myAcc = getOrCreateAccountId(context)
        val isCreatorTier = tier == "O"
        if (isCreatorTier && (boundAcc == "*" || boundAcc.isBlank())) {
            return PromoActivationResult(false, "Ключ владельца должен быть привязан к профилю.")
        }
        if (boundAcc != "*" && boundAcc.isNotBlank() && boundAcc != normalizePromoCode(myAcc)) {
            return PromoActivationResult(
                false,
                "Этот ключ выпущен для профиля $boundAcc. Ваш ID профиля: $myAcc."
            )
        }

        val expiresAtMs = if (expSec == 0L) 0L else expSec * 1000L
        if (expiresAtMs > 0L && now >= expiresAtMs) {
            return PromoActivationResult(false, "Срок действия этого ключа уже закончился.")
        }

        if (!isCreatorTier && isKeyIdAlreadyUsed(context, keyId) && activePromoCode(context) == "KEY$keyId") {
            return PromoActivationResult(false, "Этот ключ уже активирован на данном устройстве.")
        }

        val grantedRole = when (tier) {
            "O", "M" -> PlusLicenseRole.OWNER
            else -> PlusLicenseRole.PROMO_SINGLE
        }
        val licenseTag = if (isCreatorTier) "CREATOROWNER" else "KEY$keyId"
        val deviceHash = getDeviceIdHash(context)
        writeSignedLicense(
            context = context,
            active = true,
            licenseTag = licenseTag,
            activatedAt = now,
            expiresAt = if (isCreatorTier) 0L else expiresAtMs,
            role = grantedRole,
            ownerHash = deviceHash
        )
        markKeyIdUsed(context, keyId)

        val periodText = if (!isCreatorTier && expiresAtMs > 0L) {
            val diff = (expiresAtMs - now).coerceAtLeast(0L)
            if (diff < DAY_MS) "${((diff + 3600_000L - 1L) / 3600_000L)} ч."
            else "${((diff + DAY_MS - 1L) / DAY_MS)} дн."
        } else {
            "навсегда"
        }

        if (!suppressCelebration) {
            triggerCelebration(
                NotesPlusUnlockSource.PROMO_CODE,
                if (isCreatorTier) "Владелец подтверждён" else "Доступ «Заметки +» ($periodText)"
            )
        }
        return PromoActivationResult(
            success = true,
            message = when {
                isCreatorTier -> "Аккаунт владельца подтверждён! «Заметки +» и функции владельца активны."
                grantedRole == PlusLicenseRole.OWNER ->
                    "«Заметки +» активирована ($periodText)! Можно подключить до ${NotesPlusConfig.MAX_FAMILY_DEVICES} устройств."
                else -> "Доступ «Заметки +» активирован на $periodText (телефон + 1 ПК)."
            }
        )
    }

    private fun readLocalPromoUsage(context: Context): MutableMap<String, List<String>> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_LOCAL_PROMO_USES, "{}") ?: "{}"
        val out = mutableMapOf<String, List<String>>()
        runCatching {
            val obj = JSONObject(raw)
            obj.keys().forEach { key ->
                val arr = obj.optJSONArray(key) ?: JSONArray()
                out[key] = (0 until arr.length()).mapNotNull { arr.optString(it).takeIf(String::isNotBlank) }
            }
        }
        return out
    }

    private fun writeLocalPromoUsage(context: Context, map: Map<String, List<String>>) {
        val obj = JSONObject()
        map.forEach { (code, devices) -> obj.put(code, JSONArray(devices)) }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY_LOCAL_PROMO_USES, obj.toString()).commit()
    }

    private fun recordFailedPromoAttempt(context: Context, now: Long) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val fails = prefs.getInt(KEY_PROMO_FAILS, 0) + 1
        if (fails >= NotesPlusConfig.PROMO_MAX_FAILED_ATTEMPTS) {
            prefs.edit()
                .putInt(KEY_PROMO_FAILS, 0)
                .putLong(KEY_PROMO_LOCK_UNTIL, now + NotesPlusConfig.PROMO_LOCKOUT_MS)
                .apply()
        } else {
            prefs.edit().putInt(KEY_PROMO_FAILS, fails).apply()
        }
    }

    suspend fun activatePromoCode(context: Context, rawCode: String): PromoActivationResult =
        withContext(Dispatchers.IO) {
            val appCtx = context.applicationContext
            val prefs = appCtx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            val now = monotonicNow(appCtx)
            val lockUntil = prefs.getLong(KEY_PROMO_LOCK_UNTIL, 0L)
            if (lockUntil > now) {
                val sec = ((lockUntil - now) / 1000L).coerceAtLeast(1L)
                return@withContext PromoActivationResult(false, "Подождите $sec сек перед следующей попыткой.")
            }

            val candidate = extractKeyCandidate(rawCode)
            if (candidate.length < 6) {
                return@withContext PromoActivationResult(false, "Введите ключ или промокод полностью.")
            }

            val signedOutcome = verifySignedOfflineKey(appCtx, candidate, now)
            if (signedOutcome != null) {
                if (signedOutcome.success) {
                    prefs.edit().putInt(KEY_PROMO_FAILS, 0).putLong(KEY_PROMO_LOCK_UNTIL, 0L).apply()
                } else {
                    recordFailedPromoAttempt(appCtx, now)
                }
                return@withContext signedOutcome
            }

            val clean = normalizePromoCode(candidate)
            val deviceHash = getDeviceIdHash(appCtx)
            val expectedFamily = normalizePromoCode(NotesPlusConfig.FAMILY_PROMO_CODE)
            if (NotesPlusConfig.LICENSE_PUBLIC_KEY_B64.isBlank() && clean == expectedFamily) {
                prefs.edit().putInt(KEY_PROMO_FAILS, 0).putLong(KEY_PROMO_LOCK_UNTIL, 0L).apply()
                val usageMap = readLocalPromoUsage(appCtx)
                val usedDevices = usageMap[clean].orEmpty().toMutableList()
                if (deviceHash !in usedDevices && usedDevices.size >= NotesPlusConfig.FAMILY_PROMO_MAX_USES) {
                    return@withContext PromoActivationResult(false, "Этот промокод уже использован.", remainingUses = 0)
                }
                if (deviceHash !in usedDevices) {
                    usedDevices.add(deviceHash)
                    usageMap[clean] = usedDevices
                    writeLocalPromoUsage(appCtx, usageMap)
                }
                val exp = now + NotesPlusConfig.TRIAL_PROMO_DAYS * DAY_MS
                writeSignedLicense(appCtx, true, clean, now, exp, PlusLicenseRole.OWNER, deviceHash)
                triggerCelebration(NotesPlusUnlockSource.PROMO_CODE, "Промо на ${NotesPlusConfig.TRIAL_PROMO_DAYS} дн.")
                return@withContext PromoActivationResult(
                    success = true,
                    message = "Промо-доступ «Заметки +» активирован на ${NotesPlusConfig.TRIAL_PROMO_DAYS} дн.",
                    remainingUses = 0
                )
            }

            recordFailedPromoAttempt(appCtx, now)
            PromoActivationResult(false, "Ключ или промокод не найден. Проверьте правильность ввода.")
        }

    suspend fun restoreSubscription(context: Context, silent: Boolean = false): PromoActivationResult =
        withContext(Dispatchers.IO) {
            val appCtx = context.applicationContext
            if (ensureLoaded(appCtx)) {
                return@withContext PromoActivationResult(true, "Доступ «Заметки +» активен на этом устройстве.")
            }
            val synced = syncFromWorker(appCtx, force = true)
            if (synced.success) return@withContext synced
            if (!silent) return@withContext synced
            PromoActivationResult(false, "Доступ не найден.")
        }

    fun isPlusTheme(themeId: String): Boolean =
        themeId in NotesPlusConfig.PLUS_THEME_IDS || themeId.startsWith("custom:")

    fun isPlusPlugin(pluginId: String): Boolean = pluginId in NotesPlusConfig.PLUS_PLUGIN_IDS

    fun canUseTheme(context: Context, themeId: String): Boolean =
        !isPlusTheme(themeId) || isPlusActive(context)

    fun canUsePlugin(context: Context, pluginId: String): Boolean =
        !isPlusPlugin(pluginId) || isPlusActive(context)

    fun canUseAnimatedThemes(context: Context): Boolean = isPlusActive(context)

    fun canUseKeyboardAnimation(context: Context): Boolean = isPlusActive(context)

    fun canLockMoreNotes(context: Context, currentLockedCount: Int): Boolean =
        isPlusActive(context) || currentLockedCount < NotesPlusConfig.FREE_LOCKED_NOTES_LIMIT

    fun remainingFreeLockedSlots(context: Context, currentLockedCount: Int): Int =
        if (isPlusActive(context)) Int.MAX_VALUE
        else (NotesPlusConfig.FREE_LOCKED_NOTES_LIMIT - currentLockedCount).coerceAtLeast(0)
}

internal val NotesPlusGold = Color(0xFFF3B84E)
internal val NotesPlusGoldSoft = Color(0xFFFFDE96)

private data class CelebrationParticle(
    val angleRad: Float,
    val speed: Float,
    val sizeDp: Float,
    val color: Color
)

@Composable
internal fun NotesPlusCelebrationHost(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current

    LaunchedEffect(Unit) {
        NotesPlusManager.syncFromWorker(context, force = false)
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME && !NotesPlusManager.isPlusActive(context)) {
                scope.launch {
                    NotesPlusManager.syncFromWorker(context, force = false)
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val event = NotesPlusManager.pendingCelebration.value ?: return
    val easeOut = remember { CubicBezierEasing(0.18f, 1f, 0.32f, 1f) }
    val burstProgress = remember(event.id) { Animatable(0f) }
    val badgeScale = remember(event.id) { Animatable(0.3f) }
    val contentAlpha = remember(event.id) { Animatable(0f) }

    val particles = remember(event.id) {
        val palette = listOf(NotesPlusGold, NotesPlusGoldSoft, Color(0xFF7CE8A5), Color(0xFFFFA74A), Color.White)
        List(36) { idx ->
            CelebrationParticle(
                angleRad = ((idx / 36f) * 2f * PI).toFloat() + ((idx % 5) - 2) * 0.08f,
                speed = 0.45f + ((idx * 37) % 100) / 110f,
                sizeDp = 3.5f + ((idx * 19) % 6),
                color = palette[idx % palette.size]
            )
        }
    }

    LaunchedEffect(event.id) {
        burstProgress.snapTo(0f)
        badgeScale.snapTo(0.3f)
        contentAlpha.snapTo(0f)
        launch { contentAlpha.animateTo(1f, tween(240)) }
        launch {
            badgeScale.animateTo(1f, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessLow))
        }
        burstProgress.animateTo(1f, tween(1700, easing = easeOut))
    }

    val haloPulse = rememberInfiniteTransition(label = "plus-celebration-halo")
    val haloScale by haloPulse.animateFloat(0.94f, 1.07f, infiniteRepeatable(tween(1500, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "halo")
    val rayAngle by haloPulse.animateFloat(0f, 360f, infiniteRepeatable(tween(14000, easing = FastOutSlowInEasing), RepeatMode.Restart), label = "ray")

    val (headline, emblem, subline) = when (event.source) {
        NotesPlusUnlockSource.PROMO_CODE -> Triple("Заметки + активны!", "🔑", "Все расширенные функции приложения открыты.")
        NotesPlusUnlockSource.BILLING_PURCHASE -> Triple("Заметки + активны!", "👑", "Свои фоны, живые сцены и все функции активны.")
        NotesPlusUnlockSource.FAMILY_QR -> Triple("Устройство подключено!", "📱", "Доступ «Заметки +» активен на этом устройстве.")
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .zIndex(100f)
            .background(Color(0xD80D110E).copy(alpha = 0.85f * contentAlpha.value))
            .clickable { NotesPlusManager.consumeCelebration() },
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val p = burstProgress.value
            val center = Offset(size.width / 2f, size.height * 0.39f)
            val maxR = minOf(size.width, size.height) * 0.56f

            listOf(0f, 0.2f).forEach { delay ->
                val ringP = ((p - delay) / (1f - delay)).coerceIn(0f, 1f)
                if (ringP > 0f && ringP < 1f) {
                    drawCircle(
                        color = NotesPlusGold.copy(alpha = (1f - ringP) * 0.55f),
                        radius = ringP * maxR,
                        center = center,
                        style = Stroke(width = (3.5f * (1f - ringP) + 1f).dp.toPx())
                    )
                }
            }

            rotate(rayAngle, pivot = center) {
                for (i in 0 until 10) {
                    val a = (i * 36f) * (PI.toFloat() / 180f)
                    val len = maxR * 0.48f * haloScale
                    drawLine(
                        color = NotesPlusGold.copy(alpha = 0.14f * contentAlpha.value),
                        start = center,
                        end = Offset(center.x + cos(a) * len, center.y + sin(a) * len),
                        strokeWidth = 2.dp.toPx()
                    )
                }
            }

            val fade = 1f - ((p - 0.55f) / 0.45f).coerceIn(0f, 1f)
            particles.forEach { pt ->
                val dist = p * maxR * 0.85f * pt.speed
                val x = center.x + cos(pt.angleRad) * dist
                val y = center.y + sin(pt.angleRad) * dist + p * p * 64.dp.toPx()
                drawCircle(
                    color = pt.color.copy(alpha = fade * 0.92f),
                    radius = pt.sizeDp.dp.toPx() * (0.7f + 0.3f * fade),
                    center = Offset(x, y)
                )
            }
        }

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 420.dp)
                .padding(horizontal = 24.dp)
                .graphicsLayer {
                    alpha = contentAlpha.value
                    scaleX = 0.90f + 0.10f * badgeScale.value
                    scaleY = 0.90f + 0.10f * badgeScale.value
                }
                .clickable(enabled = false) {},
            shape = RoundedCornerShape(30.dp),
            color = Color(0xFF1A1610),
            border = BorderStroke(1.5.dp, NotesPlusGold.copy(alpha = 0.72f)),
            shadowElevation = 24.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Brush.verticalGradient(listOf(Color(0xFF2D2415), Color(0xFF16130E))))
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(84.dp)
                        .graphicsLayer { scaleX = badgeScale.value * haloScale; scaleY = badgeScale.value * haloScale }
                        .clip(CircleShape)
                        .background(Brush.radialGradient(listOf(NotesPlusGold.copy(alpha = 0.38f), NotesPlusGold.copy(alpha = 0.12f))))
                        .border(2.dp, NotesPlusGold, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(emblem, fontSize = 36.sp)
                }

                PlusBadgeChip(label = "ЗАМЕТКИ + АКТИВНА")
                Text(headline, color = NotesPlusGoldSoft, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center)
                Text(
                    text = if (event.detail.isNotBlank()) "${event.detail}\n$subline" else subline,
                    color = Color(0xFFDAD0BE),
                    fontSize = 13.sp,
                    lineHeight = 19.sp,
                    textAlign = TextAlign.Center
                )

                Button(
                    onClick = { NotesPlusManager.consumeCelebration() },
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    shape = RoundedCornerShape(15.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = NotesPlusGold, contentColor = Color(0xFF1A140B))
                ) {
                    Text("Отлично!", fontSize = 15.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
internal fun AccountRecoveryKeyDialog(
    outcome: AccountRestoreOutcome,
    themeId: String = "",
    animateBackground: Boolean = false,
    onDismiss: () -> Unit,
    onRecovered: (AccountRestoreOutcome) -> Unit
) {
    val context = LocalContext.current
    val palette = rememberNoteThemePalette(themeId)
    var keyInput by remember(outcome) { mutableStateOf("") }
    var errorText by remember(outcome) { mutableStateOf<String?>(null) }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier.fillMaxWidth().widthIn(max = 430.dp).padding(horizontal = 20.dp),
            shape = RoundedCornerShape(26.dp),
            color = palette.bg,
            border = BorderStroke(1.3.dp, NotesPlusGold.copy(alpha = 0.65f)),
            shadowElevation = 18.dp
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(Modifier.weight(1f)) {
                        PlusBadgeChip(label = "МИНИ-АККАУНТ")
                        Spacer(Modifier.height(4.dp))
                        Text("Восстановить Заметки +", color = palette.text, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    }
                    Surface(
                        shape = CircleShape,
                        color = palette.cardBg,
                        modifier = Modifier.size(32.dp).clip(CircleShape).clickable(onClick = onDismiss)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Filled.Close, contentDescription = "Закрыть", tint = palette.muted, modifier = Modifier.size(16.dp))
                        }
                    }
                }

                Text(
                    "Данные профиля ${outcome.accountId} найдены.\nЧтобы перенести «Заметки +» на это устройство, введите 6-символьный ключ мини-аккаунта.",
                    color = palette.muted,
                    fontSize = 12.sp,
                    lineHeight = 18.sp
                )

                OutlinedTextField(
                    value = keyInput,
                    onValueChange = { keyInput = NotesPlusManager.normalizePromoCode(it).take(6); errorText = null },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    label = { Text("Ключ мини-аккаунта (6 символов)", color = palette.muted) },
                    shape = RoundedCornerShape(14.dp),
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters, imeAction = ImeAction.Done),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = palette.text,
                        unfocusedTextColor = palette.text,
                        focusedContainerColor = palette.cardBg,
                        unfocusedContainerColor = palette.cardBg,
                        focusedBorderColor = NotesPlusGold,
                        unfocusedBorderColor = palette.border
                    )
                )

                errorText?.let { Text(it, color = MaterialTheme.colorScheme.error, fontSize = 12.sp) }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        modifier = Modifier.weight(0.9f).height(44.dp).clip(RoundedCornerShape(14.dp)).clickable(onClick = onDismiss),
                        shape = RoundedCornerShape(14.dp),
                        color = palette.cardBg
                    ) {
                        Box(contentAlignment = Alignment.Center) { Text("Пропустить", color = palette.text, fontSize = 13.sp) }
                    }
                    Button(
                        onClick = {
                            val obj = runCatching { JSONObject(outcome.rawAccountJson) }.getOrNull()
                            if (obj == null) {
                                errorText = "Данные профиля повреждены"
                                return@Button
                            }
                            val res = NotesPlusManager.restoreAccountFromSnapshot(context, obj, keyInput)
                            if (res.status == AccountRestoreStatus.RESTORED_WITH_PLUS) onRecovered(res) else errorText = res.message
                        },
                        enabled = keyInput.length == 6,
                        modifier = Modifier.weight(1.3f).height(44.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = NotesPlusGold, contentColor = Color(0xFF1A140B))
                    ) {
                        Text("Подтвердить", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
internal fun PlusBadgeChip(modifier: Modifier = Modifier, label: String = "PLUS") {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = NotesPlusGold.copy(alpha = 0.20f),
        border = BorderStroke(1.dp, NotesPlusGold.copy(alpha = 0.65f))
    ) {
        Text(
            text = "✦ $label",
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
            color = NotesPlusGold,
            fontSize = 10.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 0.4.sp
        )
    }
}

@Composable
internal fun NotesPlusBannerCard(modifier: Modifier = Modifier, onOpenPlus: () -> Unit) {
    val context = LocalContext.current
    val isPlus = NotesPlusManager.isPlusActive(context)
    val daysLeft = NotesPlusManager.remainingDays(context)
    val hoursLeft = NotesPlusManager.remainingHours(context)

    val shimmer = rememberInfiniteTransition(label = "banner-shimmer")
    val sweep by shimmer.animateFloat(
        initialValue = -0.35f,
        targetValue = 1.35f,
        animationSpec = infiniteRepeatable(tween(3400, easing = FastOutSlowInEasing), RepeatMode.Restart),
        label = "sweep"
    )
    val iconPulse by shimmer.animateFloat(
        initialValue = 0.95f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(tween(1800, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "icon-pulse"
    )

    Surface(
        modifier = modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).clickable(onClick = onOpenPlus),
        shape = RoundedCornerShape(22.dp),
        color = Color(0xFF1F1A12),
        border = BorderStroke(1.2.dp, NotesPlusGold.copy(alpha = 0.60f))
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(Brush.horizontalGradient(listOf(Color(0xFF2B2214), Color(0xFF1A1610))))
            )
            Canvas(modifier = Modifier.matchParentSize()) {
                val x = size.width * sweep
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(Color.Transparent, NotesPlusGold.copy(alpha = 0.12f), Color.Transparent),
                        start = Offset(x - size.width * 0.25f, 0f),
                        end = Offset(x + size.width * 0.25f, size.height)
                    )
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .graphicsLayer { scaleX = iconPulse; scaleY = iconPulse }
                        .clip(RoundedCornerShape(14.dp))
                        .background(NotesPlusGold.copy(alpha = 0.22f))
                        .border(1.dp, NotesPlusGold.copy(alpha = 0.55f), RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(if (isPlus) "✓" else "✦", color = NotesPlusGold, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        Text("Заметки +", color = NotesPlusGoldSoft, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                        PlusBadgeChip(
                            label = when {
                                !isPlus -> "ДЕМО ВНУТРИ"
                                hoursLeft != null && hoursLeft < 24L -> "ОСТАЛОСЬ $hoursLeft Ч."
                                daysLeft != null -> "ОСТАЛОСЬ $daysLeft ДН."
                                else -> "АКТИВНА"
                            }
                        )
                    }
                    Text(
                        if (isPlus) "Свои фоны, живые темы, клавиатура → заметки и устройства"
                        else "Живое демо внутри • Свои фоны, живые темы и безлимит ПИН",
                        color = Color(0xFFD5C7AD),
                        fontSize = 12.sp,
                        lineHeight = 16.sp
                    )
                }
                Text("›", color = NotesPlusGold, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
internal fun AnimationDemoDialog(
    initialTab: Int = 0,
    themeId: String = "",
    animateBackground: Boolean = false,
    isPlusActive: Boolean = false,
    onOpenPlusScreen: () -> Unit,
    onDismiss: () -> Unit
) {
    val palette = rememberNoteThemePalette(themeId)
    val noteTheme = NoteThemes.find(themeId)
    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 1)) }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier.fillMaxWidth().widthIn(max = 440.dp).padding(horizontal = 18.dp),
            shape = RoundedCornerShape(26.dp),
            color = palette.bg,
            border = BorderStroke(1.3.dp, NotesPlusGold.copy(alpha = 0.65f)),
            shadowElevation = 20.dp
        ) {
            Box(Modifier.fillMaxWidth()) {
                if (noteTheme != null) {
                    Box(Modifier.matchParentSize()) {
                        NoteThemeCanvas(themeId = themeId, isMiniPreview = true, animated = animateBackground)
                        Box(Modifier.matchParentSize().background(noteTheme.surfaceTint.copy(alpha = 0.66f)))
                    }
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(Modifier.weight(1f)) {
                            PlusBadgeChip(label = "ЖИВОЕ ДЕМО")
                            Spacer(Modifier.height(3.dp))
                            Text(
                                "Анимации «Заметки +»",
                                color = palette.text,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Surface(
                            shape = CircleShape,
                            color = palette.cardBg,
                            modifier = Modifier.size(32.dp).clip(CircleShape).clickable(onClick = onDismiss)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Filled.Close, contentDescription = "Закрыть", tint = palette.muted, modifier = Modifier.size(16.dp))
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            0 to "Клавиатура → заметки",
                            1 to "Живые фоны"
                        ).forEach { (tabIdx, title) ->
                            val selected = selectedTab == tabIdx
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) NotesPlusGold else palette.cardBg,
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) NotesPlusGold else palette.border
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { selectedTab = tabIdx }
                            ) {
                                Text(
                                    title,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 9.dp),
                                    color = if (selected) Color(0xFF1A140B) else palette.text,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    AnimatedContent(
                        targetState = selectedTab,
                        transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(150)) },
                        label = "demo-tab-switch"
                    ) { tab ->
                        if (tab == 0) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    "Набранные буквы вылетают прямо с клавиш и красиво приземляются в текст заметки. Попробуйте нажать клавиши на мини-клавиатуре!",
                                    color = palette.muted,
                                    fontSize = 12.sp,
                                    lineHeight = 17.sp
                                )
                                KeyboardToNoteMiniPreview(accentColor = NotesPlusGold)
                            }
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    "Листайте сцены ниже и сравнивайте режим «Живой фон» и «Статика» в реальном времени.",
                                    color = palette.muted,
                                    fontSize = 12.sp,
                                    lineHeight = 17.sp
                                )
                                AnimatedThemesShowcaseStage(accentColor = NotesPlusGold)
                            }
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(
                            modifier = Modifier
                                .weight(if (isPlusActive) 1f else 0.9f)
                                .height(44.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable(onClick = onDismiss),
                            shape = RoundedCornerShape(14.dp),
                            color = palette.cardBg
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text("Закрыть", color = palette.text, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                            }
                        }
                        if (!isPlusActive) {
                            Button(
                                onClick = { onDismiss(); onOpenPlusScreen() },
                                modifier = Modifier.weight(1.4f).height(44.dp),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = NotesPlusGold, contentColor = Color(0xFF1A140B))
                            ) {
                                Text("Открыть в Заметки +", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun NotesPlusGateDialog(
    featureName: String,
    featureDescription: String,
    themeId: String = "",
    animateBackground: Boolean = false,
    onOpenPlusScreen: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val palette = rememberNoteThemePalette(themeId)
    val noteTheme = NoteThemes.find(themeId)
    var showCodeField by remember { mutableStateOf(false) }
    var codeInput by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var feedback by remember { mutableStateOf<Pair<Boolean, String>?>(null) }

    val lowerName = featureName.lowercase(Locale.ROOT)
    val showKeyboardPreview = lowerName.contains("клав")
    val showThemePreview = !showKeyboardPreview &&
            (lowerName.contains("фон") || lowerName.contains("тем") || lowerName.contains("аним"))

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier.fillMaxWidth().widthIn(max = 440.dp).padding(horizontal = 20.dp),
            shape = RoundedCornerShape(26.dp),
            color = palette.bg,
            border = BorderStroke(1.3.dp, NotesPlusGold.copy(alpha = 0.65f)),
            shadowElevation = 18.dp
        ) {
            Box(Modifier.fillMaxWidth()) {
                if (noteTheme != null) {
                    Box(Modifier.matchParentSize()) {
                        NoteThemeCanvas(themeId = themeId, isMiniPreview = true, animated = animateBackground)
                        Box(Modifier.matchParentSize().background(noteTheme.surfaceTint.copy(alpha = 0.62f)))
                    }
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(RoundedCornerShape(13.dp))
                                    .background(NotesPlusGold.copy(alpha = 0.22f))
                                    .border(1.dp, NotesPlusGold.copy(alpha = 0.55f), RoundedCornerShape(13.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Filled.Lock, contentDescription = null, tint = NotesPlusGold, modifier = Modifier.size(20.dp))
                            }
                            Column {
                                PlusBadgeChip(label = "ЗАМЕТКИ +")
                                Spacer(Modifier.height(2.dp))
                                Text(featureName, color = palette.text, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                        Surface(
                            shape = CircleShape,
                            color = palette.cardBg,
                            modifier = Modifier.size(32.dp).clip(CircleShape).clickable(onClick = onDismiss)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Filled.Close, contentDescription = "Закрыть", tint = palette.muted, modifier = Modifier.size(16.dp))
                            }
                        }
                    }

                    Text(featureDescription, color = palette.muted, fontSize = 13.sp, lineHeight = 19.sp)

                    if (showKeyboardPreview) {
                        KeyboardToNoteMiniPreview(accentColor = NotesPlusGold)
                    } else if (showThemePreview) {
                        AnimatedThemesShowcaseStage(
                            compact = true,
                            accentColor = NotesPlusGold
                        )
                    }

                    AnimatedVisibility(visible = showCodeField) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = codeInput,
                                onValueChange = { codeInput = it.take(240); feedback = null },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true,
                                label = { Text("Ключ активации или промокод", color = palette.muted) },
                                shape = RoundedCornerShape(14.dp),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = palette.text,
                                    unfocusedTextColor = palette.text,
                                    focusedContainerColor = palette.cardBg,
                                    unfocusedContainerColor = palette.cardBg,
                                    focusedBorderColor = NotesPlusGold,
                                    unfocusedBorderColor = palette.border
                                )
                            )
                            feedback?.let { (ok, msg) ->
                                Text(msg, color = if (ok) Color(0xFF7BE0A3) else MaterialTheme.colorScheme.error, fontSize = 12.sp)
                            }
                            Button(
                                onClick = {
                                    if (busy) return@Button
                                    scope.launch {
                                        busy = true
                                        val res = NotesPlusManager.activatePromoCode(context, codeInput)
                                        busy = false
                                        feedback = res.success to res.message
                                        if (res.success) onDismiss()
                                    }
                                },
                                enabled = !busy && codeInput.isNotBlank(),
                                modifier = Modifier.fillMaxWidth().height(44.dp),
                                shape = RoundedCornerShape(13.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = NotesPlusGold, contentColor = Color(0xFF1A140B))
                            ) {
                                if (busy) CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = Color(0xFF1A140B))
                                else Text("Применить ключ", fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    if (!showCodeField) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = NotesPlusGold.copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, NotesPlusGold.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable { showCodeField = true }
                        ) {
                            Text(
                                "Есть ключ или промокод? Нажмите сюда для ввода.",
                                modifier = Modifier.padding(12.dp),
                                color = palette.text.copy(alpha = 0.90f),
                                fontSize = 12.sp
                            )
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(
                            modifier = Modifier.weight(0.9f).height(45.dp).clip(RoundedCornerShape(14.dp)).clickable(onClick = onDismiss),
                            shape = RoundedCornerShape(14.dp),
                            color = palette.cardBg
                        ) {
                            Box(contentAlignment = Alignment.Center) { Text("Позже", color = palette.text, fontSize = 13.sp, fontWeight = FontWeight.Medium) }
                        }
                        Button(
                            onClick = { onDismiss(); onOpenPlusScreen() },
                            modifier = Modifier.weight(1.4f).height(45.dp),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = NotesPlusGold, contentColor = Color(0xFF1A140B))
                        ) {
                            Text("О Заметки +", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StaggeredPlusCard(
    index: Int,
    content: @Composable () -> Unit
) {
    val alphaAnim = remember { Animatable(0f) }
    val offsetAnim = remember { Animatable(24f) }
    LaunchedEffect(Unit) {
        delay((index * 55L).coerceAtMost(320L))
        launch { alphaAnim.animateTo(1f, tween(340, easing = FastOutSlowInEasing)) }
        launch { offsetAnim.animateTo(0f, spring(Spring.DampingRatioNoBouncy, Spring.StiffnessMediumLow)) }
    }
    Box(
        modifier = Modifier.graphicsLayer {
            alpha = alphaAnim.value
            translationY = offsetAnim.value
        }
    ) {
        content()
    }
}

@Composable
internal fun AnimatedThemesShowcaseStage(
    accentColor: Color,
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    val showcaseThemes = remember {
        NoteThemes.animatedShowcaseIds.mapNotNull { NoteThemes.find(it) }
    }
    if (showcaseThemes.isEmpty()) return

    var selectedIdx by remember { mutableIntStateOf(0) }
    var autoCycle by remember { mutableStateOf(true) }
    var liveAnimation by remember { mutableStateOf(true) }

    LaunchedEffect(autoCycle, liveAnimation, showcaseThemes.size) {
        if (!autoCycle) return@LaunchedEffect
        while (true) {
            delay(4300)
            selectedIdx = (selectedIdx + 1) % showcaseThemes.size
        }
    }

    val currentTheme = showcaseThemes[selectedIdx.coerceIn(0, showcaseThemes.lastIndex)]
    val palette = rememberNoteThemePalette(currentTheme.id)

    val liveDotPulse = rememberInfiniteTransition(label = "live-theme-dot")
    val dotAlpha by liveDotPulse.animateFloat(
        initialValue = 1f,
        targetValue = 0.32f,
        animationSpec = infiniteRepeatable(tween(850), RepeatMode.Reverse),
        label = "dot-alpha"
    )

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(if (compact) 154.dp else 196.dp)
                .clip(RoundedCornerShape(20.dp))
                .border(1.3.dp, NotesPlusGold.copy(alpha = 0.50f), RoundedCornerShape(20.dp))
        ) {
            AnimatedContent(
                targetState = currentTheme.id,
                transitionSpec = {
                    (fadeIn(tween(420)) + scaleIn(initialScale = 1.04f, animationSpec = tween(420)))
                        .togetherWith(fadeOut(tween(300)))
                },
                label = "theme-stage-switch",
                modifier = Modifier.fillMaxSize()
            ) { targetThemeId ->
                NoteThemeCanvas(
                    themeId = targetThemeId,
                    isMiniPreview = false,
                    animated = liveAnimation,
                    modifier = Modifier.fillMaxSize()
                )
            }

            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(68.dp)
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, Color.Black.copy(alpha = 0.72f))
                        )
                    )
            )

            Row(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .padding(10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(9.dp),
                    color = Color.Black.copy(alpha = 0.56f),
                    border = BorderStroke(0.8.dp, NotesPlusGold.copy(alpha = 0.65f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(
                                    if (liveAnimation) Color(0xFF7CE8A5).copy(alpha = dotAlpha)
                                    else Color.Gray
                                )
                        )
                        Text(
                            if (liveAnimation) "ЖИВОЙ ФОН" else "СТАТИКА",
                            color = Color.White,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.4.sp
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(9.dp),
                    color = Color.Black.copy(alpha = 0.56f),
                    border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.25f)),
                    modifier = Modifier
                        .clip(RoundedCornerShape(9.dp))
                        .clickable { liveAnimation = !liveAnimation }
                ) {
                    Text(
                        if (liveAnimation) "⏸ Пауза" else "▶ Вкл. анимацию",
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                        color = NotesPlusGoldSoft,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            if (!compact) {
                Surface(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .fillMaxWidth(0.76f)
                        .padding(bottom = 14.dp),
                    shape = RoundedCornerShape(16.dp),
                    color = palette.cardBg,
                    border = BorderStroke(1.dp, palette.border),
                    shadowElevation = 6.dp
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "Вечерние идеи",
                                color = palette.text,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                if (currentTheme.isPlus) "✦ PLUS" else "АНИМАЦИЯ",
                                color = palette.accent,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                        Text(
                            "☑ Поставить атмосферный фон\n☑ Сохранить важные мысли",
                            color = palette.muted,
                            fontSize = 11.sp,
                            lineHeight = 15.sp
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        currentTheme.title,
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                    if (!compact && currentTheme.description.isNotBlank()) {
                        Text(
                            currentTheme.description,
                            color = Color.White.copy(alpha = 0.78f),
                            fontSize = 10.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(Modifier.width(8.dp))
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = NotesPlusGold.copy(alpha = 0.24f),
                    border = BorderStroke(0.8.dp, NotesPlusGold.copy(alpha = 0.65f)),
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { autoCycle = !autoCycle }
                ) {
                    Text(
                        if (autoCycle) "${selectedIdx + 1}/${showcaseThemes.size} • авто" else "${selectedIdx + 1}/${showcaseThemes.size}",
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                        color = NotesPlusGoldSoft,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            showcaseThemes.forEachIndexed { idx, theme ->
                val isSelected = idx == selectedIdx
                val thumbScale by animateFloatAsState(
                    targetValue = if (isSelected) 1.05f else 0.96f,
                    animationSpec = spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMediumLow),
                    label = "showcase-thumb-$idx"
                )
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .width(62.dp)
                        .graphicsLayer { scaleX = thumbScale; scaleY = thumbScale }
                        .clickable {
                            selectedIdx = idx
                            autoCycle = false
                        }
                ) {
                    Box(
                        modifier = Modifier
                            .size(width = 58.dp, height = if (compact) 58.dp else 72.dp)
                            .clip(RoundedCornerShape(13.dp))
                            .border(
                                width = if (isSelected) 2.2.dp else 1.dp,
                                color = if (isSelected) NotesPlusGold else accentColor.copy(alpha = 0.30f),
                                shape = RoundedCornerShape(13.dp)
                            )
                    ) {
                        NoteThemeCanvas(
                            themeId = theme.id,
                            isMiniPreview = true,
                            animated = liveAnimation
                        )
                        if (theme.isPlus) {
                            Surface(
                                shape = RoundedCornerShape(5.dp),
                                color = Color(0xCC1B150B),
                                modifier = Modifier.align(Alignment.TopStart).padding(3.dp)
                            ) {
                                Text(
                                    "✦",
                                    modifier = Modifier.padding(horizontal = 3.dp, vertical = 1.dp),
                                    color = NotesPlusGold,
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        if (isSelected) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(4.dp)
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(NotesPlusGold)
                                    .border(1.dp, Color.White, CircleShape)
                            )
                        }
                    }
                    Spacer(Modifier.height(3.dp))
                    Text(
                        theme.title,
                        fontSize = 10.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                        color = if (isSelected) NotesPlusGold else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

/**
 * Отдельный экран «Аккаунт и устройства»:
 * - статус профиля и кнопка «Проверить статус профиля» прямо наверху;
 * - выделенный раздел «Перенос и устройства (QR)»;
 * - ключ переноса, резервный файл .mnplus и удаление облачных данных.
 */
@Composable
internal fun AccountScreen(
    settings: AppSettings,
    onOpenPlus: () -> Unit,
    onOpenQrHub: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val isPlus = NotesPlusManager.isPlusActive(context)
    val role = NotesPlusManager.licenseRole(context)
    val isCreator = NotesPlusManager.isServerVerifiedCreator(context)
    val expiresAt = NotesPlusManager.licenseExpiresAt(context)
    val daysLeft = NotesPlusManager.remainingDays(context)
    val hoursLeft = NotesPlusManager.remainingHours(context)
    var accountId by remember { mutableStateOf(NotesPlusManager.getOrCreateAccountId(context)) }
    val recoveryKey = remember { NotesPlusManager.getOrCreateRecoveryKey(context) }
    var showRecoveryKey by remember { mutableStateOf(false) }

    var syncingStatus by remember { mutableStateOf(false) }
    var deletingCloud by remember { mutableStateOf(false) }
    var confirmCloudDelete by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf<Pair<Boolean, String>?>(null) }
    var pendingRestoreOutcome by remember { mutableStateOf<AccountRestoreOutcome?>(null) }

    val exportLicenseLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        runCatching {
            context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(NotesPlusManager.exportStandaloneLicenseJson(context).toByteArray(Charsets.UTF_8))
            }
            Toast.makeText(context, "Конфиг подписки .mnplus сохранён", Toast.LENGTH_SHORT).show()
        }.onFailure {
            Toast.makeText(context, "Не удалось сохранить файл", Toast.LENGTH_SHORT).show()
        }
    }

    val importLicenseLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val raw = runCatching {
            context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
        }.getOrNull().orEmpty()
        if (raw.isBlank()) {
            statusMessage = false to "Не удалось прочитать файл конфига."
            return@rememberLauncherForActivityResult
        }
        val outcome = NotesPlusManager.importStandaloneLicenseJson(context, raw)
        when (outcome.status) {
            AccountRestoreStatus.NEEDS_RECOVERY_KEY -> pendingRestoreOutcome = outcome
            AccountRestoreStatus.RESTORED_WITH_PLUS -> {
                accountId = NotesPlusManager.getOrCreateAccountId(context)
                statusMessage = true to outcome.message
            }
            else -> {
                accountId = NotesPlusManager.getOrCreateAccountId(context)
                statusMessage = false to outcome.message
            }
        }
    }

    LaunchedEffect(Unit) {
        NotesPlusManager.ensureLoaded(context)
        accountId = NotesPlusManager.getOrCreateAccountId(context)
    }

    val accent = accentColor(settings.accent)
    val headerColor = roleColor(settings.headerColor, mixColors(MaterialTheme.colorScheme.surface, accent, 0.14f))
    val headerContent = contrastColor(headerColor)
    val headerShape = RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp)

    pendingRestoreOutcome?.let { outcome ->
        AccountRecoveryKeyDialog(
            outcome = outcome,
            themeId = settings.appBackgroundTheme,
            animateBackground = settings.animateBackgroundThemes,
            onDismiss = { pendingRestoreOutcome = null },
            onRecovered = { res ->
                pendingRestoreOutcome = null
                accountId = NotesPlusManager.getOrCreateAccountId(context)
                statusMessage = true to res.message
            }
        )
    }

    if (confirmCloudDelete) {
        CustomConfirmDialog(
            title = "Удалить облачные данные?",
            message = "Будут удалены привязка ID профиля $accountId и сохранённый в облаке текстовый архив. Заметки на самом телефоне останутся нетронутыми.",
            confirmText = "Удалить",
            isDanger = true,
            themeId = settings.appBackgroundTheme,
            animateBackground = settings.animateBackgroundThemes,
            onDismiss = { confirmCloudDelete = false },
            onConfirm = {
                confirmCloudDelete = false
                if (deletingCloud) return@CustomConfirmDialog
                scope.launch {
                    deletingCloud = true
                    val res = NotesPlusManager.deleteCloudAccount(context)
                    deletingCloud = false
                    accountId = NotesPlusManager.getOrCreateAccountId(context)
                    statusMessage = res.success to res.message
                    Toast.makeText(context, res.message, Toast.LENGTH_LONG).show()
                }
            }
        )
    }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(10.dp, headerShape, clip = false)
                .clip(headerShape)
                .background(Brush.verticalGradient(listOf(headerColor, mixColors(headerColor, Color.Black, 0.16f))))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 10.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = headerContent.copy(alpha = 0.12f),
                    modifier = Modifier.size(38.dp).clip(CircleShape).clickable(onClick = onBack)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Filled.ArrowBack, contentDescription = "Назад", tint = headerContent, modifier = Modifier.size(20.dp))
                    }
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("Аккаунт", color = headerContent, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                    Text(
                        "Профиль, статус «Заметки +» и QR-перенос",
                        color = headerContent.copy(alpha = 0.76f),
                        fontSize = 12.sp
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Профиль и проверка статуса — сразу наверху
            StaggeredPlusCard(0) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(
                        1.2.dp,
                        if (isPlus) NotesPlusGold.copy(alpha = 0.62f)
                        else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
                    )
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(54.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (isPlus) NotesPlusGold.copy(alpha = 0.22f)
                                        else accent.copy(alpha = 0.16f)
                                    )
                                    .border(
                                        1.4.dp,
                                        if (isPlus) NotesPlusGold.copy(alpha = 0.72f) else accent.copy(alpha = 0.45f),
                                        CircleShape
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                if (isCreator) {
                                    Text("👑", fontSize = 24.sp)
                                } else {
                                    Icon(
                                        Icons.Filled.Person,
                                        contentDescription = null,
                                        tint = if (isPlus) NotesPlusGold else accent,
                                        modifier = Modifier.size(28.dp)
                                    )
                                }
                            }
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(
                                    when {
                                        isCreator -> "Владелец (@iavsetii)"
                                        isPlus && role == PlusLicenseRole.OWNER -> "Заметки + • Полная"
                                        isPlus && role == PlusLicenseRole.PROMO_SINGLE -> "Заметки + • Промо"
                                        isPlus -> "Заметки + • Устройство"
                                        else -> "Обычный профиль"
                                    },
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                if (isPlus && expiresAt > 0L) {
                                    val fmt = remember { SimpleDateFormat("dd.MM.yyyy HH:mm", Locale("ru")) }
                                    val remStr = if (hoursLeft != null && hoursLeft < 24L) "$hoursLeft ч." else "${daysLeft ?: 0} дн."
                                    PlusBadgeChip(label = "ОСТАЛОСЬ $remStr • ДО ${fmt.format(Date(expiresAt))}")
                                } else if (isPlus) {
                                    PlusBadgeChip(label = if (isCreator) "ВЛАДЕЛЕЦ" else "АКТИВНА")
                                } else {
                                    Text(
                                        "Бесплатный режим · можно подключить «Заметки +»",
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontSize = 12.sp
                                    )
                                }
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable {
                                val clip = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                clip.setPrimaryClip(ClipData.newPlainText("ID аккаунта", accountId))
                                Toast.makeText(context, "ID скопирован: $accountId", Toast.LENGTH_SHORT).show()
                            }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 13.dp, vertical = 11.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(Modifier.weight(1f).padding(end = 10.dp)) {
                                    Text("ID профиля", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                                    Text("Нажмите, чтобы скопировать", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Text(
                                    accountId,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = NotesPlusGold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }

                        Button(
                            onClick = {
                                if (syncingStatus) return@Button
                                scope.launch {
                                    syncingStatus = true
                                    val res = NotesPlusManager.syncFromWorker(context, force = true)
                                    syncingStatus = false
                                    accountId = NotesPlusManager.getOrCreateAccountId(context)
                                    statusMessage = res.success to res.message
                                    Toast.makeText(context, res.message, Toast.LENGTH_SHORT).show()
                                }
                            },
                            enabled = !syncingStatus,
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = accent,
                                contentColor = contrastColor(accent)
                            )
                        ) {
                            if (syncingStatus) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = contrastColor(accent))
                            } else {
                                Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(7.dp))
                                Text("Проверить статус профиля", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        AnimatedVisibility(visible = statusMessage != null) {
                            statusMessage?.let { (ok, msg) ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (ok) accent.copy(alpha = 0.14f) else MaterialTheme.colorScheme.error.copy(alpha = 0.14f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        msg,
                                        modifier = Modifier.padding(11.dp),
                                        color = if (ok) accent else MaterialTheme.colorScheme.error,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                        }

                        OutlinedButton(
                            onClick = onOpenPlus,
                            modifier = Modifier.fillMaxWidth().height(44.dp),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, NotesPlusGold.copy(alpha = 0.65f))
                        ) {
                            Text(
                                if (isPlus) "✦ Возможности «Заметки +» и демо" else "✦ Открыть «Заметки +», демо и ввод ключа",
                                color = NotesPlusGold,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // 2. Отдельный раздел QR-переноса и устройств
            StaggeredPlusCard(1) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, NotesPlusGold.copy(alpha = 0.45f))
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            "Перенос и устройства (QR)",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            "Единый центр передачи: встроенный сканер камеры, подключение ПК, перенос заметок на другой телефон и выдача доступа на устройства.",
                            fontSize = 12.sp,
                            lineHeight = 17.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(
                            onClick = onOpenQrHub,
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = NotesPlusGold,
                                contentColor = Color(0xFF1A140B)
                            )
                        ) {
                            Text("Открыть сканер и QR (ПК и телефоны)", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // 3. Резервный файл (.mnplus) и облако
            StaggeredPlusCard(2) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            "🪪 Резервная копия профиля (.mnplus)",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            "Небольшой файл можно сохранить в Загрузки/Документы — он поможет вернуть профиль и доступ «Заметки +» при смене телефона или переустановке.",
                            fontSize = 12.sp,
                            lineHeight = 17.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable {
                                if (showRecoveryKey) {
                                    val clip = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    clip.setPrimaryClip(ClipData.newPlainText("Ключ восстановления", recoveryKey))
                                    Toast.makeText(context, "Ключ скопирован", Toast.LENGTH_SHORT).show()
                                } else {
                                    showRecoveryKey = true
                                }
                            }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Ключ переноса на другое устр.:", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    if (showRecoveryKey) recoveryKey else "Показать ••••••",
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (showRecoveryKey) accent else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { exportLicenseLauncher.launch("MomNotes_Plus_$accountId.mnplus") },
                                modifier = Modifier.weight(1f).height(42.dp),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("Сохранить .mnplus", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            }
                            OutlinedButton(
                                onClick = { importLicenseLauncher.launch(arrayOf("*/*")) },
                                modifier = Modifier.weight(1f).height(42.dp),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("Восстановить файл", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }

                        TextButton(
                            onClick = { confirmCloudDelete = true },
                            enabled = !deletingCloud,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                "🗑️ Удалить облачные данные профиля",
                                color = MaterialTheme.colorScheme.error.copy(alpha = 0.85f),
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun NotesPlusScreen(
    settings: AppSettings,
    onOpenFamilyQr: () -> Unit = {},
    onOpenAccount: () -> Unit = {},
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current
    val scrollState = rememberScrollState()
    var demoSectionTopPx by remember { mutableIntStateOf(0) }

    val isPlus = NotesPlusManager.isPlusActive(context)
    val role = NotesPlusManager.licenseRole(context)
    val isOwner = NotesPlusManager.isOwner(context)
    val isCreator = NotesPlusManager.isServerVerifiedCreator(context)
    val expiresAt = NotesPlusManager.licenseExpiresAt(context)
    val daysLeft = NotesPlusManager.remainingDays(context)
    val hoursLeft = NotesPlusManager.remainingHours(context)
    var accountId by remember { mutableStateOf(NotesPlusManager.getOrCreateAccountId(context)) }

    val accent = accentColor(settings.accent)
    val headerShape = RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp)

    var promoCode by remember { mutableStateOf("") }
    var activating by remember { mutableStateOf(false) }
    var syncingStatus by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf<Pair<Boolean, String>?>(null) }

    LaunchedEffect(Unit) {
        NotesPlusManager.ensureLoaded(context)
        NotesPlusManager.syncFromWorker(context, force = false)
        accountId = NotesPlusManager.getOrCreateAccountId(context)
    }

    val pulse = rememberInfiniteTransition(label = "plus-pulse")
    val glowScale by pulse.animateFloat(0.95f, 1.05f, infiniteRepeatable(tween(1800, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "glow")
    val headerGlowShift by pulse.animateFloat(0f, 1f, infiniteRepeatable(tween(7000, easing = LinearEasing), RepeatMode.Restart), label = "header-glow")

    fun submitCode() {
        if (activating || promoCode.isBlank()) return
        focusManager.clearFocus()
        scope.launch {
            activating = true
            val res = NotesPlusManager.activatePromoCode(context, promoCode)
            activating = false
            statusMessage = res.success to res.message
            if (res.success) promoCode = ""
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(10.dp, headerShape, clip = false)
                .clip(headerShape)
                .background(Brush.verticalGradient(listOf(Color(0xFF2B2214), Color(0xFF16110A))))
        ) {
            Canvas(modifier = Modifier.matchParentSize()) {
                val glowX = size.width * (0.25f + 0.5f * sin(headerGlowShift * 2f * PI.toFloat()) * 0.5f + 0.25f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(NotesPlusGold.copy(alpha = 0.18f), Color.Transparent),
                        center = Offset(glowX, size.height * 0.35f),
                        radius = size.width * 0.45f
                    ),
                    center = Offset(glowX, size.height * 0.35f),
                    radius = size.width * 0.45f
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 10.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.12f),
                    modifier = Modifier.size(38.dp).clip(CircleShape).clickable(onClick = onBack)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Filled.ArrowBack, contentDescription = "Назад", tint = Color.White, modifier = Modifier.size(20.dp))
                    }
                }
                Spacer(Modifier.size(12.dp))
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Заметки +", color = NotesPlusGoldSoft, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                        PlusBadgeChip(label = if (isCreator) "ВЛАДЕЛЕЦ" else if (isPlus) "АКТИВНА" else "PLUS")
                    }
                    Text("Живые фоны, клавиатура → заметки и устройства", color = Color(0xFFD5C7AD), fontSize = 12.sp)
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(scrollState)
                .navigationBarsPadding()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Карточка статуса
            StaggeredPlusCard(0) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.3.dp, NotesPlusGold.copy(alpha = 0.58f))
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(68.dp)
                                .graphicsLayer { scaleX = glowScale; scaleY = glowScale }
                                .clip(CircleShape)
                                .background(
                                    Brush.radialGradient(
                                        listOf(NotesPlusGold.copy(alpha = 0.30f), NotesPlusGold.copy(alpha = 0.10f))
                                    )
                                )
                                .border(1.6.dp, NotesPlusGold.copy(alpha = 0.72f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(if (isCreator) "👑" else if (isPlus) "✓" else "✦", color = NotesPlusGold, fontSize = 31.sp, fontWeight = FontWeight.Bold)
                        }

                        Text(
                            when {
                                !isPlus -> "Доступ «Заметки +»"
                                isCreator -> "Заметки + • Владелец (@iavsetii)"
                                role == PlusLicenseRole.OWNER -> "Заметки + активны (Владелец)"
                                role == PlusLicenseRole.PROMO_SINGLE -> "Заметки + активны (Промо)"
                                else -> "Заметки + активны (Устройство)"
                            },
                            color = MaterialTheme.colorScheme.onSurface,
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )

                        if (isPlus && expiresAt > 0L) {
                            val fmt = remember { SimpleDateFormat("dd.MM.yyyy HH:mm", Locale("ru")) }
                            val remStr = if (hoursLeft != null && hoursLeft < 24L) "$hoursLeft ч." else "${daysLeft ?: 0} дн."
                            PlusBadgeChip(label = "ОСТАЛОСЬ $remStr • ДО ${fmt.format(Date(expiresAt))}")
                        }

                        Text(
                            when {
                                !isPlus -> "Заметки, плагины, напоминания и подключение 1 ПК всегда бесплатны. «Заметки +» открывает свои фото/GIF/видео-фоны, живые темы, анимацию «клавиатура → заметки» и безлимит заметок под ПИН-кодом."
                                isCreator -> "Ваш аккаунт подтверждён сервером. Открыты все функции и передача подписки по QR на телефоны и ПК."
                                role == PlusLicenseRole.OWNER -> "Открыты все функции «Заметки +» и подключение до ${NotesPlusConfig.MAX_FAMILY_DEVICES} устройств (ПК и телефоны)."
                                role == PlusLicenseRole.PROMO_SINGLE -> "Открыты все функции «Заметки +» на телефоне и 1 вашем ПК."
                                else -> "Это устройство подключено к «Заметки +». Все расширенные функции открыты."
                            },
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 13.sp,
                            lineHeight = 19.sp,
                            textAlign = TextAlign.Center
                        )

                        if (!isPlus) {
                            OutlinedButton(
                                onClick = {
                                    scope.launch { scrollState.animateScrollTo(demoSectionTopPx) }
                                },
                                modifier = Modifier.fillMaxWidth().height(44.dp),
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.2.dp, NotesPlusGold.copy(alpha = 0.72f))
                            ) {
                                Text(
                                    "🎬 Смотреть живое демо анимаций ↓",
                                    color = NotesPlusGold,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        Button(
                            onClick = onOpenFamilyQr,
                            modifier = Modifier.fillMaxWidth().height(46.dp),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isOwner) NotesPlusGold else MaterialTheme.colorScheme.surfaceVariant,
                                contentColor = if (isOwner) Color(0xFF1A140B) else MaterialTheme.colorScheme.onSurface
                            )
                        ) {
                            Text(
                                "📲 Перенос и устройства (QR)",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // 2. Живые предпросмотры возможностей
            Text(
                "Посмотрите в действии",
                color = MaterialTheme.colorScheme.onBackground,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .padding(horizontal = 4.dp, vertical = 2.dp)
                    .onGloballyPositioned { coords ->
                        demoSectionTopPx = coords.positionInParent().y.toInt()
                    }
            )

            // Предпросмотр А: Живые анимированные фоны и темы
            StaggeredPlusCard(1) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, NotesPlusGold.copy(alpha = 0.42f))
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(15.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    "✨ Анимированные фоны и темы",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    "Переключайте сцены ниже, чтобы оценить живую анимацию",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            PlusBadgeChip(label = "9 СЦЕН")
                        }

                        AnimatedThemesShowcaseStage(accentColor = accent)
                    }
                }
            }

            // Предпросмотр Б: Мини-видео демо «Клавиатура → заметки»
            StaggeredPlusCard(2) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, NotesPlusGold.copy(alpha = 0.42f))
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(15.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    "⌨️ Клавиатура → заметки",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    "Буквы срываются с клавиш и красиво приземляются в текст",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            PlusBadgeChip(label = "ДЕМО")
                        }

                        KeyboardToNoteMiniPreview(accentColor = NotesPlusGold)
                    }
                }
            }

            // 3. Подробный список возможностей
            Text(
                "Что входит в Заметки +",
                color = MaterialTheme.colorScheme.onBackground,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
            )

            StaggeredPlusCard(3) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    NotesPlusManager.perks.forEach { perk ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(
                                1.dp,
                                if (isPlus) NotesPlusGold.copy(alpha = 0.42f)
                                else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(42.dp)
                                        .clip(RoundedCornerShape(13.dp))
                                        .background(
                                            Brush.linearGradient(
                                                listOf(NotesPlusGold.copy(alpha = 0.24f), NotesPlusGold.copy(alpha = 0.10f))
                                            )
                                        )
                                        .border(0.8.dp, NotesPlusGold.copy(alpha = 0.35f), RoundedCornerShape(13.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(perk.icon, fontSize = 20.sp)
                                }
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(perk.title, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                                    Text(perk.description, fontSize = 12.sp, lineHeight = 17.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 2.dp)) {
                                        Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)) {
                                            Text(
                                                "Бесплатно: ${perk.freeText}",
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                                fontSize = 10.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Surface(shape = RoundedCornerShape(8.dp), color = accent.copy(alpha = 0.16f)) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                                            ) {
                                                Icon(Icons.Filled.Check, contentDescription = null, tint = accent, modifier = Modifier.size(11.dp))
                                                Text(
                                                    "Заметки +: ${perk.plusText}",
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = accent
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 4. Активация по ключу или промокоду
            if (!isOwner) {
                StaggeredPlusCard(4) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, NotesPlusGold.copy(alpha = 0.45f))
                    ) {
                        Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("🔑 Ключ доступа или промокод", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                            Text(
                                "Вставьте ключ доступа вручную или откройте экран Аккаунта, чтобы проверить статус профиля.",
                                fontSize = 12.sp,
                                lineHeight = 17.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            OutlinedTextField(
                                value = promoCode,
                                onValueChange = { promoCode = it.take(240); statusMessage = null },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true,
                                label = { Text("Ключ (MN1....) или промокод") },
                                shape = RoundedCornerShape(14.dp),
                                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.None, imeAction = ImeAction.Done),
                                keyboardActions = KeyboardActions(onDone = { submitCode() }),
                                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = NotesPlusGold)
                            )

                            TextButton(
                                onClick = {
                                    val clip = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    val pasted = clip.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString().orEmpty().trim()
                                    if (pasted.isBlank()) {
                                        Toast.makeText(context, "Буфер обмена пуст", Toast.LENGTH_SHORT).show()
                                    } else {
                                        promoCode = pasted.take(240)
                                        statusMessage = null
                                        if (pasted.contains("MN1.")) submitCode()
                                    }
                                },
                                modifier = Modifier.align(Alignment.Start)
                            ) {
                                Text("📋 Вставить ключ из буфера", color = NotesPlusGold, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            }

                            AnimatedVisibility(visible = statusMessage != null) {
                                statusMessage?.let { (ok, msg) ->
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (ok) accent.copy(alpha = 0.14f) else MaterialTheme.colorScheme.error.copy(alpha = 0.14f),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            msg,
                                            modifier = Modifier.padding(10.dp),
                                            color = if (ok) accent else MaterialTheme.colorScheme.error,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                }
                            }

                            Button(
                                onClick = { submitCode() },
                                enabled = !activating && promoCode.isNotBlank(),
                                modifier = Modifier.fillMaxWidth().height(46.dp),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = NotesPlusGold, contentColor = Color(0xFF1A140B))
                            ) {
                                if (activating) {
                                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = Color(0xFF1A140B))
                                } else {
                                    Text("Активировать", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }

            // 5. Компактный переход в отдельный экран Аккаунта
            StaggeredPlusCard(5) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, NotesPlusGold.copy(alpha = 0.35f))
                ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Профиль и синхронизация", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable {
                                val clip = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                clip.setPrimaryClip(ClipData.newPlainText("ID аккаунта", accountId))
                                Toast.makeText(context, "ID скопирован: $accountId", Toast.LENGTH_SHORT).show()
                            }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 9.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "ID профиля",
                                    modifier = Modifier.weight(1f).padding(end = 8.dp),
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    accountId,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = NotesPlusGold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    if (syncingStatus) return@Button
                                    scope.launch {
                                        syncingStatus = true
                                        val res = NotesPlusManager.syncFromWorker(context, force = true)
                                        syncingStatus = false
                                        accountId = NotesPlusManager.getOrCreateAccountId(context)
                                        statusMessage = res.success to res.message
                                        Toast.makeText(context, res.message, Toast.LENGTH_SHORT).show()
                                    }
                                },
                                enabled = !syncingStatus,
                                modifier = Modifier.weight(1f).height(42.dp),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = accent.copy(alpha = 0.16f),
                                    contentColor = accent
                                )
                            ) {
                                if (syncingStatus) {
                                    CircularProgressIndicator(modifier = Modifier.size(15.dp), strokeWidth = 2.dp, color = accent)
                                } else {
                                    Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(5.dp))
                                    Text("Проверить", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                            OutlinedButton(
                                onClick = onOpenAccount,
                                modifier = Modifier.weight(1.2f).height(42.dp),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Filled.Person, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(5.dp))
                                Text("Аккаунт", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
        }
    }
}