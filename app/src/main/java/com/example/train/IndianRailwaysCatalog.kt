package com.example.train

/**
 * Bundled static Indian Railways station coordinate directory and flagship train timetables.
 *
 * All timetable records here represent static SCHEDULED data only (never live running status).
 * Station coordinates also power accurate map plotting when live API responses omit lat/lng.
 */
object IndianRailwaysCatalog {

    val stations: List<StationDirectoryEntry> = listOf(
        StationDirectoryEntry("NDLS", "New Delhi", "New Delhi", "Delhi", 28.6428, 77.2197),
        StationDirectoryEntry("DLI", "Old Delhi Jn", "Delhi", "Delhi", 28.6619, 77.2274),
        StationDirectoryEntry("NZM", "Hazrat Nizamuddin", "New Delhi", "Delhi", 28.5887, 77.2533),
        StationDirectoryEntry("ANVT", "Anand Vihar Terminal", "New Delhi", "Delhi", 28.6499, 77.3160),
        StationDirectoryEntry("CNB", "Kanpur Central", "Kanpur", "UP", 26.4539, 80.3512),
        StationDirectoryEntry("LKO", "Lucknow Charbagh", "Lucknow", "UP", 26.8317, 80.9191),
        StationDirectoryEntry("PRYJ", "Prayagraj Jn", "Prayagraj", "UP", 25.4461, 81.8256),
        StationDirectoryEntry("BSB", "Varanasi Jn", "Varanasi", "UP", 25.3272, 82.9866),
        StationDirectoryEntry("DDU", "Pt. DD Upadhyaya Jn", "Mughalsarai", "UP", 25.2800, 83.1187),
        StationDirectoryEntry("GKP", "Gorakhpur Jn", "Gorakhpur", "UP", 26.7588, 83.3812),
        StationDirectoryEntry("AGC", "Agra Cantt", "Agra", "UP", 27.1583, 77.9897),
        StationDirectoryEntry("MTJ", "Mathura Jn", "Mathura", "UP", 27.4757, 77.6746),
        StationDirectoryEntry("JHS", "Virangana Lakshmibai Jhansi", "Jhansi", "UP", 25.4484, 78.5540),
        StationDirectoryEntry("PNBE", "Patna Jn", "Patna", "Bihar", 25.6030, 85.1376),
        StationDirectoryEntry("GAYA", "Gaya Jn", "Gaya", "Bihar", 24.8035, 84.9994),
        StationDirectoryEntry("DHN", "Dhanbad Jn", "Dhanbad", "Jharkhand", 23.7924, 86.4293),
        StationDirectoryEntry("ASN", "Asansol Jn", "Asansol", "West Bengal", 23.6908, 86.9746),
        StationDirectoryEntry("HWH", "Howrah Jn", "Kolkata", "West Bengal", 22.5839, 88.3426),
        StationDirectoryEntry("SDAH", "Sealdah", "Kolkata", "West Bengal", 22.5675, 88.3702),
        StationDirectoryEntry("KGP", "Kharagpur Jn", "Kharagpur", "West Bengal", 22.3396, 87.3256),
        StationDirectoryEntry("NJP", "New Jalpaiguri", "Siliguri", "West Bengal", 26.6838, 88.4414),
        StationDirectoryEntry("GHY", "Guwahati", "Guwahati", "Assam", 26.1820, 91.7506),
        StationDirectoryEntry("DBRG", "Dibrugarh", "Dibrugarh", "Assam", 27.4601, 94.9383),
        StationDirectoryEntry("BBS", "Bhubaneswar", "Bhubaneswar", "Odisha", 20.2669, 85.8436),
        StationDirectoryEntry("PURI", "Puri", "Puri", "Odisha", 19.8199, 85.8400),
        StationDirectoryEntry("R", "Raipur Jn", "Raipur", "Chhattisgarh", 21.2571, 81.6295),
        StationDirectoryEntry("BSP", "Bilaspur Jn", "Bilaspur", "Chhattisgarh", 22.0672, 82.1642),
        StationDirectoryEntry("BPL", "Bhopal Jn", "Bhopal", "MP", 23.2683, 77.4126),
        StationDirectoryEntry("RKMP", "Rani Kamalapati", "Bhopal", "MP", 23.2292, 77.4384),
        StationDirectoryEntry("GWL", "Gwalior Jn", "Gwalior", "MP", 26.2144, 78.1822),
        StationDirectoryEntry("NGP", "Nagpur Jn", "Nagpur", "Maharashtra", 21.1516, 79.0888),
        StationDirectoryEntry("BSL", "Bhusaval Jn", "Bhusaval", "Maharashtra", 21.0457, 75.7850),
        StationDirectoryEntry("CSMT", "Mumbai CSMT", "Mumbai", "Maharashtra", 18.9398, 72.8355),
        StationDirectoryEntry("MMCT", "Mumbai Central", "Mumbai", "Maharashtra", 18.9696, 72.8194),
        StationDirectoryEntry("LTT", "Lokmanya Tilak Term", "Mumbai", "Maharashtra", 19.0689, 72.8919),
        StationDirectoryEntry("BVI", "Borivali", "Mumbai", "Maharashtra", 19.2291, 72.8572),
        StationDirectoryEntry("PUNE", "Pune Jn", "Pune", "Maharashtra", 18.5289, 73.8744),
        StationDirectoryEntry("ST", "Surat", "Surat", "Gujarat", 21.2055, 72.8409),
        StationDirectoryEntry("BRC", "Vadodara Jn", "Vadodara", "Gujarat", 22.3106, 73.1812),
        StationDirectoryEntry("ADI", "Ahmedabad Jn", "Ahmedabad", "Gujarat", 23.0265, 72.6009),
        StationDirectoryEntry("RTM", "Ratlam Jn", "Ratlam", "MP", 23.3372, 75.0493),
        StationDirectoryEntry("KOTA", "Kota Jn", "Kota", "Rajasthan", 25.2225, 75.8819),
        StationDirectoryEntry("JP", "Jaipur Jn", "Jaipur", "Rajasthan", 26.9196, 75.7878),
        StationDirectoryEntry("ASR", "Amritsar Jn", "Amritsar", "Punjab", 31.6331, 74.8673),
        StationDirectoryEntry("LDH", "Ludhiana Jn", "Ludhiana", "Punjab", 30.9125, 75.8501),
        StationDirectoryEntry("UMB", "Ambala Cantt Jn", "Ambala", "Haryana", 30.3388, 76.8286),
        StationDirectoryEntry("CDG", "Chandigarh", "Chandigarh", "Chandigarh", 30.7016, 76.8219),
        StationDirectoryEntry("JAT", "Jammu Tawi", "Jammu", "J&K", 32.7072, 74.8805),
        StationDirectoryEntry("SVDK", "SMVD Katra", "Katra", "J&K", 32.9877, 74.9372),
        StationDirectoryEntry("SC", "Secunderabad Jn", "Hyderabad", "Telangana", 17.4344, 78.5013),
        StationDirectoryEntry("HYB", "Hyderabad Deccan", "Hyderabad", "Telangana", 17.3924, 78.4673),
        StationDirectoryEntry("KCG", "Kacheguda", "Hyderabad", "Telangana", 17.3900, 78.4979),
        StationDirectoryEntry("WL", "Warangal", "Warangal", "Telangana", 17.9773, 79.6054),
        StationDirectoryEntry("BZA", "Vijayawada Jn", "Vijayawada", "AP", 16.5186, 80.6199),
        StationDirectoryEntry("VSKP", "Visakhapatnam", "Visakhapatnam", "AP", 17.7219, 83.2896),
        StationDirectoryEntry("TPTY", "Tirupati", "Tirupati", "AP", 13.6285, 79.4201),
        StationDirectoryEntry("MAS", "MGR Chennai Central", "Chennai", "Tamil Nadu", 13.0827, 80.2750),
        StationDirectoryEntry("MS", "Chennai Egmore", "Chennai", "Tamil Nadu", 13.0781, 80.2610),
        StationDirectoryEntry("MDU", "Madurai Jn", "Madurai", "Tamil Nadu", 9.9195, 78.1095),
        StationDirectoryEntry("CBE", "Coimbatore Jn", "Coimbatore", "Tamil Nadu", 10.9968, 76.9669),
        StationDirectoryEntry("SBC", "KSR Bengaluru", "Bengaluru", "Karnataka", 12.9781, 77.5697),
        StationDirectoryEntry("YPR", "Yesvantpur Jn", "Bengaluru", "Karnataka", 13.0247, 77.5504),
        StationDirectoryEntry("MYS", "Mysuru Jn", "Mysuru", "Karnataka", 12.3156, 76.6458),
        StationDirectoryEntry("ERS", "Ernakulam Jn", "Kochi", "Kerala", 9.9685, 76.2909),
        StationDirectoryEntry("TVC", "Thiruvananthapuram Central", "Thiruvananthapuram", "Kerala", 8.4875, 76.9525)
    )

