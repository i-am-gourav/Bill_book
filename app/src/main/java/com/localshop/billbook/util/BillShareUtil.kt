package com.localshop.billbook.util

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.view.View
import android.widget.Toast
import androidx.core.content.FileProvider
import com.localshop.billbook.model.Bill
import com.localshop.billbook.model.ShopProfile
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object BillShareUtil {

    fun formatBillText(shop: ShopProfile, bill: Bill): String {
        val dateFormat = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault())
        val dateStr = dateFormat.format(Date(bill.timestamp))

        val sb = StringBuilder()
        sb.append("🧾 *${shop.shopName.uppercase()}*\n")
        if (shop.shopPhone.isNotBlank()) {
            sb.append("📞 Contact: ${shop.shopPhone}\n")
        }
        sb.append("━━━━━━━━━━━━━━━━━━━━\n")
        sb.append("Invoice: *${bill.billNumber}*\n")
        sb.append("Date: $dateStr\n")
        if (bill.customerPhone.isNotBlank()) {
            sb.append("Customer: ${bill.customerPhone}\n")
        }
        sb.append("━━━━━━━━━━━━━━━━━━━━\n")
        sb.append("ITEMS:\n")
        bill.items.forEachIndexed { index, item ->
            val totalFormatted = String.format(Locale.US, "%.2f", item.total)
            sb.append("${index + 1}. ${item.productName}\n")
            sb.append("   ${item.quantity} x ₹${String.format(Locale.US, "%.2f", item.price)} = *₹$totalFormatted*\n")
        }
        sb.append("━━━━━━━━━━━━━━━━━━━━\n")
        sb.append("Subtotal:  ₹${String.format(Locale.US, "%.2f", bill.subtotal)}\n")
        if (bill.discountAmount > 0) {
            sb.append("Discount: -₹${String.format(Locale.US, "%.2f", bill.discountAmount)}\n")
        }
        if (bill.taxAmount > 0) {
            sb.append("Tax:      +₹${String.format(Locale.US, "%.2f", bill.taxAmount)}\n")
        }
        sb.append("━━━━━━━━━━━━━━━━━━━━\n")
        sb.append("💰 *TOTAL PAYABLE: ₹${String.format(Locale.US, "%.2f", bill.totalAmount)}*\n")
        sb.append("━━━━━━━━━━━━━━━━━━━━\n")
        if (shop.upiId.isNotBlank()) {
            sb.append("UPI ID: `${shop.upiId}`\n")
        }
        sb.append("🙏 *Thank you for shopping with us!*\n")
        return sb.toString()
    }

    fun shareViaWhatsApp(context: Context, text: String) {
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }

        // Try direct WhatsApp first
        val whatsappIntent = Intent(sendIntent).apply {
            setPackage("com.whatsapp")
        }

        try {
            context.startActivity(whatsappIntent)
        } catch (e: ActivityNotFoundException) {
            // Try WhatsApp Business
            val w4bIntent = Intent(sendIntent).apply {
                setPackage("com.whatsapp.w4b")
            }
            try {
                context.startActivity(w4bIntent)
            } catch (e2: ActivityNotFoundException) {
                // Fallback to system share chooser
                val chooser = Intent.createChooser(sendIntent, "Share Bill via")
                context.startActivity(chooser)
            }
        }
    }

    fun viewToBitmap(view: View): Bitmap {
        val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val bgDrawable = view.background
        if (bgDrawable != null) {
            bgDrawable.draw(canvas)
        } else {
            canvas.drawColor(Color.WHITE)
        }
        view.draw(canvas)
        return bitmap
    }

    fun shareBitmap(context: Context, bitmap: Bitmap, fileName: String = "bill_receipt.png") {
        try {
            val cachePath = File(context.cacheDir, "shared_bills")
            cachePath.mkdirs()
            val file = File(cachePath, fileName)
            val stream = FileOutputStream(file)
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
            stream.close()

            val contentUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )

            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, contentUri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }

            // Prefer WhatsApp or fallback
            val whatsappIntent = Intent(shareIntent).apply {
                setPackage("com.whatsapp")
            }
            try {
                context.startActivity(whatsappIntent)
            } catch (e: ActivityNotFoundException) {
                context.startActivity(Intent.createChooser(shareIntent, "Share Receipt Image via"))
            }
        } catch (e: Exception) {
            Toast.makeText(context, "Error sharing receipt image: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }
}
