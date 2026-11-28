package com.example.campusreserve.ui.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.campusreserve.R
import com.example.campusreserve.databinding.ItemScheduleCardBinding
import com.example.campusreserve.model.Reservation
import com.example.campusreserve.model.ReservationStatus
import com.example.campusreserve.util.DateUtils

/**
 * RecyclerView adapter displaying lecture and laboratory schedule cards.
 */
class ScheduleAdapter(
    private val showStatusBadge: Boolean = false,
    private val onCheckClicked: (Reservation) -> Unit
) : ListAdapter<Reservation, ScheduleAdapter.ScheduleViewHolder>(DiffCallback) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ScheduleViewHolder {
        val binding = ItemScheduleCardBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return ScheduleViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ScheduleViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class ScheduleViewHolder(
        private val binding: ItemScheduleCardBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(reservation: Reservation) {
            val dateParts = DateUtils.extractCardDateParts(reservation.dateIso)
            binding.tvCardMonth.text = dateParts.monthUpper
            binding.tvCardDay.text = dateParts.day
            binding.tvCardYear.text = dateParts.year

            binding.tvCardSubject.text = reservation.subject
            binding.tvCardTime.text = reservation.timeSlot
            binding.tvCardHall.text = reservation.hallCode
            binding.tvCardYearLevel.text = reservation.targetYear

            if (showStatusBadge) {
                binding.tvCardStatus.visibility = View.VISIBLE
                binding.tvCardStatus.text = reservation.status.displayName.uppercase()
                val statusColor = when (reservation.status) {
                    ReservationStatus.CONFIRMED -> R.color.status_confirmed_bg
                    ReservationStatus.PENDING -> R.color.status_pending_bg
                    ReservationStatus.CANCELLED -> R.color.status_cancelled_bg
                }
                binding.tvCardStatus.backgroundTintList =
                    ContextCompat.getColorStateList(binding.root.context, statusColor)
            } else {
                binding.tvCardStatus.visibility = View.GONE
            }

            binding.btnCheckReservation.setOnClickListener { onCheckClicked(reservation) }
            binding.root.setOnClickListener { onCheckClicked(reservation) }
        }
    }

    private object DiffCallback : DiffUtil.ItemCallback<Reservation>() {
        override fun areItemsTheSame(oldItem: Reservation, newItem: Reservation): Boolean =
            oldItem.id == newItem.id

        override fun areContentsTheSame(oldItem: Reservation, newItem: Reservation): Boolean =
            oldItem == newItem
    }
}
