package com.example.ui.localization

enum class AppLanguage(val code: String, val displayName: String) {
  ENGLISH("en", "English"),
  KHMER("km", "ភាសាខ្មែរ"),
}

interface AppStrings {
  val appName: String
  val tabHome: String
  val tabCreate: String
  val tabScan: String
  val tabHistory: String

  // Onboarding
  val skip: String
  val next: String
  val getStarted: String
  val onboardCreateTitle: String
  val onboardCreateDesc: String
  val onboardScanTitle: String
  val onboardScanDesc: String
  val onboardOrganizeTitle: String
  val onboardOrganizeDesc: String

  // Home
  val searchSavedQr: String
  val newQrTitle: String
  val newQrSubtitle: String
  val create: String
  val scan: String
  val gallery: String
  val batch: String
  val templates: String
  val collections: String
  val recentCreated: String
  val recentScanned: String
  val favorites: String
  val savedCollections: String
  val seeAll: String
  val noSavedQrTitle: String
  val noSavedQrSubtitle: String

  // Create & Design
  val fillRequiredHint: String
  val optionalTag: String
  val generate: String
  val saveToHistory: String
  val export: String
  val designStudio: String
  val style: String
  val eyes: String
  val color: String
  val logo: String
  val frame: String
  val text: String
  val qrNameOptional: String
  val show: String
  val hide: String
  val saveTemplate: String

  // Scan
  val pointAtQr: String
  val scanningPaused: String
  val scannedCount: String
  val createdCount: String
  val cameraPermissionNeeded: String
  val grantCameraPermission: String
  val scanFromGallery: String
  val scanResult: String
  val suspiciousUrlTitle: String
  val suspiciousUrlDesc: String

  // History
  val createdFilter: String
  val scannedFilter: String
  val favoritesFilter: String
  val deleteConfirmTitle: String
  val deleteConfirmBody: String
  val cancel: String
  val delete: String
  val rename: String
  val edit: String
  val duplicate: String
  val share: String
  val copy: String
  val addToCollection: String

  // Settings
  val settings: String
  val appearance: String
  val language: String
  val scannerSettings: String
  val exportSettings: String
  val storage: String
  val privacy: String
  val about: String
  val updateChecker: String
  val updateUnavailable: String
  val checkForUpdates: String
  val updatesTitle: String
  val chooseTheme: String
  val offlinePrivacyNote: String
}

object EnglishStrings : AppStrings {
  override val appName = "QRStudio"
  override val tabHome = "Home"
  override val tabCreate = "Create"
  override val tabScan = "Scan"
  override val tabHistory = "History"

  override val skip = "Skip"
  override val next = "Next"
  override val getStarted = "Get started"
  override val onboardCreateTitle = "Create QR codes"
  override val onboardCreateDesc = "Generate styled codes for links, Wi-Fi, contacts, and events in seconds."
  override val onboardScanTitle = "Scan anything fast"
  override val onboardScanDesc = "Use your camera or gallery offline with smart link safety checks."
  override val onboardOrganizeTitle = "Design, organize & export"
  override val onboardOrganizeDesc = "Save collections, run CSV batches, and export crisp PNG, SVG, or PDF."

  override val searchSavedQr = "Search saved QR codes"
  override val newQrTitle = "New QR code"
  override val newQrSubtitle = "Pick a type, style it, export it."
  override val create = "Create"
  override val scan = "Scan"
  override val gallery = "Gallery"
  override val batch = "Batch"
  override val templates = "Templates"
  override val collections = "Collections"
  override val recentCreated = "Recently created"
  override val recentScanned = "Recently scanned"
  override val favorites = "Favorites"
  override val savedCollections = "Saved collections"
  override val seeAll = "See all"
  override val noSavedQrTitle = "No QR codes yet"
  override val noSavedQrSubtitle = "Create or scan your first QR code to see it here."

  override val fillRequiredHint = "Fill in the required fields to see your QR code"
  override val optionalTag = "Optional"
  override val generate = "Generate"
  override val saveToHistory = "Save"
  override val export = "Export"
  override val designStudio = "Design Studio"
  override val style = "Style"
  override val eyes = "Eyes"
  override val color = "Color"
  override val logo = "Logo"
  override val frame = "Frame"
  override val text = "Text"
  override val qrNameOptional = "QR name"
  override val show = "Show"
  override val hide = "Hide"
  override val saveTemplate = "Save template"

