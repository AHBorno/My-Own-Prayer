package com.example.data.model

object PresetCities {
  val ALL_CITIES: List<CityLocation> = listOf(
    // Saudi Arabia & Holy Sites
    CityLocation("Makkah", "Saudi Arabia", 21.3891, 39.8579, "Asia/Riyadh"),
    CityLocation("Madinah", "Saudi Arabia", 24.5247, 39.5692, "Asia/Riyadh"),
    CityLocation("Riyadh", "Saudi Arabia", 24.7136, 46.6753, "Asia/Riyadh"),
    CityLocation("Jeddah", "Saudi Arabia", 21.4858, 39.1925, "Asia/Riyadh"),
    CityLocation("Dammam", "Saudi Arabia", 26.4207, 50.0888, "Asia/Riyadh"),
    CityLocation("Taif", "Saudi Arabia", 21.2854, 40.4222, "Asia/Riyadh"),
    CityLocation("Tabuk", "Saudi Arabia", 28.3835, 36.5662, "Asia/Riyadh"),
    CityLocation("Buraydah", "Saudi Arabia", 26.3260, 43.9750, "Asia/Riyadh"),
    CityLocation("Abha", "Saudi Arabia", 18.2164, 42.5053, "Asia/Riyadh"),
    CityLocation("Al Khobar", "Saudi Arabia", 26.2818, 50.2083, "Asia/Riyadh"),
    CityLocation("Khamis Mushait", "Saudi Arabia", 18.3000, 42.7333, "Asia/Riyadh"),
    CityLocation("Yanbu", "Saudi Arabia", 24.0891, 38.0637, "Asia/Riyadh"),
    CityLocation("Najran", "Saudi Arabia", 17.4924, 44.1277, "Asia/Riyadh"),
    CityLocation("Jazan", "Saudi Arabia", 16.8894, 42.5511, "Asia/Riyadh"),
    CityLocation("Hail", "Saudi Arabia", 27.5219, 41.6907, "Asia/Riyadh"),
    CityLocation("Al-Ula", "Saudi Arabia", 26.6158, 37.9256, "Asia/Riyadh"),

    // Gulf & Arabian Peninsula
    CityLocation("Dubai", "United Arab Emirates", 25.2048, 55.2708, "Asia/Dubai"),
    CityLocation("Abu Dhabi", "United Arab Emirates", 24.4539, 54.3773, "Asia/Dubai"),
    CityLocation("Sharjah", "United Arab Emirates", 25.3463, 55.4209, "Asia/Dubai"),
    CityLocation("Ajman", "United Arab Emirates", 25.4052, 55.5136, "Asia/Dubai"),
    CityLocation("Ras Al Khaimah", "United Arab Emirates", 25.6741, 55.9804, "Asia/Dubai"),
    CityLocation("Al Ain", "United Arab Emirates", 24.2075, 55.7447, "Asia/Dubai"),
    CityLocation("Fujairah", "United Arab Emirates", 25.1288, 56.3265, "Asia/Dubai"),
    CityLocation("Doha", "Qatar", 25.2854, 51.5310, "Asia/Qatar"),
    CityLocation("Al Rayyan", "Qatar", 25.2919, 51.4244, "Asia/Qatar"),
    CityLocation("Al Wakrah", "Qatar", 25.1768, 51.6048, "Asia/Qatar"),
    CityLocation("Kuwait City", "Kuwait", 29.3759, 47.9774, "Asia/Kuwait"),
    CityLocation("Hawalli", "Kuwait", 29.3328, 48.0289, "Asia/Kuwait"),
    CityLocation("Salmiya", "Kuwait", 29.3344, 48.0772, "Asia/Kuwait"),
    CityLocation("Manama", "Bahrain", 26.2285, 50.5860, "Asia/Bahrain"),
    CityLocation("Riffa", "Bahrain", 26.1300, 50.5550, "Asia/Bahrain"),
    CityLocation("Muharraq", "Bahrain", 26.2572, 50.6119, "Asia/Bahrain"),
    CityLocation("Muscat", "Oman", 23.5859, 58.4059, "Asia/Muscat"),
    CityLocation("Salalah", "Oman", 17.0151, 54.0924, "Asia/Muscat"),
    CityLocation("Sohar", "Oman", 24.3644, 56.7468, "Asia/Muscat"),
    CityLocation("Nizwa", "Oman", 22.9333, 57.5333, "Asia/Muscat"),
    CityLocation("Sana'a", "Yemen", 15.3694, 44.1910, "Asia/Aden"),
    CityLocation("Aden", "Yemen", 12.7855, 45.0187, "Asia/Aden"),
    CityLocation("Taiz", "Yemen", 13.5795, 44.0209, "Asia/Aden"),
    CityLocation("Al Hudaydah", "Yemen", 14.7978, 42.9545, "Asia/Aden"),

    // Levant & Iraq
    CityLocation("Jerusalem", "Palestine", 31.7683, 35.2137, "Asia/Jerusalem"),
    CityLocation("Gaza", "Palestine", 31.5017, 34.4668, "Asia/Gaza"),
    CityLocation("Ramallah", "Palestine", 31.9038, 35.2034, "Asia/Hebron"),
    CityLocation("Hebron", "Palestine", 31.5326, 35.0998, "Asia/Hebron"),
    CityLocation("Nablus", "Palestine", 32.2211, 35.2544, "Asia/Hebron"),
    CityLocation("Jenin", "Palestine", 32.4633, 35.2956, "Asia/Hebron"),
    CityLocation("Amman", "Jordan", 31.9454, 35.9284, "Asia/Amman"),
    CityLocation("Zarqa", "Jordan", 32.0608, 36.0942, "Asia/Amman"),
    CityLocation("Irbid", "Jordan", 32.5568, 35.8469, "Asia/Amman"),
    CityLocation("Aqaba", "Jordan", 29.5321, 35.0063, "Asia/Amman"),
    CityLocation("Beirut", "Lebanon", 33.8938, 35.5018, "Asia/Beirut"),
    CityLocation("Tripoli", "Lebanon", 34.4367, 35.8497, "Asia/Beirut"),
    CityLocation("Sidon", "Lebanon", 33.5631, 35.3689, "Asia/Beirut"),
    CityLocation("Damascus", "Syria", 33.5138, 36.2765, "Asia/Damascus"),
    CityLocation("Aleppo", "Syria", 36.2021, 37.1343, "Asia/Damascus"),
    CityLocation("Homs", "Syria", 34.7324, 36.7137, "Asia/Damascus"),
    CityLocation("Latakia", "Syria", 35.5317, 35.7901, "Asia/Damascus"),
    CityLocation("Hama", "Syria", 35.1318, 36.7578, "Asia/Damascus"),
    CityLocation("Baghdad", "Iraq", 33.3152, 44.3661, "Asia/Baghdad"),
    CityLocation("Basra", "Iraq", 30.5081, 47.7835, "Asia/Baghdad"),
    CityLocation("Erbil", "Iraq", 36.1901, 44.0091, "Asia/Baghdad"),
    CityLocation("Mosul", "Iraq", 36.3400, 43.1300, "Asia/Baghdad"),
    CityLocation("Najaf", "Iraq", 32.0000, 44.3300, "Asia/Baghdad"),
    CityLocation("Karbala", "Iraq", 32.6160, 44.0249, "Asia/Baghdad"),
    CityLocation("Sulaymaniyah", "Iraq", 35.5558, 45.4351, "Asia/Baghdad"),
    CityLocation("Kirkuk", "Iraq", 35.4681, 44.3922, "Asia/Baghdad"),

    // Turkey
    CityLocation("Istanbul", "Turkey", 41.0082, 28.9784, "Europe/Istanbul"),
    CityLocation("Ankara", "Turkey", 39.9334, 32.8597, "Europe/Istanbul"),
    CityLocation("Izmir", "Turkey", 38.4237, 27.1428, "Europe/Istanbul"),
    CityLocation("Bursa", "Turkey", 40.1885, 29.0610, "Europe/Istanbul"),
    CityLocation("Antalya", "Turkey", 36.8969, 30.7133, "Europe/Istanbul"),
    CityLocation("Adana", "Turkey", 37.0000, 35.3213, "Europe/Istanbul"),
    CityLocation("Konya", "Turkey", 37.8667, 32.4833, "Europe/Istanbul"),
    CityLocation("Gaziantep", "Turkey", 37.0662, 37.3833, "Europe/Istanbul"),
    CityLocation("Sanliurfa", "Turkey", 37.1674, 38.7955, "Europe/Istanbul"),
    CityLocation("Trabzon", "Turkey", 41.0027, 39.7168, "Europe/Istanbul"),
    CityLocation("Diyarbakir", "Turkey", 37.9144, 40.2306, "Europe/Istanbul"),
    CityLocation("Kayseri", "Turkey", 38.7312, 35.4787, "Europe/Istanbul"),
    CityLocation("Samsun", "Turkey", 41.2867, 36.3300, "Europe/Istanbul"),
    CityLocation("Eskisehir", "Turkey", 39.7767, 30.5206, "Europe/Istanbul"),
    CityLocation("Mersin", "Turkey", 36.8121, 34.6415, "Europe/Istanbul"),

    // Egypt & North Africa
    CityLocation("Cairo", "Egypt", 30.0444, 31.2357, "Africa/Cairo"),
    CityLocation("Alexandria", "Egypt", 31.2001, 29.9187, "Africa/Cairo"),
    CityLocation("Giza", "Egypt", 30.0131, 31.2089, "Africa/Cairo"),
    CityLocation("Port Said", "Egypt", 31.2653, 32.3019, "Africa/Cairo"),
    CityLocation("Suez", "Egypt", 29.9668, 32.5498, "Africa/Cairo"),
    CityLocation("Luxor", "Egypt", 25.6872, 32.6396, "Africa/Cairo"),
    CityLocation("Aswan", "Egypt", 24.0889, 32.8998, "Africa/Cairo"),
    CityLocation("Mansoura", "Egypt", 31.0409, 31.3785, "Africa/Cairo"),
    CityLocation("Tanta", "Egypt", 30.7865, 31.0004, "Africa/Cairo"),
    CityLocation("Asyut", "Egypt", 27.1801, 31.1837, "Africa/Cairo"),
    CityLocation("Tripoli", "Libya", 32.8872, 13.1913, "Africa/Tripoli"),
    CityLocation("Benghazi", "Libya", 32.1167, 20.0667, "Africa/Tripoli"),
    CityLocation("Misrata", "Libya", 32.3754, 15.0925, "Africa/Tripoli"),
    CityLocation("Tunis", "Tunisia", 36.8065, 10.1815, "Africa/Tunis"),
    CityLocation("Sfax", "Tunisia", 34.7406, 10.7603, "Africa/Tunis"),
    CityLocation("Sousse", "Tunisia", 35.8256, 10.6369, "Africa/Tunis"),
    CityLocation("Kairouan", "Tunisia", 35.6781, 10.0963, "Africa/Tunis"),
    CityLocation("Bizerte", "Tunisia", 37.2744, 9.8739, "Africa/Tunis"),
    CityLocation("Algiers", "Algeria", 36.7538, 3.0588, "Africa/Algiers"),
    CityLocation("Oran", "Algeria", 35.6987, -0.6349, "Africa/Algiers"),
    CityLocation("Constantine", "Algeria", 36.3650, 6.6147, "Africa/Algiers"),
    CityLocation("Annaba", "Algeria", 36.9000, 7.7667, "Africa/Algiers"),
    CityLocation("Blida", "Algeria", 36.4700, 2.8300, "Africa/Algiers"),
    CityLocation("Batna", "Algeria", 35.5559, 6.1741, "Africa/Algiers"),
    CityLocation("Setif", "Algeria", 36.1900, 5.4100, "Africa/Algiers"),
    CityLocation("Casablanca", "Morocco", 33.5731, -7.5898, "Africa/Casablanca"),
    CityLocation("Rabat", "Morocco", 34.0209, -6.8416, "Africa/Casablanca"),
    CityLocation("Fes", "Morocco", 34.0181, -5.0078, "Africa/Casablanca"),
    CityLocation("Marrakech", "Morocco", 31.6295, -7.9811, "Africa/Casablanca"),
    CityLocation("Tangier", "Morocco", 35.7595, -5.8340, "Africa/Casablanca"),
    CityLocation("Agadir", "Morocco", 30.4278, -9.5981, "Africa/Casablanca"),
    CityLocation("Meknes", "Morocco", 33.8935, -5.5473, "Africa/Casablanca"),
    CityLocation("Oujda", "Morocco", 34.6814, -1.9086, "Africa/Casablanca"),
    CityLocation("Tetouan", "Morocco", 35.5785, -5.3684, "Africa/Casablanca"),
    CityLocation("Khartoum", "Sudan", 15.5007, 32.5599, "Africa/Khartoum"),
    CityLocation("Omdurman", "Sudan", 15.6500, 32.4833, "Africa/Khartoum"),
    CityLocation("Port Sudan", "Sudan", 19.6175, 37.2164, "Africa/Khartoum"),
    CityLocation("Nouakchott", "Mauritania", 18.0735, -15.9582, "Africa/Nouakchott"),
    CityLocation("Nouadhibou", "Mauritania", 20.9422, -17.0347, "Africa/Nouakchott"),

    // Bangladesh
    CityLocation("Dhaka", "Bangladesh", 23.8103, 90.4125, "Asia/Dhaka"),
    CityLocation("Chittagong", "Bangladesh", 22.3569, 91.7832, "Asia/Dhaka"),
    CityLocation("Sylhet", "Bangladesh", 24.8949, 91.8687, "Asia/Dhaka"),
    CityLocation("Rajshahi", "Bangladesh", 24.3636, 88.6241, "Asia/Dhaka"),
    CityLocation("Khulna", "Bangladesh", 22.8456, 89.5403, "Asia/Dhaka"),
    CityLocation("Barisal", "Bangladesh", 22.7010, 90.3535, "Asia/Dhaka"),
    CityLocation("Rangpur", "Bangladesh", 25.7439, 89.2752, "Asia/Dhaka"),
    CityLocation("Mymensingh", "Bangladesh", 24.7471, 90.4203, "Asia/Dhaka"),
    CityLocation("Comilla", "Bangladesh", 23.4682, 91.1788, "Asia/Dhaka"),
    CityLocation("Gazipur", "Bangladesh", 23.9999, 90.4203, "Asia/Dhaka"),
    CityLocation("Narayanganj", "Bangladesh", 23.6238, 90.5000, "Asia/Dhaka"),
    CityLocation("Bogra", "Bangladesh", 24.8465, 89.3777, "Asia/Dhaka"),
    CityLocation("Cox's Bazar", "Bangladesh", 21.4272, 92.0058, "Asia/Dhaka"),
    CityLocation("Jessore", "Bangladesh", 23.1667, 89.2167, "Asia/Dhaka"),
    CityLocation("Dinajpur", "Bangladesh", 25.6279, 88.6332, "Asia/Dhaka"),
    CityLocation("Tangail", "Bangladesh", 24.2513, 89.9167, "Asia/Dhaka"),
    CityLocation("Kushtia", "Bangladesh", 23.9013, 89.1205, "Asia/Dhaka"),
    CityLocation("Faridpur", "Bangladesh", 23.6071, 89.8429, "Asia/Dhaka"),
    CityLocation("Feni", "Bangladesh", 23.0159, 91.3976, "Asia/Dhaka"),
    CityLocation("Brahmanbaria", "Bangladesh", 23.9608, 91.1115, "Asia/Dhaka"),

    // Pakistan
    CityLocation("Karachi", "Pakistan", 24.8607, 67.0011, "Asia/Karachi"),
    CityLocation("Lahore", "Pakistan", 31.5204, 74.3587, "Asia/Karachi"),
    CityLocation("Islamabad", "Pakistan", 33.6844, 73.0479, "Asia/Karachi"),
    CityLocation("Rawalpindi", "Pakistan", 33.5651, 73.0169, "Asia/Karachi"),
    CityLocation("Faisalabad", "Pakistan", 31.4504, 73.1350, "Asia/Karachi"),
    CityLocation("Multan", "Pakistan", 30.1575, 71.5249, "Asia/Karachi"),
    CityLocation("Peshawar", "Pakistan", 34.0151, 71.5249, "Asia/Karachi"),
    CityLocation("Quetta", "Pakistan", 30.1798, 66.9750, "Asia/Karachi"),
    CityLocation("Gujranwala", "Pakistan", 32.1877, 74.1945, "Asia/Karachi"),
    CityLocation("Sialkot", "Pakistan", 32.4945, 74.5229, "Asia/Karachi"),
    CityLocation("Hyderabad", "Pakistan", 25.3960, 68.3578, "Asia/Karachi"),
    CityLocation("Abbottabad", "Pakistan", 34.1688, 73.2215, "Asia/Karachi"),
    CityLocation("Bahawalpur", "Pakistan", 29.3544, 71.6911, "Asia/Karachi"),
    CityLocation("Sargodha", "Pakistan", 32.0836, 72.6711, "Asia/Karachi"),
    CityLocation("Sukkur", "Pakistan", 27.7052, 68.8574, "Asia/Karachi"),
    CityLocation("Larkana", "Pakistan", 27.5590, 68.2120, "Asia/Karachi"),
    CityLocation("Sheikhupura", "Pakistan", 31.7131, 73.9783, "Asia/Karachi"),
    CityLocation("Jhang", "Pakistan", 31.2681, 72.3181, "Asia/Karachi"),
    CityLocation("Muzaffarabad", "Pakistan", 34.3700, 73.4711, "Asia/Karachi"),

    // India
    CityLocation("New Delhi", "India", 28.6139, 77.2090, "Asia/Kolkata"),
    CityLocation("Mumbai", "India", 19.0760, 72.8777, "Asia/Kolkata"),
    CityLocation("Kolkata", "India", 22.5726, 88.3639, "Asia/Kolkata"),
    CityLocation("Bengaluru", "India", 12.9716, 77.5946, "Asia/Kolkata"),
    CityLocation("Hyderabad", "India", 17.3850, 78.4867, "Asia/Kolkata"),
    CityLocation("Chennai", "India", 13.0827, 80.2707, "Asia/Kolkata"),
    CityLocation("Ahmedabad", "India", 23.0225, 72.5714, "Asia/Kolkata"),
    CityLocation("Pune", "India", 18.5204, 73.8567, "Asia/Kolkata"),
    CityLocation("Surat", "India", 21.1702, 72.8311, "Asia/Kolkata"),
    CityLocation("Jaipur", "India", 26.9124, 75.7873, "Asia/Kolkata"),
    CityLocation("Lucknow", "India", 26.8467, 80.9462, "Asia/Kolkata"),
    CityLocation("Kanpur", "India", 26.4499, 80.3319, "Asia/Kolkata"),
    CityLocation("Srinagar", "India", 34.0837, 74.7973, "Asia/Kolkata"),
    CityLocation("Patna", "India", 25.5941, 85.1376, "Asia/Kolkata"),
    CityLocation("Bhopal", "India", 23.2599, 77.4126, "Asia/Kolkata"),
    CityLocation("Agra", "India", 27.1767, 78.0081, "Asia/Kolkata"),
    CityLocation("Varanasi", "India", 25.3176, 82.9739, "Asia/Kolkata"),
    CityLocation("Kozhikode", "India", 11.2588, 75.7804, "Asia/Kolkata"),
    CityLocation("Kochi", "India", 9.9312, 76.2673, "Asia/Kolkata"),
    CityLocation("Chandigarh", "India", 30.7333, 76.7794, "Asia/Kolkata"),
    CityLocation("Guwahati", "India", 26.1445, 91.7362, "Asia/Kolkata"),
    CityLocation("Aligarh", "India", 27.8974, 78.0880, "Asia/Kolkata"),
    CityLocation("Meerut", "India", 28.9845, 77.7064, "Asia/Kolkata"),
    CityLocation("Aurangabad", "India", 19.8762, 75.3433, "Asia/Kolkata"),

    // Central & South Asia Neighbors
    CityLocation("Kabul", "Afghanistan", 34.5553, 69.2075, "Asia/Kabul"),
    CityLocation("Kandahar", "Afghanistan", 31.6289, 65.7372, "Asia/Kabul"),
    CityLocation("Herat", "Afghanistan", 34.3529, 62.2040, "Asia/Kabul"),
    CityLocation("Mazar-i-Sharif", "Afghanistan", 36.7061, 67.1122, "Asia/Kabul"),
    CityLocation("Colombo", "Sri Lanka", 6.9271, 79.8612, "Asia/Colombo"),
    CityLocation("Kandy", "Sri Lanka", 7.2906, 80.6337, "Asia/Colombo"),
    CityLocation("Male", "Maldives", 4.1755, 73.5093, "Indian/Maldives"),
    CityLocation("Kathmandu", "Nepal", 27.7172, 85.3240, "Asia/Kathmandu"),
    CityLocation("Thimphu", "Bhutan", 27.4728, 89.6393, "Asia/Thimphu"),
    CityLocation("Tashkent", "Uzbekistan", 41.2995, 69.2401, "Asia/Tashkent"),
    CityLocation("Samarkand", "Uzbekistan", 39.6270, 66.9750, "Asia/Tashkent"),
    CityLocation("Bukhara", "Uzbekistan", 39.7681, 64.4556, "Asia/Tashkent"),
    CityLocation("Almaty", "Kazakhstan", 43.2220, 76.8512, "Asia/Almaty"),
    CityLocation("Astana", "Kazakhstan", 51.1694, 71.4491, "Asia/Almaty"),
    CityLocation("Shymkent", "Kazakhstan", 42.3417, 69.5901, "Asia/Almaty"),
    CityLocation("Bishkek", "Kyrgyzstan", 42.8746, 74.5698, "Asia/Bishkek"),
    CityLocation("Osh", "Kyrgyzstan", 40.5140, 72.8161, "Asia/Bishkek"),
    CityLocation("Dushanbe", "Tajikistan", 38.5598, 68.7870, "Asia/Dushanbe"),
    CityLocation("Khujand", "Tajikistan", 40.2826, 69.6222, "Asia/Dushanbe"),
    CityLocation("Ashgabat", "Turkmenistan", 37.9601, 58.3261, "Asia/Ashgabat"),
    CityLocation("Baku", "Azerbaijan", 40.4093, 49.8671, "Asia/Baku"),
    CityLocation("Ganja", "Azerbaijan", 40.6828, 46.3606, "Asia/Baku"),
    CityLocation("Tbilisi", "Georgia", 41.7151, 44.8271, "Asia/Tbilisi"),
    CityLocation("Yerevan", "Armenia", 40.1792, 44.4991, "Asia/Yerevan"),
    CityLocation("Tehran", "Iran", 35.6892, 51.3890, "Asia/Tehran"),
    CityLocation("Mashhad", "Iran", 36.2605, 59.6168, "Asia/Tehran"),
    CityLocation("Isfahan", "Iran", 32.6546, 51.6680, "Asia/Tehran"),
    CityLocation("Shiraz", "Iran", 29.5918, 52.5837, "Asia/Tehran"),
    CityLocation("Tabriz", "Iran", 38.0800, 46.2919, "Asia/Tehran"),

    // Indonesia
    CityLocation("Jakarta", "Indonesia", -6.2088, 106.8456, "Asia/Jakarta"),
    CityLocation("Surabaya", "Indonesia", -7.2575, 112.7521, "Asia/Jakarta"),
    CityLocation("Bandung", "Indonesia", -6.9175, 107.6191, "Asia/Jakarta"),
    CityLocation("Medan", "Indonesia", 3.5952, 98.6722, "Asia/Jakarta"),
    CityLocation("Semarang", "Indonesia", -6.9667, 110.4167, "Asia/Jakarta"),
    CityLocation("Makassar", "Indonesia", -5.1477, 119.4327, "Asia/Makassar"),
    CityLocation("Palembang", "Indonesia", -2.9761, 104.7754, "Asia/Jakarta"),
    CityLocation("Yogyakarta", "Indonesia", -7.7956, 110.3695, "Asia/Jakarta"),
    CityLocation("Denpasar", "Indonesia", -8.6705, 115.2126, "Asia/Makassar"),
    CityLocation("Banda Aceh", "Indonesia", 5.5483, 95.3238, "Asia/Jakarta"),
    CityLocation("Padang", "Indonesia", -0.9471, 100.4172, "Asia/Jakarta"),
    CityLocation("Batam", "Indonesia", 1.1301, 104.0529, "Asia/Jakarta"),
    CityLocation("Malang", "Indonesia", -7.9666, 112.6326, "Asia/Jakarta"),
    CityLocation("Pekanbaru", "Indonesia", 0.5071, 101.4478, "Asia/Jakarta"),
    CityLocation("Samarinda", "Indonesia", -0.5022, 117.1537, "Asia/Makassar"),
    CityLocation("Balikpapan", "Indonesia", -1.2379, 116.8289, "Asia/Makassar"),
    CityLocation("Pontianak", "Indonesia", -0.0263, 109.3425, "Asia/Pontianak"),
    CityLocation("Banjarmasin", "Indonesia", -3.3167, 114.5900, "Asia/Makassar"),
    CityLocation("Manado", "Indonesia", 1.4748, 124.8428, "Asia/Makassar"),
    CityLocation("Mataram", "Indonesia", -8.5833, 116.1167, "Asia/Makassar"),
    CityLocation("Surakarta (Solo)", "Indonesia", -7.5666, 110.8166, "Asia/Jakarta"),
    CityLocation("Tasikmalaya", "Indonesia", -7.3274, 108.2207, "Asia/Jakarta"),

    // Malaysia, Singapore, Brunei
    CityLocation("Kuala Lumpur", "Malaysia", 3.1390, 101.6869, "Asia/Kuala_Lumpur"),
    CityLocation("George Town", "Malaysia", 5.4141, 100.3288, "Asia/Kuala_Lumpur"),
    CityLocation("Johor Bahru", "Malaysia", 1.4927, 103.7414, "Asia/Kuala_Lumpur"),
    CityLocation("Kota Kinabalu", "Malaysia", 5.9804, 116.0735, "Asia/Kuala_Lumpur"),
    CityLocation("Kuching", "Malaysia", 1.5533, 110.3592, "Asia/Kuala_Lumpur"),
    CityLocation("Ipoh", "Malaysia", 4.5975, 101.0901, "Asia/Kuala_Lumpur"),
    CityLocation("Shah Alam", "Malaysia", 3.0738, 101.5183, "Asia/Kuala_Lumpur"),
    CityLocation("Melaka", "Malaysia", 2.1896, 102.2501, "Asia/Kuala_Lumpur"),
    CityLocation("Alor Setar", "Malaysia", 6.1248, 100.3678, "Asia/Kuala_Lumpur"),
    CityLocation("Kota Bharu", "Malaysia", 6.1254, 102.2386, "Asia/Kuala_Lumpur"),
    CityLocation("Kuantan", "Malaysia", 3.8077, 103.3260, "Asia/Kuala_Lumpur"),
    CityLocation("Putrajaya", "Malaysia", 2.9264, 101.6964, "Asia/Kuala_Lumpur"),
    CityLocation("Seremban", "Malaysia", 2.7258, 101.9424, "Asia/Kuala_Lumpur"),
    CityLocation("Petaling Jaya", "Malaysia", 3.1073, 101.6067, "Asia/Kuala_Lumpur"),
    CityLocation("Singapore", "Singapore", 1.3521, 103.8198, "Asia/Singapore"),
    CityLocation("Bandar Seri Begawan", "Brunei", 4.9031, 114.9398, "Asia/Brunei"),

    // Rest of Southeast Asia
    CityLocation("Bangkok", "Thailand", 13.7563, 100.5018, "Asia/Bangkok"),
    CityLocation("Chiang Mai", "Thailand", 18.7883, 98.9853, "Asia/Bangkok"),
    CityLocation("Phuket", "Thailand", 7.8804, 98.3923, "Asia/Bangkok"),
    CityLocation("Hat Yai", "Thailand", 7.0084, 100.4767, "Asia/Bangkok"),
    CityLocation("Pattani", "Thailand", 6.8674, 101.2501, "Asia/Bangkok"),
    CityLocation("Yala", "Thailand", 6.5411, 101.2804, "Asia/Bangkok"),
    CityLocation("Narathiwat", "Thailand", 6.4255, 101.8253, "Asia/Bangkok"),
    CityLocation("Manila", "Philippines", 14.5995, 120.9842, "Asia/Manila"),
    CityLocation("Davao", "Philippines", 7.1907, 125.4578, "Asia/Manila"),
    CityLocation("Cebu City", "Philippines", 10.3157, 123.8854, "Asia/Manila"),
    CityLocation("Zamboanga City", "Philippines", 6.9214, 122.0790, "Asia/Manila"),
    CityLocation("Cotabato City", "Philippines", 7.2236, 124.2464, "Asia/Manila"),
    CityLocation("Marawi", "Philippines", 8.0037, 124.2852, "Asia/Manila"),
    CityLocation("Hanoi", "Vietnam", 21.0285, 105.8542, "Asia/Ho_Chi_Minh"),
    CityLocation("Ho Chi Minh City", "Vietnam", 10.8231, 106.6297, "Asia/Ho_Chi_Minh"),
    CityLocation("Yangon", "Myanmar", 16.8661, 96.1951, "Asia/Yangon"),
    CityLocation("Mandalay", "Myanmar", 21.9588, 96.0891, "Asia/Yangon"),
    CityLocation("Phnom Penh", "Cambodia", 11.5564, 104.9282, "Asia/Phnom_Penh"),
    CityLocation("Vientiane", "Laos", 17.9757, 102.6331, "Asia/Vientiane"),

    // East Asia
    CityLocation("Tokyo", "Japan", 35.6762, 139.6503, "Asia/Tokyo"),
    CityLocation("Osaka", "Japan", 34.6937, 135.5023, "Asia/Tokyo"),
    CityLocation("Kyoto", "Japan", 35.0116, 135.7681, "Asia/Tokyo"),
    CityLocation("Nagoya", "Japan", 35.1815, 136.9066, "Asia/Tokyo"),
    CityLocation("Fukuoka", "Japan", 33.5904, 130.4017, "Asia/Tokyo"),
    CityLocation("Sapporo", "Japan", 43.0618, 141.3545, "Asia/Tokyo"),
    CityLocation("Seoul", "South Korea", 37.5665, 126.9780, "Asia/Seoul"),
    CityLocation("Busan", "South Korea", 35.1796, 129.0756, "Asia/Seoul"),
    CityLocation("Incheon", "South Korea", 37.4563, 126.7052, "Asia/Seoul"),
    CityLocation("Beijing", "China", 39.9042, 116.4074, "Asia/Shanghai"),
    CityLocation("Shanghai", "China", 31.2304, 121.4737, "Asia/Shanghai"),
    CityLocation("Guangzhou", "China", 23.1291, 113.2644, "Asia/Shanghai"),
    CityLocation("Shenzhen", "China", 22.5431, 114.0579, "Asia/Shanghai"),
    CityLocation("Chengdu", "China", 30.5728, 104.0668, "Asia/Shanghai"),
    CityLocation("Xi'an", "China", 34.3416, 108.9398, "Asia/Shanghai"),
    CityLocation("Urumqi", "China", 43.8256, 87.6168, "Asia/Urumqi"),
    CityLocation("Kashgar", "China", 39.4677, 75.9898, "Asia/Urumqi"),
    CityLocation("Hong Kong", "Hong Kong", 22.3193, 114.1694, "Asia/Hong_Kong"),
    CityLocation("Taipei", "Taiwan", 25.0330, 121.5654, "Asia/Taipei"),

    // Sub-Saharan Africa
    CityLocation("Lagos", "Nigeria", 6.5244, 3.3792, "Africa/Lagos"),
    CityLocation("Kano", "Nigeria", 12.0022, 8.5920, "Africa/Lagos"),
    CityLocation("Abuja", "Nigeria", 9.0765, 7.3986, "Africa/Lagos"),
    CityLocation("Ibadan", "Nigeria", 7.3775, 3.9470, "Africa/Lagos"),
    CityLocation("Kaduna", "Nigeria", 10.5105, 7.4165, "Africa/Lagos"),
    CityLocation("Maiduguri", "Nigeria", 11.8333, 13.1500, "Africa/Lagos"),
    CityLocation("Port Harcourt", "Nigeria", 4.8156, 7.0498, "Africa/Lagos"),
    CityLocation("Zaria", "Nigeria", 11.0855, 7.7199, "Africa/Lagos"),
    CityLocation("Sokoto", "Nigeria", 13.0059, 5.2476, "Africa/Lagos"),
    CityLocation("Ilorin", "Nigeria", 8.4966, 4.5421, "Africa/Lagos"),
    CityLocation("Nairobi", "Kenya", -1.2921, 36.8219, "Africa/Nairobi"),
    CityLocation("Mombasa", "Kenya", -4.0435, 39.6682, "Africa/Nairobi"),
    CityLocation("Kisumu", "Kenya", -0.0917, 34.7680, "Africa/Nairobi"),
    CityLocation("Johannesburg", "South Africa", -26.2041, 28.0473, "Africa/Johannesburg"),
    CityLocation("Cape Town", "South Africa", -33.9249, 18.4241, "Africa/Johannesburg"),
    CityLocation("Durban", "South Africa", -29.8587, 31.0218, "Africa/Johannesburg"),
    CityLocation("Pretoria", "South Africa", -25.7479, 28.2293, "Africa/Johannesburg"),
    CityLocation("Addis Ababa", "Ethiopia", 9.0320, 38.7483, "Africa/Addis_Ababa"),
    CityLocation("Dire Dawa", "Ethiopia", 9.5931, 41.8661, "Africa/Addis_Ababa"),
    CityLocation("Harar", "Ethiopia", 9.3139, 42.1182, "Africa/Addis_Ababa"),
    CityLocation("Dar es Salaam", "Tanzania", -6.7924, 39.2083, "Africa/Dar_es_Salaam"),
    CityLocation("Zanzibar", "Tanzania", -6.1659, 39.2026, "Africa/Dar_es_Salaam"),
    CityLocation("Dodoma", "Tanzania", -6.1630, 35.7516, "Africa/Dar_es_Salaam"),
    CityLocation("Arusha", "Tanzania", -3.3869, 36.6830, "Africa/Dar_es_Salaam"),
    CityLocation("Mogadishu", "Somalia", 2.0469, 45.3182, "Africa/Mogadishu"),
    CityLocation("Hargeisa", "Somalia", 9.5600, 44.0650, "Africa/Mogadishu"),
    CityLocation("Kismayo", "Somalia", -0.3582, 42.5454, "Africa/Mogadishu"),
    CityLocation("Accra", "Ghana", 5.6037, -0.1870, "Africa/Accra"),
    CityLocation("Kumasi", "Ghana", 6.6885, -1.6244, "Africa/Accra"),
    CityLocation("Tamale", "Ghana", 9.4008, -0.8393, "Africa/Accra"),
    CityLocation("Dakar", "Senegal", 14.7167, -17.4677, "Africa/Dakar"),
    CityLocation("Touba", "Senegal", 14.8647, -15.8756, "Africa/Dakar"),
    CityLocation("Saint-Louis", "Senegal", 16.0326, -16.4818, "Africa/Dakar"),
    CityLocation("Kampala", "Uganda", 0.3476, 32.5825, "Africa/Kampala"),
    CityLocation("Kigali", "Rwanda", -1.9706, 30.1044, "Africa/Kigali"),
    CityLocation("Kinshasa", "DR Congo", -4.4419, 15.2663, "Africa/Kinshasa"),
    CityLocation("Luanda", "Angola", -8.8390, 13.2894, "Africa/Luanda"),
    CityLocation("Maputo", "Mozambique", -25.9692, 32.5732, "Africa/Maputo"),
    CityLocation("Lusaka", "Zambia", -15.3875, 28.3228, "Africa/Lusaka"),
    CityLocation("Harare", "Zimbabwe", -17.8252, 31.0335, "Africa/Harare"),
    CityLocation("Abidjan", "Ivory Coast", 5.3600, -4.0083, "Africa/Abidjan"),
    CityLocation("Bamako", "Mali", 12.6392, -8.0029, "Africa/Bamako"),
    CityLocation("Timbuktu", "Mali", 16.7666, -3.0026, "Africa/Bamako"),
    CityLocation("Niamey", "Niger", 13.5116, 2.1254, "Africa/Niamey"),
    CityLocation("Agadez", "Niger", 16.9739, 7.9911, "Africa/Niamey"),
    CityLocation("N'Djamena", "Chad", 12.1348, 15.0557, "Africa/Ndjamena"),
    CityLocation("Ouagadougou", "Burkina Faso", 12.3714, -1.5197, "Africa/Ouagadougou"),
    CityLocation("Conakry", "Guinea", 9.6412, -13.5784, "Africa/Conakry"),
    CityLocation("Freetown", "Sierra Leone", 8.4840, -13.2299, "Africa/Freetown"),
    CityLocation("Monrovia", "Liberia", 6.3005, -10.7969, "Africa/Monrovia"),
    CityLocation("Banjul", "Gambia", 13.4549, -16.5790, "Africa/Banjul"),
    CityLocation("Djibouti", "Djibouti", 11.8251, 42.5903, "Africa/Djibouti"),
    CityLocation("Moroni", "Comoros", -11.7172, 43.2473, "Indian/Comoro"),

    // United Kingdom & Western Europe
    CityLocation("London", "United Kingdom", 51.5074, -0.1278, "Europe/London"),
    CityLocation("Birmingham", "United Kingdom", 52.4862, -1.8904, "Europe/London"),
    CityLocation("Manchester", "United Kingdom", 53.4808, -2.2426, "Europe/London"),
    CityLocation("Glasgow", "United Kingdom", 55.8642, -4.2518, "Europe/London"),
    CityLocation("Leeds", "United Kingdom", 53.8008, -1.5491, "Europe/London"),
    CityLocation("Bradford", "United Kingdom", 53.7960, -1.7594, "Europe/London"),
    CityLocation("Edinburgh", "United Kingdom", 55.9533, -3.1883, "Europe/London"),
    CityLocation("Liverpool", "United Kingdom", 53.4084, -2.9916, "Europe/London"),
    CityLocation("Sheffield", "United Kingdom", 53.3811, -1.4701, "Europe/London"),
    CityLocation("Bristol", "United Kingdom", 51.4545, -2.5879, "Europe/London"),
    CityLocation("Cardiff", "United Kingdom", 51.4816, -3.1791, "Europe/London"),
    CityLocation("Belfast", "United Kingdom", 54.5973, -5.9301, "Europe/Belfast"),
    CityLocation("Dublin", "Ireland", 53.3498, -6.2603, "Europe/Dublin"),
    CityLocation("Paris", "France", 48.8566, 2.3522, "Europe/Paris"),
    CityLocation("Marseille", "France", 43.2965, 5.3698, "Europe/Paris"),
    CityLocation("Lyon", "France", 45.7640, 4.8357, "Europe/Paris"),
    CityLocation("Toulouse", "France", 43.6047, 1.4442, "Europe/Paris"),
    CityLocation("Nice", "France", 43.7102, 7.2620, "Europe/Paris"),
    CityLocation("Strasbourg", "France", 48.5734, 7.7521, "Europe/Paris"),
    CityLocation("Lille", "France", 50.6292, 3.0573, "Europe/Paris"),
    CityLocation("Bordeaux", "France", 44.8378, -0.5792, "Europe/Paris"),
    CityLocation("Berlin", "Germany", 52.5200, 13.4050, "Europe/Berlin"),
    CityLocation("Munich", "Germany", 48.1351, 11.5820, "Europe/Berlin"),
    CityLocation("Frankfurt", "Germany", 50.1109, 8.6821, "Europe/Berlin"),
    CityLocation("Hamburg", "Germany", 53.5511, 9.9937, "Europe/Berlin"),
    CityLocation("Cologne", "Germany", 50.9375, 6.9603, "Europe/Berlin"),
    CityLocation("Stuttgart", "Germany", 48.7758, 9.1829, "Europe/Berlin"),
    CityLocation("Dusseldorf", "Germany", 51.2277, 6.7735, "Europe/Berlin"),
    CityLocation("Dortmund", "Germany", 51.5136, 7.4653, "Europe/Berlin"),
    CityLocation("Amsterdam", "Netherlands", 52.3676, 4.9041, "Europe/Amsterdam"),
    CityLocation("Rotterdam", "Netherlands", 51.9244, 4.4777, "Europe/Amsterdam"),
    CityLocation("The Hague", "Netherlands", 52.0705, 4.3007, "Europe/Amsterdam"),
    CityLocation("Utrecht", "Netherlands", 52.0907, 5.1214, "Europe/Amsterdam"),
    CityLocation("Brussels", "Belgium", 50.8503, 4.3517, "Europe/Brussels"),
    CityLocation("Antwerp", "Belgium", 51.2194, 4.4025, "Europe/Brussels"),
    CityLocation("Luxembourg City", "Luxembourg", 49.6116, 6.1319, "Europe/Luxembourg"),
    CityLocation("Vienna", "Austria", 48.2082, 16.3738, "Europe/Vienna"),
    CityLocation("Zurich", "Switzerland", 47.3769, 8.5417, "Europe/Zurich"),
    CityLocation("Geneva", "Switzerland", 46.2044, 6.1432, "Europe/Zurich"),
    CityLocation("Bern", "Switzerland", 46.9480, 7.4474, "Europe/Zurich"),

    // Southern, Eastern Europe & Balkans
    CityLocation("Rome", "Italy", 41.9028, 12.4964, "Europe/Rome"),
    CityLocation("Milan", "Italy", 45.4642, 9.1900, "Europe/Rome"),
    CityLocation("Naples", "Italy", 40.8518, 14.2681, "Europe/Rome"),
    CityLocation("Turin", "Italy", 45.0703, 7.6869, "Europe/Rome"),
    CityLocation("Madrid", "Spain", 40.4168, -3.7038, "Europe/Madrid"),
    CityLocation("Barcelona", "Spain", 41.3851, 2.1734, "Europe/Madrid"),
    CityLocation("Valencia", "Spain", 39.4699, -0.3763, "Europe/Madrid"),
    CityLocation("Seville", "Spain", 37.3891, -5.9845, "Europe/Madrid"),
    CityLocation("Granada", "Spain", 37.1773, -3.5986, "Europe/Madrid"),
    CityLocation("Cordoba", "Spain", 37.8882, -4.7794, "Europe/Madrid"),
    CityLocation("Lisbon", "Portugal", 38.7223, -9.1393, "Europe/Lisbon"),
    CityLocation("Porto", "Portugal", 41.1579, -8.6291, "Europe/Lisbon"),
    CityLocation("Stockholm", "Sweden", 59.3293, 18.0686, "Europe/Stockholm"),
    CityLocation("Gothenburg", "Sweden", 57.7089, 11.9746, "Europe/Stockholm"),
    CityLocation("Malmo", "Sweden", 55.6050, 13.0038, "Europe/Stockholm"),
    CityLocation("Oslo", "Norway", 59.9139, 10.7522, "Europe/Oslo"),
    CityLocation("Copenhagen", "Denmark", 55.6761, 12.5683, "Europe/Copenhagen"),
    CityLocation("Helsinki", "Finland", 60.1699, 24.9384, "Europe/Helsinki"),
    CityLocation("Warsaw", "Poland", 52.2297, 21.0122, "Europe/Warsaw"),
    CityLocation("Krakow", "Poland", 50.0647, 19.9450, "Europe/Warsaw"),
    CityLocation("Prague", "Czech Republic", 50.0755, 14.4378, "Europe/Prague"),
    CityLocation("Budapest", "Hungary", 47.4979, 19.0402, "Europe/Budapest"),
    CityLocation("Athens", "Greece", 37.9838, 23.7275, "Europe/Athens"),
    CityLocation("Bucharest", "Romania", 44.4268, 26.1025, "Europe/Bucharest"),
    CityLocation("Sofia", "Bulgaria", 42.6977, 23.3219, "Europe/Sofia"),
    CityLocation("Belgrade", "Serbia", 44.7866, 20.4489, "Europe/Belgrade"),
    CityLocation("Sarajevo", "Bosnia & Herzegovina", 43.8563, 18.4131, "Europe/Sarajevo"),
    CityLocation("Mostar", "Bosnia & Herzegovina", 43.3438, 17.8078, "Europe/Sarajevo"),
    CityLocation("Tuzla", "Bosnia & Herzegovina", 44.5384, 18.6671, "Europe/Sarajevo"),
    CityLocation("Zenica", "Bosnia & Herzegovina", 44.2017, 17.9039, "Europe/Sarajevo"),
    CityLocation("Pristina", "Kosovo", 42.6629, 21.1655, "Europe/Belgrade"),
    CityLocation("Prizren", "Kosovo", 42.2139, 20.7397, "Europe/Belgrade"),
    CityLocation("Tirana", "Albania", 41.3275, 19.8187, "Europe/Tirane"),
    CityLocation("Durres", "Albania", 41.3230, 19.4414, "Europe/Tirane"),
    CityLocation("Skopje", "North Macedonia", 41.9981, 21.4254, "Europe/Skopje"),
    CityLocation("Tetovo", "North Macedonia", 42.0105, 20.9714, "Europe/Skopje"),
    CityLocation("Podgorica", "Montenegro", 42.4304, 19.2594, "Europe/Podgorica"),
    CityLocation("Moscow", "Russia", 55.7558, 37.6173, "Europe/Moscow"),
    CityLocation("Saint Petersburg", "Russia", 59.9343, 30.3351, "Europe/Moscow"),
    CityLocation("Kazan", "Russia", 55.8304, 49.0661, "Europe/Moscow"),
    CityLocation("Ufa", "Russia", 54.7388, 55.9721, "Asia/Yekaterinburg"),
    CityLocation("Makhachkala", "Russia", 42.9849, 47.5047, "Europe/Moscow"),
    CityLocation("Grozny", "Russia", 43.3169, 45.6985, "Europe/Moscow"),
    CityLocation("Kyiv", "Ukraine", 50.4501, 30.5234, "Europe/Kyiv"),
    CityLocation("Kharkiv", "Ukraine", 49.9935, 36.2304, "Europe/Kyiv"),
    CityLocation("Odesa", "Ukraine", 46.4825, 30.7233, "Europe/Kyiv"),
    CityLocation("Simferopol", "Ukraine", 44.9521, 34.1024, "Europe/Simferopol"),

    // United States
    CityLocation("New York", "United States", 40.7128, -74.0060, "America/New_York"),
    CityLocation("Los Angeles", "United States", 34.0522, -118.2437, "America/Los_Angeles"),
    CityLocation("Chicago", "United States", 41.8781, -87.6298, "America/Chicago"),
    CityLocation("Houston", "United States", 29.7604, -95.3698, "America/Chicago"),
    CityLocation("Phoenix", "United States", 33.4484, -112.0740, "America/Phoenix"),
    CityLocation("Philadelphia", "United States", 39.9526, -75.1652, "America/New_York"),
    CityLocation("San Antonio", "United States", 29.4241, -98.4936, "America/Chicago"),
    CityLocation("San Diego", "United States", 32.7157, -117.1611, "America/Los_Angeles"),
    CityLocation("Dallas", "United States", 32.7767, -96.7970, "America/Chicago"),
    CityLocation("San Jose", "United States", 37.3382, -121.8863, "America/Los_Angeles"),
    CityLocation("Austin", "United States", 30.2672, -97.7431, "America/Chicago"),
    CityLocation("Seattle", "United States", 47.6062, -122.3321, "America/Los_Angeles"),
    CityLocation("Denver", "United States", 39.7392, -104.9903, "America/Denver"),
    CityLocation("Boston", "United States", 42.3601, -71.0589, "America/New_York"),
    CityLocation("Washington D.C.", "United States", 38.9072, -77.0369, "America/New_York"),
    CityLocation("Atlanta", "United States", 33.7490, -84.3880, "America/New_York"),
    CityLocation("Miami", "United States", 25.7617, -80.1918, "America/New_York"),
    CityLocation("Detroit", "United States", 42.3314, -83.0458, "America/Detroit"),
    CityLocation("Dearborn", "United States", 42.3223, -83.1763, "America/Detroit"),
    CityLocation("Minneapolis", "United States", 44.9778, -93.2650, "America/Chicago"),
    CityLocation("San Francisco", "United States", 37.7749, -122.4194, "America/Los_Angeles"),
    CityLocation("Tampa", "United States", 27.9506, -82.4572, "America/New_York"),
    CityLocation("Baltimore", "United States", 39.2904, -76.6122, "America/New_York"),
    CityLocation("Charlotte", "United States", 35.2271, -80.8431, "America/New_York"),
    CityLocation("Orlando", "United States", 28.5383, -81.3792, "America/New_York"),
    CityLocation("Columbus", "United States", 39.9612, -82.9988, "America/New_York"),
    CityLocation("Indianapolis", "United States", 39.7684, -86.1581, "America/Indiana/Indianapolis"),
    CityLocation("Nashville", "United States", 36.1627, -86.7816, "America/Chicago"),
    CityLocation("Portland", "United States", 45.5152, -122.6784, "America/Los_Angeles"),
    CityLocation("Las Vegas", "United States", 36.1699, -115.1398, "America/Los_Angeles"),
    CityLocation("Paterson", "United States", 40.9168, -74.1718, "America/New_York"),
    CityLocation("Honolulu", "United States", 21.3069, -157.8583, "Pacific/Honolulu"),
    CityLocation("Anchorage", "United States", 61.2181, -149.9003, "America/Anchorage"),

    // Canada
    CityLocation("Toronto", "Canada", 43.6532, -79.3832, "America/Toronto"),
    CityLocation("Montreal", "Canada", 45.5017, -73.5673, "America/Toronto"),
    CityLocation("Vancouver", "Canada", 49.2827, -123.1207, "America/Vancouver"),
    CityLocation("Calgary", "Canada", 51.0447, -114.0719, "America/Edmonton"),
    CityLocation("Edmonton", "Canada", 53.5461, -113.4938, "America/Edmonton"),
    CityLocation("Ottawa", "Canada", 45.4215, -75.6972, "America/Toronto"),
    CityLocation("Winnipeg", "Canada", 49.8951, -97.1384, "America/Winnipeg"),
    CityLocation("Quebec City", "Canada", 46.8139, -71.2080, "America/Toronto"),
    CityLocation("Halifax", "Canada", 44.6488, -63.5752, "America/Halifax"),
    CityLocation("Mississauga", "Canada", 43.5890, -79.6441, "America/Toronto"),
    CityLocation("Brampton", "Canada", 43.7315, -79.7624, "America/Toronto"),

    // Latin America
    CityLocation("Mexico City", "Mexico", 19.4326, -99.1332, "America/Mexico_City"),
    CityLocation("Guadalajara", "Mexico", 20.6597, -103.3496, "America/Mexico_City"),
    CityLocation("Monterrey", "Mexico", 25.6866, -100.3161, "America/Monterrey"),
    CityLocation("Sao Paulo", "Brazil", -23.5505, -46.6333, "America/Sao_Paulo"),
    CityLocation("Rio de Janeiro", "Brazil", -22.9068, -43.1729, "America/Sao_Paulo"),
    CityLocation("Brasilia", "Brazil", -15.8267, -47.9218, "America/Sao_Paulo"),
    CityLocation("Buenos Aires", "Argentina", -34.6037, -58.3816, "America/Argentina/Buenos_Aires"),
    CityLocation("Cordoba", "Argentina", -31.4201, -64.1888, "America/Argentina/Cordoba"),
    CityLocation("Bogota", "Colombia", 4.7110, -74.0721, "America/Bogota"),
    CityLocation("Medellin", "Colombia", 6.2442, -75.5812, "America/Bogota"),
    CityLocation("Cali", "Colombia", 3.4516, -76.5320, "America/Bogota"),
    CityLocation("Lima", "Peru", -12.0464, -77.0428, "America/Lima"),
    CityLocation("Santiago", "Chile", -33.4489, -70.6693, "America/Santiago"),
    CityLocation("Caracas", "Venezuela", 10.4806, -66.9036, "America/Caracas"),
    CityLocation("Quito", "Ecuador", -0.1807, -78.4678, "America/Guayaquil"),
    CityLocation("Panama City", "Panama", 8.9824, -79.5199, "America/Panama"),
    CityLocation("San Jose", "Costa Rica", 9.9281, -84.0907, "America/Costa_Rica"),
    CityLocation("Guatemala City", "Guatemala", 14.6349, -90.5069, "America/Guatemala"),
    CityLocation("Montevideo", "Uruguay", -34.9011, -56.1645, "America/Montevideo"),
    CityLocation("Asuncion", "Paraguay", -25.2637, -57.5759, "America/Asuncion"),
    CityLocation("La Paz", "Bolivia", -16.5000, -68.1500, "America/La_Paz"),
    CityLocation("Georgetown", "Guyana", 6.8013, -58.1551, "America/Guyana"),
    CityLocation("Paramaribo", "Suriname", 5.8520, -55.2038, "America/Paramaribo"),

    // Oceania
    CityLocation("Sydney", "Australia", -33.8688, 151.2093, "Australia/Sydney"),
    CityLocation("Melbourne", "Australia", -37.8136, 144.9631, "Australia/Melbourne"),
    CityLocation("Brisbane", "Australia", -27.4698, 153.0251, "Australia/Brisbane"),
    CityLocation("Perth", "Australia", -31.9505, 115.8605, "Australia/Perth"),
    CityLocation("Adelaide", "Australia", -34.9285, 138.6007, "Australia/Adelaide"),
    CityLocation("Canberra", "Australia", -35.2809, 149.1300, "Australia/Sydney"),
    CityLocation("Hobart", "Australia", -42.8821, 147.3272, "Australia/Hobart"),
    CityLocation("Darwin", "Australia", -12.4634, 130.8456, "Australia/Darwin"),
    CityLocation("Auckland", "New Zealand", -36.8485, 174.7633, "Pacific/Auckland"),
    CityLocation("Wellington", "New Zealand", -41.2865, 174.7762, "Pacific/Auckland"),
    CityLocation("Christchurch", "New Zealand", -43.5321, 172.6362, "Pacific/Auckland"),
    CityLocation("Suva", "Fiji", -18.1248, 178.4501, "Pacific/Fiji"),
    CityLocation("Port Moresby", "Papua New Guinea", -9.4438, 147.1803, "Pacific/Port_Moresby")
  )

