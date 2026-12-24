package com.example.themekit.ui.mine

import androidx.lifecycle.ViewModel
import com.example.themekit.data.diy.DiyIconFactory
import com.example.themekit.data.mytheme.MyThemeStore
import com.example.themekit.data.mytheme.MyThemes
import com.example.themekit.data.mytheme.SavedItem
import kotlinx.coroutines.flow.StateFlow

class MyThemeViewModel(
    private val store: MyThemeStore,
    private val diyIcons: DiyIconFactory,
) : ViewModel() {

    val themes: StateFlow<MyThemes> = store.state

    fun delete(item: SavedItem) {
        store.delete(item)
        if (item.diy) diyIcons.discard(item.key)
    }
}
