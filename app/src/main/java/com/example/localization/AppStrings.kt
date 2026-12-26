package com.example.localization

import androidx.compose.runtime.staticCompositionLocalOf

enum class AppLanguage {
    AR,
    EN
}

interface AppStrings {
    // App Identity & Nav
    val appName: String
    val appTagline: String
    val projects: String
    val mediaLibrary: String
    val settings: String
    val editor: String
    val exportVideo: String

    // Common Actions
    val ok: String
    val cancel: String
    val confirm: String
    val save: String
    val saved: String
    val saving: String
    val delete: String
    val rename: String
    val duplicate: String
    val edit: String
    val close: String
    val back: String
    val apply: String
    val reset: String
    val add: String
    val share: String
    val play: String
    val pause: String
    val stop: String
    val record: String
    val recording: String
    val retry: String
    val done: String
    val errorTitle: String
    val loading: String
    val processing: String
    val enabled: String
    val disabled: String
    val none: String
    val original: String

    // Projects Screen
    val newProject: String
    val importProject: String
    val exportProjectFile: String
    val importMedia: String
    val yourProjects: String
    val noProjectsTitle: String
    val noProjectsDesc: String
    val createFirstProject: String
    val projectName: String
    val projectNameHint: String
    val aspectRatio: String
    val frameRate: String
    val resolution: String
    val clipsCount: String
    val lastEdited: String
    val deleteProjectConfirmTitle: String
    val deleteProjectConfirmMsg: String
    val recoveryBannerTitle: String
    val recoveryBannerAction: String
    val recentMedia: String
    val noMediaTitle: String
    val noMediaDesc: String
    val totalProjects: String
    val totalMedia: String
    val engineStatus: String
    val hardwareGpuReady: String

    // Editor Top Bar & Tools
    val undo: String
    val redo: String
    val timeline: String
    val effects: String
    val transitions: String
    val layers: String
    val keyframes: String
    val audio: String
    val text: String
    val colorCorrection: String
    val chromaKey: String
    val masking: String
    val blendMode: String
    val transform: String
    val aiTools: String
    val clipTools: String

    // Editing Operations
    val split: String
    val trim: String
    val trimStart: String
    val trimEnd: String
    val cropZoom: String
    val mergeNext: String
    val moveEarlier: String
    val moveLater: String
    val speed: String
    val slowMotion: String
    val reverseVideo: String
    val reversingProgress: String
    val reverseMaxDurationError: String
    val extractAudio: String
    val audioExtractedSuccess: String
    val noAudioTrackFound: String
    val selectClipFirst: String
    val addVideoOrImageHint: String
    val emptyPreviewTitle: String
    val emptyPreviewDesc: String
    val frameBack: String
    val frameForward: String
    val zoomIn: String
    val zoomOut: String

    // Track Labels
    val trackVideo: String
    val trackText: String
    val trackAudioClip: String
    val trackAudioVoice: String

    // Color Grading & Effects
    val presets: String
    val brightness: String
    val contrast: String
    val saturation: String
    val warmth: String
    val tint: String
    val exposure: String
    val vignette: String
    val blur: String
    val glow: String
    val distortion: String
    val presetOriginal: String
    val presetCinemaTeal: String
    val presetVintage: String
    val presetNoir: String
    val presetCyberpunk: String
    val presetGoldenHour: String
    val presetVividHdr: String
    val presetCoolMoody: String

    // Chroma Key, Mask, Blend
    val enableChromaKey: String
    val keyColor: String
    val greenScreen: String
    val blueScreen: String
    val similarity: String
    val smoothness: String
    val maskCircle: String
    val maskRounded: String
    val maskSplit: String
    val maskVignette: String
    val blendNormal: String
    val blendScreen: String
    val blendMultiply: String
    val blendOverlay: String

    // Keyframes & Transform
    val positionX: String
    val positionY: String
    val scale: String
    val rotation: String
    val opacity: String
    val addKeyframe: String
    val removeKeyframe: String
    val easing: String
    val easingLinear: String
    val easingEaseIn: String
    val easingEaseOut: String
    val easingEaseInOut: String
    val keyframesCount: String
    val keyframeAddedAt: String

    // Transitions
    val transitionNone: String
    val transitionFadeBlack: String
    val transitionDissolve: String
    val transitionSlideLeft: String
    val transitionZoomIn: String
    val transitionDuration: String

    // Text & Subtitles
    val addTitle: String
    val addSubtitle: String
    val enterTextHint: String
    val fontSize: String
    val textColor: String
    val backgroundBox: String
    val boldText: String
    val animation: String
    val animNone: String
    val animFade: String
    val animSlideUp: String
    val animZoomPop: String
    val animPulse: String
    val startTime: String
    val duration: String
    val subtitleBadge: String
    val noTextOverlays: String