    private val stationMap: Map<String, StationDirectoryEntry> =
        stations.associateBy { it.code.uppercase() }

    fun findStation(code: String): StationDirectoryEntry? =
        stationMap[code.trim().uppercase()]

    fun searchStations(query: String, limit: Int = 8): List<StationDirectoryEntry> {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return stations.take(limit)
        val exactCode = stations.filter { it.code.lowercase().startsWith(q) }
        val nameMatch = stations.filter {
            !it.code.lowercase().startsWith(q) &&
                (it.name.lowercase().contains(q) || it.city.lowercase().contains(q) || it.state.lowercase().contains(q))
        }
        return (exactCode + nameMatch).take(limit)
    }

    private fun stop(
        seq: Int,
        code: String,
        day: Int,
        dist: Double,
        sa: String,
        sd: String,
        halt: Int,
        pf: String = ""
    ): TrainStationStop {
        val st = findStation(code)
        return TrainStationStop(
            sequence = seq,
            stationCode = code,
            stationName = st?.name ?: code,
            day = day,
            distanceKm = dist,
            scheduledArrival = sa,
            scheduledDeparture = sd,
            haltMinutes = halt,
            platform = pf,
            expectedArrival = sa,
            expectedDeparture = sd,
            delayMinutes = 0,
            lat = st?.lat ?: 22.5,
            lng = st?.lng ?: 79.0,
            stopState = StationStopState.UPCOMING,
            arrivalSource = DataSourceTrust.SCHEDULED
        )
    }

