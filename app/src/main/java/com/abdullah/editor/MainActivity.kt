package com.abdullah.editor

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import com.abdullah.editor.ui.EditorScreen
import com.abdullah.editor.ui.theme.AbdullahEditTheme
import com.abdullah.editor.viewmodel.EditorViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AbdullahEditTheme {
                val editorViewModel: EditorViewModel = viewModel()
                EditorScreen(viewModel = editorViewModel)
            }
        }
    }
}
