package com.example.focusguardmobile.ui.viewmodel

import android.app.Application
import android.os.SystemClock
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.focusguardmobile.data.AppRepository
import com.example.focusguardmobile.data.local.entity.AccessEvent
import com.example.focusguardmobile.data.local.entity.AccessState
import com.example.focusguardmobile.data.local.entity.RuleEntity
import com.example.focusguardmobile.data.local.entity.RuleMode
import com.example.focusguardmobile.model.AppInfo.AppInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.WhileSubscribed
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class LauncherViewModel(application: Application) : AndroidViewModel(application){
    private val repository = AppRepository(application)
    //private mutable thread
    private val _apps = MutableStateFlow<List<AppInfo>>(emptyList())
    //public thread only for read
    val apps: StateFlow<List<AppInfo>> = _apps.asStateFlow()

    private val _isDefaultLauncher = MutableStateFlow(false)
    val isDefaultLauncher: StateFlow<Boolean> = _isDefaultLauncher.asStateFlow()
    private var startTimeOfDelay: Long? = null
    val pinnedApps: StateFlow<List<AppInfo>> = repository
        .getPinnedAppsFlow().
        stateIn(  //statein listens to db while screen is active, when not - it stops to safe battery
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
            )

    val rules: StateFlow<List<RuleEntity>> = repository.getAllRules()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val declines: StateFlow<Int> = repository.countDeclinesForDay()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = 0
        )

    val recentApps: StateFlow<List<AppInfo>> = repository.getRecentAppsFlow()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    fun recordAppLaunch(packageName: String) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.recordAppLaunch(packageName)
        }
    }

    fun startDelayTime() {
        startTimeOfDelay = SystemClock.elapsedRealtime()
    }

    fun passedDelayTime() : Long{
        val start = startTimeOfDelay ?: return 0L
        return SystemClock.elapsedRealtime() - start
    }

    fun finishDelay(){
        startTimeOfDelay = null
    }

    fun checkDefaultLauncher(){
        _isDefaultLauncher.value = repository.isDefaultLauncher()
    }

    fun openSetDefaultLauncherSettings(){
        repository.openSetDefaultLauncherSettings()
    }

    fun pinApp(packageName: String){
        viewModelScope.launch(Dispatchers.IO){repository.pinApp(packageName)}
    }

    fun unpinApp(packageName: String){
        viewModelScope.launch(Dispatchers.IO){
            repository.unpinApp(packageName)
        }
    }

    fun saveRule(rule: RuleEntity){
        viewModelScope.launch(Dispatchers.IO){
            repository.saveRule(rule)
        }
    }

    fun deleteRule(packageName: String){
        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteRule(packageName)
        }
    }

    fun writeEvent(packageName: String,
                   typeOfState: AccessState,
                   ruleMode: RuleMode,
                   delaySeconds: Int? = null,
                   waitedSeconds: Int? = null,
                   replacementPackage: String? = null,){
        viewModelScope.launch(Dispatchers.IO){
            repository.saveAccessEvent(packageName = packageName,
                typeOfState = typeOfState,
                ruleMode = ruleMode,
                delaySeconds = delaySeconds,
                waitedSeconds = waitedSeconds,
                replacementPackage = replacementPackage,
            )
        }
    }

    init {
    loadApps()
    checkDefaultLauncher()
    }

    private fun loadApps(){
        viewModelScope.launch(Dispatchers.IO){
            _apps.value = repository.getInstalledApps()
        }
    }
}