  override val pointAtQr = "Point at a QR code"
  override val scanningPaused = "Scanning paused"
  override val scannedCount = "Scanned"
  override val createdCount = "Created"
  override val cameraPermissionNeeded = "Camera access is needed to scan QR codes in real time."
  override val grantCameraPermission = "Enable camera"
  override val scanFromGallery = "Scan from gallery"
  override val scanResult = "Scan result"
  override val suspiciousUrlTitle = "Check this link before opening"
  override val suspiciousUrlDesc = "QRStudio detected unusual link patterns. Review the destination carefully; safety cannot be guaranteed."

  override val createdFilter = "Created"
  override val scannedFilter = "Scanned"
  override val favoritesFilter = "Favorites"
  override val deleteConfirmTitle = "Delete QR code?"
  override val deleteConfirmBody = "This removes the saved QR record from your local history."
  override val cancel = "Cancel"
  override val delete = "Delete"
  override val rename = "Rename"
  override val edit = "Edit"
  override val duplicate = "Duplicate"
  override val share = "Share"
  override val copy = "Copy"
  override val addToCollection = "Add to collection"

  override val settings = "Settings"
  override val appearance = "Appearance"
  override val language = "Language"
  override val scannerSettings = "Scanner"
  override val exportSettings = "Export"
  override val storage = "Storage"
  override val privacy = "Privacy"
  override val about = "About"
  override val updateChecker = "Update checker"
  override val updateUnavailable = "Update checking is unavailable because no update server is configured."
  override val checkForUpdates = "Check for updates"
  override val updatesTitle = "Updates"
  override val chooseTheme = "Choose theme"
  override val offlinePrivacyNote = "All QR generation, scanning, and history stay 100% offline on your device. No account or cloud upload is ever used."
}

object KhmerStrings : AppStrings {
  override val appName = "QRStudio"
  override val tabHome = "ដើម"
  override val tabCreate = "បង្កើត"
  override val tabScan = "ស្កេន"
  override val tabHistory = "ប្រវត្តិ"

  override val skip = "រំលង"
  override val next = "បន្ទាប់"
  override val getStarted = "ចាប់ផ្តើម"
  override val onboardCreateTitle = "បង្កើតកូដ QR"
  override val onboardCreateDesc = "បង្កើតកូដ QR សម្រាប់តំណ Wi-Fi ទំនាក់ទំនង និងព្រឹត្តិការណ៍ក្នុងពេលប៉ុន្មានវិនាទី។"
  override val onboardScanTitle = "ស្កេនបានរហ័ស"
  override val onboardScanDesc = "ស្កេនតាមកាមេរ៉ា ឬវិចិត្រសាលដោយគ្មានអ៊ីនធឺណិត ជាមួយការពិនិត្យសុវត្ថិភាពតំណ។"
  override val onboardOrganizeTitle = "រចនា រៀបចំ និងនាំចេញ"
  override val onboardOrganizeDesc = "រក្សាទុកជាបណ្តុំ បង្កើតពី CSV និងនាំចេញជា PNG, SVG ឬ PDF។"

  override val searchSavedQr = "ស្វែងរកកូដ QR ដែលបានរក្សាទុក"
  override val newQrTitle = "កូដ QR ថ្មី"
  override val newQrSubtitle = "ជ្រើសរើសប្រភេទ រចនា និងនាំចេញ។"
  override val create = "បង្កើត"
  override val scan = "ស្កេន"
  override val gallery = "វិចិត្រសាល"
  override val batch = "បង្កើតជាក្រុម"
  override val templates = "គំរូ"
  override val collections = "បណ្តុំ"
  override val recentCreated = "ទើបបង្កើតថ្មីៗ"
  override val recentScanned = "ទើបស្កេនថ្មីៗ"
  override val favorites = "សំណព្វ"
  override val savedCollections = "បណ្តុំដែលបានរក្សាទុក"
  override val seeAll = "មើលទាំងអស់"
  override val noSavedQrTitle = "មិនទាន់មានកូដ QR នៅឡើយទេ"
  override val noSavedQrSubtitle = "បង្កើត ឬស្កេនកូដ QR ដំបូងរបស់អ្នកដើម្បីមើលនៅទីនេះ។"

