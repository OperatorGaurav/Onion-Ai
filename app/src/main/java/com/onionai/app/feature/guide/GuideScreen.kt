@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.onionai.app.feature.guide

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Forest = Color(0xFF075B32)
private val DeepForest = Color(0xFF06381D)
private val Pale = Color(0xFFEAF3D8)
private val Cream = Color(0xFFFAF7EF)
private val GuideCards = listOf(
    GuideCard("🚀", "Getting Started", "Learn the basics", "शुरुआत करें", "बुनियादी बातें जानें", listOf("OnionAI helps you record onion inspection sessions on this device.", "Use Home to begin or resume an inspection and find recent activity.", "A session can include multiple captured onion images.", "OnionAI एक ही डिवाइस पर प्याज निरीक्षण सत्र दर्ज करने में मदद करता है।", "निरीक्षण शुरू करने या फिर से खोलने और हाल की गतिविधि देखने के लिए होम खोलें।", "एक सत्र में प्याज की कई तस्वीरें हो सकती हैं।")),
    GuideCard("📷", "Capture Images", "Tips & best practices", "तस्वीरें लें", "सुझाव और अच्छे तरीके", listOf("Keep the whole onion visible and hold the camera steady.", "Use even light; avoid glare, deep shadows and busy backgrounds.", "Keep a consistent distance and angle. Review each capture before continuing.", "पूरा प्याज फ्रेम में रखें और कैमरा स्थिर रखें।", "समान रोशनी चुनें; चमक, गहरी छाया और व्यस्त पृष्ठभूमि से बचें।", "दूरी और कोण समान रखें। आगे बढ़ने से पहले तस्वीर देखें।")),
    GuideCard("⚙️", "Settings Guide", "Learn to customize your app.", "सेटिंग गाइड", "ऐप को अपनी पसंद से सेट करना सीखें।", emptyList()),
    GuideCard("📊", "Understanding Results", "Know what it means", "परिणाम समझें", "इसका अर्थ जानें", listOf("The current result screen shows sample values. They are not measured from your onion.", "No supported grade categories, measurements or confidence scores are currently produced by the model.", "मौजूदा परिणाम स्क्रीन नमूना मान दिखाती है। ये आपके प्याज से मापे हुए नहीं हैं।", "मॉडल अभी ग्रेड श्रेणियाँ, माप या भरोसे के स्कोर नहीं देता।")),
    GuideCard("📄", "Reports & History", "View and export", "रिपोर्ट और इतिहास", "देखें और निर्यात करें", listOf("Completed inspection sessions appear in History and can have local reports.", "Reports can be exported as PDF, DOCX or JPG, or shared using Android's share sheet.", "पूरे किए गए निरीक्षण इतिहास में दिखते हैं और उनकी स्थानीय रिपोर्ट हो सकती है।", "रिपोर्ट PDF, DOCX या JPG में निर्यात की जा सकती है, या Android शेयर विकल्प से साझा की जा सकती है।")),
    GuideCard("❓", "FAQs & Help", "Get answers", "सामान्य सवाल", "जवाब पाएँ", listOf("Check camera permission, lighting and available device storage if something goes wrong.", "कैमरा अनुमति, रोशनी और डिवाइस की खाली जगह जाँचें।"))
)

