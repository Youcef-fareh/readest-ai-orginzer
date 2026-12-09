package org.readest.app

import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import java.io.File

fun main(args: Array<String>) = application {
    val initialFile = args.firstOrNull { File(it).isFile }
    Window(
        onCloseRequest = ::exitApplication,
        title = "Readest",
        state = rememberWindowState(width = 1200.dp, height = 800.dp)
    ) {
        App(initialFile)
    }
}

