package com.example.data.repository

import com.example.data.local.HistoryDao
import com.example.data.local.HistoryEntity
import com.example.data.local.MathNoteDao
import com.example.data.local.MathNoteEntity
import com.example.data.local.PreferencesManager
import com.example.data.remote.CurrencyApiService
import com.example.domain.math.UnitConverterEngine
import com.example.domain.model.CalculatorMode
import com.example.domain.model.HistoryItem
import com.example.domain.model.MathNote
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.util.concurrent.TimeUnit

class CalculatorRepository(
    private val historyDao: HistoryDao,
    private val mathNoteDao: MathNoteDao,
    private val preferencesManager: PreferencesManager
) {
    private val moshi: Moshi = Moshi.Builder()
        .add(KotlinJsonAdapterFactory())
        .build()

    private val mapType = Types.newParameterizedType(
        Map::class.java,
        String::class.java,
        Double::class.javaObjectType
    )
    private val ratesAdapter = moshi.adapter<Map<String, Double>>(mapType)

    private val currencyApi: CurrencyApiService by lazy {
        val client = OkHttpClient.Builder()
            .connectTimeout(6, TimeUnit.SECONDS)
            .readTimeout(6, TimeUnit.SECONDS)
            .build()
        Retrofit.Builder()
            .baseUrl("https://open.er-api.com/")
            .client(client)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(CurrencyApiService::class.java)
    }

    val historyFlow: Flow<List<HistoryItem>> = historyDao.observeHistory().map { list ->
        list.map {
            HistoryItem(
                id = it.id,
                expression = it.expression,
                result = it.result,
                mode = runCatching { CalculatorMode.valueOf(it.mode) }.getOrDefault(CalculatorMode.BASIC),
                timestamp = it.timestamp
            )
        }
    }

    val mathNotesFlow: Flow<List<MathNote>> = mathNoteDao.observeNotes().map { list ->
        list.map {
            MathNote(
                id = it.id,
                title = it.title,
                content = it.content,
                strokesJson = it.strokesJson,
                updatedAt = it.updatedAt
            )
        }
    }

    val installBannerDismissedFlow: Flow<Boolean> = preferencesManager.installBannerDismissed
    val isRadiansFlow: Flow<Boolean> = preferencesManager.isRadians
    val memoryValueFlow: Flow<Double> = preferencesManager.memoryValue

    suspend fun addHistory(expression: String, result: String, mode: CalculatorMode) {
        historyDao.insertHistory(
            HistoryEntity(
                expression = expression,
                result = result,
                mode = mode.name,
                timestamp = System.currentTimeMillis()
            )
        )
    }

    suspend fun deleteHistoryItem(id: Long) {
        historyDao.deleteById(id)
    }

    suspend fun clearHistory() {
        historyDao.clearAll()
    }

    suspend fun saveMathNote(note: MathNote): Long {
        return mathNoteDao.upsertNote(
            MathNoteEntity(
                id = note.id,
                title = note.title,
                content = note.content,
                strokesJson = note.strokesJson,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun deleteMathNote(id: Long) {
        mathNoteDao.deleteNoteById(id)
    }

    suspend fun dismissInstallBanner() {
        preferencesManager.setInstallBannerDismissed(true)
    }

    suspend fun setRadians(radians: Boolean) {
        preferencesManager.setRadians(radians)
    }

    suspend fun setMemoryValue(value: Double) {
        preferencesManager.setMemoryValue(value)
    }

    suspend fun getCurrencyRates(forceRefresh: Boolean = false): Pair<Map<String, Double>, Long> {
        val (cachedJson, cachedAt) = preferencesManager.cachedCurrencyRates.first()
        val now = System.currentTimeMillis()
        val isFresh = (now - cachedAt) < 6 * 60 * 60 * 1000L

        if (!forceRefresh && cachedJson != null && isFresh) {
            val parsed = runCatching { ratesAdapter.fromJson(cachedJson) }.getOrNull()
            if (!parsed.isNullOrEmpty()) {
                return parsed to cachedAt
            }
        }

        val remote = runCatching { currencyApi.getUsdRates() }.getOrNull()
        if (remote != null && remote.rates.isNotEmpty()) {
            val json = ratesAdapter.toJson(remote.rates)
            preferencesManager.saveCurrencyRates(json, now)
            return remote.rates to now
        }

        if (cachedJson != null) {
            val parsed = runCatching { ratesAdapter.fromJson(cachedJson) }.getOrNull()
            if (!parsed.isNullOrEmpty()) {
                return parsed to cachedAt
            }
        }

        return UnitConverterEngine.defaultCurrencyRatesFromUsd to 0L
    }
}