private data class GuideCard(val emoji: String, val title: String, val subtitle: String, val hiTitle: String, val hiSubtitle: String, val body: List<String>)
private data class Faq(val question: String, val answer: String, val hiQuestion: String, val hiAnswer: String)
private val faqs = listOf(
    Faq("Why can’t the camera open?", "Allow camera access when prompted. If it was denied, open Android Settings → Apps → OnionAI → Permissions and enable Camera.", "कैमरा क्यों नहीं खुल रहा?", "अनुमति पूछे जाने पर कैमरा एक्सेस दें। अनुमति बंद है तो Android Settings → Apps → OnionAI → Permissions में Camera चालू करें।"),
    Faq("How can I take a clearer image?", "Use steady hands, even lighting and a plain background. Keep the whole onion in view and review the image before confirming.", "साफ तस्वीर कैसे लें?", "कैमरा स्थिर रखें, समान रोशनी और सादी पृष्ठभूमि चुनें। पूरा प्याज दिखाएँ और पुष्टि से पहले तस्वीर देखें।"),
    Faq("Does the app grade my onion automatically?", "The AI inference interface is not connected to a grading model yet. Current result examples are illustrative only.", "क्या ऐप अपने आप प्याज की ग्रेडिंग करता है?", "AI अनुमान इंटरफ़ेस अभी ग्रेडिंग मॉडल से जुड़ा नहीं है। मौजूदा परिणाम केवल उदाहरण हैं।"),
    Faq("Where are reports saved?", "Choose a destination when exporting. PDF, DOCX and JPG are supported; sharing uses Android’s share sheet.", "रिपोर्ट कहाँ सहेजी जाती है?", "निर्यात करते समय स्थान चुनें। PDF, DOCX और JPG उपलब्ध हैं; साझा करने के लिए Android शेयर विकल्प खुलता है।"),
    Faq("What if an export fails?", "Check available storage and try again. For sharing, make sure a compatible app is available on your device.", "निर्यात विफल हो तो क्या करें?", "खाली स्टोरेज जाँचें और फिर कोशिश करें। साझा करने के लिए डिवाइस पर संगत ऐप उपलब्ध होना चाहिए।")
)
private data class TutorialStep(val enTitle: String, val enBody: String, val hiTitle: String, val hiBody: String, val icon: String)
private val tutorial = listOf(
    TutorialStep("Welcome to OnionAI", "This short tour shows where to find the app’s inspection and help tools.", "OnionAI में आपका स्वागत है", "यह छोटा परिचय निरीक्षण और सहायता विकल्प दिखाता है।", "🧅"),
    TutorialStep("Open the camera", "From Home, begin a new inspection. Camera access is requested when needed.", "कैमरा खोलें", "होम से नया निरीक्षण शुरू करें। ज़रूरत पड़ने पर कैमरा अनुमति माँगी जाएगी।", "📷"),
    TutorialStep("Capture an onion", "Use steady hands, even light and a clear view of the whole onion.", "प्याज की तस्वीर लें", "हाथ स्थिर रखें, समान रोशनी चुनें और पूरा प्याज साफ दिखाएँ।", "🌤️"),
    TutorialStep("Review your image", "Check the preview before confirming. This tour does not take or save a photo.", "तस्वीर देखें", "पुष्टि से पहले पूर्वावलोकन जाँचें। यह परिचय कोई तस्वीर नहीं लेता या सहेजता।", "🔍"),
    TutorialStep("Inspection processing", "The app records the inspection session. AI grading is not connected yet.", "निरीक्षण प्रक्रिया", "ऐप निरीक्षण सत्र दर्ज करता है। AI ग्रेडिंग अभी जुड़ी नहीं है।", "⚙️"),
    TutorialStep("Understand results", "Current result content is sample information, not a real onion assessment.", "परिणाम समझें", "मौजूदा परिणाम नमूना जानकारी है, असली प्याज का आकलन नहीं।", "📈"),
    TutorialStep("View or export reports", "Open Reports to view saved reports and export as PDF, DOCX or JPG.", "रिपोर्ट देखें या निर्यात करें", "सहेजी गई रिपोर्ट देखने और PDF, DOCX या JPG में निर्यात के लिए Reports खोलें।", "📄")
)

@Composable
fun GuideScreen(onHome: () -> Unit, onReports: () -> Unit, onSettings: () -> Unit) {
    val localeIsHindi = androidx.compose.ui.platform.LocalConfiguration.current.locales[0].language == "hi"
    var hindi by rememberSaveable { mutableStateOf(localeIsHindi) }
    var selected by rememberSaveable { mutableIntStateOf(-1) }
    var tutorialStep by rememberSaveable { mutableIntStateOf(-1) }
    BackHandler(selected >= 0 || tutorialStep >= 0) {
        if (tutorialStep >= 0) tutorialStep = -1 else selected = -1
    }
    Scaffold(containerColor = MaterialTheme.colorScheme.background, bottomBar = {
        GuideBottomBar(hindi, onHome, onReports, onSettings)
    }) { padding ->
        AnimatedContent(targetState = tutorialStep >= 0, transitionSpec = { fadeIn() togetherWith fadeOut() }, label = "guide-page") { inTutorial ->
            when {
                inTutorial -> TutorialPage(hindi, tutorialStep.coerceAtLeast(0), { tutorialStep = it }, { tutorialStep = -1 }, Modifier.padding(padding))
                selected >= 0 -> GuideDetail(selected, hindi, { selected = -1 }, { tutorialStep = 0 }, Modifier.padding(padding))
                else -> GuideHome(hindi, { hindi = it }, { selected = it }, { tutorialStep = 0 }, padding)
            }
        }
    }
}