    val bundledSchedules: List<TrainSchedule> = listOf(
        TrainSchedule(
            trainNumber = "12301",
            trainName = "Howrah - New Delhi Rajdhani Express",
            trainType = "Rajdhani",
            sourceCode = "HWH",
            sourceName = "Howrah Jn",
            destinationCode = "NDLS",
            destinationName = "New Delhi",
            runningDays = listOf(true, true, true, true, true, true, false),
            classes = listOf("1A", "2A", "3A"),
            totalDistanceKm = 1447.0,
            durationText = "17h 15m",
            stops = listOf(
                stop(1, "HWH", 1, 0.0, "Source", "16:50", 0, "9"),
                stop(2, "ASN", 1, 199.0, "19:03", "19:05", 2, "4"),
                stop(3, "DHN", 1, 258.0, "19:53", "19:58", 5, "2"),
                stop(4, "GAYA", 1, 457.0, "22:18", "22:21", 3, "1"),
                stop(5, "DDU", 2, 661.0, "00:35", "00:45", 10, "4"),
                stop(6, "PRYJ", 2, 813.0, "02:43", "02:45", 2, "1"),
                stop(7, "CNB", 2, 1007.0, "04:50", "04:55", 5, "2"),
                stop(8, "NDLS", 2, 1447.0, "10:05", "Dest", 0, "16")
            )
        ),
        TrainSchedule(
            trainNumber = "12302",
            trainName = "New Delhi - Howrah Rajdhani Express",
            trainType = "Rajdhani",
            sourceCode = "NDLS",
            sourceName = "New Delhi",
            destinationCode = "HWH",
            destinationName = "Howrah Jn",
            runningDays = listOf(true, true, true, true, false, true, true),
            classes = listOf("1A", "2A", "3A"),
            totalDistanceKm = 1447.0,
            durationText = "17h 05m",
            stops = listOf(
                stop(1, "NDLS", 1, 0.0, "Source", "16:50", 0, "16"),
                stop(2, "CNB", 1, 440.0, "21:32", "21:37", 5, "3"),
                stop(3, "PRYJ", 1, 634.0, "23:41", "23:43", 2, "1"),
                stop(4, "DDU", 2, 786.0, "01:45", "01:55", 10, "2"),
                stop(5, "GAYA", 2, 990.0, "04:10", "04:13", 3, "2"),
                stop(6, "DHN", 2, 1189.0, "06:33", "06:38", 5, "3"),
                stop(7, "ASN", 2, 1248.0, "07:25", "07:27", 2, "5"),
                stop(8, "HWH", 2, 1447.0, "09:55", "Dest", 0, "9")
            )
        ),
        TrainSchedule(
            trainNumber = "12951",
            trainName = "Mumbai Central - New Delhi Tejas Rajdhani",
            trainType = "Rajdhani",
            sourceCode = "MMCT",
            sourceName = "Mumbai Central",
            destinationCode = "NDLS",
            destinationName = "New Delhi",
            runningDays = List(7) { true },
            classes = listOf("1A", "2A", "3A"),
            totalDistanceKm = 1384.0,
            durationText = "15h 32m",
            stops = listOf(
                stop(1, "MMCT", 1, 0.0, "Source", "17:00", 0, "3"),
                stop(2, "BVI", 1, 30.0, "17:22", "17:24", 2, "6"),
                stop(3, "ST", 1, 263.0, "19:43", "19:48", 5, "1"),
                stop(4, "BRC", 1, 392.0, "21:06", "21:16", 10, "1"),
                stop(5, "RTM", 1, 653.0, "00:25", "00:28", 3, "4"),
                stop(6, "KOTA", 2, 919.0, "03:15", "03:25", 10, "1"),
                stop(7, "NDLS", 2, 1384.0, "08:32", "Dest", 0, "3")
            )
        ),
        TrainSchedule(
            trainNumber = "12952",
            trainName = "New Delhi - Mumbai Central Tejas Rajdhani",
            trainType = "Rajdhani",
            sourceCode = "NDLS",
            sourceName = "New Delhi",
            destinationCode = "MMCT",
            destinationName = "Mumbai Central",
            runningDays = List(7) { true },
            classes = listOf("1A", "2A", "3A"),
            totalDistanceKm = 1384.0,
            durationText = "15h 40m",
            stops = listOf(
                stop(1, "NDLS", 1, 0.0, "Source", "16:55", 0, "3"),
                stop(2, "KOTA", 1, 465.0, "21:30", "21:40", 10, "1"),
                stop(3, "RTM", 2, 731.0, "00:27", "00:30", 3, "4"),
                stop(4, "BRC", 2, 992.0, "03:45", "03:55", 10, "2"),
                stop(5, "ST", 2, 1121.0, "05:13", "05:18", 5, "2"),
                stop(6, "BVI", 2, 1354.0, "07:53", "07:55", 2, "4"),
                stop(7, "MMCT", 2, 1384.0, "08:35", "Dest", 0, "2")
            )
        ),
        TrainSchedule(
            trainNumber = "22436",
            trainName = "New Delhi - Varanasi Vande Bharat Express",
            trainType = "Vande Bharat",
            sourceCode = "NDLS",
            sourceName = "New Delhi",
            destinationCode = "BSB",
            destinationName = "Varanasi Jn",
            runningDays = listOf(true, true, true, false, true, true, true),
            classes = listOf("CC", "EC"),
            totalDistanceKm = 759.0,
            durationText = "08h 00m",
            stops = listOf(
                stop(1, "NDLS", 1, 0.0, "Source", "06:00", 0, "16"),
                stop(2, "CNB", 1, 440.0, "10:08", "10:10", 2, "1"),
                stop(3, "PRYJ", 1, 634.0, "12:08", "12:10", 2, "1"),
                stop(4, "BSB", 1, 759.0, "14:00", "Dest", 0, "1")
            )
        ),
        TrainSchedule(
            trainNumber = "12002",
            trainName = "New Delhi - Rani Kamalapati Shatabdi Express",
            trainType = "Shatabdi",
            sourceCode = "NDLS",
            sourceName = "New Delhi",
            destinationCode = "RKMP",
            destinationName = "Rani Kamalapati",
            runningDays = List(7) { true },
            classes = listOf("CC", "EC"),
            totalDistanceKm = 708.0,
            durationText = "08h 40m",
            stops = listOf(
                stop(1, "NDLS", 1, 0.0, "Source", "06:00", 0, "1"),
                stop(2, "MTJ", 1, 141.0, "07:20", "07:21", 1, "1"),
                stop(3, "AGC", 1, 195.0, "07:50", "07:55", 5, "1"),
                stop(4, "GWL", 1, 313.0, "09:13", "09:16", 3, "1"),
                stop(5, "JHS", 1, 410.0, "10:35", "10:40", 5, "2"),
                stop(6, "BPL", 1, 701.0, "14:15", "14:23", 8, "1"),
                stop(7, "RKMP", 1, 708.0, "14:40", "Dest", 0, "1")
            )
        ),
        TrainSchedule(
            trainNumber = "12622",
            trainName = "New Delhi - MGR Chennai Central Tamil Nadu SF",
            trainType = "Superfast",
            sourceCode = "NDLS",
            sourceName = "New Delhi",
            destinationCode = "MAS",
            destinationName = "MGR Chennai Central",
            runningDays = List(7) { true },
            classes = listOf("1A", "2A", "3A", "SL"),
            totalDistanceKm = 2182.0,
            durationText = "33h 05m",
            stops = listOf(
                stop(1, "NDLS", 1, 0.0, "Source", "21:05", 0, "4"),
                stop(2, "AGC", 1, 195.0, "23:25", "23:30", 5, "2"),
                stop(3, "GWL", 2, 313.0, "00:55", "00:57", 2, "1"),
                stop(4, "JHS", 2, 410.0, "02:15", "02:23", 8, "3"),
                stop(5, "BPL", 2, 701.0, "05:45", "05:55", 10, "2"),
                stop(6, "NGP", 2, 1090.0, "11:45", "11:50", 5, "1"),
                stop(7, "WL", 2, 1546.0, "17:45", "17:47", 2, "1"),
                stop(8, "BZA", 2, 1752.0, "21:10", "21:20", 10, "6"),
                stop(9, "MAS", 3, 2182.0, "06:10", "Dest", 0, "5")
            )
        ),
        TrainSchedule(
            trainNumber = "12627",
            trainName = "KSR Bengaluru - New Delhi Karnataka Express",
            trainType = "Superfast",
            sourceCode = "SBC",
            sourceName = "KSR Bengaluru",
            destinationCode = "NDLS",
            destinationName = "New Delhi",
            runningDays = List(7) { true },
            classes = listOf("1A", "2A", "3A", "SL"),
            totalDistanceKm = 2368.0,
            durationText = "38h 40m",
            stops = listOf(
                stop(1, "SBC", 1, 0.0, "Source", "19:20", 0, "1"),
                stop(2, "YPR", 1, 6.0, "19:33", "19:35", 2, "1"),
                stop(3, "PUNE", 2, 862.0, "11:55", "12:00", 5, "3"),
                stop(4, "BSL", 2, 1283.0, "19:20", "19:25", 5, "4"),
                stop(5, "BPL", 3, 1667.0, "01:25", "01:35", 10, "1"),
                stop(6, "JHS", 3, 1958.0, "05:00", "05:08", 8, "1"),
                stop(7, "AGC", 3, 2173.0, "07:20", "07:22", 2, "1"),
                stop(8, "NDLS", 3, 2368.0, "10:00", "Dest", 0, "6")
            )
        ),
        TrainSchedule(
            trainNumber = "12860",
            trainName = "Howrah - Mumbai CSMT Gitanjali Express",
            trainType = "Superfast",
            sourceCode = "HWH",
            sourceName = "Howrah Jn",
            destinationCode = "CSMT",
            destinationName = "Mumbai CSMT",
            runningDays = List(7) { true },
            classes = listOf("2A", "3A", "SL"),
            totalDistanceKm = 1968.0,
            durationText = "30h 55m",
            stops = listOf(
                stop(1, "HWH", 1, 0.0, "Source", "14:05", 0, "21"),
                stop(2, "KGP", 1, 116.0, "15:43", "15:48", 5, "3"),
                stop(3, "BSP", 1, 720.0, "00:35", "00:50", 15, "2"),
                stop(4, "R", 2, 830.0, "02:30", "02:35", 5, "1"),
                stop(5, "NGP", 2, 1131.0, "07:25", "07:30", 5, "1"),
                stop(6, "BSL", 2, 1524.0, "13:15", "13:20", 5, "4"),
                stop(7, "CSMT", 2, 1968.0, "21:00", "Dest", 0, "15")
            )
        ),
        TrainSchedule(
            trainNumber = "12841",
            trainName = "Shalimar (Howrah) - MGR Chennai Coromandel Express",
            trainType = "Superfast",
            sourceCode = "HWH",
            sourceName = "Howrah Jn",
            destinationCode = "MAS",
            destinationName = "MGR Chennai Central",
            runningDays = List(7) { true },
            classes = listOf("1A", "2A", "3A", "SL"),
            totalDistanceKm = 1659.0,
            durationText = "25h 30m",
            stops = listOf(
                stop(1, "HWH", 1, 0.0, "Source", "15:20", 0, "2"),
                stop(2, "KGP", 1, 116.0, "16:50", "16:55", 5, "2"),
                stop(3, "BBS", 1, 437.0, "21:20", "21:25", 5, "1"),
                stop(4, "VSKP", 2, 880.0, "04:10", "04:30", 20, "1"),
                stop(5, "BZA", 2, 1230.0, "10:15", "10:25", 10, "4"),
                stop(6, "MAS", 2, 1659.0, "16:50", "Dest", 0, "3")
            )
        ),
        TrainSchedule(
            trainNumber = "12424",
            trainName = "New Delhi - Dibrugarh Rajdhani Express",
            trainType = "Rajdhani",
            sourceCode = "NDLS",
            sourceName = "New Delhi",
            destinationCode = "DBRG",
            destinationName = "Dibrugarh",
            runningDays = List(7) { true },
            classes = listOf("1A", "2A", "3A"),
            totalDistanceKm = 2436.0,
            durationText = "36h 30m",
            stops = listOf(
                stop(1, "NDLS", 1, 0.0, "Source", "16:20", 0, "14"),
                stop(2, "CNB", 1, 440.0, "21:02", "21:07", 5, "1"),
                stop(3, "PRYJ", 1, 634.0, "23:08", "23:10", 2, "2"),
                stop(4, "DDU", 2, 786.0, "01:25", "01:35", 10, "1"),
                stop(5, "PNBE", 2, 998.0, "04:15", "04:25", 10, "1"),
                stop(6, "NJP", 2, 1465.0, "11:45", "11:55", 10, "2"),
                stop(7, "GHY", 2, 1875.0, "18:45", "19:00", 15, "1"),
                stop(8, "DBRG", 3, 2436.0, "04:50", "Dest", 0, "1")
            )
        ),
        TrainSchedule(
            trainNumber = "12259",
            trainName = "Sealdah - Bikaner / New Delhi Duronto",
            trainType = "Duronto",
            sourceCode = "SDAH",
            sourceName = "Sealdah",
            destinationCode = "NDLS",
            destinationName = "New Delhi",
            runningDays = listOf(true, false, true, true, false, false, true),
            classes = listOf("1A", "2A", "3A"),
            totalDistanceKm = 1445.0,
            durationText = "17h 50m",
            stops = listOf(
                stop(1, "SDAH", 1, 0.0, "Source", "17:00", 0, "9B"),
                stop(2, "DHN", 1, 260.0, "20:20", "20:25", 5, "1"),
                stop(3, "DDU", 2, 663.0, "01:20", "01:30", 10, "3"),
                stop(4, "CNB", 2, 1009.0, "05:30", "05:35", 5, "4"),
                stop(5, "NDLS", 2, 1445.0, "10:50", "Dest", 0, "15")
            )
        ),
        TrainSchedule(
            trainNumber = "12904",
            trainName = "Amritsar - Mumbai Central Golden Temple Mail",
            trainType = "Mail",
            sourceCode = "ASR",
            sourceName = "Amritsar Jn",
            destinationCode = "MMCT",
            destinationName = "Mumbai Central",
            runningDays = List(7) { true },
            classes = listOf("1A", "2A", "3A", "SL"),
            totalDistanceKm = 1892.0,
            durationText = "30h 35m",
            stops = listOf(
                stop(1, "ASR", 1, 0.0, "Source", "18:55", 0, "1"),
                stop(2, "LDH", 1, 136.0, "21:05", "21:15", 10, "2"),
                stop(3, "UMB", 1, 250.0, "22:55", "23:05", 10, "1"),
                stop(4, "NZM", 2, 455.0, "03:45", "04:00", 15, "2"),
                stop(5, "MTJ", 2, 589.0, "05:45", "05:50", 5, "1"),
                stop(6, "KOTA", 2, 913.0, "10:35", "10:45", 10, "1"),
                stop(7, "RTM", 2, 1179.0, "14:25", "14:35", 10, "4"),
                stop(8, "BRC", 2, 1440.0, "18:10", "18:20", 10, "1"),
                stop(9, "ST", 2, 1569.0, "20:05", "20:10", 5, "1"),
                stop(10, "BVI", 2, 1802.0, "23:10", "23:13", 3, "5"),
                stop(11, "MMCT", 3, 1892.0, "01:30", "Dest", 0, "3")
            )
        ),
        TrainSchedule(
            trainNumber = "12723",
            trainName = "Hyderabad - New Delhi Telangana Express",
            trainType = "Superfast",
            sourceCode = "HYB",
            sourceName = "Hyderabad Deccan",
            destinationCode = "NDLS",
            destinationName = "New Delhi",
            runningDays = List(7) { true },
            classes = listOf("1A", "2A", "3A", "SL"),
            totalDistanceKm = 1677.0,
            durationText = "25h 55m",
            stops = listOf(
                stop(1, "HYB", 1, 0.0, "Source", "06:00", 0, "3"),
                stop(2, "SC", 1, 10.0, "06:20", "06:25", 5, "1"),
                stop(3, "NGP", 1, 587.0, "14:40", "14:45", 5, "2"),
                stop(4, "BPL", 1, 976.0, "20:20", "20:30", 10, "1"),
                stop(5, "JHS", 2, 1267.0, "00:35", "00:43", 8, "1"),
                stop(6, "AGC", 2, 1482.0, "03:35", "03:37", 2, "1"),
                stop(7, "NDLS", 2, 1677.0, "07:55", "Dest", 0, "7")
            )
        ),
        TrainSchedule(
            trainNumber = "12625",
            trainName = "Thiruvananthapuram - New Delhi Kerala Express",
            trainType = "Superfast",
            sourceCode = "TVC",
            sourceName = "Thiruvananthapuram Central",
            destinationCode = "NDLS",
            destinationName = "New Delhi",
            runningDays = List(7) { true },
            classes = listOf("2A", "3A", "SL"),
            totalDistanceKm = 3032.0,
            durationText = "48h 50m",
            stops = listOf(
                stop(1, "TVC", 1, 0.0, "Source", "12:20", 0, "2"),
                stop(2, "ERS", 1, 220.0, "16:25", "16:30", 5, "1"),
                stop(3, "CBE", 1, 412.0, "20:05", "20:10", 5, "1"),
                stop(4, "TPTY", 2, 922.0, "04:20", "04:25", 5, "1"),
                stop(5, "BZA", 2, 1298.0, "10:15", "10:25", 10, "1"),
                stop(6, "NGP", 2, 1960.0, "20:45", "20:50", 5, "2"),
                stop(7, "BPL", 3, 2349.0, "02:35", "02:45", 10, "2"),
                stop(8, "JHS", 3, 2640.0, "06:30", "06:38", 8, "1"),
                stop(9, "NDLS", 3, 3032.0, "13:10", "Dest", 0, "9")
            )
        ),
        TrainSchedule(
            trainNumber = "12957",
            trainName = "Ahmedabad - New Delhi Swarna Jayanti Rajdhani",
            trainType = "Rajdhani",
            sourceCode = "ADI",
            sourceName = "Ahmedabad Jn",
            destinationCode = "NDLS",
            destinationName = "New Delhi",
            runningDays = List(7) { true },
            classes = listOf("1A", "2A", "3A"),
            totalDistanceKm = 934.0,
            durationText = "12h 55m",
            stops = listOf(
                stop(1, "ADI", 1, 0.0, "Source", "18:40", 0, "1"),
                stop(2, "JP", 2, 626.0, "02:30", "02:35", 5, "1"),
                stop(3, "NDLS", 2, 934.0, "07:35", "Dest", 0, "15")
            )
        )
    )