  private val COUNTRY_ALIASES = mapOf(
    "usa" to "united states",
    "us" to "united states",
    "united states of america" to "united states",
    "uk" to "united kingdom",
    "great britain" to "united kingdom",
    "england" to "united kingdom",
    "scotland" to "united kingdom",
    "wales" to "united kingdom",
    "uae" to "united arab emirates",
    "turkiye" to "turkey",
    "republic of turkey" to "turkey",
    "kingdom of saudi arabia" to "saudi arabia",
    "ksa" to "saudi arabia",
    "peoples republic of bangladesh" to "bangladesh",
    "islamic republic of pakistan" to "pakistan",
    "state of palestine" to "palestine",
    "palestinian territories" to "palestine",
    "russian federation" to "russia",
    "bosnia and herzegovina" to "bosnia herzegovina",
    "cote d ivoire" to "ivory coast",
    "democratic republic of the congo" to "dr congo",
    "republic of korea" to "south korea"
  )

  private val CITY_ALIASES = mapOf(
    "dacca" to "dhaka",
    "dhaka city" to "dhaka",
    "chattogram" to "chittagong",
    "cumilla" to "comilla",
    "barishal" to "barisal",
    "bogura" to "bogra",
    "jashore" to "jessore",
    "mecca" to "makkah",
    "makkah al mukarramah" to "makkah",
    "medina" to "madinah",
    "al madinah" to "madinah",
    "madinah al munawwarah" to "madinah",
    "calcutta" to "kolkata",
    "bombay" to "mumbai",
    "bangalore" to "bengaluru",
    "madras" to "chennai",
    "delhi" to "new delhi",
    "sanaa" to "sana'a",
    "washington" to "washington d c",
    "washington dc" to "washington d c",
    "washington d c" to "washington d c",
    "st petersburg" to "saint petersburg",
    "kiev" to "kyiv",
    "khartoum north" to "khartoum",
    "greater london" to "london",
    "city of london" to "london",
    "new york city" to "new york",
    "nyc" to "new york",
    "manhattan" to "new york",
    "brooklyn" to "new york",
    "queens" to "new york",
    "bronx" to "new york",
    "staten island" to "new york",
    "solo" to "surakarta solo"
  )

