# 📱 Halal Scanner - OCR Based Ingredient Verification App


![Kotlin](https://img.shields.io/badge/Kotlin-1.9.0-purple?style=flat&logo=kotlin)
![Platform](https://img.shields.io/badge/Platform-Android-green?style=flat&logo=android)
![Status](https://img.shields.io/badge/Status-Completed-success)

## 📖 About The Project

This application is an Android-based mobile solution designed to assist Muslim consumers in verifying the **Halal status** of food products based on their ingredient composition.

Developed using the **Design Thinking** methodology, this app addresses the difficulty of identifying non-halal or syubhat (doubtful) ingredients hidden in complex food labels. It utilizes **Optical Character Recognition (OCR)** technology to scan packaging and cross-references the text with a comprehensive database.

### Key Capabilities
* **User-Centric Design:** Built based on empathy and user testing (SUS Score: >80).
* **Dual-Input Verification:** Supports both camera scanning (OCR) and manual text search.
* **Fiqh Personalization:** Unique feature allowing users to filter results based on **Shafi'i** (Indonesia standard) or **Hanafi** schools of thought (Mazhab).

---

## ✨ Key Features

### 1. 📷 Smart OCR Scanner
Captures product packaging images using **CameraX**, processes them with **uCrop**, and extracts ingredient text using **Google ML Kit (On-Device Text Recognition)**.

### 2. 🔍 Intelligent Analysis & Translation
* **Auto-Translation:** Automatically translates foreign ingredients (Korean, Japanese, etc.) to English (standard database format) using ML Kit Translation.
* **Status Detection:** Classifies ingredients into **Halal**, **Haram**, or **Syubhat**.

### 3. 🕌 Mazhab Customization
Adapts the Halal status based on the selected Fiqh school.
* *Example:* **Squid/Calamari** is detected as **Halal** in Shafi'i mode but **Haram** in Hanafi mode.

### 4. 📂 Centralized Repository Pattern
Implements a clean architecture where the **OCR feature** and **Manual Search** share a single `IngredientRepository` logic. This ensures data consistency and code efficiency (DRY Principle).

---

## 🛠️ Tech Stack & Architecture

* **Language:** Kotlin
* **Architecture Pattern:** MVVM (Model-View-ViewModel) with Repository Pattern
* **UI Toolkit:** XML Layouts, Material Design 3
* **Backend / Database:** Firebase Cloud Firestore (NoSQL)
* **Key Libraries:**
    * **Google ML Kit:** Text Recognition v2 & Translation
    * **CameraX:** Image acquisition
    * **uCrop:** Image cropping and rotation
    * **Coroutines & LiveData:** Asynchronous programming

---

## 🚀 Getting Started

To run this project locally on your machine, follow these steps:

### Prerequisites
* Android Studio Ladybug (or newer)
* Android SDK API Level 24 (Min) to 34 (Target)

### Installation

1.  **Clone the Repository**
    ```bash
    git clone [INSERT YOUR GITHUB REPO LINK HERE]
    ```
2.  **Open in Android Studio**
    * Launch Android Studio -> File -> Open -> Select the cloned folder.
    * Wait for Gradle to sync.

3.  **Firebase Configuration (Important)**
    * This project uses Firebase. The `google-services.json` file is **NOT** included in this public repository for security reasons.
    * To run the app, you must:
        1.  Create a project in [Firebase Console](https://console.firebase.google.com/).
        2.  Enable **Cloud Firestore**.
        3.  Download your own `google-services.json`.
        4.  Place the file inside the `app/` directory.

4.  **Run the App**
    * Connect an Android device (Enable USB Debugging) or use an Emulator.
    * Click the **Run** (Play) button.

---

## ⚠️ Disclaimer

This application determines the Halal status of a product based **SOLELY** on the ingredient list printed on the packaging or input by the user.

* **We DO NOT verify** external factors such as slaughtering methods (*Dhabiha*), manufacturing cross-contamination, or storage processes.
* The status provided is a preliminary check. Users are advised to exercise their own discretion.

---

## 📸 Screenshots

| Home Screen | OCR Scanning | Result (Shafi'i) | Result (Hanafi) |
|:---:|:---:|:---:|:---:|
| ![Home](path/to/image1.png) | ![Scan](path/to/image2.png) | ![Result1](path/to/image3.png) | ![Result2](path/to/image4.png) |

*(Note: Screenshots will be added soon)*

---

## 📞 Contact

**[Javier Rasyadi]** * Email: [javierrasyadiii@gmail.com]
* LinkedIn: [Your LinkedIn Profile URL]

Project Link: [INSERT YOUR GITHUB REPO LINK HERE]