    fun findSchedule(trainNumber: String): TrainSchedule? =
        bundledSchedules.firstOrNull { it.trainNumber == trainNumber.trim() }

    fun searchTrains(query: String, limit: Int = 10): List<TrainSummaryResult> {
        val q = query.trim().lowercase()
        val matches = if (q.isEmpty()) {
            bundledSchedules
        } else {
            bundledSchedules.filter { sched ->
                sched.trainNumber.contains(q) ||
                    sched.trainName.lowercase().contains(q) ||
                    sched.trainType.lowercase().contains(q) ||
                    sched.sourceCode.lowercase().contains(q) ||
                    sched.destinationCode.lowercase().contains(q) ||
                    sched.sourceName.lowercase().contains(q) ||
                    sched.destinationName.lowercase().contains(q)
            }
        }
        return matches.take(limit).map { it.toSummary(isFromOffline = true) }
    }

    fun searchBetweenStations(fromQuery: String, toQuery: String): List<TrainSummaryResult> {
        val f = fromQuery.trim().lowercase()
        val t = toQuery.trim().lowercase()
        if (f.isEmpty() || t.isEmpty()) return emptyList()

        return bundledSchedules.mapNotNull { sched ->
            val fromIdx = sched.stops.indexOfFirst {
                it.stationCode.lowercase() == f ||
                    it.stationName.lowercase().contains(f)
            }
            val toIdx = sched.stops.indexOfFirst {
                it.stationCode.lowercase() == t ||
                    it.stationName.lowercase().contains(t)
            }
            if (fromIdx >= 0 && toIdx > fromIdx) {
                val fromStop = sched.stops[fromIdx]
                val toStop = sched.stops[toIdx]
                TrainSummaryResult(
                    trainNumber = sched.trainNumber,
                    trainName = sched.trainName,
                    trainType = sched.trainType,
                    sourceCode = fromStop.stationCode,
                    sourceName = fromStop.stationName,
                    destinationCode = toStop.stationCode,
                    destinationName = toStop.stationName,
                    departureTime = fromStop.scheduledDeparture,
                    arrivalTime = toStop.scheduledArrival,
                    durationText = sched.durationText,
                    runningDays = sched.runningDays,
                    isDownloaded = false,
                    isFavourite = false,
                    isFromOfflineStorage = true
                )
            } else {
                null
            }
        }
    }

    fun TrainSchedule.toSummary(
        isDownloaded: Boolean = this.isDownloadedOffline,
        isFavourite: Boolean = this.isFavourite,
        isFromOffline: Boolean = false
    ): TrainSummaryResult {
        val firstStop = stops.firstOrNull()
        val lastStop = stops.lastOrNull()
        return TrainSummaryResult(
            trainNumber = trainNumber,
            trainName = trainName,
            trainType = trainType,
            sourceCode = sourceCode,
            sourceName = sourceName,
            destinationCode = destinationCode,
            destinationName = destinationName,
            departureTime = firstStop?.scheduledDeparture ?: "--:--",
            arrivalTime = lastStop?.scheduledArrival ?: "--:--",
            durationText = durationText,
            runningDays = runningDays,
            isDownloaded = isDownloaded,
            isFavourite = isFavourite,
            isFromOfflineStorage = isFromOffline
        )
    }
}