@Composable private fun GuideHome(hindi: Boolean, onLanguage: (Boolean) -> Unit, onCard: (Int) -> Unit, onTutorial: () -> Unit, padding: PaddingValues) {
    val dark = MaterialTheme.colorScheme.background
    Column(Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(top = 12.dp, bottom = 18.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Box(Modifier.size(48.dp).clip(CircleShape).background(Forest), contentAlignment = Alignment.Center) { Text("🧅", fontSize = 25.sp) }
            Spacer(Modifier.width(10.dp)); Text("OnionAI", fontWeight = FontWeight.Bold, fontSize = 23.sp, color = Forest, modifier = Modifier.weight(1f))
            Text("❔", fontSize = 24.sp, modifier = Modifier.clickable { onCard(5) })
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("📖", fontSize = 40.sp)
            Spacer(Modifier.width(14.dp)); Column {
                Text(if (hindi) "OnionAI का उपयोग सीखें" else "Learn to use OnionAI", fontSize = 24.sp, lineHeight = 29.sp, fontWeight = FontWeight.Bold, color = DeepForest)
                Text(if (hindi) "प्याज निरीक्षण के लिए सरल मार्गदर्शिका" else "Your simple guide to smarter onion inspection", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 14.sp)
            }
        }
        Card(shape = RoundedCornerShape(24.dp), colors = CardDefaults.cardColors(containerColor = if (MaterialTheme.colorScheme.background == Cream) Color(0xFFE7F0D8) else MaterialTheme.colorScheme.surfaceVariant), elevation = CardDefaults.cardElevation(2.dp), modifier = Modifier.fillMaxWidth().clickable(onClick = onTutorial)) {
            Row(Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(.8f).height(145.dp).clip(RoundedCornerShape(18.dp)).background(Color(0xFFD8E9CC)), contentAlignment = Alignment.Center) { Text("🧑🏽‍🌾\n📱\n🧅", fontSize = 37.sp, textAlign = TextAlign.Center, lineHeight = 43.sp) }
                Spacer(Modifier.width(16.dp))
                Column(Modifier.weight(1.2f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(if (hindi) "सीखना शुरू करें" else "Start learning", fontSize = 25.sp, color = DeepForest, fontWeight = FontWeight.Bold, lineHeight = 30.sp)
                    Text(if (hindi) "छोटे चरणों में ऐप का परिचय" else "Follow a quick step-by-step walkthrough", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 14.sp, lineHeight = 19.sp)
                    Button(onClick = onTutorial, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp), shape = RoundedCornerShape(30.dp), colors = ButtonDefaults.buttonColors(containerColor = Forest)) {
                        Text(if (hindi) "ट्यूटोरियल शुरू करें" else "Start tutorial", fontSize = 15.sp); Spacer(Modifier.width(5.dp)); Icon(Icons.Default.ArrowForward, null, Modifier.size(18.dp))
                    }
                }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(34.dp).clip(CircleShape).background(Forest), contentAlignment = Alignment.Center) { Text("◈", color = Color.White, fontSize = 23.sp) }
            Spacer(Modifier.width(10.dp)); Text(if (hindi) "गाइड देखें" else "Explore guides", fontWeight = FontWeight.Bold, color = DeepForest, fontSize = 22.sp)
            Spacer(Modifier.width(12.dp)); HorizontalDivider(Modifier.weight(1f), color = Pale)
        }
        val columns = if (androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp >= 600) 3 else 2
        LazyVerticalGrid(columns = GridCells.Fixed(columns), modifier = Modifier.fillMaxWidth().height(if (columns == 2) 390.dp else 270.dp), verticalArrangement = Arrangement.spacedBy(10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), userScrollEnabled = false) {
            items(GuideCards.indices.toList()) { i ->
                val item = GuideCards[i]
                Card(onClick = { onCard(i) }, modifier = Modifier.fillMaxWidth().height(123.dp), shape = RoundedCornerShape(22.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)) {
                    Box(Modifier.fillMaxSize().padding(13.dp)) {
                        Text(item.emoji, fontSize = 31.sp, modifier = Modifier.align(Alignment.TopStart))
                        Box(Modifier.align(Alignment.TopEnd).padding(top = 21.dp).size(34.dp).clip(CircleShape).background(Pale), contentAlignment = Alignment.Center) { Icon(Icons.Default.ArrowForward, null, tint = Forest, modifier = Modifier.size(19.dp)) }
                        Column(Modifier.align(Alignment.BottomStart).fillMaxWidth(.86f)) {
                            Text(if (hindi) item.hiTitle else item.title, color = Color(0xFF18312B), fontWeight = FontWeight.SemiBold, fontSize = 15.sp, maxLines = 1)
                            Text(if (hindi) item.hiSubtitle else item.subtitle, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp, maxLines = 1)
                        }
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
            LanguagePill(selected = !hindi, label = "English") { onLanguage(false) }; Spacer(Modifier.width(2.dp)); Text("│", color = Forest); Spacer(Modifier.width(2.dp)); LanguagePill(selected = hindi, label = "हिंदी") { onLanguage(true) }
        }
    }
}

@Composable private fun LanguagePill(selected: Boolean, label: String, onClick: () -> Unit) {
    Text(label, Modifier.clip(RoundedCornerShape(24.dp)).background(if (selected) Forest else Color.Transparent).clickable(onClick = onClick).padding(horizontal = 18.dp, vertical = 9.dp), color = if (selected) Color.White else DeepForest, fontWeight = FontWeight.SemiBold)
}

@Composable private fun GuideDetail(index: Int, hindi: Boolean, onBack: () -> Unit, onTutorial: () -> Unit, modifier: Modifier = Modifier) {
    val card = GuideCards[index]
    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        TextButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, null); Spacer(Modifier.width(6.dp)); Text(if (hindi) "गाइड" else "Guides") }
        Text("${card.emoji}  ${if (hindi) card.hiTitle else card.title}", fontSize = 27.sp, fontWeight = FontWeight.Bold, color = DeepForest)
        Text(if (hindi) card.hiSubtitle else card.subtitle, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (index == 2) {
            SettingsGuideTopics(hindi)
            return
        }
        when (index) {
            1 -> ImageQualityExamples(hindi)
            5 -> FaqList(hindi)
        }
        card.body.take(card.body.size / 2).forEachIndexed { n, en ->
            val text = if (hindi) card.body.getOrNull(n + card.body.size / 2).orEmpty().ifBlank { en } else en
            if (index != 5) Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), shape = RoundedCornerShape(16.dp)) { Text("•  $text", Modifier.fillMaxWidth().padding(16.dp), color = MaterialTheme.colorScheme.onSurface, lineHeight = 23.sp) }
        }
        if (index == 0) Button(onClick = onTutorial, modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp), shape = RoundedCornerShape(16.dp)) { Text(if (hindi) "ट्यूटोरियल शुरू करें" else "Start tutorial") }
    }
}