    // Audio Studio
    val volume: String
    val mute: String
    val fadeIn: String
    val fadeOut: String
    val equalizer: String
    val eqBass: String
    val eqLowMid: String
    val eqMid: String
    val eqHighMid: String
    val eqTreble: String
    val noiseReduction: String
    val voiceOver: String
    val voiceOverHint: String
    val micPermissionDenied: String
    val recordingVoiceOver: String
    val stopAndAddToTimeline: String
    val importAudioFile: String
    val silenceDetection: String
    val detectSilenceBtn: String
    val detectingSilence: String
    val noSilenceFound: String
    val silentSegmentsFound: String
    val jumpToSegment: String
    val cutSilenceNote: String

    // AI Studio & Smart Analysis
    val aiStudioTitle: String
    val aiSubtitlesTitle: String
    val aiSubtitlesDesc: String
    val aiSubtitlesHint: String
    val generateSubtitlesBtn: String
    val addSubtitlesToTimeline: String
    val aiEnhanceTitle: String
    val aiEnhanceDesc: String
    val analyzeFrameBtn: String
    val applySuggestedGrading: String
    val sceneDetectionTitle: String
    val detectScenesBtn: String
    val detectingScenes: String
    val scenesFound: String
    val noScenesFound: String
    val nanoBananaTitle: String
    val nanoBananaDesc: String
    val nanoBananaPromptHint: String
    val generateAssetBtn: String
    val addGeneratedToTimeline: String
    val generatingImageWait: String
    val aiSuggestions: String
    val liveApiGuideTitle: String
    val liveApiGuideBtn: String
    val liveApiGuideBody: String
    val editingTip: String

    // Export Studio
    val exportStudioTitle: String
    val exportSettings: String
    val bitrate: String
    val estimatedSize: String
    val deviceCapabilities: String
    val supported4k: String
    val unsupported4k: String
    val startExport: String
    val cancelExport: String
    val exportingProgress: String
    val exportSuccessTitle: String
    val exportSuccessDesc: String
    val savedToGallery: String
    val saveToGalleryBtn: String
    val exportFailedTitle: String
    val exportEmptyTimelineError: String
    val encodingEngine: String
    val audioMixActive: String
    val overlaysBurnIn: String
    val shadersActive: String
    val openExportedVideo: String

    // Settings
    val languageSetting: String
    val arabicDefault: String
    val englishOptional: String
    val autosaveSetting: String
    val autosaveDesc: String
    val defaultFpsSetting: String
    val hardwareInfo: String
    val storageUsage: String
    val clearCache: String
    val cacheCleared: String
    val aboutStudio: String
    val versionLabel: String
    val noAdsNote: String

    // Feedback Messages
    val mediaImportedCount: String
    val mediaImportError: String
    val projectExportedSuccess: String
    val projectImportedSuccess: String
    val projectImportFailed: String
    val voiceOverSaved: String
    val cannotSplitHere: String
    val cannotMergeLast: String
    val mergedSuccess: String
    val clipReordered: String
    val reverseComplete: String
    val noTimelineClipsToAnalyze: String
    val addMediaFirst: String
}

object ArabicStrings : AppStrings {
    override val appName = "ProCut Studio"
    override val appTagline = "استوديو تحرير الفيديو والمؤثرات البصرية الاحترافي"
    override val projects = "المشاريع"
    override val mediaLibrary = "مكتبة الوسائط"
    override val settings = "الإعدادات"
    override val editor = "المحرر"
    override val exportVideo = "تصدير الفيديو"

    override val ok = "حسناً"
    override val cancel = "إلغاء"
    override val confirm = "تأكيد"
    override val save = "حفظ"
    override val saved = "تم الحفظ"
    override val saving = "جارٍ الحفظ..."
    override val delete = "حذف"
    override val rename = "إعادة تسمية"
    override val duplicate = "تكرار"
    override val edit = "تعديل"
    override val close = "إغلاق"
    override val back = "رجوع"
    override val apply = "تطبيق"
    override val reset = "إعادة ضبط"
    override val add = "إضافة"
    override val share = "مشاركة"
    override val play = "تشغيل"
    override val pause = "إيقاف مؤقت"
    override val stop = "إيقاف"
    override val record = "تسجيل"
    override val recording = "جارٍ التسجيل"
    override val retry = "إعادة المحاولة"
    override val done = "تم"
    override val errorTitle = "حدث خطأ"
    override val loading = "جارٍ التحميل..."
    override val processing = "جارٍ المعالجة..."
    override val enabled = "مفعّل"
    override val disabled = "معطّل"
    override val none = "بدون"
    override val original = "الأصلي"

