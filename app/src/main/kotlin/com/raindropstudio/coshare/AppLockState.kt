package com.raindropstudio.coshare

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import com.raindropstudio.coshare.core.navigation.CoShareNavKey
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

/**
 * Lock and deep-link state that must survive rotation, dark-mode and font-size changes (the
 * Activity is recreated) but not a fresh process start, where locking again is the point.
 */
@HiltViewModel
class AppLockState @Inject constructor() : ViewModel() {
  var isAppLocked by mutableStateOf(false)
  var hasEvaluatedInitialColdLock by mutableStateOf(false)
  var hasAutoPromptedCurrentLock by mutableStateOf(false)

  /** A notification link waiting for the app to unlock / finish loading. */
  var pendingDeepLink by mutableStateOf<List<CoShareNavKey>?>(null)
}
