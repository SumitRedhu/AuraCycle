package com.example.data.preferences

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import java.security.MessageDigest
import java.security.SecureRandom

private val Context.dataStore by preferencesDataStore(name = "auracycle_prefs")
private val Context.pinDataStore by preferencesDataStore(name = "auracycle_pin_prefs")

data class UserPreferences(
    val defaultCycleLength: Int = 28,
    val defaultPeriodLength: Int = 5,
    val waterGoalGlasses: Int = 8,
    val pillReminderEnabled: Boolean = false,
    val pillReminderHour: Int = 8,
    val pillReminderMinute: Int = 30,
    val pillReminderLabel: String = "Daily Pill",
    val onboardingCompleted: Boolean = false,
    val pinEnabled: Boolean = false,
    val pinHash: String = "",
    val pinSalt: String = "",
    val biometricEnabled: Boolean = false
)

object PinHasher {
    private val random = SecureRandom()

    fun generateSalt(): String {
        val bytes = ByteArray(16)
        random.nextBytes(bytes)
        return bytes.joinToString("") { "%02x".format(it) }
    }

    fun hashPin(pin: String, salt: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val hashBytes = digest.digest("$salt:$pin".toByteArray(Charsets.UTF_8))
        return hashBytes.joinToString("") { "%02x".format(it) }
    }

