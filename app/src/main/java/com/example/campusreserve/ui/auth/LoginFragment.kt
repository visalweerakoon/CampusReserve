package com.example.campusreserve.ui.auth

import android.graphics.Paint
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import androidx.navigation.fragment.findNavController
import com.example.campusreserve.R
import com.example.campusreserve.databinding.DialogForgotPasswordBinding
import com.example.campusreserve.databinding.FragmentLoginBinding
import com.example.campusreserve.model.AuthResult
import com.example.campusreserve.ui.base.BaseFragment
import com.google.android.material.dialog.MaterialAlertDialogBuilder

/**
 * Handles student and lecturer authentication, credential validation, Remember Me, and password reset.
 */
class LoginFragment : BaseFragment<FragmentLoginBinding>() {

    override fun inflateBinding(
        inflater: LayoutInflater,
        container: ViewGroup?
    ): FragmentLoginBinding = FragmentLoginBinding.inflate(inflater, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.tvForgotPassword.paintFlags =
            binding.tvForgotPassword.paintFlags or Paint.UNDERLINE_TEXT_FLAG

        if (sessionManager.rememberMe && sessionManager.rememberedUserId.isNotBlank()) {
            binding.etUserId.setText(sessionManager.rememberedUserId)
            binding.cbRememberMe.isChecked = true
        }

        binding.btnBackWelcome.setOnClickListener {
            findNavController().navigateUp()
        }

        binding.etPassword.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                attemptLogin()
                true
            } else {
                false
            }
        }

        binding.btnSignIn.setOnClickListener { attemptLogin() }
        binding.tvForgotPassword.setOnClickListener { showForgotPasswordDialog() }
        binding.tvGoRegister.setOnClickListener {
            findNavController().navigate(R.id.action_login_to_register)
        }
    }

    private fun attemptLogin() {
        val userId = binding.etUserId.text?.toString().orEmpty()
        val password = binding.etPassword.text?.toString().orEmpty()
        binding.tilUserId.error = null
        binding.tilPassword.error = null

        when (val result = repository.login(userId, password)) {
            is AuthResult.Success -> {
                sessionManager.startSession(
                    userId = result.user.userId,
                    remember = binding.cbRememberMe.isChecked
                )
                findNavController().navigate(R.id.action_login_to_dashboard)
            }
            is AuthResult.Error -> {
                if (result.message.contains("User ID", ignoreCase = true) ||
                    result.message.contains("account", ignoreCase = true)
                ) {
                    binding.tilUserId.error = result.message
                } else {
                    binding.tilPassword.error = result.message
                }
                showMessage(result.message)
            }
        }
    }

    private fun showForgotPasswordDialog() {
        val dialogBinding = DialogForgotPasswordBinding.inflate(layoutInflater)
        dialogBinding.etResetUserId.setText(binding.etUserId.text?.toString().orEmpty())

        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Reset Password")
            .setView(dialogBinding.root)
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Update Password") { _, _ ->
                val resetId = dialogBinding.etResetUserId.text?.toString().orEmpty()
                val newPass = dialogBinding.etResetNewPassword.text?.toString().orEmpty()
                val confirmPass = dialogBinding.etResetConfirmPassword.text?.toString().orEmpty()

                when (val result = repository.resetPassword(resetId, newPass, confirmPass)) {
                    is AuthResult.Success -> {
                        binding.etUserId.setText(result.user.userId)
                        showMessage("Password updated for ${result.user.userId}. You can now Sign In.")
                    }
                    is AuthResult.Error -> showMessage(result.message)
                }
            }
            .show()
    }
}