    override val newProject = "مشروع جديد"
    override val importProject = "استيراد مشروع"
    override val exportProjectFile = "تصدير ملف المشروع"
    override val importMedia = "استيراد الوسائط"
    override val yourProjects = "مشاريعك"
    override val noProjectsTitle = "ابدأ أول إنتاج سينمائي لك"
    override val noProjectsDesc = "أنشئ مشروعاً جديداً واستورد مقاطع الفيديو والصور والصوت لتحريرها بخط زمني احترافي ومؤثرات OpenGL حقيقية."
    override val createFirstProject = "إنشاء مشروع جديد"
    override val projectName = "اسم المشروع"
    override val projectNameHint = "مثال: إعلان المنتج الجديد"
    override val aspectRatio = "نسبة العرض"
    override val frameRate = "معدل الإطارات"
    override val resolution = "الدقة"
    override val clipsCount = "مقاطع"
    override val lastEdited = "آخر تعديل"
    override val deleteProjectConfirmTitle = "حذف المشروع نهائياً؟"
    override val deleteProjectConfirmMsg = "سيتم حذف المشروع وبيانات الخط الزمني الخاصة به. لا يمكن التراجع عن هذه العملية."
    override val recoveryBannerTitle = "يوجد مشروع محفوظ تلقائياً وجاهز للاستعادة"
    override val recoveryBannerAction = "استكمال التحرير"
    override val recentMedia = "ملفات الوسائط المحفوظة"
    override val noMediaTitle = "مكتبة الوسائط فارغة"
    override val noMediaDesc = "استورد مقاطع فيديو أو صوراً أو ملفات صوتية من جهازك لاستخدامها داخل مشاريعك دون الحاجة للإنترنت."
    override val totalProjects = "المشاريع"
    override val totalMedia = "الوسائط"
    override val engineStatus = "محرك المعالجة"
    override val hardwareGpuReady = "Media3 + OpenGL جاهز"

    override val undo = "تراجع"
    override val redo = "إعادة"
    override val timeline = "الخط الزمني"
    override val effects = "المؤثرات"
    override val transitions = "الانتقالات"
    override val layers = "الطبقات"
    override val keyframes = "الإطارات المفتاحية"
    override val audio = "الصوت"
    override val text = "النصوص"
    override val colorCorrection = "تصحيح الألوان"
    override val chromaKey = "الكروما الخضراء"
    override val masking = "الأقنعة"
    override val blendMode = "نمط المزج"
    override val transform = "التحويل والحركة"
    override val aiTools = "الذكاء الاصطناعي"
    override val clipTools = "المقطع"

    override val split = "تقسيم"
    override val trim = "قص الأطراف"
    override val trimStart = "بداية القص"
    override val trimEnd = "نهاية القص"
    override val cropZoom = "التكبير والقص"
    override val mergeNext = "دمج مع التالي"
    override val moveEarlier = "تحريك قبل"
    override val moveLater = "تحريك بعد"
    override val speed = "السرعة"
    override val slowMotion = "حركة بطيئة"
    override val reverseVideo = "عكس الفيديو"
    override val reversingProgress = "جارٍ عكس إطارات الفيديو..."
    override val reverseMaxDurationError = "يدعم عكس الفيديو الحقيقي المقاطع حتى 15 ثانية حفاظاً على ذاكرة الجهاز."
    override val extractAudio = "استخراج الصوت"
    override val audioExtractedSuccess = "تم استخراج مسار الصوت وإضافته للخط الزمني"
    override val noAudioTrackFound = "هذا المقطع لا يحتوي على مسار صوتي"
    override val selectClipFirst = "اختر مقطعاً من الخط الزمني أولاً"
    override val addVideoOrImageHint = "اضغط على استيراد الوسائط لإضافة فيديو أو صورة"
    override val emptyPreviewTitle = "الخط الزمني فارغ"
    override val emptyPreviewDesc = "استورد فيديو أو صورة أو أنشئ خلفية باستخدام Nano Banana لبدء المونتاج الفوري"
    override val frameBack = "إطار سابق"
    override val frameForward = "إطار تالٍ"
    override val zoomIn = "تكبير الخط الزمني"
    override val zoomOut = "تصغير الخط الزمني"

    override val trackVideo = "فيديو"
    override val trackText = "نصوص"
    override val trackAudioClip = "صوت 1"
    override val trackAudioVoice = "صوت 2"

    override val presets = "الفلاتر السينمائية"
    override val brightness = "السطوع"
    override val contrast = "التباين"
    override val saturation = "التشبع اللوني"
    override val warmth = "الدفء اللوني"
    override val tint = "الصبغة"
    override val exposure = "التعريض"
    override val vignette = "تعتيم الأطراف"
    override val blur = "الضبابية"
    override val glow = "التوهج"
    override val distortion = "تشويه لوني"
    override val presetOriginal = "أصلي"
    override val presetCinemaTeal = "سينمائي"
    override val presetVintage = "عتيق"
    override val presetNoir = "أبيض وأسود"
    override val presetCyberpunk = "نيون"
    override val presetGoldenHour = "الساعة الذهبية"
    override val presetVividHdr = "حيوي HDR"
    override val presetCoolMoody = "بارد درامي"

    override val enableChromaKey = "تفعيل عزل الخلفية (Chroma Key)"
    override val keyColor = "لون العزل"
    override val greenScreen = "شاشة خضراء"
    override val blueScreen = "شاشة زرقاء"
    override val similarity = "نطاق التشابه"
    override val smoothness = "نعومة الحواف"
    override val maskCircle = "دائرة"
    override val maskRounded = "مستطيل دائري"
    override val maskSplit = "انقسام أفقي"
    override val maskVignette = "إطار ناعم"
    override val blendNormal = "عادي"
    override val blendScreen = "تفتيح (Screen)"
    override val blendMultiply = "ضرب (Multiply)"
    override val blendOverlay = "تراكب (Overlay)"

