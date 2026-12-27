package com.example.data.model

data class FortuneInterpretation(
    val generalInterpretation: String,
    val mainMessage: String,
    val intentionInterpretation: String,
    val positiveSigns: String,
    val warnings: String,
    val recommendation: String,
    val generatedByAi: Boolean = false
)

sealed interface InterpretationUiState {
    data object Idle : InterpretationUiState
    data object Loading : InterpretationUiState
    data class Streaming(val rawPreview: String) : InterpretationUiState
    data class Ready(val interpretation: FortuneInterpretation) : InterpretationUiState
    data class Error(val message: String, val fallbackInterpretation: FortuneInterpretation) : InterpretationUiState
}
