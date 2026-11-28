package com.example.campusreserve.ui.calendar

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.campusreserve.databinding.FragmentCalendarBinding
import com.example.campusreserve.ui.adapter.ScheduleAdapter
import com.example.campusreserve.ui.base.BaseFragment
import com.example.campusreserve.ui.reservations.AddReservationBottomSheet
import com.example.campusreserve.ui.reservations.ReservationDetailBottomSheet
import com.example.campusreserve.util.DateUtils

/**
 * Interactive calendar view allowing students and lecturers to inspect reservations
 * by date and quickly book a hall or lab on the selected date.
 */
class CalendarFragment : BaseFragment<FragmentCalendarBinding>() {

    private lateinit var adapter: ScheduleAdapter
    private var selectedDateIso: String = DateUtils.todayIso()

    override fun inflateBinding(
        inflater: LayoutInflater,
        container: ViewGroup?
    ): FragmentCalendarBinding = FragmentCalendarBinding.inflate(inflater, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        adapter = ScheduleAdapter(showStatusBadge = true) { reservation ->
            ReservationDetailBottomSheet.newInstance(reservation)
                .show(childFragmentManager, ReservationDetailBottomSheet.TAG)
        }

        binding.rvCalendarSchedules.apply {
            layoutManager = LinearLayoutManager(requireContext())
            this.adapter = this@CalendarFragment.adapter
        }

        binding.calendarView.setOnDateChangeListener { _, year, month, dayOfMonth ->
            selectedDateIso = DateUtils.formatIso(year, month, dayOfMonth)
            refreshDateSchedules()
        }

        binding.fabBookSelectedDate.setOnClickListener {
            AddReservationBottomSheet.newInstance(selectedDateIso)
                .show(childFragmentManager, AddReservationBottomSheet.TAG)
        }

        childFragmentManager.setFragmentResultListener(
            ReservationDetailBottomSheet.RESULT_KEY_UPDATED,
            viewLifecycleOwner
        ) { _, _ ->
            refreshDateSchedules()
        }

        refreshDateSchedules()
    }

    private fun refreshDateSchedules() {
        val readable = DateUtils.formatReadableDate(selectedDateIso)
        binding.tvSelectedCalendarDate.text = "Showing schedules for $readable"
        binding.tvCalendarDayHeading.text = "Schedules on $readable"

        val items = repository.getSchedulesForDate(selectedDateIso)
        adapter.submitList(items)
        binding.tvCalendarEmpty.visibility = if (items.isEmpty()) View.VISIBLE else View.GONE
    }
}
