package com.localshop.billbook.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.localshop.billbook.model.Bill
import com.localshop.billbook.model.BillItem
import com.localshop.billbook.model.Product
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar

class BillBookDbHelper(context: Context) : SQLiteOpenHelper(context, DATABASE_NAME, null, DATABASE_VERSION) {

    companion object {
        private const val DATABASE_NAME = "bill_book.db"
        private const val DATABASE_VERSION = 1

        // Products table
        const val TABLE_PRODUCTS = "products"
        const val COL_PROD_ID = "id"
        const val COL_PROD_NAME = "name"
        const val COL_PROD_PRICE = "price"

        // Bills table
        const val TABLE_BILLS = "bills"
        const val COL_BILL_ID = "id"
        const val COL_BILL_NUMBER = "bill_number"
        const val COL_BILL_TIMESTAMP = "timestamp"
        const val COL_BILL_SUBTOTAL = "subtotal"
        const val COL_BILL_DISCOUNT = "discount_amount"
        const val COL_BILL_TAX = "tax_amount"
        const val COL_BILL_TOTAL = "total_amount"
        const val COL_BILL_PHONE = "customer_phone"
        const val COL_BILL_ITEMS = "items_json"
    }

    override fun onCreate(db: SQLiteDatabase) {
        val createProducts = """
            CREATE TABLE $TABLE_PRODUCTS (
                $COL_PROD_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $COL_PROD_NAME TEXT NOT NULL,
                $COL_PROD_PRICE REAL NOT NULL
            )
        """.trimIndent()

        val createBills = """
            CREATE TABLE $TABLE_BILLS (
                $COL_BILL_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $COL_BILL_NUMBER TEXT NOT NULL,
                $COL_BILL_TIMESTAMP INTEGER NOT NULL,
                $COL_BILL_SUBTOTAL REAL NOT NULL,
                $COL_BILL_DISCOUNT REAL NOT NULL,
                $COL_BILL_TAX REAL NOT NULL,
                $COL_BILL_TOTAL REAL NOT NULL,
                $COL_BILL_PHONE TEXT,
                $COL_BILL_ITEMS TEXT NOT NULL
            )
        """.trimIndent()

        db.execSQL(createProducts)
        db.execSQL(createBills)

        // Seed initial products for small local grocery/kirana store
        insertInitialProduct(db, "Milk (1L)", 60.0)
        insertInitialProduct(db, "Bread", 40.0)
        insertInitialProduct(db, "Eggs (6 pcs)", 45.0)
        insertInitialProduct(db, "Rice (1kg)", 52.0)
        insertInitialProduct(db, "Sugar (1kg)", 44.0)
        insertInitialProduct(db, "Tea (250g)", 90.0)
        insertInitialProduct(db, "Cooking Oil (1L)", 140.0)
        insertInitialProduct(db, "Biscuits", 20.0)
    }

    private fun insertInitialProduct(db: SQLiteDatabase, name: String, price: Double) {
        val cv = ContentValues().apply {
            put(COL_PROD_NAME, name)
            put(COL_PROD_PRICE, price)
        }
        db.insert(TABLE_PRODUCTS, null, cv)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS $TABLE_PRODUCTS")
        db.execSQL("DROP TABLE IF EXISTS $TABLE_BILLS")
        onCreate(db)
    }

    // --- Product Operations ---
    fun getAllProducts(): List<Product> {
        val list = mutableListOf<Product>()
        val db = readableDatabase
        val cursor = db.query(TABLE_PRODUCTS, null, null, null, null, null, "$COL_PROD_NAME ASC")
        cursor.use {
            while (it.moveToNext()) {
                val id = it.getLong(it.getColumnIndexOrThrow(COL_PROD_ID))
                val name = it.getString(it.getColumnIndexOrThrow(COL_PROD_NAME))
                val price = it.getDouble(it.getColumnIndexOrThrow(COL_PROD_PRICE))
                list.add(Product(id, name, price))
            }
        }
        return list
    }

    fun addProduct(name: String, price: Double): Long {
        val db = writableDatabase
        val cv = ContentValues().apply {
            put(COL_PROD_NAME, name.trim())
            put(COL_PROD_PRICE, price)
        }
        return db.insert(TABLE_PRODUCTS, null, cv)
    }

    fun updateProduct(id: Long, name: String, price: Double): Int {
        val db = writableDatabase
        val cv = ContentValues().apply {
            put(COL_PROD_NAME, name.trim())
            put(COL_PROD_PRICE, price)
        }
        return db.update(TABLE_PRODUCTS, cv, "$COL_PROD_ID = ?", arrayOf(id.toString()))
    }

