package com.example.campusreserve.ui.reservations

import android.content.Intent
import android.os.Bundle
import android.provider.CalendarContract
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.core.os.bundleOf
import com.example.campusreserve.CampusReserveApplication
import com.example.campusreserve.R
import com.example.campusreserve.databinding.BottomSheetReservationDetailBinding
import com.example.campusreserve.model.Reservation
import com.example.campusreserve.model.ReservationStatus
import com.example.campusreserve.model.RoomType
import com.example.campusreserve.model.UserRole
import com.example.campusreserve.util.DateUtils
import com.example.campusreserve.util.NotificationHelper
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.google.android.material.snackbar.Snackbar

/**
 * Displays complete lecture hall or lab reservation details when clicking "Check" on a schedule card,
 * along with reminder notifications, device calendar export, approval, and cancellation actions.
 */
class ReservationDetailBottomSheet : BottomSheetDialogFragment() {

    private var _binding: BottomSheetReservationDetailBinding? = null
    private val binding get() = checkNotNull(_binding)

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = BottomSheetReservationDetailBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val app = requireActivity().application as CampusReserveApplication
        val repository = app.repository
        val session = app.sessionManager

        val reservationId = requireArguments().getLong(ARG_ID)
        val subject = requireArguments().getString(ARG_SUBJECT).orEmpty()
        val department = requireArguments().getString(ARG_DEPARTMENT).orEmpty()
        val hallCode = requireArguments().getString(ARG_HALL_CODE).orEmpty()
        val hallName = requireArguments().getString(ARG_HALL_NAME).orEmpty()
        val roomType = RoomType.fromString(requireArguments().getString(ARG_ROOM_TYPE))
        val capacity = requireArguments().getInt(ARG_CAPACITY)
        val equipment = requireArguments().getString(ARG_EQUIPMENT).orEmpty()
        val dateIso = requireArguments().getString(ARG_DATE_ISO).orEmpty()
        val timeSlot = requireArguments().getString(ARG_TIME_SLOT).orEmpty()
        val targetYear = requireArguments().getString(ARG_TARGET_YEAR).orEmpty()
        val lecturerName = requireArguments().getString(ARG_LECTURER_NAME).orEmpty()
        val reservedBy = requireArguments().getString(ARG_RESERVED_BY).orEmpty()
        val status = ReservationStatus.fromString(requireArguments().getString(ARG_STATUS))
        val notes = requireArguments().getString(ARG_NOTES).orEmpty()

        val reservation = Reservation(
            id = reservationId,
            subject = subject,
            department = department,
            hallCode = hallCode,
            hallName = hallName,
            roomType = roomType,
            capacity = capacity,
            equipment = equipment,
            dateIso = dateIso,
            timeSlot = timeSlot,
            targetYear = targetYear,
            lecturerName = lecturerName,
            reservedByUserId = reservedBy,
            status = status,
            notes = notes
        )

        binding.tvDetailSubject.text = subject
        binding.tvDetailDepartment.text = department
        binding.tvDetailHall.text =
            "Hall / Lab: $hallCode — $hallName (${roomType.displayName}, $capacity seats)"
        binding.tvDetailDateTime.text =
            "Schedule: ${DateUtils.formatReadableDate(dateIso)}  •  $timeSlot"
        binding.tvDetailYearAndLecturer.text =
            "Batch: $targetYear  •  Booked by: $lecturerName"
        binding.tvDetailEquipment.text = "Equipment: $equipment"
        binding.tvDetailNotes.text = "Notes: $notes"

        binding.tvDetailStatus.text = status.displayName.uppercase()
        val statusColor = when (status) {
            ReservationStatus.CONFIRMED -> R.color.status_confirmed_bg
            ReservationStatus.PENDING -> R.color.status_pending_bg
            ReservationStatus.CANCELLED -> R.color.status_cancelled_bg
        }
        binding.tvDetailStatus.backgroundTintList =
            ContextCompat.getColorStateList(requireContext(), statusColor)

        val currentUser = session.currentUserId?.let { repository.getUser(it) }
        val isLecturer = currentUser?.role == UserRole.LECTURER
        val isOwner = currentUser?.userId.equals(reservedBy, ignoreCase = true)

        if (isLecturer && status == ReservationStatus.PENDING) {
            binding.btnApproveReservation.visibility = View.VISIBLE
        }
        if ((isLecturer || isOwner) && status != ReservationStatus.CANCELLED) {
            binding.btnCancelReservation.visibility = View.VISIBLE
        }