    override val positionX = "الموضع الأفقي X"
    override val positionY = "الموضع العمودي Y"
    override val scale = "الحجم (Scale)"
    override val rotation = "الدوران"
    override val opacity = "الشفافية"
    override val addKeyframe = "إضافة إطار مفتاحي"
    override val removeKeyframe = "حذف الإطار"
    override val easing = "منحنى الحركة"
    override val easingLinear = "خطي"
    override val easingEaseIn = "دخول ناعم"
    override val easingEaseOut = "خروج ناعم"
    override val easingEaseInOut = "ناعم مزدوج"
    override val keyframesCount = "إطارات مفتاحية"
    override val keyframeAddedAt = "تم تثبيت إطار مفتاحي عند"

    override val transitionNone = "بدون"
    override val transitionFadeBlack = "تلاشي أسود"
    override val transitionDissolve = "ذوبان متقاطع"
    override val transitionSlideLeft = "انزلاق"
    override val transitionZoomIn = "تكبير سريع"
    override val transitionDuration = "مدة الانتقال"

    override val addTitle = "إضافة عنوان متحرك"
    override val addSubtitle = "إضافة ترجمة"
    override val enterTextHint = "اكتب النص العربي أو الإنجليزي هنا..."
    override val fontSize = "حجم الخط"
    override val textColor = "لون النص"
    override val backgroundBox = "خلفية خلف النص"
    override val boldText = "خط عريض"
    override val animation = "حركة النص"
    override val animNone = "ثابت"
    override val animFade = "تلاشي"
    override val animSlideUp = "انزلاق للأعلى"
    override val animZoomPop = "ظهور بتكبير"
    override val animPulse = "نبض مضيء"
    override val startTime = "وقت البدء"
    override val duration = "المدة"
    override val subtitleBadge = "ترجمة"
    override val noTextOverlays = "لا توجد نصوص أو ترجمات بعد. أضف عنواناً أو استخدم الذكاء الاصطناعي لتوليد الترجمة."

    override val volume = "مستوى الصوت"
    override val mute = "كتم الصوت"
    override val fadeIn = "دخول تدريجي"
    override val fadeOut = "خروج تدريجي"
    override val equalizer = "معادل الصوت (5 نطاقات)"
    override val eqBass = "جهير"
    override val eqLowMid = "متوسط منخفض"
    override val eqMid = "متوسط"
    override val eqHighMid = "متوسط عالٍ"
    override val eqTreble = "حاد"
    override val noiseReduction = "تقليل الضوضاء (Noise Gate)"
    override val voiceOver = "تسجيل التعليق الصوتي"
    override val voiceOverHint = "سجّل صوتك مباشرة ليُضاف تلقائياً إلى المسار الصوتي الثاني عند مؤشر التشغيل."
    override val micPermissionDenied = "يرجى منح صلاحية الميكروفون لتسجيل التعليق الصوتي."
    override val recordingVoiceOver = "جارٍ تسجيل التعليق الصوتي..."
    override val stopAndAddToTimeline = "إيقاف وإضافة للخط الزمني"
    override val importAudioFile = "استيراد ملف صوتي"
    override val silenceDetection = "اكتشاف الصمت التلقائي"
    override val detectSilenceBtn = "تحليل الصوت واكتشاف الصمت"
    override val detectingSilence = "جارٍ تحليل موجات PCM الصوتية..."
    override val noSilenceFound = "لم يتم العثور على فترات صمت طويلة في المقطع المحدد."
    override val silentSegmentsFound = "فترات صمت مكتشفة"
    override val jumpToSegment = "انتقال"
    override val cutSilenceNote = "تم تحليل الصوت الفعلي داخل الجهاز عبر MediaCodec"

