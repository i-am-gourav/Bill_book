package com.localshop.billbook

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.localshop.billbook.data.BillBookDbHelper
import com.localshop.billbook.data.ShopProfileManager
import com.localshop.billbook.databinding.ActivityShopProfileBinding
import com.localshop.billbook.model.Product
import com.localshop.billbook.model.ShopProfile
import com.localshop.billbook.ui.ProductAdapter
import java.util.Locale

class ShopProfileActivity : AppCompatActivity() {

    private lateinit var binding: ActivityShopProfileBinding
    private lateinit var dbHelper: BillBookDbHelper
    private lateinit var profileManager: ShopProfileManager
    private lateinit var productAdapter: ProductAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityShopProfileBinding.inflate(layoutInflater)
        setContentView(binding.root)

        dbHelper = BillBookDbHelper(this)
        profileManager = ShopProfileManager(this)

        setupToolbar()
        loadShopProfile()
        setupProductRecyclerView()

        binding.btnSaveProfile.setOnClickListener {
            saveShopProfile()
        }

        binding.btnAddProduct.setOnClickListener {
            showAddOrEditProductDialog(null)
        }
    }

    private fun setupToolbar() {
        binding.toolbar.setNavigationIcon(android.R.drawable.ic_menu_revert)
        binding.toolbar.setNavigationOnClickListener {
            finish()
        }
    }

    private fun loadShopProfile() {
        val profile = profileManager.getShopProfile()
        binding.etShopName.setText(profile.shopName)
        binding.etShopPhone.setText(profile.shopPhone)
        binding.etShopUpi.setText(profile.upiId)
    }

    private fun saveShopProfile() {
        val name = binding.etShopName.text?.toString()?.trim().orEmpty()
        val phone = binding.etShopPhone.text?.toString()?.trim().orEmpty()
        val upi = binding.etShopUpi.text?.toString()?.trim().orEmpty()

        if (name.isBlank()) {
            binding.etShopName.error = "Please enter shop name"
            return
        }

        val updated = ShopProfile(
            shopName = name,
            shopPhone = phone,
            upiId = upi
        )
        profileManager.saveShopProfile(updated)
        Toast.makeText(this, "Shop profile saved successfully!", Toast.LENGTH_SHORT).show()
    }

    private fun setupProductRecyclerView() {
        productAdapter = ProductAdapter(
            products = emptyList(),
            onEditClick = { product -> showAddOrEditProductDialog(product) },
            onDeleteClick = { product -> confirmDeleteProduct(product) }
        )
        binding.rvProducts.layoutManager = LinearLayoutManager(this)
        binding.rvProducts.adapter = productAdapter

        refreshProductList()
    }

    private fun refreshProductList() {
        val list = dbHelper.getAllProducts()
        productAdapter.updateData(list)
        binding.tvEmptyProducts.visibility = if (list.isEmpty()) View.VISIBLE else View.GONE
    }

    private fun showAddOrEditProductDialog(existingProduct: Product?) {
        val container = android.widget.LinearLayout(this).apply {
            orientation = android.widget.LinearLayout.VERTICAL
            val pad = (16 * resources.displayMetrics.density).toInt()
            setPadding(pad, pad, pad, pad)
        }

        val etName = EditText(this).apply {
            hint = "Product Name (e.g. Milk 1L)"
            setText(existingProduct?.name ?: "")
        }
        val etPrice = EditText(this).apply {
            hint = "Price in ₹ (e.g. 50.00)"
            inputType = android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL
            setText(existingProduct?.let { String.format(Locale.US, "%.2f", it.price) } ?: "")
        }

        container.addView(etName)
        container.addView(etPrice)

        val isEdit = existingProduct != null
        AlertDialog.Builder(this)
            .setTitle(if (isEdit) "Edit Product" else "Add New Product")
            .setView(container)
            .setPositiveButton(if (isEdit) "Update" else "Add") { _, _ ->
                val name = etName.text.toString().trim()
                val priceStr = etPrice.text.toString().trim()
                val price = priceStr.toDoubleOrNull()

                if (name.isBlank() || price == null || price <= 0.0) {
                    Toast.makeText(this, "Please enter a valid product name and price", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }

                if (isEdit) {
                    dbHelper.updateProduct(existingProduct!!.id, name, price)
                    Toast.makeText(this, "Product updated", Toast.LENGTH_SHORT).show()
                } else {
                    dbHelper.addProduct(name, price)
                    Toast.makeText(this, "Product added", Toast.LENGTH_SHORT).show()
                }
                refreshProductList()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun confirmDeleteProduct(product: Product) {
        AlertDialog.Builder(this)
            .setTitle("Delete Product")
            .setMessage("Are you sure you want to delete '${product.name}'?")
            .setPositiveButton("Delete") { _, _ ->
                dbHelper.deleteProduct(product.id)
                refreshProductList()
                Toast.makeText(this, "Product deleted", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
}