  private val ADMINISTRATIVE_SUFFIXES = listOf(
    "metropolitan region", "metropolitan area", "metropolitan", "municipality",
    "governorate", "autonomous region", "special region", "federal territory",
    "district", "division", "province", "prefecture", "canton", "county",
    "parish", "borough", "region", "state", "oblast", "wilayah", "zila",
    "zilla", "upazila", "thana", "city", "metro", "area", "greater"
  )

  private fun stripDiacritics(input: String): String {
    val normalized = java.text.Normalizer.normalize(input, java.text.Normalizer.Form.NFD)
    return normalized.replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
  }

  private fun normalizeToken(raw: String): String {
    return stripDiacritics(raw)
      .lowercase(java.util.Locale.US)
      .replace("&", " and ")
      .replace(Regex("[^a-z0-9]+"), " ")
      .trim()
  }

  private fun normalizeCountry(raw: String): String {
    val token = normalizeToken(raw)
    return COUNTRY_ALIASES[token] ?: token
  }

  private fun normalizeCityToken(raw: String, stripAdmin: Boolean = false): String {
    var token = normalizeToken(raw)
    if (stripAdmin) {
      for (suffix in ADMINISTRATIVE_SUFFIXES) {
        if (token.startsWith("$suffix ")) {
          token = token.removePrefix("$suffix ").trim()
        }
        if (token.endsWith(" $suffix")) {
          token = token.removeSuffix(" $suffix").trim()
        }
      }
    }
    return CITY_ALIASES[token] ?: token
  }