    override val aiStudioTitle = "أدوات الذكاء الاصطناعي"
    override val aiSubtitlesTitle = "توليد الترجمة والعناوين تلقائياً"
    override val aiSubtitlesDesc = "أدخل فكرة الفيديو أو نص الكلام ليقوم Gemini بتقسيمه إلى ترجمات زمنية احترافية قابلة للإضافة والحرق في الفيديو."
    override val aiSubtitlesHint = "اكتب نص الكلام أو وصف المشاهد لتوليد الترجمة..."
    override val generateSubtitlesBtn = "توليد الترجمة بـ Gemini"
    override val addSubtitlesToTimeline = "إضافة جميع الترجمات للخط الزمني"
    override val aiEnhanceTitle = "تحليل المشهد وتصحيح الألوان الذكي"
    override val aiEnhanceDesc = "يستخرج إطاراً حقيقياً من الفيديو ويرسله إلى Gemini Vision لاقتراح أفضل إعدادات الألوان والتعديلات السينمائية."
    override val analyzeFrameBtn = "تحليل الإطار الحالي ذكياً"
    override val applySuggestedGrading = "تطبيق تصحيح الألوان المقترح"
    override val sceneDetectionTitle = "اكتشاف المشاهد وتغييرات اللقطات"
    override val detectScenesBtn = "فحص المقطع واكتشاف اللقطات"
    override val detectingScenes = "جارٍ تحليل تباين الإطارات..."
    override val scenesFound = "مشاهد مكتشفة"
    override val noScenesFound = "لم يتم رصد انتقالات مشهدية حادة في هذا المقطع."
    override val nanoBananaTitle = "توليد خلفيات وعناصر بصرية (Nano Banana)"
    override val nanoBananaDesc = "أنشئ خلفيات سينمائية أو بطاقات عنوان أصلية عبر نموذج gemini-nano-banana-2.1 وأضفها مباشرة للخط الزمني."
    override val nanoBananaPromptHint = "مثال: خلفية استوديو داكنة بإضاءة بنفسجية وزرقاء سينمائية..."
    override val generateAssetBtn = "توليد صورة بـ Nano Banana"
    override val addGeneratedToTimeline = "إضافة الصورة للخط الزمني"
    override val generatingImageWait = "جارٍ توليد الصورة (قد يستغرق 30-60 ثانية)..."
    override val aiSuggestions = "اقتراحات المونتاج"
    override val liveApiGuideTitle = "دليل دمج Live API و Nano Banana"
    override val liveApiGuideBtn = "كيف يعمل Live API و Nano Banana؟"
    override val liveApiGuideBody = "• تم دمج نموذج Nano Banana (gemini-nano-banana-2.1) فعلياً داخل التطبيق عبر Firebase AI Logic بدون الحاجة لمفتاح API.\n• لإضافة البث الصوتي/المرئي المباشر (Gemini Live API)، يمكنك ترقية ميزة التعليق الصوتي إلى جلسة WebSocket ثنائية الاتجاه (firebase.ai.liveGenerativeModel) لإعطاء توجيهات مونتاج فورية بالصوت أو تحليل لقطات الكاميرا لحظياً أثناء التسجيل.\n• للتخصيص المتقدم لنموذج Nano Banana، غيّر AspectRatio أو ImageSize داخل ImageConfig.builder() أو استخدم gemini-3-pro-image لنتائج احترافية أعلى."
    override val editingTip = "نصيحة مونتاج"

    override val exportStudioTitle = "استوديو التصدير"
    override val exportSettings = "إعدادات التصدير (MP4 / H.264)"
    override val bitrate = "معدل البت (Bitrate)"
    override val estimatedSize = "الحجم التقديري"
    override val deviceCapabilities = "قدرات العتاد على جهازك"
    override val supported4k = "دعم 4K UHD متوفر"
    override val unsupported4k = "4K غير مدعوم على مشفر هذا الجهاز (يفضّل 1080p)"
    override val startExport = "بدء التصدير الحقيقي"
    override val cancelExport = "إلغاء التصدير"
    override val exportingProgress = "جارٍ ترميز الفيديو وتطبيق المؤثرات..."
    override val exportSuccessTitle = "تم تصدير الفيديو بنجاح!"
    override val exportSuccessDesc = "تم إنشاء ملف MP4 حقيقي والتحقق من سلامته على الجهاز."
    override val savedToGallery = "تم الحفظ في معرض الصور (Movies/ProCutStudio)"
    override val saveToGalleryBtn = "حفظ في المعرض"
    override val exportFailedTitle = "تعذر تصدير الفيديو"
    override val exportEmptyTimelineError = "أضف مقطع فيديو أو صورة واحدة على الأقل قبل التصدير."
    override val encodingEngine = "محرك الترميز: Media3 Transformer + OpenGL"
    override val audioMixActive = "معالجة الصوت و EQ نشطة"
    override val overlaysBurnIn = "حرق النصوص والترجمات نشط"
    override val shadersActive = "فلاتر OpenGL ES نشطة"
    override val openExportedVideo = "تشغيل الفيديو"

    override val languageSetting = "لغة التطبيق"
    override val arabicDefault = "العربية (الافتراضية - RTL)"
    override val englishOptional = "English (LTR)"
    override val autosaveSetting = "الحفظ التلقائي"
    override val autosaveDesc = "حفظ تعديلات الخط الزمني تلقائياً داخل قاعدة بيانات Room المحلية."
    override val defaultFpsSetting = "معدل الإطارات الافتراضي للمشاريع الجديدة"
    override val hardwareInfo = "معلومات المعالجة والعتاد"
    override val storageUsage = "مساحة الوسائط والتصدير"
    override val clearCache = "مسح الملفات المؤقتة"
    override val cacheCleared = "تم تنظيف الملفات المؤقتة بنجاح"
    override val aboutStudio = "حول ProCut Studio"
    override val versionLabel = "الإصدار 1.0 • بدون إعلانات • يعمل دون إنترنت"
    override val noAdsNote = "جميع أدوات المونتاج الأساسية والتصدير تعمل محلياً بالكامل بدون اشتراكات أو إعلانات."

