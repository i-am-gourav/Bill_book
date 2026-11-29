package com.localshop.billbook.ui

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.localshop.billbook.databinding.ItemHistoryRowBinding
import com.localshop.billbook.model.Bill
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class HistoryAdapter(
    private var bills: List<Bill>,
    private val onBillClick: (Bill) -> Unit
) : RecyclerView.Adapter<HistoryAdapter.HistoryViewHolder>() {

    private val dateFormat = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault())

    fun updateData(newBills: List<Bill>) {
        bills = newBills
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): HistoryViewHolder {
        val binding = ItemHistoryRowBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return HistoryViewHolder(binding)
    }

    override fun onBindViewHolder(holder: HistoryViewHolder, position: Int) {
        holder.bind(bills[position])
    }

    override fun getItemCount(): Int = bills.size

    inner class HistoryViewHolder(private val binding: ItemHistoryRowBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(bill: Bill) {
            binding.tvHistoryBillNumber.text = "Bill #${bill.billNumber}"
            val totalItemQty = bill.items.sumOf { it.quantity }
            binding.tvHistoryItemCount.text = "(${bill.items.size} items, qty: $totalItemQty)"
            binding.tvHistoryDate.text = dateFormat.format(Date(bill.timestamp))
            binding.tvHistoryTotal.text = String.format(Locale.US, "₹%.2f", bill.totalAmount)

            if (bill.customerPhone.isNotBlank()) {
                binding.tvHistoryPhone.visibility = View.VISIBLE
                binding.tvHistoryPhone.text = "Customer: ${bill.customerPhone}"
            } else {
                binding.tvHistoryPhone.visibility = View.GONE
            }

            binding.root.setOnClickListener {
                onBillClick(bill)
            }
        }
    }
}
