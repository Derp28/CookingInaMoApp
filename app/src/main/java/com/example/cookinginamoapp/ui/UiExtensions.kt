package com.example.cookinginamoapp.ui

import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.EditText
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.android.material.textfield.TextInputLayout

/**
 * targetSdk 36 forces edge-to-edge, so content would otherwise slide under the
 * status bar, gesture bar and keyboard. This adds the system-bar insets to a
 * view's existing padding (the padding you set in XML is kept).
 */
fun View.applySystemBarInsets(top: Boolean = true, bottom: Boolean = true) {
    val left = paddingLeft
    val topPad = paddingTop
    val right = paddingRight
    val bottomPad = paddingBottom

    ViewCompat.setOnApplyWindowInsetsListener(this) { v, insets ->
        val bars = insets.getInsets(
            WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
        )
        val ime = insets.getInsets(WindowInsetsCompat.Type.ime())

        v.setPadding(
            left + bars.left,
            topPad + if (top) bars.top else 0,
            right + bars.right,
            bottomPad + if (bottom) maxOf(bars.bottom, ime.bottom) else 0
        )
        insets
    }
    ViewCompat.requestApplyInsets(this)
}

/**
 * Shows [message] in the Material text field around this EditText (red outline +
 * helper line) and clears it as soon as the user edits the field again.
 * Falls back to the plain EditText error if it isn't inside a TextInputLayout.
 */
fun EditText.showError(message: CharSequence) {
    var p = parent
    while (p != null && p !is TextInputLayout) p = p.parent

    val layout = p as? TextInputLayout
    if (layout == null) {
        error = message
        return
    }

    layout.error = message
    addTextChangedListener(object : TextWatcher {
        private var armed = true
        override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
        override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
        override fun afterTextChanged(s: Editable?) {
            if (armed) {
                layout.error = null
                armed = false
            }
        }
    })
}
