package com.localshop.billbook

import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.localshop.billbook.data.BillBookDbHelper
import com.localshop.billbook.data.ShopProfileManager
import com.localshop.billbook.databinding.ActivityMainBinding
import com.localshop.billbook.databinding.DialogBillReceiptBinding
import com.localshop.billbook.model.Bill
import com.localshop.billbook.model.BillItem
import com.localshop.billbook.model.Product
import com.localshop.billbook.model.ShopProfile
import com.localshop.billbook.ui.BillItemAdapter
import com.localshop.billbook.util.BillShareUtil
import com.localshop.billbook.util.QrCodeUtil
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var dbHelper: BillBookDbHelper
    private lateinit var profileManager: ShopProfileManager
    private lateinit var billAdapter: BillItemAdapter

    private var availableProducts: List<Product> = emptyList()
    private var currentShopProfile: ShopProfile = ShopProfile("", "", "")

    private var currentSubtotal = 0.0
    private var currentDiscount = 0.0
    private var currentTaxAmount = 0.0
    private var currentGrandTotal = 0.0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        dbHelper = BillBookDbHelper(this)
        profileManager = ShopProfileManager(this)

        setupUI()
        setupListeners()
    }

    override fun onResume() {
        super.onResume()
        loadShopProfile()
        loadProductsIntoSpinner()
    }

    private fun setupUI() {
        // Setup RecyclerView for bill items
        billAdapter = BillItemAdapter(mutableListOf()) {
            calculateTotals()
            updateEmptyState()
        }
        binding.rvBillItems.layoutManager = LinearLayoutManager(this)
        binding.rvBillItems.adapter = billAdapter

        updateEmptyState()
    }

    private fun setupListeners() {
        // Navigation buttons
        binding.btnNavHistory.setOnClickListener {
            startActivity(Intent(this, HistoryActivity::class.java))
        }

        binding.btnNavProfile.setOnClickListener {
            startActivity(Intent(this, ShopProfileActivity::class.java))
        }

        // Add selected product from spinner
        binding.btnAddSelectedProduct.setOnClickListener {
            val selectedPos = binding.spinnerProducts.selectedItemPosition
            if (selectedPos >= 0 && selectedPos < availableProducts.size) {
                val product = availableProducts[selectedPos]
                val qty = binding.etSelectQty.text.toString().toIntOrNull() ?: 1
                if (qty <= 0) {
                    Toast.makeText(this, "Quantity must be at least 1", Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }
                billAdapter.addItem(BillItem(product.name, product.price, qty))
                binding.etSelectQty.setText("1")
                calculateTotals()
                updateEmptyState()
            } else {
                Toast.makeText(this, "No product selected. Add products in Shop Profile first.", Toast.LENGTH_SHORT).show()
            }
        }

        // Quick add custom item
        binding.btnQuickAddCustom.setOnClickListener {
            showQuickAddCustomDialog()
        }

        // Discount watcher
        binding.etDiscount.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                calculateTotals()
            }
            override fun afterTextChanged(s: Editable?) {}
        })

        // Tax watcher
        binding.etTaxPercent.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                calculateTotals()
            }
            override fun afterTextChanged(s: Editable?) {}
        })

        // Clear bill button
        binding.btnClearBill.setOnClickListener {
            if (billAdapter.itemCount > 0) {
                AlertDialog.Builder(this)
                    .setTitle("Clear Bill")
                    .setMessage("Are you sure you want to clear current items?")
                    .setPositiveButton("Clear") { _, _ -> resetBill() }
                    .setNegativeButton("Cancel", null)
                    .show()
            } else {
                resetBill()
            }
        }

        // Generate Bill button
        binding.btnGenerateBill.setOnClickListener {
            val items = billAdapter.getItems()
            if (items.isEmpty()) {
                Toast.makeText(this, "Please add items to generate bill", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            showReceiptAndQrDialog()
        }
    }

    private fun loadShopProfile() {
        currentShopProfile = profileManager.getShopProfile()
        binding.tvShopHeaderName.text = currentShopProfile.shopName
        binding.tvShopHeaderPhone.text = if (currentShopProfile.shopPhone.isNotBlank()) {
            "📞 ${currentShopProfile.shopPhone} | UPI: ${currentShopProfile.upiId}"
        } else {
            "UPI: ${currentShopProfile.upiId}"
        }
    }

    private fun loadProductsIntoSpinner() {
        availableProducts = dbHelper.getAllProducts()
        val productStrings = if (availableProducts.isNotEmpty()) {
            availableProducts.map { "${it.name} - ₹${String.format(Locale.US, "%.2f", it.price)}" }
        } else {
            listOf("No products found (Tap Profile to add)")
        }
        val spinnerAdapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, productStrings)
        binding.spinnerProducts.adapter = spinnerAdapter
    }

    private fun calculateTotals() {
        currentSubtotal = billAdapter.getItems().sumOf { it.total }
        currentDiscount = binding.etDiscount.text.toString().toDoubleOrNull() ?: 0.0

        val taxableAmount = (currentSubtotal - currentDiscount).coerceAtLeast(0.0)
        val taxPercent = binding.etTaxPercent.text.toString().toDoubleOrNull() ?: 0.0
        currentTaxAmount = taxableAmount * (taxPercent / 100.0)

        currentGrandTotal = (taxableAmount + currentTaxAmount).coerceAtLeast(0.0)

        binding.tvSubtotal.text = String.format(Locale.US, "₹%.2f", currentSubtotal)
        binding.tvGrandTotal.text = String.format(Locale.US, "₹%.2f", currentGrandTotal)
    }

    private fun updateEmptyState() {
        val hasItems = billAdapter.itemCount > 0
        binding.tvEmptyBill.visibility = if (hasItems) View.GONE else View.VISIBLE
    }

    private fun resetBill() {
        billAdapter.clearItems()
        binding.etDiscount.setText("")
        binding.etTaxPercent.setText("")
        calculateTotals()
        updateEmptyState()
    }

    private fun showQuickAddCustomDialog() {
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            val pad = (16 * resources.displayMetrics.density).toInt()
            setPadding(pad, pad, pad, pad)
        }

        val etItemName = EditText(this).apply {
            hint = "Item Name (e.g. Samosa)"
        }
        val etItemPrice = EditText(this).apply {
            hint = "Price in ₹ (e.g. 15.00)"
            inputType = android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL
        }
        val etItemQty = EditText(this).apply {
            hint = "Quantity (default 1)"
            inputType = android.text.InputType.TYPE_CLASS_NUMBER
            setText("1")
        }

        container.addView(etItemName)
        container.addView(etItemPrice)
        container.addView(etItemQty)

        AlertDialog.Builder(this)
            .setTitle("Add Custom Item")
            .setView(container)
            .setPositiveButton("Add to Bill") { _, _ ->
                val name = etItemName.text.toString().trim()
                val price = etItemPrice.text.toString().toDoubleOrNull()
                val qty = etItemQty.text.toString().toIntOrNull() ?: 1

                if (name.isBlank() || price == null || price <= 0.0 || qty <= 0) {
                    Toast.makeText(this, "Please enter valid item details", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }

                billAdapter.addItem(BillItem(name, price, qty))
                calculateTotals()
                updateEmptyState()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun showReceiptAndQrDialog() {
        val dialogBinding = DialogBillReceiptBinding.inflate(layoutInflater)
        val dialog = AlertDialog.Builder(this)
            .setView(dialogBinding.root)
            .create()

        val billNumber = dbHelper.getNextBillNumber()
        val timestamp = System.currentTimeMillis()
        val dateFormat = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault())

        dialogBinding.tvReceiptShopName.text = currentShopProfile.shopName.uppercase()
        dialogBinding.tvReceiptShopPhone.text = "Phone: ${currentShopProfile.shopPhone}"
        dialogBinding.tvReceiptInvoiceNo.text = "Bill No: $billNumber"
        dialogBinding.tvReceiptDate.text = dateFormat.format(Date(timestamp))

        // Populate items in receipt
        dialogBinding.layoutReceiptItems.removeAllViews()
        val itemsSnapshot = billAdapter.getItems().map { it.copy() }
        for (item in itemsSnapshot) {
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

        // Totals
        dialogBinding.tvReceiptSubtotal.text = String.format(Locale.US, "₹%.2f", currentSubtotal)

        if (currentDiscount > 0) {
            dialogBinding.rowReceiptDiscount.visibility = View.VISIBLE
            dialogBinding.tvReceiptDiscount.text = String.format(Locale.US, "- ₹%.2f", currentDiscount)
        } else {
            dialogBinding.rowReceiptDiscount.visibility = View.GONE
        }

        if (currentTaxAmount > 0) {
            val taxPercent = binding.etTaxPercent.text.toString().toDoubleOrNull() ?: 0.0
            dialogBinding.rowReceiptTax.visibility = View.VISIBLE
            dialogBinding.tvReceiptTaxLabel.text = "Tax / GST (${taxPercent}%)"
            dialogBinding.tvReceiptTax.text = String.format(Locale.US, "+ ₹%.2f", currentTaxAmount)
        } else {
            dialogBinding.rowReceiptTax.visibility = View.GONE
        }

        dialogBinding.tvReceiptTotal.text = String.format(Locale.US, "₹%.2f", currentGrandTotal)

        // UPI QR Code generation
        val upiId = currentShopProfile.upiId.ifBlank { "shopkeeper@upi" }
        dialogBinding.tvReceiptUpiId.text = "UPI: $upiId"

        val upiUri = QrCodeUtil.buildUpiPaymentUri(
            upiId = upiId,
            payeeName = currentShopProfile.shopName,
            amount = currentGrandTotal,
            note = "Bill $billNumber"
        )
        val qrBitmap = QrCodeUtil.generateQrBitmap(upiUri, 512)
        if (qrBitmap != null) {
            dialogBinding.ivPaymentQr.setImageBitmap(qrBitmap)
        }

        // Build Bill instance
        fun createCurrentBill(): Bill {
            val customerPhone = dialogBinding.etCustomerPhone.text?.toString()?.trim().orEmpty()
            return Bill(
                billNumber = billNumber,
                timestamp = timestamp,
                items = itemsSnapshot,
                subtotal = currentSubtotal,
                discountAmount = currentDiscount,
                taxAmount = currentTaxAmount,
                totalAmount = currentGrandTotal,
                customerPhone = customerPhone
            )
        }

        // WhatsApp Share Text
        dialogBinding.btnShareWhatsAppText.setOnClickListener {
            val bill = createCurrentBill()
            val text = BillShareUtil.formatBillText(currentShopProfile, bill)
            BillShareUtil.shareViaWhatsApp(this, text)
        }

        // Share Receipt Image
        dialogBinding.btnShareReceiptImage.setOnClickListener {
            val receiptBitmap = BillShareUtil.viewToBitmap(dialogBinding.layoutReceiptContainer)
            BillShareUtil.shareBitmap(this, receiptBitmap, "bill_${billNumber}.png")
        }

        // Save & Complete (Next Customer)
        dialogBinding.btnCompleteBill.setOnClickListener {
            val bill = createCurrentBill()
            dbHelper.saveBill(bill)
            Toast.makeText(this, "Bill $billNumber saved successfully!", Toast.LENGTH_SHORT).show()
            resetBill()
            dialog.dismiss()
        }

        dialog.show()
    }
}