        binding.btnSetReminder.setOnClickListener {
            repository.addReminderNotification(reservation)
            if (session.notificationsEnabled) {
                NotificationHelper.showReminderNotification(
                    context = requireContext(),
                    notificationId = reservationId.toInt(),
                    title = "Upcoming: $subject",
                    body = "$hallCode on ${DateUtils.formatReadableDate(dateIso)} ($timeSlot)"
                )
            }
            parentFragmentManager.setFragmentResult(RESULT_KEY_UPDATED, bundleOf())
            Snackbar.make(binding.root, "Reminder saved for $subject", Snackbar.LENGTH_SHORT).show()
        }

        binding.btnAddToCalendar.setOnClickListener {
            val (startMillis, endMillis) = DateUtils.toEventMillis(dateIso, timeSlot)
            val intent = Intent(Intent.ACTION_INSERT).apply {
                data = CalendarContract.Events.CONTENT_URI
                putExtra(CalendarContract.Events.TITLE, "$subject ($hallCode)")
                putExtra(CalendarContract.Events.EVENT_LOCATION, "$hallCode — $hallName")
                putExtra(CalendarContract.Events.DESCRIPTION, "$department • $targetYear\n$notes")
                putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, startMillis)
                putExtra(CalendarContract.EXTRA_EVENT_END_TIME, endMillis)
            }
            if (intent.resolveActivity(requireContext().packageManager) != null) {
                startActivity(intent)
            } else {
                Snackbar.make(
                    binding.root,
                    "No calendar app available on this device.",
                    Snackbar.LENGTH_SHORT
                ).show()
            }
        }

        binding.btnApproveReservation.setOnClickListener {
            if (repository.approveReservation(reservationId)) {
                parentFragmentManager.setFragmentResult(RESULT_KEY_UPDATED, bundleOf())
                dismiss()
            }
        }

        binding.btnCancelReservation.setOnClickListener {
            if (repository.cancelReservation(reservationId)) {
                parentFragmentManager.setFragmentResult(RESULT_KEY_UPDATED, bundleOf())
                dismiss()
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    companion object {
        const val TAG = "ReservationDetailBottomSheet"
        const val RESULT_KEY_UPDATED = "reservation_updated"

        private const val ARG_ID = "arg_id"
        private const val ARG_SUBJECT = "arg_subject"
        private const val ARG_DEPARTMENT = "arg_department"
        private const val ARG_HALL_CODE = "arg_hall_code"
        private const val ARG_HALL_NAME = "arg_hall_name"
        private const val ARG_ROOM_TYPE = "arg_room_type"
        private const val ARG_CAPACITY = "arg_capacity"
        private const val ARG_EQUIPMENT = "arg_equipment"
        private const val ARG_DATE_ISO = "arg_date_iso"
        private const val ARG_TIME_SLOT = "arg_time_slot"
        private const val ARG_TARGET_YEAR = "arg_target_year"
        private const val ARG_LECTURER_NAME = "arg_lecturer_name"
        private const val ARG_RESERVED_BY = "arg_reserved_by"
        private const val ARG_STATUS = "arg_status"
        private const val ARG_NOTES = "arg_notes"

        fun newInstance(reservation: Reservation): ReservationDetailBottomSheet {
            return ReservationDetailBottomSheet().apply {
                arguments = bundleOf(
                    ARG_ID to reservation.id,
                    ARG_SUBJECT to reservation.subject,
                    ARG_DEPARTMENT to reservation.department,
                    ARG_HALL_CODE to reservation.hallCode,
                    ARG_HALL_NAME to reservation.hallName,
                    ARG_ROOM_TYPE to reservation.roomType.name,
                    ARG_CAPACITY to reservation.capacity,
                    ARG_EQUIPMENT to reservation.equipment,
                    ARG_DATE_ISO to reservation.dateIso,
                    ARG_TIME_SLOT to reservation.timeSlot,
                    ARG_TARGET_YEAR to reservation.targetYear,
                    ARG_LECTURER_NAME to reservation.lecturerName,
                    ARG_RESERVED_BY to reservation.reservedByUserId,
                    ARG_STATUS to reservation.status.name,
                    ARG_NOTES to reservation.notes
                )
            }
        }
    }
}
