package com.example.timeismoney.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.timeismoney.data.MutteringDao
import com.example.timeismoney.data.TaskDao
import com.example.timeismoney.repository.AIRepository

class MainViewModelFactory(
    private val application: android.app.Application,
    private val taskDao: TaskDao,
    private val mutteringDao: MutteringDao,
    private val aiRepository: AIRepository
) : ViewModelProvider.Factory {

    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return when {
            modelClass.isAssignableFrom(MainViewModel::class.java) -> {
                @Suppress("UNCHECKED_CAST")
                MainViewModel(application, taskDao) as T
            }
            modelClass.isAssignableFrom(ActionViewModel::class.java) -> {
                @Suppress("UNCHECKED_CAST")
                ActionViewModel(application, mutteringDao, aiRepository) as T
            }
            else -> throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
