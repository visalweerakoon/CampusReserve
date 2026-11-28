package com.example.campusreserve.ui.reservations

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.widget.doAfterTextChanged
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.campusreserve.R
import com.example.campusreserve.databinding.FragmentReservationsBinding
import com.example.campusreserve.model.RoomType
import com.example.campusreserve.ui.adapter.ScheduleAdapter
import com.example.campusreserve.ui.base.BaseFragment

/**
 * Displays all upcoming lecture hall and lab reservations with search, category filters,
 * and a FloatingActionButton to create a new reservation.
 */
class ReservationsFragment : BaseFragment<FragmentReservationsBinding>() {

    private lateinit var adapter: ScheduleAdapter

    override fun inflateBinding(
        inflater: LayoutInflater,
        container: ViewGroup?
    ): FragmentReservationsBinding = FragmentReservationsBinding.inflate(inflater, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        adapter = ScheduleAdapter(showStatusBadge = true) { reservation ->
            ReservationDetailBottomSheet.newInstance(reservation)
                .show(childFragmentManager, ReservationDetailBottomSheet.TAG)
        }

        binding.rvAllSchedules.apply {
            layoutManager = LinearLayoutManager(requireContext())
            this.adapter = this@ReservationsFragment.adapter
        }

        binding.etSearchSchedules.doAfterTextChanged { refreshList() }
        binding.chipGroupFilter.setOnCheckedStateChangeListener { _, _ -> refreshList() }

        binding.fabNewReservation.setOnClickListener {
            AddReservationBottomSheet.newInstance()
                .show(childFragmentManager, AddReservationBottomSheet.TAG)
        }

        childFragmentManager.setFragmentResultListener(
            ReservationDetailBottomSheet.RESULT_KEY_UPDATED,
            viewLifecycleOwner
        ) { _, _ ->
            refreshList()
        }

        refreshList()
    }

    override fun onResume() {
        super.onResume()
        refreshList()
    }

    private fun refreshList() {
        val query = binding.etSearchSchedules.text?.toString().orEmpty()
        var roomType: RoomType? = null
        var onlyMine: String? = null

        when (binding.chipGroupFilter.checkedChipId) {
            R.id.chipLectureHalls -> roomType = RoomType.LECTURE_HALL
            R.id.chipLabs -> roomType = RoomType.COMPUTER_LAB
            R.id.chipMyBookings -> onlyMine = sessionManager.currentUserId
        }

        val items = repository.getAllSchedules(
            query = query,
            roomTypeFilter = roomType,
            onlyReservedByUserId = onlyMine
        )
        adapter.submitList(items)
        binding.tvReservationsEmpty.visibility = if (items.isEmpty()) View.VISIBLE else View.GONE
    }
}
