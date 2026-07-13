package com.example.slideshowkioskapp

import android.net.Uri
import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class AppViewModel : ViewModel() {
    private val _selectedImages = MutableStateFlow<List<Uri>>(emptyList())
    val selectedImages: StateFlow<List<Uri>> = _selectedImages.asStateFlow()

    private val _isLocked = MutableStateFlow(false)
    val isLocked: StateFlow<Boolean> = _isLocked.asStateFlow()

    private val _adjustingImageUri = MutableStateFlow<Uri?>(null)
    val adjustingImageUri: StateFlow<Uri?> = _adjustingImageUri.asStateFlow()

    private val _isPasswordDialogShowing = MutableStateFlow(false)
    val isPasswordDialogShowing: StateFlow<Boolean> = _isPasswordDialogShowing.asStateFlow()

    fun setImages(uris: List<Uri>) {
        _selectedImages.value = uris
    }

    fun setLocked(locked: Boolean) {
        _isLocked.value = locked
    }

    fun setAdjustingImage(uri: Uri?) {
        _adjustingImageUri.value = uri
    }

    fun setPasswordDialogShowing(showing: Boolean) {
        _isPasswordDialogShowing.value = showing
    }
}

