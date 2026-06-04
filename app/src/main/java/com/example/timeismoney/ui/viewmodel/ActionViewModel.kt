package com.example.timeismoney.ui.viewmodel

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.timeismoney.data.Muttering
import com.example.timeismoney.data.MutteringCategory
import com.example.timeismoney.data.MutteringDao
import com.example.timeismoney.data.MutteringDigest
import com.example.timeismoney.data.MutteringDigestStore
import com.example.timeismoney.repository.AIRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ActionViewModel(
    application: Application,
    private val mutteringDao: MutteringDao,
    private val aiRepository: AIRepository
) : AndroidViewModel(application) {

    private var lastProcessedPendingCount: Int? = null

    var currentMutteringText by mutableStateOf("")
        private set

    fun onMutteringChange(newValue: String) {
        currentMutteringText = newValue
    }

    val mutteringList: StateFlow<List<Muttering>> = mutteringDao.getAllMutteringsFlow()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    private val _isProcessing = MutableStateFlow(false)
    val isProcessing = _isProcessing.asStateFlow()

    private val _emotionSummary = MutableStateFlow<String?>(null)
    val emotionSummary = _emotionSummary.asStateFlow()

    private val _emotionSummaryDate = MutableStateFlow<String?>(null)
    val emotionSummaryDate = _emotionSummaryDate.asStateFlow()

    init {
        loadLatestDigest()
    }

    fun saveMuttering() {
        if (currentMutteringText.isBlank()) return

        viewModelScope.launch {
            val newMuttering = Muttering(
                rawContent = currentMutteringText,
                timestamp = System.currentTimeMillis(),
                status = 0
            )
            mutteringDao.insertMuttering(newMuttering)
            lastProcessedPendingCount = null
            currentMutteringText = ""
        }
    }

    fun runAutoProcess() {
        if (_isProcessing.value) return

        viewModelScope.launch {
            _isProcessing.value = true
            try {
                val rawList = mutteringDao.getUnprocessedMutterings()
                if (rawList.isEmpty()) {
                    lastProcessedPendingCount = 0
                    loadLatestDigest()
                    return@launch
                }

                if (lastProcessedPendingCount == rawList.size) {
                    loadLatestDigest()
                    return@launch
                }

                val result = aiRepository.analyzeMutterings(rawList)
                result.onSuccess { processResult ->
                    lastProcessedPendingCount = rawList.size
                    _emotionSummary.value = processResult.emotionSummary
                    processResult.emotionSummary
                        ?.takeIf { it.isNotBlank() }
                        ?.let {
                            val generatedAt = System.currentTimeMillis()
                            MutteringDigestStore.saveLatest(getApplication(), it, generatedAt)
                            _emotionSummaryDate.value = MutteringDigest(it, generatedAt).dateLabel
                        }

                    processResult.analysisList.forEach { analysis ->
                        mutteringDao.updateMutteringStatus(
                            id = analysis.id,
                            category = MutteringCategory.valueOf(analysis.category),
                            relatedTaskId = null,
                            priorityScore = analysis.priorityScore,
                            status = 1,
                        )
                    }
                }
            } catch (_: Exception) {
                loadLatestDigest()
            } finally {
                _isProcessing.value = false
            }
        }
    }

    fun refreshLatestDigest() {
        loadLatestDigest()
    }

    private fun loadLatestDigest() {
        val digest = MutteringDigestStore.readLatest(getApplication())
        _emotionSummary.value = digest?.summary
        _emotionSummaryDate.value = digest?.dateLabel
    }

    fun deleteMuttering(muttering: Muttering) {
        viewModelScope.launch {
            mutteringDao.deleteMuttering(muttering)
            lastProcessedPendingCount = null
        }
    }
}
