package com.example.campusreserve.ui.settings

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.navigation.fragment.findNavController
import com.example.campusreserve.R
import com.example.campusreserve.databinding.DialogForgotPasswordBinding
import com.example.campusreserve.databinding.FragmentSettingsBinding
import com.example.campusreserve.model.AuthResult
import com.example.campusreserve.model.ThemePreference
import com.example.campusreserve.ui.base.BaseFragment
import com.google.android.material.dialog.MaterialAlertDialogBuilder

/**
 * Displays the signed-in user's profile, dark/light theme preferences, notification toggle,
 * password change action, and sign-out button.
 */
class SettingsFragment : BaseFragment<FragmentSettingsBinding>() {

    override fun inflateBinding(
        inflater: LayoutInflater,
        container: ViewGroup?
    ): FragmentSettingsBinding = FragmentSettingsBinding.inflate(inflater, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val user = currentUser()
        if (user != null) {
            binding.tvProfileName.text = user.fullName
            binding.tvProfileMeta.text = "${user.userId}  •  ${user.role.displayName}"
            binding.tvProfileDepartment.text = user.department
        }

        val checkedThemeButton = when (sessionManager.themePreference) {
            ThemePreference.DARK -> R.id.btnThemeDark
            ThemePreference.LIGHT -> R.id.btnThemeLight
            ThemePreference.SYSTEM -> R.id.btnThemeSystem
        }
        binding.toggleThemeMode.check(checkedThemeButton)

        binding.toggleThemeMode.addOnButtonCheckedListener { _, checkedId, isChecked ->
            if (!isChecked) return@addOnButtonCheckedListener
            val pref = when (checkedId) {
                R.id.btnThemeLight -> ThemePreference.LIGHT
                R.id.btnThemeSystem -> ThemePreference.SYSTEM
                else -> ThemePreference.DARK
            }
            if (sessionManager.themePreference != pref) {
                sessionManager.themePreference = pref
            }
        }

        binding.switchNotifications.isChecked = sessionManager.notificationsEnabled
        binding.switchNotifications.setOnCheckedChangeListener { _, isChecked ->
            sessionManager.notificationsEnabled = isChecked
            showMessage(if (isChecked) "Reminders enabled" else "Reminders muted")
        }

        binding.btnChangePassword.setOnClickListener {
            showChangePasswordDialog(user?.userId.orEmpty())
        }

        binding.btnLogout.setOnClickListener {
            sessionManager.clearSession()
            findNavController().navigate(R.id.action_settings_to_welcome)
        }
    }

    private fun showChangePasswordDialog(userId: String) {
        val dialogBinding = DialogForgotPasswordBinding.inflate(layoutInflater)
        dialogBinding.etResetUserId.setText(userId)
        dialogBinding.etResetUserId.isEnabled = false

        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Change Password")
            .setView(dialogBinding.root)
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Save") { _, _ ->
                val newPass = dialogBinding.etResetNewPassword.text?.toString().orEmpty()
                val confirmPass = dialogBinding.etResetConfirmPassword.text?.toString().orEmpty()

                when (val result = repository.resetPassword(userId, newPass, confirmPass)) {
                    is AuthResult.Success -> showMessage("Password updated successfully.")
                    is AuthResult.Error -> showMessage(result.message)
                }
            }
            .show()
    }
}
