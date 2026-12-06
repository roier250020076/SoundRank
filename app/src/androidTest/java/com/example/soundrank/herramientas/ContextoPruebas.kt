package com.example.soundrank.herramientas

import android.content.Context
import android.content.ContextWrapper
import android.database.DatabaseErrorHandler
import android.database.sqlite.SQLiteDatabase
import androidx.test.platform.app.InstrumentationRegistry

/** Usa el UID de la aplicación con nombres exclusivos para no tocar sus datos reales. */
fun contextoPruebas(): Context = object : ContextWrapper(InstrumentationRegistry.getInstrumentation().targetContext) {
    override fun getApplicationContext(): Context = this
    override fun getPackageName() = "com.example.soundrank.test"
    override fun getDatabasePath(name: String) = baseContext.getDatabasePath("instrumentacion_$name")
    override fun openOrCreateDatabase(name: String, mode: Int, factory: SQLiteDatabase.CursorFactory?) =
        baseContext.openOrCreateDatabase("instrumentacion_$name", mode, factory)
    override fun openOrCreateDatabase(name: String, mode: Int, factory: SQLiteDatabase.CursorFactory?, errorHandler: DatabaseErrorHandler?) =
        baseContext.openOrCreateDatabase("instrumentacion_$name", mode, factory, errorHandler)
    override fun deleteDatabase(name: String) = baseContext.deleteDatabase("instrumentacion_$name")
    override fun getSharedPreferences(name: String, mode: Int) = baseContext.getSharedPreferences("instrumentacion_$name", mode)
}