    override val mediaImportedCount = "تم استيراد %d ملف بنجاح"
    override val mediaImportError = "فشل استيراد الملف المحدد"
    override val projectExportedSuccess = "تم تصدير ملف المشروع بنجاح"
    override val projectImportedSuccess = "تم استيراد المشروع بنجاح"
    override val projectImportFailed = "تعذر قراءة ملف المشروع المحدد"
    override val voiceOverSaved = "تم حفظ التعليق الصوتي وإضافته للخط الزمني"
    override val cannotSplitHere = "حرّك مؤشر التشغيل إلى داخل المقطع لتقسيمه"
    override val cannotMergeLast = "لا يوجد مقطع تالٍ لدمجه مع المقطع الحالي"
    override val mergedSuccess = "تم دمج المقطعين بنجاح"
    override val clipReordered = "تم تغيير ترتيب المقطع"
    override val reverseComplete = "تم عكس الفيديو وإضافته بنجاح"
    override val noTimelineClipsToAnalyze = "أضف مقطع فيديو أولاً لإجراء التحليل"
    override val addMediaFirst = "استورد وسائط أولاً لتتمكن من استخدام هذه الأداة"
}

object EnglishStrings : AppStrings {
    override val appName = "ProCut Studio"
    override val appTagline = "Pro Video Editing & Visual Effects Studio"
    override val projects = "Projects"
    override val mediaLibrary = "Media Library"
    override val settings = "Settings"
    override val editor = "Editor"
    override val exportVideo = "Export Video"

    override val ok = "OK"
    override val cancel = "Cancel"
    override val confirm = "Confirm"
    override val save = "Save"
    override val saved = "Saved"
    override val saving = "Saving..."
    override val delete = "Delete"
    override val rename = "Rename"
    override val duplicate = "Duplicate"
    override val edit = "Edit"
    override val close = "Close"
    override val back = "Back"
    override val apply = "Apply"
    override val reset = "Reset"
    override val add = "Add"
    override val share = "Share"
    override val play = "Play"
    override val pause = "Pause"
    override val stop = "Stop"
    override val record = "Record"
    override val recording = "Recording"
    override val retry = "Retry"
    override val done = "Done"
    override val errorTitle = "Error"
    override val loading = "Loading..."
    override val processing = "Processing..."
    override val enabled = "Enabled"
    override val disabled = "Disabled"
    override val none = "None"
    override val original = "Original"

    override val newProject = "New Project"
    override val importProject = "Import Project"
    override val exportProjectFile = "Export Project File"
    override val importMedia = "Import Media"
    override val yourProjects = "Your Projects"
    override val noProjectsTitle = "Start your first production"
    override val noProjectsDesc = "Create a project and import videos, photos, and audio to edit on a real multi-track timeline with OpenGL effects."
    override val createFirstProject = "Create New Project"
    override val projectName = "Project Name"
    override val projectNameHint = "e.g., Product Launch Teaser"
    override val aspectRatio = "Aspect Ratio"
    override val frameRate = "Frame Rate"
    override val resolution = "Resolution"
    override val clipsCount = "clips"
    override val lastEdited = "Last edited"
    override val deleteProjectConfirmTitle = "Delete project permanently?"
    override val deleteProjectConfirmMsg = "This project and its timeline data will be deleted. This action cannot be undone."
    override val recoveryBannerTitle = "An autosaved project is ready to resume"
    override val recoveryBannerAction = "Resume Editing"
    override val recentMedia = "Imported Media Library"
    override val noMediaTitle = "Media library is empty"
    override val noMediaDesc = "Import videos, photos, or audio tracks from your device for reliable offline editing."
    override val totalProjects = "Projects"
    override val totalMedia = "Media"
    override val engineStatus = "Render Engine"
    override val hardwareGpuReady = "Media3 + OpenGL Ready"

    override val undo = "Undo"
    override val redo = "Redo"
    override val timeline = "Timeline"
    override val effects = "Effects"
    override val transitions = "Transitions"
    override val layers = "Layers"
    override val keyframes = "Keyframes"
    override val audio = "Audio"
    override val text = "Text"
    override val colorCorrection = "Color Correction"
    override val chromaKey = "Chroma Key"
    override val masking = "Masking"
    override val blendMode = "Blend Mode"
    override val transform = "Transform"
    override val aiTools = "AI Tools"
    override val clipTools = "Clip"

    override val split = "Split"
    override val trim = "Trim"
    override val trimStart = "Trim Start"
    override val trimEnd = "Trim End"
    override val cropZoom = "Crop & Zoom"
    override val mergeNext = "Merge Next"
    override val moveEarlier = "Move Earlier"
    override val moveLater = "Move Later"
    override val speed = "Speed"
    override val slowMotion = "Slow Motion"
    override val reverseVideo = "Reverse Video"
    override val reversingProgress = "Reversing video frames..."
    override val reverseMaxDurationError = "Real frame-by-frame reverse supports clips up to 15s to protect device memory."
    override val extractAudio = "Extract Audio"
    override val audioExtractedSuccess = "Audio track extracted and added to timeline"
    override val noAudioTrackFound = "This clip contains no audio track"
    override val selectClipFirst = "Select a clip on the timeline first"
    override val addVideoOrImageHint = "Tap Import Media to add a video or photo"
    override val emptyPreviewTitle = "Timeline is empty"
    override val emptyPreviewDesc = "Import a video/photo or generate a backdrop with Nano Banana to start editing"
    override val frameBack = "Prev Frame"
    override val frameForward = "Next Frame"
    override val zoomIn = "Zoom In"
    override val zoomOut = "Zoom Out"

