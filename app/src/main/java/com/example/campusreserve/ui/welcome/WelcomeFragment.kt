package com.example.campusreserve.ui.welcome

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.navigation.fragment.findNavController
import com.example.campusreserve.R
import com.example.campusreserve.databinding.FragmentWelcomeBinding
import com.example.campusreserve.ui.base.BaseFragment

/**
 * Entry screen displaying the application title, illustration, and Login / Register options.
 */
class WelcomeFragment : BaseFragment<FragmentWelcomeBinding>() {

    override fun inflateBinding(
        inflater: LayoutInflater,
        container: ViewGroup?
    ): FragmentWelcomeBinding = FragmentWelcomeBinding.inflate(inflater, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        if (sessionManager.hasActiveSession() && currentUser() != null) {
            findNavController().navigate(R.id.action_welcome_to_dashboard)
            return
        }

        binding.btnWelcomeLogin.setOnClickListener {
            findNavController().navigate(R.id.action_welcome_to_login)
        }

        binding.btnWelcomeRegister.setOnClickListener {
            findNavController().navigate(R.id.action_welcome_to_register)
        }
    }
}
