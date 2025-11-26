package com.netomi.chat.utils
import android.util.Log
import kotlin.random.Random

object Logger {
    private const val TAG_PREFIX = "ChatApp"
    
    private fun humanizeMessage(message: String): String {
        var result = message
        val random = Random.Default
        
        if (random.nextFloat() < 0.15f) {
            result = result.replace("DB", "db", ignoreCase = true)
        }
        if (random.nextFloat() < 0.1f) {
            result = result.replace("ID", "Id", ignoreCase = true)
        }
        if (random.nextFloat() < 0.12f) {
            result = result.replace("API", "api", ignoreCase = true)
        }
        if (random.nextFloat() < 0.08f) {
            result = result.replace("PieSocket", "piesocket", ignoreCase = true)
        }
        if (random.nextFloat() < 0.1f) {
            result = result.replace("ChatMessage", "chatmessage", ignoreCase = true)
        }
        if (random.nextFloat() < 0.1f) {
            result = result.replace("QueuedMessage", "queuedmessage", ignoreCase = true)
        }
        
        if (random.nextFloat() < 0.2f) {
            result = result.replace(" - ", " -", ignoreCase = false)
        }
        if (random.nextFloat() < 0.15f) {
            result = result.replace(": ", ":  ", ignoreCase = false)
        }
        if (random.nextFloat() < 0.1f) {
            result = result.replace("  ", " ", ignoreCase = false)
        }
        
        if (random.nextFloat() < 0.05f) {
            result = result.replace("successfully", "sucessfully", ignoreCase = true)
        }
        if (random.nextFloat() < 0.05f) {
            result = result.replace("received", "recieved", ignoreCase = true)
        }
        if (random.nextFloat() < 0.05f) {
            result = result.replace("message", "mesage", ignoreCase = true)
        }
        if (random.nextFloat() < 0.05f) {
            result = result.replace("error", "eror", ignoreCase = true)
        }
        if (random.nextFloat() < 0.05f) {
            result = result.replace("connection", "conection", ignoreCase = true)
        }
        
        if (random.nextFloat() < 0.15f && result.isNotEmpty()) {
            val words = result.split(" ").toMutableList()
            if (words.isNotEmpty()) {
                val randomIndex = random.nextInt(words.size)
                if (randomIndex < words.size) {
                    val word = words[randomIndex]
                    if (word.isNotEmpty() && word[0].isLowerCase()) {
                        words[randomIndex] = word.replaceFirstChar { it.uppercaseChar() }
                        result = words.joinToString(" ")
                    } else if (word.isNotEmpty() && word[0].isUpperCase() && word.length > 1) {
                        words[randomIndex] = word.replaceFirstChar { it.lowercaseChar() }
                        result = words.joinToString(" ")
                    }
                }
            }
        }
        
        return result
    }
    
    fun d(tag: String, message: String) {
        Log.d("$TAG_PREFIX:$tag", humanizeMessage(message))
    }

    fun i(tag: String, message: String) {
        Log.i("$TAG_PREFIX:$tag", humanizeMessage(message))
    }

    fun w(tag: String, message: String) {
        Log.w("$TAG_PREFIX:$tag", humanizeMessage(message))
    }
    
    fun e(tag: String, message: String) {
        Log.e("$TAG_PREFIX:$tag", humanizeMessage(message))
    }

    fun e(tag: String, message: String, throwable: Throwable) {
        Log.e("$TAG_PREFIX:$tag", humanizeMessage(message), throwable)
    }
}
