package com.example.autorent

import android.app.Application
import com.example.autorent.auth.AuthManager
import com.example.autorent.data.local.db.AppDatabase
import com.example.autorent.data.local.entity.Booking
import com.example.autorent.data.local.entity.Car
import com.example.autorent.data.local.entity.User
import kotlinx.coroutines.*
import java.util.Calendar

class AutoRentApp : Application() {

    lateinit var db: AppDatabase
        private set

    override fun onCreate() {
        super.onCreate()

        // auth prefs
        AuthManager.init(this)

        db = AppDatabase.get(this)

        // сидим базой (машины, пользователь, брони)
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            seedCars()
            seedUser()
            seedDemoBookings()
        }
    }

    // -------------------------------------------------------------------------
    // 🟦  PART 1: Добавляем машины
    // -------------------------------------------------------------------------
    private suspend fun seedCars() {
        val carDao = db.carDao()
        if (carDao.count() != 0) return

        val cars = listOf(

            // === ECONOMY (10) ===
            Car(
                name = "Toyota Yaris",
                pricePerDay = 38f,
                transmission = "Automatic",
                category = "Economy",
                hasAC = true,
                isActive = true,
                imageName = "car_yaris"
            ),
            Car(
                name = "Hyundai i20",
                pricePerDay = 35f,
                transmission = "Automatic",
                category = "Economy",
                hasAC = true,
                isActive = true,
                imageName = "car_hundai"
            ),
            Car(
                name = "Kia Rio",
                pricePerDay = 37f,
                transmission = "Automatic",
                category = "Economy",
                hasAC = true,
                isActive = true,
                imageName = "car_kia"
            ),
            Car(
                name = "Volkswagen Polo",
                pricePerDay = 40f,
                transmission = "Automatic",
                category = "Economy",
                hasAC = true,
                isActive = true,
                imageName = "car_volkswagen"
            ),
            Car(
                name = "Skoda Fabia",
                pricePerDay = 36f,
                transmission = "Automatic",
                category = "Economy",
                hasAC = true,
                isActive = true,
                imageName = "car_fabia"
            ),
            Car(
                name = "Renault Clio",
                pricePerDay = 34f,
                transmission = "Automatic",
                category = "Economy",
                hasAC = true,
                isActive = true,
                imageName = "car_clio"
            ),
            Car(
                name = "Ford Fiesta",
                pricePerDay = 33f,
                transmission = "Automatic",
                category = "Economy",
                hasAC = true,
                isActive = true,
                imageName = "car_fiesta"
            ),
            Car(
                name = "Honda Fit",
                pricePerDay = 32f,
                transmission = "Automatic",
                category = "Economy",
                hasAC = true,
                isActive = true,
                imageName = "car_honda_fit"
            ),
            Car(
                name = "Toyota Aygo",
                pricePerDay = 31f,
                transmission = "Automatic",
                category = "Economy",
                hasAC = true,
                isActive = true,
                imageName = "car_aygo"
            ),
            Car(
                name = "Hyundai Accent",
                pricePerDay = 39f,
                transmission = "Automatic",
                category = "Economy",
                hasAC = true,
                isActive = true,
                imageName = "car_accent"
            ),

            // === SEDAN (10) ===
            Car(
                name = "Toyota Camry",
                pricePerDay = 55f,
                transmission = "Automatic",
                category = "Sedan",
                hasAC = true,
                isActive = true,
                imageName = "car_camry"
            ),
            Car(
                name = "Honda Accord",
                pricePerDay = 54f,
                transmission = "Automatic",
                category = "Sedan",
                hasAC = true,
                isActive = true,
                imageName = "car_accord"
            ),
            Car(
                name = "Mazda 6",
                pricePerDay = 53f,
                transmission = "Automatic",
                category = "Sedan",
                hasAC = true,
                isActive = true,
                imageName = "car_mazda"
            ),
            Car(
                name = "Hyundai Elantra",
                pricePerDay = 48f,
                transmission = "Automatic",
                category = "Sedan",
                hasAC = true,
                isActive = true,
                imageName = "car_elantra"
            ),
            Car(
                name = "Skoda Octavia",
                pricePerDay = 50f,
                transmission = "Automatic",
                category = "Sedan",
                hasAC = true,
                isActive = true,
                imageName = "car_octavia"
            ),
            Car(
                name = "Volkswagen Passat",
                pricePerDay = 52f,
                transmission = "Automatic",
                category = "Sedan",
                hasAC = true,
                isActive = true,
                imageName = "car_passat"
            ),
            Car(
                name = "Kia Optima / K5",
                pricePerDay = 49f,
                transmission = "Automatic",
                category = "Sedan",
                hasAC = true,
                isActive = true,
                imageName = "car_optima"
            ),
            Car(
                name = "BMW 3 Series",
                pricePerDay = 65f,
                transmission = "Automatic",
                category = "Sedan",
                hasAC = true,
                isActive = true,
                imageName = "car_bmw"
            ),
            Car(
                name = "Mercedes-Benz C-Class",
                pricePerDay = 68f,
                transmission = "Automatic",
                category = "Sedan",
                hasAC = true,
                isActive = true,
                imageName = "car_c_class"
            ),
            Car(
                name = "Audi A4",
                pricePerDay = 60f,
                transmission = "Automatic",
                category = "Sedan",
                hasAC = true,
                isActive = true,
                imageName = "car_audi"
            ),

            // === CROSSOVER (10) ===
            Car(
                name = "Toyota RAV4",
                pricePerDay = 65f,
                transmission = "Automatic",
                category = "Crossover",
                hasAC = true,
                isActive = true,
                imageName = "car_rav"
            ),
            Car(
                name = "Hyundai Tucson",
                pricePerDay = 62f,
                transmission = "Automatic",
                category = "Crossover",
                hasAC = true,
                isActive = true,
                imageName = "car_tucson"
            ),
            Car(
                name = "Kia Sportage",
                pricePerDay = 61f,
                transmission = "Automatic",
                category = "Crossover",
                hasAC = true,
                isActive = true,
                imageName = "car_kia"
            ),
            Car(
                name = "Nissan Qashqai",
                pricePerDay = 60f,
                transmission = "Automatic",
                category = "Crossover",
                hasAC = true,
                isActive = true,
                imageName = "car_qashqai"
            ),
            Car(
                name = "Honda CR-V",
                pricePerDay = 68f,
                transmission = "Automatic",
                category = "Crossover",
                hasAC = true,
                isActive = true,
                imageName = "car_honda"
            ),
            Car(
                name = "Mazda CX-5",
                pricePerDay = 66f,
                transmission = "Automatic",
                category = "Crossover",
                hasAC = true,
                isActive = true,
                imageName = "car_cx"
            ),
            Car(
                name = "Volkswagen Tiguan",
                pricePerDay = 67f,
                transmission = "Automatic",
                category = "Crossover",
                hasAC = true,
                isActive = true,
                imageName = "car_tiguan"
            ),
            Car(
                name = "BMW X3",
                pricePerDay = 80f,
                transmission = "Automatic",
                category = "Crossover",
                hasAC = true,
                isActive = true,
                imageName = "car_bmw_x3"
            ),
            Car(
                name = "Mercedes-Benz GLC",
                pricePerDay = 82f,
                transmission = "Automatic",
                category = "Crossover",
                hasAC = true,
                isActive = true,
                imageName = "car_glc"
            ),
            Car(
                name = "Audi Q5",
                pricePerDay = 78f,
                transmission = "Automatic",
                category = "Crossover",
                hasAC = true,
                isActive = true,
                imageName = "car_q5"
            ),

            // === PREMIUM (10) ===
            Car(
                name = "Mercedes-Benz E-Class",
                pricePerDay = 90f,
                transmission = "Automatic",
                category = "Premium",
                hasAC = true,
                isActive = true,
                imageName = "car_e_class"
            ),
            Car(
                name = "BMW 5 Series",
                pricePerDay = 88f,
                transmission = "Automatic",
                category = "Premium",
                hasAC = true,
                isActive = true,
                imageName = "car_bmw5"
            ),
            Car(
                name = "Audi A6",
                pricePerDay = 85f,
                transmission = "Automatic",
                category = "Premium",
                hasAC = true,
                isActive = true,
                imageName = "car_a6"
            ),
            Car(
                name = "Lexus ES",
                pricePerDay = 87f,
                transmission = "Automatic",
                category = "Premium",
                hasAC = true,
                isActive = true,
                imageName = "car_lexus"
            ),
            Car(
                name = "Volvo S90",
                pricePerDay = 92f,
                transmission = "Automatic",
                category = "Premium",
                hasAC = true,
                isActive = true,
                imageName = "car_volvo"
            ),
            Car(
                name = "Mercedes-Benz S-Class",
                pricePerDay = 140f,
                transmission = "Automatic",
                category = "Premium",
                hasAC = true,
                isActive = true,
                imageName = "car_s_class"
            ),
            Car(
                name = "BMW 7 Series",
                pricePerDay = 135f,
                transmission = "Automatic",
                category = "Premium",
                hasAC = true,
                isActive = true,
                imageName = "car_bmw7"
            ),
            Car(
                name = "Audi A8",
                pricePerDay = 130f,
                transmission = "Automatic",
                category = "Premium",
                hasAC = true,
                isActive = true,
                imageName = "car_a8"
            ),
            Car(
                name = "Range Rover Vogue",
                pricePerDay = 150f,
                transmission = "Automatic",
                category = "Premium",
                hasAC = true,
                isActive = true,
                imageName = "car_range_rover"
            ),
            Car(
                name = "Porsche Panamera",
                pricePerDay = 120f,
                transmission = "Automatic",
                category = "Premium",
                hasAC = true,
                isActive = true,
                imageName = "car_panamera",
                isPopular = true,
                popularRank = 3
            ),

            // === SPORT (10) ===
            Car(
                name = "Toyota Supra",
                pricePerDay = 115f,
                transmission = "Automatic",
                category = "Sport",
                hasAC = true,
                isActive = true,
                imageName = "car_supra",
                isPopular = true,
                popularRank = 2
            ),
            Car(
                name = "Ford Mustang GT",
                pricePerDay = 110f,
                transmission = "Automatic",
                category = "Sport",
                hasAC = true,
                isActive = true,
                imageName = "car_mustang"
            ),
            Car(
                name = "Chevrolet Camaro SS",
                pricePerDay = 115f,
                transmission = "Automatic",
                category = "Sport",
                hasAC = true,
                isActive = true,
                imageName = "car_camaro"
            ),
            Car(
                name = "Nissan GT-R",
                pricePerDay = 180f,
                transmission = "Automatic",
                category = "Sport",
                hasAC = true,
                isActive = true,
                imageName = "car_gt_r"
            ),
            Car(
                name = "BMW M4",
                pricePerDay = 160f,
                transmission = "Automatic",
                category = "Sport",
                hasAC = true,
                isActive = true,
                imageName = "car_bmw_m4"
            ),
            Car(
                name = "Audi RS5",
                pricePerDay = 150f,
                transmission = "Automatic",
                category = "Sport",
                hasAC = true,
                isActive = true,
                imageName = "car_rs5"
            ),
            Car(
                name = "Porsche 911 Carrera",
                pricePerDay = 180f,
                transmission = "Automatic",
                category = "Sport",
                hasAC = true,
                isActive = true,
                imageName = "car_carrera"
            ),
            Car(
                name = "Dodge Challenger SRT Hellcat",
                pricePerDay = 170f,
                transmission = "Automatic",
                category = "Sport",
                hasAC = true,
                isActive = true,
                imageName = "car_dodge"
            ),
            Car(
                name = "Lexus RC F",
                pricePerDay = 145f,
                transmission = "Automatic",
                category = "Sport",
                hasAC = true,
                isActive = true,
                imageName = "car_lexus_rcf"
            ),
            Car(
                name = "Jaguar F-Type",
                pricePerDay = 150f,
                transmission = "Automatic",
                category = "Sport",
                hasAC = true,
                isActive = true,
                imageName = "car_jaguar",
                isPopular = true,
                popularRank = 1
            )
        )

        carDao.insertAll(cars)

        // На всякий случай — но по сути уже не обязательно,
        // потому что isPopular/popularRank заданы выше.
        carDao.markPopularByName("Jaguar F-Type", 1)
        carDao.markPopularByName("Toyota Supra", 2)
        carDao.markPopularByName("Porsche Panamera", 3)
    }

    // -------------------------------------------------------------------------
    // 🟦  PART 2: Пользователь
    // -------------------------------------------------------------------------
    private suspend fun seedUser() {
        val prefs = getSharedPreferences("auth", MODE_PRIVATE)
        var uid = prefs.getLong("user_id", -1L)

        if (uid > 0) return

        val uDao = db.userDao()
        val existing = uDao.getAny()
        val user = existing ?: User(
            name = "User",
            email = "user@local",
            passwordHash = "demo"
        )

        uid = existing?.id ?: uDao.insert(user)

        prefs.edit()
            .putLong("user_id", uid)
            .putString("user_name", user.name)
            .putString("user_email", user.email)
            .apply()
    }

    // -------------------------------------------------------------------------
    // 🟦  PART 3: Тестовые бронирования
    // -------------------------------------------------------------------------
    private suspend fun seedDemoBookings() {
        val carDao = db.carDao()
        val bDao = db.bookingDao()

        if (bDao.getHistory().isNotEmpty()) return

        val jag = carDao.getByName("Jaguar F-Type")
        val supra = carDao.getByName("Toyota Supra")

        if (jag != null) {
            bDao.insert(
                Booking(
                    carId = jag.id,
                    startUtc = utc(2025, 11, 11),
                    endUtc = utc(2025, 11, 13)
                )
            )
        }

        if (supra != null) {
            bDao.insert(
                Booking(
                    carId = supra.id,
                    startUtc = utc(2025, 11, 15),
                    endUtc = utc(2025, 11, 20)
                )
            )
        }
    }

    // Утилита
    private fun utc(year: Int, month: Int, day: Int): Long {
        val cal = Calendar.getInstance()
        cal.set(year, month - 1, day, 0, 0, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }
}
