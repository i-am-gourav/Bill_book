package com.localshop.billbook.data

import android.content.Context
import android.content.SharedPreferences
import com.localshop.billbook.model.ShopProfile

class ShopProfileManager(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    companion object {
        private const val PREFS_NAME = "shop_profile_prefs"
        private const val KEY_SHOP_NAME = "shop_name"
        private const val KEY_SHOP_PHONE = "shop_phone"
        private const val KEY_UPI_ID = "upi_id"

        const val DEFAULT_SHOP_NAME = "Apna Kirana Store"
        const val DEFAULT_SHOP_PHONE = "9876543210"
        const val DEFAULT_UPI_ID = "shopkeeper@upi"
    }

    fun getShopProfile(): ShopProfile {
        val name = prefs.getString(KEY_SHOP_NAME, DEFAULT_SHOP_NAME) ?: DEFAULT_SHOP_NAME
        val phone = prefs.getString(KEY_SHOP_PHONE, DEFAULT_SHOP_PHONE) ?: DEFAULT_SHOP_PHONE
        val upi = prefs.getString(KEY_UPI_ID, DEFAULT_UPI_ID) ?: DEFAULT_UPI_ID
        return ShopProfile(name, phone, upi)
    }

    fun saveShopProfile(profile: ShopProfile) {
        prefs.edit()
            .putString(KEY_SHOP_NAME, profile.shopName.ifBlank { DEFAULT_SHOP_NAME })
            .putString(KEY_SHOP_PHONE, profile.shopPhone.ifBlank { DEFAULT_SHOP_PHONE })
            .putString(KEY_UPI_ID, profile.upiId.ifBlank { DEFAULT_UPI_ID })
            .apply()
    }
}