  private fun isValidCoords(lat: Double, lng: Double): Boolean {
    return lat.isFinite() && lng.isFinite() && (lat != 0.0 || lng != 0.0) &&
      lat in -90.0..90.0 && lng in -180.0..180.0
  }

  fun distanceKm(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Double {
    val r = 6371.0
    val dLat = Math.toRadians(lat2 - lat1)
    val dLng = Math.toRadians(lng2 - lng1)
    val a = kotlin.math.sin(dLat / 2.0) * kotlin.math.sin(dLat / 2.0) +
      kotlin.math.cos(Math.toRadians(lat1)) * kotlin.math.cos(Math.toRadians(lat2)) *
      kotlin.math.sin(dLng / 2.0) * kotlin.math.sin(dLng / 2.0)
    val c = 2.0 * kotlin.math.atan2(kotlin.math.sqrt(a), kotlin.math.sqrt(1.0 - a))
    return r * c
  }

  private fun matchPresetByNameAndCountry(
    candidateCityToken: String,
    normalizedCountry: String,
    lat: Double,
    lng: Double,
    maxDistanceKmIfAmbiguous: Double = 150.0
  ): CityLocation? {
    if (candidateCityToken.isBlank()) return null
    val exactMatches = ALL_CITIES.filter { preset ->
      normalizeCityToken(preset.name, stripAdmin = false) == candidateCityToken ||
        normalizeCityToken(preset.name, stripAdmin = true) == candidateCityToken
    }
    if (exactMatches.isEmpty()) return null

    if (normalizedCountry.isNotBlank() &&
      normalizedCountry != "gps" &&
      normalizedCountry != "current country"
    ) {
      val countryMatches = exactMatches.filter { preset ->
        val pCountry = normalizeCountry(preset.country)
        pCountry == normalizedCountry ||
          pCountry.contains(normalizedCountry) ||
          normalizedCountry.contains(pCountry)
      }
      if (countryMatches.size == 1) return countryMatches[0]
      if (countryMatches.size > 1 && isValidCoords(lat, lng)) {
        return countryMatches.minByOrNull { distanceKm(lat, lng, it.latitude, it.longitude) }
      }
    }

    if (exactMatches.size == 1) {
      val only = exactMatches[0]
      // If coordinates are valid and absurdly far (> 1000 km), don't blindly override a namesake town
      if (!isValidCoords(lat, lng) || distanceKm(lat, lng, only.latitude, only.longitude) <= 1000.0) {
        return only
      }
      return null
    }

    if (isValidCoords(lat, lng)) {
      val nearest = exactMatches.minByOrNull { distanceKm(lat, lng, it.latitude, it.longitude) }
      if (nearest != null && distanceKm(lat, lng, nearest.latitude, nearest.longitude) <= maxDistanceKmIfAmbiguous) {
        return nearest
      }
    }
    return null
  }

  /**
   * Canonicalizes any GPS-detected or saved [CityLocation] against [ALL_CITIES] so that
   * selecting a city manually and auto-detecting the same city/neighborhood via GPS
   * always produce the exact same coordinates, country, and IANA timezone across devices.
   */
  fun canonicalize(
    city: CityLocation,
    subAdminAreaHint: String? = null,
    adminAreaHint: String? = null
  ): CityLocation {
    val normCountry = normalizeCountry(city.country)
    val normName = normalizeCityToken(city.name, stripAdmin = true)

    // 1. Direct match by city name (handles distinct preset cities like Gazipur/Narayanganj first)
    matchPresetByNameAndCountry(normName, normCountry, city.latitude, city.longitude)?.let {
      return it
    }

    // 2. Match via subAdminArea / adminArea (e.g., Mirpur / Dhanmondi / Gulshan inside Dhaka District)
    val hints = listOfNotNull(subAdminAreaHint, adminAreaHint)
    for (hint in hints) {
      val hintToken = normalizeCityToken(hint, stripAdmin = true)
      val matched = matchPresetByNameAndCountry(hintToken, normCountry, city.latitude, city.longitude)
      if (matched != null && isValidCoords(city.latitude, city.longitude)) {
        val distKm = distanceKm(city.latitude, city.longitude, matched.latitude, matched.longitude)
        if (distKm <= 45.0) {
          return matched
        }
      }
    }

    // 3. Fallback when Geocoder only gave a generic coordinate placeholder
    val isPlaceholder = city.name.startsWith("Lat:", ignoreCase = true) ||
      city.name.equals("Detected Location", ignoreCase = true) ||
      city.name.equals("Current City", ignoreCase = true)
    if (isPlaceholder && isValidCoords(city.latitude, city.longitude)) {
      val nearest = ALL_CITIES.minByOrNull { distanceKm(city.latitude, city.longitude, it.latitude, it.longitude) }
      if (nearest != null && distanceKm(city.latitude, city.longitude, nearest.latitude, nearest.longitude) <= 25.0) {
        return nearest
      }
    }

    // 4. Normalize known country aliases even for rural/unlisted towns so calculation methods match
    val canonicalCountry = ALL_CITIES.firstOrNull { normalizeCountry(it.country) == normCountry }?.country
      ?: city.country
    return if (canonicalCountry != city.country) {
      city.copy(country = canonicalCountry)
    } else {
      city
    }
  }
}
