package com.localshop.billbook

import android.os.Bundle
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.localshop.billbook.data.BillBookDbHelper
import com.localshop.billbook.data.ShopProfileManager
import com.localshop.billbook.databinding.ActivityHistoryBinding
import com.localshop.billbook.databinding.DialogBillReceiptBinding
import com.localshop.billbook.model.Bill
import com.localshop.billbook.model.ShopProfile
import com.localshop.billbook.ui.HistoryAdapter
import com.localshop.billbook.util.BillShareUtil
import com.localshop.billbook.util.QrCodeUtil
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class HistoryActivity : AppCompatActivity() {

    private lateinit var binding: ActivityHistoryBinding
    private lateinit var dbHelper: BillBookDbHelper
    private lateinit var profileManager: ShopProfileManager
    private lateinit var historyAdapter: HistoryAdapter
    private lateinit var shopProfile: ShopProfile

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityHistoryBinding.inflate(layoutInflater)
        setContentView(binding.root)

        dbHelper = BillBookDbHelper(this)
        profileManager = ShopProfileManager(this)
        shopProfile = profileManager.getShopProfile()

        setupToolbar()
        setupRecyclerView()
        loadHistoryData()
    }

    private fun setupToolbar() {
        binding.historyToolbar.setNavigationIcon(android.R.drawable.ic_menu_revert)
        binding.historyToolbar.setNavigationOnClickListener {
            finish()
        }
    }

    private fun setupRecyclerView() {
        historyAdapter = HistoryAdapter(emptyList()) { bill ->
            showBillDetailDialog(bill)
        }
        binding.rvBillHistory.layoutManager = LinearLayoutManager(this)
        binding.rvBillHistory.adapter = historyAdapter
    }

    private fun loadHistoryData() {
        // Today's summary
        val (todayTotal, todayCount) = dbHelper.getTodaySalesSummary()
        binding.tvTodaySalesAmount.text = String.format(Locale.US, "₹%.2f", todayTotal)
        binding.tvTodayBillCount.text = "$todayCount ${if (todayCount == 1) "bill" else "bills"} today"

        // All bills
        val bills = dbHelper.getAllBills()
        historyAdapter.updateData(bills)
        binding.tvEmptyHistory.visibility = if (bills.isEmpty()) View.VISIBLE else View.GONE
    }

    private fun showBillDetailDialog(bill: Bill) {
        val dialogBinding = DialogBillReceiptBinding.inflate(layoutInflater)
        val dialog = AlertDialog.Builder(this)
            .setView(dialogBinding.root)
            .create()

        val dateFormat = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault())

        dialogBinding.tvReceiptShopName.text = shopProfile.shopName.uppercase()
        dialogBinding.tvReceiptShopPhone.text = "Phone: ${shopProfile.shopPhone}"
        dialogBinding.tvReceiptInvoiceNo.text = "Bill No: #${bill.billNumber}"
        dialogBinding.tvReceiptDate.text = dateFormat.format(Date(bill.timestamp))

        if (bill.customerPhone.isNotBlank()) {
            dialogBinding.tvReceiptCustomerPhone.visibility = View.VISIBLE
            dialogBinding.tvReceiptCustomerPhone.text = "Customer: ${bill.customerPhone}"
            dialogBinding.etCustomerPhone.setText(bill.customerPhone)
        }

        // Populate items
        dialogBinding.layoutReceiptItems.removeAllViews()
        for (item in bill.items) {
            val itemRow = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                setPadding(0, 4, 0, 4)
            }
            val tvName = TextView(this).apply {
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                text = "${item.productName} (@₹${String.format(Locale.US, "%.2f", item.price)})"
                textSize = 12f
                setTextColor(resources.getColor(R.color.text_primary, theme))
            }
            val tvQty = TextView(this).apply {
                layoutParams = LinearLayout.LayoutParams(
                    (48 * resources.displayMetrics.density).toInt(),
                    LinearLayout.LayoutParams.WRAP_CONTENT
                )
                gravity = android.view.Gravity.CENTER
                text = item.quantity.toString()
                textSize = 12f
                setTextColor(resources.getColor(R.color.text_primary, theme))
            }
            val tvTotal = TextView(this).apply {
                layoutParams = LinearLayout.LayoutParams(
                    (72 * resources.displayMetrics.density).toInt(),
                    LinearLayout.LayoutParams.WRAP_CONTENT
                )
                gravity = android.view.Gravity.END
                text = String.format(Locale.US, "₹%.2f", item.total)
                textSize = 12f
                setTextColor(resources.getColor(R.color.text_primary, theme))
            }
            itemRow.addView(tvName)
            itemRow.addView(tvQty)
            itemRow.addView(tvTotal)
            dialogBinding.layoutReceiptItems.addView(itemRow)
        }

        dialogBinding.tvReceiptSubtotal.text = String.format(Locale.US, "₹%.2f", bill.subtotal)

        if (bill.discountAmount > 0) {
            dialogBinding.rowReceiptDiscount.visibility = View.VISIBLE
            dialogBinding.tvReceiptDiscount.text = String.format(Locale.US, "- ₹%.2f", bill.discountAmount)
        } else {
            dialogBinding.rowReceiptDiscount.visibility = View.GONE
        }

        if (bill.taxAmount > 0) {
            dialogBinding.rowReceiptTax.visibility = View.VISIBLE
            dialogBinding.tvReceiptTax.text = String.format(Locale.US, "+ ₹%.2f", bill.taxAmount)
        } else {
            dialogBinding.rowReceiptTax.visibility = View.GONE
        }

        dialogBinding.tvReceiptTotal.text = String.format(Locale.US, "₹%.2f", bill.totalAmount)

        // UPI QR Code
        val upiId = shopProfile.upiId.ifBlank { "shopkeeper@upi" }
        dialogBinding.tvReceiptUpiId.text = "UPI: $upiId"

        val upiUri = QrCodeUtil.buildUpiPaymentUri(
            upiId = upiId,
            payeeName = shopProfile.shopName,
            amount = bill.totalAmount,
            note = "Bill ${bill.billNumber}"
        )
        val qrBitmap = QrCodeUtil.generateQrBitmap(upiUri, 512)
        if (qrBitmap != null) {
            dialogBinding.ivPaymentQr.setImageBitmap(qrBitmap)
        }

        // WhatsApp Share
        dialogBinding.btnShareWhatsAppText.setOnClickListener {
            val phoneInput = dialogBinding.etCustomerPhone.text?.toString()?.trim().orEmpty()
            val shareBill = if (phoneInput.isNotBlank() && phoneInput != bill.customerPhone) {
                bill.copy(customerPhone = phoneInput)
            } else {
                bill
            }
            val text = BillShareUtil.formatBillText(shopProfile, shareBill)
            BillShareUtil.shareViaWhatsApp(this, text)
        }

        // Receipt Image Share
        dialogBinding.btnShareReceiptImage.setOnClickListener {
            val receiptBitmap = BillShareUtil.viewToBitmap(dialogBinding.layoutReceiptContainer)
            BillShareUtil.shareBitmap(this, receiptBitmap, "bill_${bill.billNumber}.png")
        }

        // Dialog close button
        dialogBinding.btnCompleteBill.text = "Close"
        dialogBinding.btnCompleteBill.setOnClickListener {
            dialog.dismiss()
        }

        dialog.show()
    }
}
