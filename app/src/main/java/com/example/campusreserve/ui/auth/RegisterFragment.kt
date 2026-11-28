package com.example.campusreserve.ui.auth

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import androidx.navigation.fragment.findNavController
import com.example.campusreserve.R
import com.example.campusreserve.databinding.FragmentRegisterBinding
import com.example.campusreserve.model.AuthResult
import com.example.campusreserve.model.UserRole
import com.example.campusreserve.ui.base.BaseFragment
import com.example.campusreserve.util.CampusCatalog

/**
 * Registers a new Student or Lecturer account into the SQLite database.
 */
class RegisterFragment : BaseFragment<FragmentRegisterBinding>() {

    override fun inflateBinding(
        inflater: LayoutInflater,
        container: ViewGroup?
    ): FragmentRegisterBinding = FragmentRegisterBinding.inflate(inflater, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val deptAdapter = ArrayAdapter(
            requireContext(),
            android.R.layout.simple_dropdown_item_1line,
            CampusCatalog.DEPARTMENTS
        )
        binding.actvRegDepartment.setAdapter(deptAdapter)
        binding.actvRegDepartment.setText(CampusCatalog.DEPARTMENTS.first(), false)

        binding.btnBackFromRegister.setOnClickListener {
            findNavController().navigateUp()
        }

        binding.tvBackToLogin.setOnClickListener {
            findNavController().navigate(R.id.action_register_to_login)
        }

        binding.btnCreateAccount.setOnClickListener {
            attemptRegister()
        }
    }

    private fun attemptRegister() {
        val fullName = binding.etRegFullName.text?.toString().orEmpty()
        val userId = binding.etRegUserId.text?.toString().orEmpty()
        val role = if (binding.toggleRole.checkedButtonId == R.id.btnRoleLecturer) {
            UserRole.LECTURER
        } else {
            UserRole.STUDENT
        }
        val department = binding.actvRegDepartment.text?.toString().orEmpty()
        val password = binding.etRegPassword.text?.toString().orEmpty()
        val confirmPassword = binding.etRegConfirmPassword.text?.toString().orEmpty()

        when (val result = repository.register(fullName, userId, role, department, password, confirmPassword)) {
            is AuthResult.Success -> {
                sessionManager.startSession(userId = result.user.userId, remember = true)
                showMessage("Welcome, ${result.user.fullName}!")
                findNavController().navigate(R.id.action_register_to_dashboard)
            }
            is AuthResult.Error -> showMessage(result.message)
        }
    }
}
