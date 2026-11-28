package com.example.campusreserve.ui.dashboard

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import androidx.appcompat.widget.ListPopupWindow
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.campusreserve.databinding.DialogNotificationsBinding
import com.example.campusreserve.databinding.FragmentDashboardBinding
import com.example.campusreserve.ui.adapter.NotificationAdapter
import com.example.campusreserve.ui.adapter.ScheduleAdapter
import com.example.campusreserve.ui.base.BaseFragment
import com.example.campusreserve.ui.reservations.ReservationDetailBottomSheet
import com.example.campusreserve.util.CampusCatalog
import com.google.android.material.dialog.MaterialAlertDialogBuilder

/**
 * Main Dashboard displaying Today's Schedule filtered by course/department,
 * notification alerts, and quick access to reservation details via "Check".
 */
class DashboardFragment : BaseFragment<FragmentDashboardBinding>() {

    private lateinit var scheduleAdapter: ScheduleAdapter
    private var selectedCourse: String = CampusCatalog.COURSE_FILTERS.first()

    override fun inflateBinding(
        inflater: LayoutInflater,
        container: ViewGroup?
    ): FragmentDashboardBinding = FragmentDashboardBinding.inflate(inflater, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        currentUser()?.let { user ->
            if (user.department in CampusCatalog.COURSE_FILTERS) {
                selectedCourse = user.department
            }
        }

        scheduleAdapter = ScheduleAdapter(showStatusBadge = false) { reservation ->
            ReservationDetailBottomSheet.newInstance(reservation)
                .show(childFragmentManager, ReservationDetailBottomSheet.TAG)
        }

        binding.rvDashboardSchedules.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = scheduleAdapter
        }

        binding.tvSelectedCourse.text = selectedCourse
        binding.layoutCourseFilter.setOnClickListener { showCourseFilterDropdown() }
        binding.btnNotifications.setOnClickListener { showNotificationsDialog() }

        childFragmentManager.setFragmentResultListener(
            ReservationDetailBottomSheet.RESULT_KEY_UPDATED,
            viewLifecycleOwner
        ) { _, _ ->
            refreshDashboard()
        }

        refreshDashboard()
    }

    override fun onResume() {
        super.onResume()
        refreshDashboard()
    }

    private fun refreshDashboard() {
        val schedules = repository.getTodaySchedules(selectedCourse)
        scheduleAdapter.submitList(schedules)
        binding.tvDashboardEmpty.visibility = if (schedules.isEmpty()) View.VISIBLE else View.GONE

        val unreadCount = repository.getUnreadNotificationCount()
        binding.viewNotificationDot.visibility = if (unreadCount > 0) View.VISIBLE else View.GONE
    }

    private fun showCourseFilterDropdown() {
        val popup = ListPopupWindow(requireContext()).apply {
            anchorView = binding.layoutCourseFilter
            width = binding.layoutCourseFilter.width
            setAdapter(
                ArrayAdapter(
                    requireContext(),
                    android.R.layout.simple_list_item_1,
                    CampusCatalog.COURSE_FILTERS
                )
            )
            setOnItemClickListener { _, _, position, _ ->
                selectedCourse = CampusCatalog.COURSE_FILTERS[position]
                binding.tvSelectedCourse.text = selectedCourse
                refreshDashboard()
                dismiss()
            }
        }
        popup.show()
    }

    private fun showNotificationsDialog() {
        val dialogBinding = DialogNotificationsBinding.inflate(layoutInflater)
        val notifications = repository.getNotifications()

        if (notifications.isEmpty()) {
            dialogBinding.tvNoNotifications.visibility = View.VISIBLE
            dialogBinding.rvNotifications.visibility = View.GONE
        } else {
            dialogBinding.tvNoNotifications.visibility = View.GONE
            dialogBinding.rvNotifications.layoutManager = LinearLayoutManager(requireContext())
            dialogBinding.rvNotifications.adapter = NotificationAdapter(notifications)
        }

        repository.markNotificationsRead()
        binding.viewNotificationDot.visibility = View.GONE

        MaterialAlertDialogBuilder(requireContext())
            .setView(dialogBinding.root)
            .setPositiveButton("Close", null)
            .show()
    }
}
