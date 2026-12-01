package com.example.concessionaria

import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.ext.junit.runners.AndroidJUnit4

import org.junit.Test
import org.junit.runner.RunWith

import org.junit.Assert.*

/**
 * Instrumented test, which will execute on an Android device.
 *
 * See [testing documentation](http://d.android.com/tools/testing).
 */
@RunWith(AndroidJUnit4::class)
class ExampleInstrumentedTest {
    @Test
    fun useAppContext() {
<<<<<<< HEAD
        // Context of the app under test.
=======
        // Confere se o identificador do pacote permanece correto no contexto Android.
>>>>>>> 2b50568 (anotações)
        val appContext = InstrumentationRegistry.getInstrumentation().targetContext
        assertEquals("com.example.concessionaria", appContext.packageName)
    }
}