@Composable private fun ImageQualityExamples(hindi: Boolean) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        listOf(Triple("✓", if (hindi) "अच्छी तस्वीर" else "GOOD IMAGE", if (hindi) "साफ • पूरी • समान रोशनी" else "Clear • complete • even light"), Triple("×", if (hindi) "धुंधली तस्वीर" else "TRY AGAIN", if (hindi) "धुंधली • छिपी • कम रोशनी" else "Blurry • hidden • low light")).forEach { (icon, title, subtitle) ->
            Card(Modifier.weight(1f), shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) { Column(Modifier.padding(14.dp), horizontalAlignment = Alignment.CenterHorizontally) { Text("🧅", fontSize = 34.sp); Text("$icon  $title", fontWeight = FontWeight.Bold, color = Forest); Text(subtitle, textAlign = TextAlign.Center, fontSize = 12.sp) } }
        }
    }
    Text(if (hindi) "अच्छी तस्वीर भी सही AI वर्गीकरण की गारंटी नहीं देती।" else "A clear photo does not guarantee a correct AI classification.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

private data class SettingsTopic(val icon: String, val enTitle: String, val enBody: String, val hiTitle: String, val hiBody: String)

private val settingsTopics = listOf(
    SettingsTopic("🌐", "Language", "Open Settings → App Language and choose English or Hindi. The choice changes the app’s interface language. If no app language is set, the device language is used when available.", "भाषा", "Settings → App Language खोलें और English या Hindi चुनें। इससे ऐप की भाषा बदलती है। ऐप की भाषा अलग से न चुनने पर उपलब्ध होने पर डिवाइस की भाषा उपयोग होती है।"),
    SettingsTopic("🎨", "Appearance & theme", "Choose System default, Light or Dark in Settings → Appearance. You can also turn app animations on or off.", "दिखावट और थीम", "Settings → Appearance में System default, Light या Dark चुनें। आप ऐप के एनीमेशन चालू या बंद भी कर सकते हैं।"),
    SettingsTopic("📷", "Camera & permissions", "Camera permission is requested when you start an inspection. If access is denied, open Settings → Privacy & Permissions → Open app permission settings, then allow Camera in Android settings. Inspection Preferences also lets you choose whether flash starts on by default; the camera must support flash.", "कैमरा और अनुमतियाँ", "निरीक्षण शुरू करते समय कैमरा अनुमति माँगी जाती है। अनुमति न मिले तो Settings → Privacy & Permissions → Open app permission settings खोलें और Android सेटिंग में Camera की अनुमति दें। Inspection Preferences में नए निरीक्षण के लिए फ्लैश डिफ़ॉल्ट रूप से चालू चुन सकते हैं; कैमरे में फ्लैश होना ज़रूरी है।"),
    SettingsTopic("🔔", "Notifications", "OnionAI does not currently provide notification preferences or request notification permission.", "सूचनाएँ", "OnionAI में अभी सूचना की प्राथमिकताएँ नहीं हैं और यह सूचना की अनुमति नहीं माँगता।"),
    SettingsTopic("🗂️", "Storage & saved data", "Data & Storage shows the space used by the inspection database, captured images and app files. Generated reports are saved to a location you choose during export. Inspection history is available separately in the app; Settings does not currently include a history-clear or data-delete control.", "स्टोरेज और सहेजा हुआ डेटा", "Data & Storage में निरीक्षण डेटाबेस, ली गई तस्वीरों और ऐप फ़ाइलों का उपयोग हुआ स्थान दिखता है। रिपोर्ट निर्यात करते समय चुनी गई जगह पर सहेजी जाती है। निरीक्षण इतिहास ऐप में अलग से उपलब्ध है; Settings में अभी इतिहास साफ़ करने या डेटा हटाने का विकल्प नहीं है।"),
    SettingsTopic("ℹ️", "About OnionAI", "About OnionAI shows the installed app version and third-party library licence information. The grading policy version is currently shown as not recorded. No developer contact or support link is provided here.", "OnionAI के बारे में", "About OnionAI में इंस्टॉल किए गए ऐप का संस्करण और तीसरे पक्ष की लाइब्रेरी के लाइसेंस दिखते हैं। ग्रेडिंग नीति का संस्करण अभी रिकॉर्ड नहीं किया गया दिखता है। यहाँ डेवलपर संपर्क या सहायता लिंक उपलब्ध नहीं है।")
)

@Composable private fun SettingsGuideTopics(hindi: Boolean) {
    var expanded by rememberSaveable { mutableIntStateOf(-1) }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(if (hindi) "ये जानकारी सेटिंग बदलती नहीं है। बदलाव करने के लिए ऐप के Settings पेज पर जाएँ।" else "This guide only explains the options. It won’t change your settings. Open the app’s Settings page to make changes.", color = MaterialTheme.colorScheme.onSurfaceVariant, lineHeight = 22.sp)
        settingsTopics.forEachIndexed { index, topic ->
            Card(onClick = { expanded = if (expanded == index) -1 else index }, shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), elevation = CardDefaults.cardElevation(2.dp)) {
                Column(Modifier.fillMaxWidth().padding(15.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(42.dp).clip(CircleShape).background(Pale), contentAlignment = Alignment.Center) { Text(topic.icon, fontSize = 22.sp) }
                        Text(if (hindi) topic.hiTitle else topic.enTitle, Modifier.weight(1f).padding(horizontal = 12.dp), fontWeight = FontWeight.SemiBold, color = DeepForest, fontSize = 16.sp)
                        Text(if (expanded == index) "−" else "+", color = Forest, fontSize = 23.sp)
                    }
                    if (expanded == index) {
                        Spacer(Modifier.height(10.dp))
                        Text(if (hindi) topic.hiBody else topic.enBody, color = MaterialTheme.colorScheme.onSurfaceVariant, lineHeight = 22.sp)
                    }
                }
            }
        }
    }
}

