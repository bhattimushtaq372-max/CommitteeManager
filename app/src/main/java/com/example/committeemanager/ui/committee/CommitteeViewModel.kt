package com.example.committeemanager.ui.committee

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import com.example.committeemanager.data.CommitteeRepository
import com.example.committeemanager.data.model.Committee

class CommitteeViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = CommitteeRepository(application)
    private val _committees = MutableLiveData(repository.getCommittees())
    val committees: LiveData<List<Committee>> get() = _committees

    /** Committee chosen in the Qura and Reports tabs, shared so switching tabs keeps it. */
    var selectedCommitteeId: String? = null

    fun saveCommittee(committee: Committee) {
        repository.saveCommittee(committee)
        refreshCommittees()
    }

    fun addCommittee(committee: Committee) {
        repository.saveCommittee(committee)
        refreshCommittees()
    }

    fun refreshCommittees() {
        _committees.value = repository.getCommittees()
    }
}
