package com.example.ui.components

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import com.example.domain.PricingEngine

/**
 * Formats raw sanitized numeric text (e.g., "12500000" or "15.5") with live thousands
 * separators and optional Persian digits while maintaining exact cursor offset mapping.
 */
class ThousandsSeparatorTransformation(
    private val usePersianDigits: Boolean
) : VisualTransformation {

    override fun filter(text: AnnotatedString): TransformedText {
        val original = text.text
        if (original.isEmpty()) {
            return TransformedText(AnnotatedString(""), OffsetMapping.Identity)
        }

        val dotIndex = original.indexOf('.')
        val integerPart = if (dotIndex >= 0) original.substring(0, dotIndex) else original
        val decimalPart = if (dotIndex >= 0) original.substring(dotIndex) else ""

        val separator = if (usePersianDigits) '٬' else ','
        val decimalSep = if (usePersianDigits) '٫' else '.'

        val transformedBuilder = StringBuilder()
        val origToTrans = IntArray(original.length + 1)
        val transToOrigList = ArrayList<Int>(original.length + 6)

        val intLen = integerPart.length
        for (i in 0 until intLen) {
            origToTrans[i] = transformedBuilder.length
            val ch = integerPart[i]
            val displayCh = if (usePersianDigits && ch in '0'..'9') {
                PricingEngine.toPersianDigits(ch.toString())[0]
            } else {
                ch
            }
            transformedBuilder.append(displayCh)
            transToOrigList.add(i)

            val remaining = intLen - 1 - i
            if (remaining > 0 && remaining % 3 == 0) {
                transformedBuilder.append(separator)
                transToOrigList.add(i + 1)
            }
        }

        if (dotIndex >= 0) {
            for (j in decimalPart.indices) {
                val origIndex = dotIndex + j
                origToTrans[origIndex] = transformedBuilder.length
                val ch = decimalPart[j]
                val displayCh = when {
                    ch == '.' -> decimalSep
                    usePersianDigits && ch in '0'..'9' ->
                        PricingEngine.toPersianDigits(ch.toString())[0]
                    else -> ch
                }
                transformedBuilder.append(displayCh)
                transToOrigList.add(origIndex)
            }
        }

        val transformedString = transformedBuilder.toString()
        origToTrans[original.length] = transformedString.length
        transToOrigList.add(original.length)

        val offsetMapping = object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int {
                val safe = offset.coerceIn(0, original.length)
                return origToTrans[safe]
            }

            override fun transformedToOriginal(offset: Int): Int {
                val safe = offset.coerceIn(0, transformedString.length)
                return transToOrigList[safe]
            }
        }

        return TransformedText(AnnotatedString(transformedString), offsetMapping)
    }
}