@Composable private fun FaqList(hindi: Boolean) {
    var expanded by rememberSaveable { mutableIntStateOf(-1) }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        faqs.forEachIndexed { i, faq ->
            Card(onClick = { expanded = if (expanded == i) -1 else i }, shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(Modifier.fillMaxWidth().padding(15.dp)) { Row(verticalAlignment = Alignment.CenterVertically) { Text(if (hindi) faq.hiQuestion else faq.question, Modifier.weight(1f), fontWeight = FontWeight.SemiBold); Text(if (expanded == i) "−" else "+", color = Forest, fontSize = 22.sp) }; if (expanded == i) { Spacer(Modifier.height(8.dp)); Text(if (hindi) faq.hiAnswer else faq.answer, color = MaterialTheme.colorScheme.onSurfaceVariant, lineHeight = 22.sp) } }
            }
        }
    }
}

@Composable private fun TutorialPage(hindi: Boolean, stepIndex: Int, onStep: (Int) -> Unit, onDone: () -> Unit, modifier: Modifier = Modifier) {
    val finished = stepIndex >= tutorial.size
    val step = tutorial.getOrNull(stepIndex)
    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) { TextButton(onClick = onDone) { Text(if (hindi) "छोड़ें" else "Skip tutorial") }; Spacer(Modifier.weight(1f)); Text(if (finished) "✓" else "${stepIndex + 1} / ${tutorial.size}", color = Forest, fontWeight = FontWeight.Bold) }
        LinearProgressIndicator(progress = { if (finished) 1f else (stepIndex + 1f) / tutorial.size }, modifier = Modifier.fillMaxWidth().height(8.dp).clip(CircleShape), color = Forest, trackColor = Pale)
        Box(Modifier.fillMaxWidth().weight(1f, fill = false).heightIn(min = 150.dp).clip(RoundedCornerShape(28.dp)).background(Pale), contentAlignment = Alignment.Center) { Text(if (finished) "🎉" else step?.icon.orEmpty(), fontSize = 72.sp) }
        Text(if (finished) { if (hindi) "शानदार!" else "You’re all set!" } else if (hindi) step?.hiTitle.orEmpty() else step?.enTitle.orEmpty(), fontSize = 28.sp, fontWeight = FontWeight.Bold, color = DeepForest)
        Text(if (finished) { if (hindi) "जब चाहें आप इस गाइड को फिर से खोल सकते हैं।" else "You can revisit these guides whenever you need." } else if (hindi) step?.hiBody.orEmpty() else step?.enBody.orEmpty(), fontSize = 17.sp, lineHeight = 25.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.weight(1f, fill = false))
        if (finished) Button(onClick = onDone, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp), shape = RoundedCornerShape(18.dp)) { Icon(Icons.Default.CheckCircle, null); Spacer(Modifier.width(8.dp)); Text(if (hindi) "पूरा करें" else "Done") }
        else Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (stepIndex > 0) OutlinedButton(onClick = { onStep(stepIndex - 1) }, modifier = Modifier.weight(1f).heightIn(min = 52.dp), shape = RoundedCornerShape(16.dp)) { Icon(Icons.Default.ArrowBack, null); Spacer(Modifier.width(5.dp)); Text(if (hindi) "पिछला" else "Previous") }
            Button(onClick = { onStep(stepIndex + 1) }, modifier = Modifier.weight(1f).heightIn(min = 52.dp), shape = RoundedCornerShape(16.dp)) { Text(if (hindi) "अगला" else "Next"); Spacer(Modifier.width(5.dp)); Icon(Icons.Default.ArrowForward, null) }
        }
    }
}

@Composable private fun GuideBottomBar(hindi: Boolean, onHome: () -> Unit, onReports: () -> Unit, onSettings: () -> Unit) {
    Surface(color = MaterialTheme.colorScheme.surface, shadowElevation = 8.dp) {
        Row(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 10.dp, vertical = 5.dp), horizontalArrangement = Arrangement.SpaceAround) {
            val tabs = listOf(Triple("⌂", if (hindi) "होम" else "Home", onHome), Triple("▤", if (hindi) "रिपोर्ट" else "Reports", onReports), Triple("▱", if (hindi) "गाइड" else "Guide", {}), Triple("⚙", if (hindi) "सेटिंग" else "Settings", onSettings))
            tabs.forEachIndexed { index, tab -> Column(Modifier.weight(1f).heightIn(min = 54.dp).clickable(onClick = tab.third), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) { Text(if (index == 2) "▱" else tab.first, fontSize = 24.sp, color = if (index == 2) Forest else Color.Gray); Text(tab.second, fontSize = 11.sp, fontWeight = if (index == 2) FontWeight.Bold else FontWeight.Medium, color = if (index == 2) Forest else Color.Gray) } }
        }
    }
}
