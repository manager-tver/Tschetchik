package com.tohavpn.tschetchik.domain

sealed interface ReadingValidation {
    data class Ok(val value: Double) : ReadingValidation

    /** Must be shown as an error; saving is blocked. */
    data class Error(val message: String) : ReadingValidation

    /** Suspicious value (below previous / above next). Saving requires confirmation. */
    data class Warning(val value: Double, val message: String) : ReadingValidation
}

/**
 * Validates one entered meter reading.
 *
 * The main rule from the task: a new reading must not be lower than the previous
 * one — if it is, the user gets a clear warning (and can still confirm, e.g.
 * after a meter replacement).
 */
object ReadingValidator {

    fun validate(
        rawText: String,
        previousValue: Double?,
        nextValue: Double? = null,
    ): ReadingValidation {
        if (rawText.isBlank()) {
            return ReadingValidation.Error("Введите показание.")
        }
        val value = Formatters.parseReading(rawText)
            ?: return ReadingValidation.Error("Введите число, например 1234,5.")

        if (value < 0) {
            return ReadingValidation.Error("Показание не может быть отрицательным.")
        }
        if (previousValue != null && value < previousValue) {
            return ReadingValidation.Warning(
                value = value,
                message = "Новое показание (${Formatters.formatValue(value)}) меньше предыдущего " +
                    "(${Formatters.formatValue(previousValue)}). Проверьте цифры счётчика. " +
                    "Сохранить всё равно?",
            )
        }
        if (nextValue != null && value > nextValue) {
            return ReadingValidation.Warning(
                value = value,
                message = "Показание (${Formatters.formatValue(value)}) больше следующего " +
                    "(${Formatters.formatValue(nextValue)}). Проверьте цифры. Сохранить всё равно?",
            )
        }
        return ReadingValidation.Ok(value)
    }
}
