package com.localshop.billbook.ui

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.localshop.billbook.databinding.ItemBillRowBinding
import com.localshop.billbook.model.BillItem
import java.util.Locale

class BillItemAdapter(
    private val items: MutableList<BillItem>,
    private val onItemChanged: () -> Unit
) : RecyclerView.Adapter<BillItemAdapter.BillItemViewHolder>() {

    fun addItem(item: BillItem) {
        val existingIndex = items.indexOfFirst { it.productName.equals(item.productName, ignoreCase = true) }
        if (existingIndex >= 0) {
            items[existingIndex].quantity += item.quantity
            notifyItemChanged(existingIndex)
        } else {
            items.add(item)
            notifyItemInserted(items.size - 1)
        }
        onItemChanged()
    }

    fun clearItems() {
        items.clear()
        notifyDataSetChanged()
        onItemChanged()
    }

    fun getItems(): List<BillItem> = items

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): BillItemViewHolder {
        val binding = ItemBillRowBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return BillItemViewHolder(binding)
    }

    override fun onBindViewHolder(holder: BillItemViewHolder, position: Int) {
        holder.bind(items[position])
    }

    override fun getItemCount(): Int = items.size

    inner class BillItemViewHolder(private val binding: ItemBillRowBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(item: BillItem) {
            binding.tvBillItemName.text = item.productName
            binding.tvBillItemUnitPrice.text = String.format(Locale.US, "@ ₹%.2f", item.price)
            binding.tvBillItemQty.text = item.quantity.toString()
            binding.tvBillItemTotal.text = String.format(Locale.US, "₹%.2f", item.total)

            binding.btnPlusQty.setOnClickListener {
                item.quantity++
                notifyItemChanged(bindingAdapterPosition)
                onItemChanged()
            }

            binding.btnMinusQty.setOnClickListener {
                if (item.quantity > 1) {
                    item.quantity--
                    notifyItemChanged(bindingAdapterPosition)
                    onItemChanged()
                } else {
                    removeItem(bindingAdapterPosition)
                }
            }

            binding.btnRemoveItem.setOnClickListener {
                removeItem(bindingAdapterPosition)
            }
        }

        private fun removeItem(pos: Int) {
            if (pos in 0 until items.size) {
                items.removeAt(pos)
                notifyItemRemoved(pos)
                notifyItemRangeChanged(pos, items.size - pos)
                onItemChanged()
            }
        }
    }
}