    override val trackVideo = "Video"
    override val trackText = "Text"
    override val trackAudioClip = "Audio 1"
    override val trackAudioVoice = "Audio 2"

    override val presets = "Cinema Presets"
    override val brightness = "Brightness"
    override val contrast = "Contrast"
    override val saturation = "Saturation"
    override val warmth = "Warmth"
    override val tint = "Tint"
    override val exposure = "Exposure"
    override val vignette = "Vignette"
    override val blur = "Blur"
    override val glow = "Glow"
    override val distortion = "Chromatic Shift"
    override val presetOriginal = "Original"
    override val presetCinemaTeal = "Teal & Orange"
    override val presetVintage = "Vintage"
    override val presetNoir = "Noir B&W"
    override val presetCyberpunk = "Cyberpunk"
    override val presetGoldenHour = "Golden Hour"
    override val presetVividHdr = "Vivid HDR"
    override val presetCoolMoody = "Cool Moody"

    override val enableChromaKey = "Enable Chroma Key"
    override val keyColor = "Key Color"
    override val greenScreen = "Green Screen"
    override val blueScreen = "Blue Screen"
    override val similarity = "Similarity"
    override val smoothness = "Smoothness"
    override val maskCircle = "Circle"
    override val maskRounded = "Rounded Rect"
    override val maskSplit = "Horizontal Split"
    override val maskVignette = "Soft Vignette"
    override val blendNormal = "Normal"
    override val blendScreen = "Screen"
    override val blendMultiply = "Multiply"
    override val blendOverlay = "Overlay"

    override val positionX = "Position X"
    override val positionY = "Position Y"
    override val scale = "Scale"
    override val rotation = "Rotation"
    override val opacity = "Opacity"
    override val addKeyframe = "Add Keyframe"
    override val removeKeyframe = "Remove Keyframe"
    override val easing = "Easing"
    override val easingLinear = "Linear"
    override val easingEaseIn = "Ease In"
    override val easingEaseOut = "Ease Out"
    override val easingEaseInOut = "Ease In-Out"
    override val keyframesCount = "keyframes"
    override val keyframeAddedAt = "Keyframe set at"

    override val transitionNone = "None"
    override val transitionFadeBlack = "Fade Black"
    override val transitionDissolve = "Dissolve"
    override val transitionSlideLeft = "Slide"
    override val transitionZoomIn = "Zoom In"
    override val transitionDuration = "Transition Duration"

    override val addTitle = "Add Animated Title"
    override val addSubtitle = "Add Subtitle"
    override val enterTextHint = "Enter Arabic or English text..."
    override val fontSize = "Font Size"
    override val textColor = "Text Color"
    override val backgroundBox = "Background Pill"
    override val boldText = "Bold"
    override val animation = "Animation"
    override val animNone = "Static"
    override val animFade = "Fade"
    override val animSlideUp = "Slide Up"
    override val animZoomPop = "Zoom Pop"
    override val animPulse = "Glow Pulse"
    override val startTime = "Start Time"
    override val duration = "Duration"
    override val subtitleBadge = "Subtitle"
    override val noTextOverlays = "No titles or subtitles yet. Add one or use AI to generate captions."

    override val volume = "Volume"
    override val mute = "Mute"
    override val fadeIn = "Fade In"
    override val fadeOut = "Fade Out"
    override val equalizer = "5-Band Equalizer"
    override val eqBass = "Bass"
    override val eqLowMid = "Low Mid"
    override val eqMid = "Mid"
    override val eqHighMid = "High Mid"
    override val eqTreble = "Treble"
    override val noiseReduction = "Noise Reduction (Gate)"
    override val voiceOver = "Voice-Over Recorder"
    override val voiceOverHint = "Record directly onto Track A2 starting at the current playhead."
    override val micPermissionDenied = "Please grant microphone permission to record voice-over."
    override val recordingVoiceOver = "Recording voice-over..."
    override val stopAndAddToTimeline = "Stop & Add to Timeline"
    override val importAudioFile = "Import Audio File"
    override val silenceDetection = "Auto Silence Detection"
    override val detectSilenceBtn = "Analyze Audio for Silence"
    override val detectingSilence = "Analyzing PCM waveform energy..."
    override val noSilenceFound = "No extended silent segments detected."
    override val silentSegmentsFound = "silent segments"
    override val jumpToSegment = "Jump"
    override val cutSilenceNote = "Analyzed locally on-device using MediaCodec PCM decoding"

