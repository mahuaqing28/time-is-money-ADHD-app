package com.example.timeismoney.data

data class AnalyzeMutteringsResult(
    val analysisList: List<MutteringAnalysisResult>,
    val emotionSummary: String? = null
)
