package com.boardgamegeek.extensions

import android.view.inputmethod.InputMethodManager
import android.widget.EditText
import androidx.core.content.getSystemService
import androidx.core.view.postDelayed

fun EditText.setAndSelectExistingText(existingText: String?) {
    setText(existingText)
    selectAll()
}

fun EditText.requestFocusAndKeyboard() {
    requestFocus()
    this.postDelayed(200) {
        context.getSystemService<InputMethodManager>()?.showSoftInput(this, 0)
    }
}
