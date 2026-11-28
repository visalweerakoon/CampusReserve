package com.example.campusreserve.ui.reservations

import android.app.DatePickerDialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import androidx.core.os.bundleOf
import com.example.campusreserve.CampusReserveApplication
import com.example.campusreserve.databinding.BottomSheetAddReservationBinding
import com.example.campusreserve.model.BookingResult
import com.example.campusreserve.util.CampusCatalog
import com.example.campusreserve.util.DateUtils
import com.example.campusreserve.util.NotificationHelper
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.google.android.material.snackbar.Snackbar
import java.util.Calendar

/**
 * Bottom sheet form allowing students and lecturers to reserve a lecture hall or lab
 * with real-time slot conflict detection.
 */
class AddReservationBottomSheet : BottomSheetDialogFragment() {

    private var _binding: BottomSheetAddReservationBinding? = null
    private val binding get() = checkNotNull(_binding)

    private var selectedDateIso: String = DateUtils.todayIso()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = BottomSheetAddReservationBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val app = requireActivity().application as CampusReserveApplication
        val repository = app.repository
        val session = app.sessionManager
        val facilities = repository.getFacilities()

        selectedDateIso = arguments?.getString(ARG_INITIAL_DATE) ?: DateUtils.todayIso()
        binding.etBookingDate.setText(DateUtils.formatReadableDate(selectedDateIso))

        val deptAdapter = ArrayAdapter(
            requireContext(),
            android.R.layout.simple_dropdown_item_1line,
            CampusCatalog.DEPARTMENTS
        )
        binding.actvBookingDepartment.setAdapter(deptAdapter)
        binding.actvBookingDepartment.setText(CampusCatalog.DEPARTMENTS.first(), false)

        val facilityLabels = facilities.map { it.label }
        val hallAdapter = ArrayAdapter(
            requireContext(),
            android.R.layout.simple_dropdown_item_1line,
            facilityLabels
        )
        binding.actvBookingHall.setAdapter(hallAdapter)
        if (facilityLabels.isNotEmpty()) {
            binding.actvBookingHall.setText(facilityLabels.first(), false)
        }

        val timeAdapter = ArrayAdapter(
            requireContext(),
            android.R.layout.simple_dropdown_item_1line,
            CampusCatalog.TIME_SLOTS
        )
        binding.actvBookingTimeSlot.setAdapter(timeAdapter)
        binding.actvBookingTimeSlot.setText(CampusCatalog.TIME_SLOTS.first(), false)

        val yearAdapter = ArrayAdapter(
            requireContext(),
            android.R.layout.simple_dropdown_item_1line,
            CampusCatalog.YEAR_LEVELS
        )
        binding.actvBookingYear.setAdapter(yearAdapter)
        binding.actvBookingYear.setText(CampusCatalog.YEAR_LEVELS.first(), false)

        binding.etBookingDate.setOnClickListener { showDatePicker() }

        binding.btnSubmitBooking.setOnClickListener {
            val currentUser = session.currentUserId?.let { repository.getUser(it) }
            if (currentUser == null) {
                Snackbar.make(binding.root, "Session expired. Please sign in again.", Snackbar.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val selectedHallLabel = binding.actvBookingHall.text?.toString().orEmpty()
            val selectedFacility = facilities.firstOrNull { it.label == selectedHallLabel }
                ?: facilities.firstOrNull()

            val result = repository.createReservation(
                subject = binding.etBookingSubject.text?.toString().orEmpty(),
                department = binding.actvBookingDepartment.text?.toString().orEmpty(),
                hallCode = selectedFacility?.code.orEmpty(),
                dateIso = selectedDateIso,
                timeSlot = binding.actvBookingTimeSlot.text?.toString().orEmpty(),
                targetYear = binding.actvBookingYear.text?.toString().orEmpty(),
                notes = binding.etBookingNotes.text?.toString().orEmpty(),
                currentUser = currentUser
            )

            when (result) {
                is BookingResult.Success -> {
                    if (session.notificationsEnabled) {
                        NotificationHelper.showReminderNotification(
                            context = requireContext(),
                            notificationId = result.reservationId.toInt(),
                            title = "Reservation Saved",
                            body = result.message
                        )
                    }
                    parentFragmentManager.setFragmentResult(
                        ReservationDetailBottomSheet.RESULT_KEY_UPDATED,
                        bundleOf()
                    )
                    dismiss()
                }
                is BookingResult.Error -> {
                    Snackbar.make(binding.root, result.message, Snackbar.LENGTH_LONG).show()
                }
            }
        }
    }

    private fun showDatePicker() {
        val calendar = Calendar.getInstance()
        DatePickerDialog(
            requireContext(),
            { _, year, month, dayOfMonth ->
                selectedDateIso = DateUtils.formatIso(year, month, dayOfMonth)
                binding.etBookingDate.setText(DateUtils.formatReadableDate(selectedDateIso))
            },
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH),
            calendar.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    companion object {
        const val TAG = "AddReservationBottomSheet"
        private const val ARG_INITIAL_DATE = "arg_initial_date"

        fun newInstance(initialDateIso: String? = null): AddReservationBottomSheet {
            return AddReservationBottomSheet().apply {
                arguments = bundleOf(ARG_INITIAL_DATE to initialDateIso)
            }
        }
    }
}
