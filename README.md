# Bill Book 🧾

A lightweight, 100% offline native Android billing app designed for small local shops, grocery stores, and kirana stores.

---

## 🚀 Features

- **Shop Profile & Products Management**:
  - Configure Shop Name, Contact Phone, and Shop UPI ID.
  - Manage a product catalog (add, edit, and delete items with prices).
  - Pre-seeded with common grocery/kirana items.
- **Fast Billing**:
  - Select items and quantities with quick increment/decrement controls.
  - **+ Custom Item** button to quickly bill one-off items.
  - Automatically calculates subtotal, discount, tax (GST), and grand total.
- **Dynamic UPI Payment QR Code**:
  - Generates NPCI-compliant UPI QR codes for the exact bill total directly on device.
  - Supports Google Pay, PhonePe, Paytm, BHIM, and any UPI app.
- **WhatsApp & Receipt Sharing**:
  - Share formatted itemized receipts as text directly on WhatsApp.
  - Share receipt images directly to customer or messenger apps.
- **Bill History & Daily Sales Summary**:
  - Tracks previous bills with timestamps and item breakdowns.
  - Displays today's total sales (₹) and bill count at a glance.
- **100% Offline & Local**:
  - Built on top of native Android SQLite (`SQLiteOpenHelper`).
  - No cloud backend, internet dependencies, or complex setup.

---

## 📱 Tech Stack

- **Language**: Kotlin
- **Platform**: Native Android (Min SDK 24, Target SDK 34)
- **Architecture**: Lightweight Android Architecture with ViewBinding
- **Database**: SQLite (`android.database.sqlite`)
- **QR Generation**: ZXing Core (pure Java matrix generation offline)

---

## 🛠️ Build and Installation

### Prerequisites
- Android SDK (API 34)
- Java 17

### Build APK
```bash
./gradlew assembleDebug
```
The compiled APK will be located at:
`app/build/outputs/apk/debug/app-debug.apk` (and `BillBook.apk` in project root).

### Install via ADB
```bash
adb install -r BillBook.apk
```
