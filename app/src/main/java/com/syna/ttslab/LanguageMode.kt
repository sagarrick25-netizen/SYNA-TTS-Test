package com.syna.ttslab
enum class LanguageMode(val label: String, val code: String, val sample: String) {
    ENGLISH("English", "en", "Hello, I am SYNA. How can I help you today?"),
    HINDI("Hindi", "hi", "नमस्ते, मैं साइना हूँ। आज मैं आपकी क्या मदद कर सकता हूँ?"),
    HINGLISH("Hinglish (experimental)", "hi", "Hello, आज आपका दिन कैसा रहा? Can I help you with something?")
}