    override val aiStudioTitle = "AI Tools"
    override val aiSubtitlesTitle = "Auto Subtitles & Captions"
    override val aiSubtitlesDesc = "Provide your script or scene topic and Gemini will generate timed subtitle blocks you can burn directly into your video."
    override val aiSubtitlesHint = "Enter speech transcript or scene description..."
    override val generateSubtitlesBtn = "Generate with Gemini"
    override val addSubtitlesToTimeline = "Add All to Timeline"
    override val aiEnhanceTitle = "Smart Frame & Color Analysis"
    override val aiEnhanceDesc = "Extracts a real frame from the selected clip and sends it to Gemini Vision for cinematic color grading recommendations."
    override val analyzeFrameBtn = "Analyze Current Frame"
    override val applySuggestedGrading = "Apply Suggested Grading"
    override val sceneDetectionTitle = "Smart Scene Detection"
    override val detectScenesBtn = "Scan Clip for Scene Cuts"
    override val detectingScenes = "Comparing frame histograms..."
    override val scenesFound = "scenes detected"
    override val noScenesFound = "No sharp scene changes detected in this clip."
    override val nanoBananaTitle = "Generate Visual Assets (Nano Banana)"
    override val nanoBananaDesc = "Create custom cinema backdrops or title cards using gemini-nano-banana-2.1 and drop them straight onto your timeline."
    override val nanoBananaPromptHint = "e.g., Dark studio backdrop with glowing violet and blue volumetric light..."
    override val generateAssetBtn = "Generate with Nano Banana"
    override val addGeneratedToTimeline = "Add Image to Timeline"
    override val generatingImageWait = "Generating image (may take 30-60s)..."
    override val aiSuggestions = "Editing Suggestions"
    override val liveApiGuideTitle = "Live API & Nano Banana Guide"
    override val liveApiGuideBtn = "How to use Live API & Nano Banana?"
    override val liveApiGuideBody = "• Nano Banana (gemini-nano-banana-2.1) is already wired live via Firebase AI Logic with no API key required.\n• To upgrade to Gemini Live API for real-time voice-guided editing or live camera feedback, use Firebase.ai.liveGenerativeModel(...) over bidirectional streaming audio/video.\n• For higher-resolution Nano Banana outputs or alternate ratios, customize ImageConfig.builder().setAspectRatio(...) or switch to gemini-3-pro-image."
    override val editingTip = "Editing Tip"

    override val exportStudioTitle = "Export Studio"
    override val exportSettings = "Export Settings (MP4 / H.264)"
    override val bitrate = "Bitrate"
    override val estimatedSize = "Estimated Size"
    override val deviceCapabilities = "Hardware Capabilities"
    override val supported4k = "4K UHD Supported"
    override val unsupported4k = "4K encoder unavailable on this device (1080p recommended)"
    override val startExport = "Start Real Export"
    override val cancelExport = "Cancel Export"
    override val exportingProgress = "Encoding video & applying shaders..."
    override val exportSuccessTitle = "Video Exported Successfully!"
    override val exportSuccessDesc = "A real MP4 file was generated and verified on disk."
    override val savedToGallery = "Saved to Gallery (Movies/ProCutStudio)"
    override val saveToGalleryBtn = "Save to Gallery"
    override val exportFailedTitle = "Export Failed"
    override val exportEmptyTimelineError = "Add at least one video or image clip before exporting."
    override val encodingEngine = "Engine: Media3 Transformer + OpenGL"
    override val audioMixActive = "Audio Mix & EQ Active"
    override val overlaysBurnIn = "Text & Subtitle Burn-in Active"
    override val shadersActive = "OpenGL ES Shaders Active"
    override val openExportedVideo = "Play Video"

    override val languageSetting = "App Language"
    override val arabicDefault = "العربية (Default - RTL)"
    override val englishOptional = "English (LTR)"
    override val autosaveSetting = "Autosave"
    override val autosaveDesc = "Automatically save every timeline edit to the local Room database."
    override val defaultFpsSetting = "Default FPS for New Projects"
    override val hardwareInfo = "Hardware & Processing Info"
    override val storageUsage = "Media & Export Storage"
    override val clearCache = "Clear Temp Cache"
    override val cacheCleared = "Temporary cache cleared"
    override val aboutStudio = "About ProCut Studio"
    override val versionLabel = "Version 1.0 • Ad-free • Offline-first"
    override val noAdsNote = "All core editing and export tools run completely locally with zero subscriptions or ads."

    override val mediaImportedCount = "Imported %d file(s)"
    override val mediaImportError = "Failed to import selected media"
    override val projectExportedSuccess = "Project file exported successfully"
    override val projectImportedSuccess = "Project imported successfully"
    override val projectImportFailed = "Failed to read the selected project file"
    override val voiceOverSaved = "Voice-over saved and added to timeline"
    override val cannotSplitHere = "Move the playhead inside the selected clip to split"
    override val cannotMergeLast = "No next clip available to merge"
    override val mergedSuccess = "Merged clips successfully"
    override val clipReordered = "Clip order updated"
    override val reverseComplete = "Video reversed and added successfully"
    override val noTimelineClipsToAnalyze = "Add a video clip first to analyze"
    override val addMediaFirst = "Import media first to use this tool"
}

fun stringsForLanguage(language: AppLanguage): AppStrings =
    if (language == AppLanguage.AR) ArabicStrings else EnglishStrings

val LocalAppLanguage = staticCompositionLocalOf { AppLanguage.AR }
val LocalAppStrings = staticCompositionLocalOf<AppStrings> { ArabicStrings }