    fun verify(pin: String, salt: String, expectedHash: String): Boolean {
        if (salt.isEmpty() || expectedHash.isEmpty() || pin.length != 4) return false
        val actual = hashPin(pin, salt).toByteArray(Charsets.UTF_8)
        val expected = expectedHash.toByteArray(Charsets.UTF_8)
        return MessageDigest.isEqual(actual, expected)
    }
}

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val DEFAULT_CYCLE_LENGTH = intPreferencesKey("default_cycle_length")
        val DEFAULT_PERIOD_LENGTH = intPreferencesKey("default_period_length")
        val WATER_GOAL_GLASSES = intPreferencesKey("water_goal_glasses")
        val PILL_REMINDER_ENABLED = booleanPreferencesKey("pill_reminder_enabled")
        val PILL_REMINDER_HOUR = intPreferencesKey("pill_reminder_hour")
        val PILL_REMINDER_MINUTE = intPreferencesKey("pill_reminder_minute")
        val PILL_REMINDER_LABEL = stringPreferencesKey("pill_reminder_label")
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val PIN_ENABLED = booleanPreferencesKey("pin_enabled")
        val PIN_HASH = stringPreferencesKey("pin_hash")
        val PIN_SALT = stringPreferencesKey("pin_salt")
        val BIOMETRIC_ENABLED = booleanPreferencesKey("biometric_enabled")
    }

    val preferencesFlow: Flow<UserPreferences> = combine(
        context.dataStore.data,
        context.pinDataStore.data
    ) { prefs, pinPrefs ->
        val pinEnabled = pinPrefs[Keys.PIN_ENABLED] ?: prefs[Keys.PIN_ENABLED] ?: false
        val pinHash = pinPrefs[Keys.PIN_HASH] ?: prefs[Keys.PIN_HASH] ?: ""
        val pinSalt = pinPrefs[Keys.PIN_SALT] ?: prefs[Keys.PIN_SALT] ?: ""
        val biometricEnabled = pinEnabled && (pinPrefs[Keys.BIOMETRIC_ENABLED] ?: false)

        UserPreferences(
            defaultCycleLength = prefs[Keys.DEFAULT_CYCLE_LENGTH] ?: 28,
            defaultPeriodLength = prefs[Keys.DEFAULT_PERIOD_LENGTH] ?: 5,
            waterGoalGlasses = prefs[Keys.WATER_GOAL_GLASSES] ?: 8,
            pillReminderEnabled = prefs[Keys.PILL_REMINDER_ENABLED] ?: false,
            pillReminderHour = prefs[Keys.PILL_REMINDER_HOUR] ?: 8,
            pillReminderMinute = prefs[Keys.PILL_REMINDER_MINUTE] ?: 30,
            pillReminderLabel = prefs[Keys.PILL_REMINDER_LABEL] ?: "Daily Pill",
            onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
            pinEnabled = pinEnabled,
            pinHash = pinHash,
            pinSalt = pinSalt,
            biometricEnabled = biometricEnabled
        )
    }

    suspend fun getCurrentPreferences(): UserPreferences = preferencesFlow.first()

    suspend fun updateCycleSettings(cycleLength: Int, periodLength: Int, waterGoal: Int) {
        context.dataStore.edit { prefs ->
            prefs[Keys.DEFAULT_CYCLE_LENGTH] = cycleLength.coerceIn(21, 45)
            prefs[Keys.DEFAULT_PERIOD_LENGTH] = periodLength.coerceIn(2, 10)
            prefs[Keys.WATER_GOAL_GLASSES] = waterGoal.coerceIn(4, 14)
        }
    }

    suspend fun updatePillReminder(enabled: Boolean, hour: Int, minute: Int, label: String) {
        context.dataStore.edit { prefs ->
            prefs[Keys.PILL_REMINDER_ENABLED] = enabled
            prefs[Keys.PILL_REMINDER_HOUR] = hour.coerceIn(0, 23)
            prefs[Keys.PILL_REMINDER_MINUTE] = minute.coerceIn(0, 59)
            prefs[Keys.PILL_REMINDER_LABEL] = label.trim().ifBlank { "Daily Pill" }
        }
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.ONBOARDING_COMPLETED] = completed
        }
    }

    suspend fun restorePreferences(
        defaultCycleLength: Int,
        defaultPeriodLength: Int,
        waterGoalGlasses: Int,
        pillReminderEnabled: Boolean,
        pillReminderHour: Int,
        pillReminderMinute: Int,
        pillReminderLabel: String,
        onboardingCompleted: Boolean
    ) {
        context.dataStore.edit { prefs ->
            prefs[Keys.DEFAULT_CYCLE_LENGTH] = defaultCycleLength.coerceIn(21, 45)
            prefs[Keys.DEFAULT_PERIOD_LENGTH] = defaultPeriodLength.coerceIn(2, 10)
            prefs[Keys.WATER_GOAL_GLASSES] = waterGoalGlasses.coerceIn(4, 14)
            prefs[Keys.PILL_REMINDER_ENABLED] = pillReminderEnabled
            prefs[Keys.PILL_REMINDER_HOUR] = pillReminderHour.coerceIn(0, 23)
            prefs[Keys.PILL_REMINDER_MINUTE] = pillReminderMinute.coerceIn(0, 59)
            prefs[Keys.PILL_REMINDER_LABEL] = pillReminderLabel.trim().ifBlank { "Daily Pill" }
            prefs[Keys.ONBOARDING_COMPLETED] = onboardingCompleted
        }
    }

    suspend fun setPin(pin: String) {
        require(pin.length == 4 && pin.all { it.isDigit() }) { "PIN must be 4 digits" }
        val salt = PinHasher.generateSalt()
        val hash = PinHasher.hashPin(pin, salt)
        context.pinDataStore.edit { prefs ->
            prefs[Keys.PIN_ENABLED] = true
            prefs[Keys.PIN_SALT] = salt
            prefs[Keys.PIN_HASH] = hash
        }
        // Remove legacy PIN keys from backed-up store if present
        context.dataStore.edit { prefs ->
            prefs.remove(Keys.PIN_ENABLED)
            prefs.remove(Keys.PIN_SALT)
            prefs.remove(Keys.PIN_HASH)
        }
    }

    suspend fun setBiometricEnabled(enabled: Boolean) {
        context.pinDataStore.edit { prefs ->
            prefs[Keys.BIOMETRIC_ENABLED] = enabled
        }
    }

    suspend fun disablePin() {
        context.pinDataStore.edit { prefs ->
            prefs[Keys.PIN_ENABLED] = false
            prefs[Keys.PIN_SALT] = ""
            prefs[Keys.PIN_HASH] = ""
            prefs[Keys.BIOMETRIC_ENABLED] = false
        }
        context.dataStore.edit { prefs ->
            prefs.remove(Keys.PIN_ENABLED)
            prefs.remove(Keys.PIN_SALT)
            prefs.remove(Keys.PIN_HASH)
        }
    }
}