    fun deleteProduct(id: Long): Int {
        val db = writableDatabase
        return db.delete(TABLE_PRODUCTS, "$COL_PROD_ID = ?", arrayOf(id.toString()))
    }

    // --- Bill Operations ---
    fun saveBill(bill: Bill): Long {
        val db = writableDatabase
        val jsonArray = JSONArray()
        bill.items.forEach { item ->
            val obj = JSONObject().apply {
                put("name", item.productName)
                put("price", item.price)
                put("qty", item.quantity)
            }
            jsonArray.put(obj)
        }

        val cv = ContentValues().apply {
            put(COL_BILL_NUMBER, bill.billNumber)
            put(COL_BILL_TIMESTAMP, bill.timestamp)
            put(COL_BILL_SUBTOTAL, bill.subtotal)
            put(COL_BILL_DISCOUNT, bill.discountAmount)
            put(COL_BILL_TAX, bill.taxAmount)
            put(COL_BILL_TOTAL, bill.totalAmount)
            put(COL_BILL_PHONE, bill.customerPhone)
            put(COL_BILL_ITEMS, jsonArray.toString())
        }
        return db.insert(TABLE_BILLS, null, cv)
    }

    fun getAllBills(): List<Bill> {
        val list = mutableListOf<Bill>()
        val db = readableDatabase
        val cursor = db.query(TABLE_BILLS, null, null, null, null, null, "$COL_BILL_TIMESTAMP DESC")
        cursor.use {
            while (it.moveToNext()) {
                list.add(cursorToBill(it))
            }
        }
        return list
    }

    fun getNextBillNumber(): String {
        val db = readableDatabase
        val cursor = db.rawQuery("SELECT COUNT(*) FROM $TABLE_BILLS", null)
        var count = 0
        cursor.use {
            if (it.moveToFirst()) {
                count = it.getInt(0)
            }
        }
        return "B${1001 + count}"
    }

    fun getTodaySalesSummary(): Pair<Double, Int> {
        val calendar = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val startOfDay = calendar.timeInMillis

        val db = readableDatabase
        val cursor = db.rawQuery(
            "SELECT SUM($COL_BILL_TOTAL), COUNT(*) FROM $TABLE_BILLS WHERE $COL_BILL_TIMESTAMP >= ?",
            arrayOf(startOfDay.toString())
        )
        var totalAmount = 0.0
        var billCount = 0
        cursor.use {
            if (it.moveToFirst()) {
                totalAmount = it.getDouble(0)
                billCount = it.getInt(1)
            }
        }
        return Pair(totalAmount, billCount)
    }

    private fun cursorToBill(cursor: android.database.Cursor): Bill {
        val id = cursor.getLong(cursor.getColumnIndexOrThrow(COL_BILL_ID))
        val billNumber = cursor.getString(cursor.getColumnIndexOrThrow(COL_BILL_NUMBER))
        val timestamp = cursor.getLong(cursor.getColumnIndexOrThrow(COL_BILL_TIMESTAMP))
        val subtotal = cursor.getDouble(cursor.getColumnIndexOrThrow(COL_BILL_SUBTOTAL))
        val discount = cursor.getDouble(cursor.getColumnIndexOrThrow(COL_BILL_DISCOUNT))
        val tax = cursor.getDouble(cursor.getColumnIndexOrThrow(COL_BILL_TAX))
        val total = cursor.getDouble(cursor.getColumnIndexOrThrow(COL_BILL_TOTAL))
        val phone = cursor.getString(cursor.getColumnIndexOrThrow(COL_BILL_PHONE)) ?: ""
        val itemsJson = cursor.getString(cursor.getColumnIndexOrThrow(COL_BILL_ITEMS))

        val items = mutableListOf<BillItem>()
        try {
            val arr = JSONArray(itemsJson)
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                items.add(
                    BillItem(
                        productName = obj.getString("name"),
                        price = obj.getDouble("price"),
                        quantity = obj.getInt("qty")
                    )
                )
            }
        } catch (_: Exception) {
        }

        return Bill(
            id = id,
            billNumber = billNumber,
            timestamp = timestamp,
            items = items,
            subtotal = subtotal,
            discountAmount = discount,
            taxAmount = tax,
            totalAmount = total,
            customerPhone = phone
        )
    }
}