  override val fillRequiredHint = "សូមបំពេញព័ត៌មានចាំបាច់ដើម្បីមើលកូដ QR"
  override val optionalTag = "ស្រេចចិត្ត"
  override val generate = "បង្កើត"
  override val saveToHistory = "រក្សាទុក"
  override val export = "នាំចេញ"
  override val designStudio = "ស្ទូឌីយោរចនា"
  override val style = "រចនាបថ"
  override val eyes = "ជ្រុង"
  override val color = "ពណ៌"
  override val logo = "ឡូហ្គោ"
  override val frame = "ស៊ុម"
  override val text = "អក្សរ"
  override val qrNameOptional = "ឈ្មោះ QR"
  override val show = "បង្ហាញ"
  override val hide = "លាក់"
  override val saveTemplate = "រក្សាទុកគំរូ"

  override val pointAtQr = "តម្រង់ទៅកូដ QR"
  override val scanningPaused = "បានផ្អាកការស្កេន"
  override val scannedCount = "បានស្កេន"
  override val createdCount = "បានបង្កើត"
  override val cameraPermissionNeeded = "ត្រូវការសិទ្ធិកាមេរ៉ាដើម្បីស្កេនកូដ QR ភ្លាមៗ។"
  override val grantCameraPermission = "បើកកាមេរ៉ា"
  override val scanFromGallery = "ស្កេនពីវិចិត្រសាល"
  override val scanResult = "លទ្ធផលស្កេន"
  override val suspiciousUrlTitle = "សូមពិនិត្យតំណនេះមុនពេលបើក"
  override val suspiciousUrlDesc = "QRStudio បានរកឃើញលក្ខណៈតំណមិនធម្មតា។ សូមពិនិត្យអាសយដ្ឋានដោយប្រុងប្រយ័ត្ន។"

  override val createdFilter = "បានបង្កើត"
  override val scannedFilter = "បានស្កេន"
  override val favoritesFilter = "សំណព្វ"
  override val deleteConfirmTitle = "លុបកូដ QR ឬ?"
  override val deleteConfirmBody = "សកម្មភាពនេះនឹងលុបកូដ QR ចេញពីប្រវត្តិក្នុងឧបករណ៍របស់អ្នក។"
  override val cancel = "បោះបង់"
  override val delete = "លុប"
  override val rename = "ប្តូរឈ្មោះ"
  override val edit = "កែសម្រួល"
  override val duplicate = "ចម្លង"
  override val share = "ចែករំលែក"
  override val copy = "ចម្លងអត្ថបទ"
  override val addToCollection = "បន្ថែមទៅបណ្តុំ"

  override val settings = "ការកំណត់"
  override val appearance = "រូបរាង"
  override val language = "ភាសា"
  override val scannerSettings = "ម៉ាស៊ីនស្កេន"
  override val exportSettings = "ការនាំចេញ"
  override val storage = "ទំហំផ្ទុក"
  override val privacy = "ឯកជនភាព"
  override val about = "អំពីកម្មវិធី"
  override val updateChecker = "ពិនិត្យកំណែថ្មី"
  override val updateUnavailable = "ការពិនិត្យកំណែថ្មីមិនអាចប្រើបានទេ ព្រោះមិនមានម៉ាស៊ីនមេបច្ចុប្បន្នភាព។"
  override val checkForUpdates = "ពិនិត្យកំណែថ្មី"
  override val updatesTitle = "ការអាប់ដេត"
  override val chooseTheme = "ជ្រើសរើសផ្ទៃពណ៌"
  override val offlinePrivacyNote = "ការបង្កើត ស្កេន និងប្រវត្តិទាំងអស់ដំណើរការក្រៅបណ្តាញ ១០០% លើឧបករណ៍របស់អ្នក។ គ្មានគណនី ឬការផ្ទុកឡើងពពកឡើយ។"
}
