package com.example.campusreserve.ui.base

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.viewbinding.ViewBinding
import com.example.campusreserve.CampusReserveApplication
import com.example.campusreserve.data.CampusRepository
import com.example.campusreserve.data.SessionManager
import com.example.campusreserve.model.User
import com.google.android.material.snackbar.Snackbar

/**
 * Abstract base fragment encapsulating safe ViewBinding lifecycle management
 * and shared access to [CampusRepository] and [SessionManager].
 */
abstract class BaseFragment<VB : ViewBinding> : Fragment() {

    private var _binding: VB? = null
    protected val binding: VB
        get() = checkNotNull(_binding) { "ViewBinding accessed outside of view lifecycle." }

    protected val app: CampusReserveApplication
        get() = requireActivity().application as CampusReserveApplication

    protected val repository: CampusRepository
        get() = app.repository

    protected val sessionManager: SessionManager
        get() = app.sessionManager

    protected fun currentUser(): User? {
        val userId = sessionManager.currentUserId ?: return null
        return repository.getUser(userId)
    }

    abstract fun inflateBinding(inflater: LayoutInflater, container: ViewGroup?): VB

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = inflateBinding(inflater, container)
        return binding.root
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    protected fun showMessage(message: String) {
        view?.let { Snackbar.make(it, message, Snackbar.LENGTH_SHORT).show() }
    }
}
