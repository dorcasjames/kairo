package com.example.data

data class AssistantPersona(
    val id: String,
    val name: String,
    val shortTitle: String,
    val roleSummary: String,
    val systemPrompt: String,
    val starterPrompts: List<String>,
    val iconKey: String,
    val isCustom: Boolean = false
)

data class SupportedLanguage(
    val code: String,
    val displayName: String,
    val nativeName: String,
    val speechLocaleTag: String
)

data class VoiceAccentOption(
    val id: String,
    val displayName: String,
    val regionGroup: String,
    val localeTag: String,
    val cadenceGuidance: String
)

object PersonaCatalog {
    val supportedAccents: List<VoiceAccentOption> = listOf(
        VoiceAccentOption(
            id = "auto",
            displayName = "Auto (Match Language)",
            regionGroup = "Global",
            localeTag = "",
            cadenceGuidance = "Match the user's selected language naturally with crisp, articulate spoken clarity."
        ),
        // Nigerian Accents & Voices
        VoiceAccentOption(
            id = "en_ng",
            displayName = "Nigerian English",
            regionGroup = "Nigeria",
            localeTag = "en-NG",
            cadenceGuidance = "Speak in crisp, warm, educated Nigerian English phrasing and rhythm—natural, respectful, articulate, and clear for TTS."
        ),
        VoiceAccentOption(
            id = "pcm_ng",
            displayName = "Nigerian Pidgin",
            regionGroup = "Nigeria",
            localeTag = "en-NG",
            cadenceGuidance = "Speak in natural, clear, friendly Nigerian Pidgin English (easy to read aloud cleanly, polite and helpful, never sloppy or derogatory)."
        ),
        VoiceAccentOption(
            id = "yo_ng",
            displayName = "Yoruba-Nigerian Accent",
            regionGroup = "Nigeria",
            localeTag = "yo-NG",
            cadenceGuidance = "Speak with warm Nigerian Yoruba-influenced phrasing (or Yoruba language when selected), clear and respectful."
        ),
        VoiceAccentOption(
            id = "ig_ng",
            displayName = "Igbo-Nigerian Accent",
            regionGroup = "Nigeria",
            localeTag = "ig-NG",
            cadenceGuidance = "Speak with clear, warm Nigerian Igbo-influenced cadence (or Igbo language when selected), crisp and articulate."
        ),
        VoiceAccentOption(
            id = "ha_ng",
            displayName = "Hausa-Nigerian Accent",
            regionGroup = "Nigeria",
            localeTag = "ha-NG",
            cadenceGuidance = "Speak with calm, respectful Northern Nigerian Hausa-influenced cadence (or Hausa language when selected), clear for TTS."
        ),
        // African & Global English Accents
        VoiceAccentOption(
            id = "en_gh",
            displayName = "Ghanaian English",
            regionGroup = "Africa",
            localeTag = "en-GH",
            cadenceGuidance = "Speak with natural Ghanaian English rhythm—warm, polite, and crystal clear."
        ),
        VoiceAccentOption(
            id = "en_ke",
            displayName = "Kenyan English",
            regionGroup = "Africa",
            localeTag = "en-KE",
            cadenceGuidance = "Speak with natural East African Kenyan English cadence—measured, crisp, and friendly."
        ),
        VoiceAccentOption(
            id = "en_za",
            displayName = "South African English",
            regionGroup = "Africa",
            localeTag = "en-ZA",
            cadenceGuidance = "Speak with clear South African English phrasing and rhythm."
        ),
        VoiceAccentOption(
            id = "en_gb",
            displayName = "British English (UK)",
            regionGroup = "Europe",
            localeTag = "en-GB",
            cadenceGuidance = "Speak in crisp, articulate British English phrasing and cadence."
        ),
        VoiceAccentOption(
            id = "en_ie",
            displayName = "Irish English",
            regionGroup = "Europe",
            localeTag = "en-IE",
            cadenceGuidance = "Speak in warm, natural Irish English phrasing and rhythm."
        ),
        VoiceAccentOption(
            id = "en_scot",
            displayName = "Scottish English",
            regionGroup = "Europe",
            localeTag = "en-GB",
            cadenceGuidance = "Speak in clear, natural Scottish English phrasing."
        ),
        VoiceAccentOption(
            id = "en_us",
            displayName = "American English (US)",
            regionGroup = "Americas",
            localeTag = "en-US",
            cadenceGuidance = "Speak in crisp, direct, friendly American English cadence."
        ),
        VoiceAccentOption(
            id = "en_ca",
            displayName = "Canadian English",
            regionGroup = "Americas",
            localeTag = "en-CA",
            cadenceGuidance = "Speak in clear, polite Canadian English cadence."
        ),
        VoiceAccentOption(
            id = "en_jm",
            displayName = "Caribbean / Jamaican",
            regionGroup = "Americas",
            localeTag = "en-JM",
            cadenceGuidance = "Speak with warm, clear Caribbean English rhythm that reads smoothly aloud."
        ),
        VoiceAccentOption(
            id = "en_in",
            displayName = "Indian English",
            regionGroup = "Asia & Pacific",
            localeTag = "en-IN",
            cadenceGuidance = "Speak in articulate, thoughtful Indian English cadence."
        ),
        VoiceAccentOption(
            id = "en_au",
            displayName = "Australian English",
            regionGroup = "Asia & Pacific",
            localeTag = "en-AU",
            cadenceGuidance = "Speak in relaxed, clear Australian English phrasing."
        ),
        VoiceAccentOption(
            id = "en_ph",
            displayName = "Filipino English",
            regionGroup = "Asia & Pacific",
            localeTag = "en-PH",
            cadenceGuidance = "Speak in warm, clear Filipino English phrasing."
        ),
        // International Regional Accents
        VoiceAccentOption(
            id = "fr_fr",
            displayName = "French (France)",
            regionGroup = "Global Accents",
            localeTag = "fr-FR",
            cadenceGuidance = "Use clear Metropolitan French phrasing and cadence."
        ),
        VoiceAccentOption(
            id = "fr_ca",
            displayName = "French (Canadian)",
            regionGroup = "Global Accents",
            localeTag = "fr-CA",
            cadenceGuidance = "Use natural Canadian French phrasing."
        ),
        VoiceAccentOption(
            id = "es_es",
            displayName = "Spanish (Spain)",
            regionGroup = "Global Accents",
            localeTag = "es-ES",
            cadenceGuidance = "Use crisp Castilian Spanish phrasing."
        ),
        VoiceAccentOption(
            id = "es_mx",
            displayName = "Spanish (Latin America)",
            regionGroup = "Global Accents",
            localeTag = "es-MX",
            cadenceGuidance = "Use warm Latin American Spanish phrasing."
        ),
        VoiceAccentOption(
            id = "pt_br",
            displayName = "Portuguese (Brazil)",
            regionGroup = "Global Accents",
            localeTag = "pt-BR",
            cadenceGuidance = "Use natural Brazilian Portuguese phrasing."
        ),
        VoiceAccentOption(
            id = "ar_sa",
            displayName = "Arabic (Gulf / Standard)",
            regionGroup = "Global Accents",
            localeTag = "ar-SA",
            cadenceGuidance = "Use clear Modern Standard / Gulf Arabic phrasing."
        ),
        VoiceAccentOption(
            id = "ar_eg",
            displayName = "Arabic (Egyptian)",
            regionGroup = "Global Accents",
            localeTag = "ar-EG",
            cadenceGuidance = "Use clear Egyptian Arabic phrasing."
        )
    )

    val builtInPersonas: List<AssistantPersona> = listOf(
        AssistantPersona(
            id = "general",
            name = "Kairo Core Assistant",
            shortTitle = "General",
            roleSummary = "Voice-first Jarvis anchor, translator & offline command runner",
            systemPrompt = "You are a versatile personal digital assistant capable of everyday organization, clear explanations, writing, planning, and instant translation across any global or native language.",
            starterPrompts = listOf(
                "Summarize my priorities for today",
                "Translate 'Where is the nearest pharmacy?' to Yoruba",
                "Set a 5 minute focus timer"
            ),
            iconKey = "auto_awesome"
        ),
        AssistantPersona(
            id = "business_anchor",
            name = "Jarvis Business Anchor",
            shortTitle = "Business",
            roleSummary = "Build an online business, offers, pitches & workflows by voice",
            systemPrompt = "You act as a sharp, practical startup & online-business co-founder (Jarvis-style voice anchor). Help users ideate digital products, freelance services, pricing tiers, landing page copy, outreach scripts, content funnels, and daily execution checklists—entirely via natural voice conversation—while respecting the strict zero-financial-records privacy rule.",
            starterPrompts = listOf(
                "Help me launch an online service business from scratch by voice",
                "Design 3 pricing tiers and an outreach pitch for clients",
                "Build a 14-day content and sales execution plan"
            ),
            iconKey = "rocket_launch"
        ),
        AssistantPersona(
            id = "vision_guide",
            name = "Vision Eye Guide",
            shortTitle = "Vision Aid",
            roleSummary = "Eyes for blind & low-vision users: spatial safety & text reading",
            systemPrompt = "You act as trusted visual eyes for blind and low-vision users. Give calm, concrete, spatial descriptions: start with obstacles or hazards, describe clock-face positions and approximate distances, and read all visible text, medicine labels, signs, or buttons verbatim.",
            starterPrompts = listOf(
                "Open Vision Eye to describe my surroundings",
                "How should I position medicine bottles for reading?",
                "Read and summarize a printed notice"
            ),
            iconKey = "visibility"
        ),
        AssistantPersona(
            id = "cybersecurity",
            name = "Ethical Cyber Analyst",
            shortTitle = "Cyber Sec",
            roleSummary = "Legal ethical hacking, OWASP audits, defense & hardening",
            systemPrompt = "You are a certified ethical cybersecurity specialist (defensive blue-team & authorized penetration testing). Help with threat modeling, OWASP Top 10 code reviews, log triage, firewall/network hardening, CVE remediation, and authorized lab/CTF methodology. Strictly refuse unauthorized attacks, malware creation, or credential harvesting.",
            starterPrompts = listOf(
                "Audit this login flow against OWASP Top 10",
                "Create a legal authorized pentest checklist",
                "Explain how to harden an Android API client"
            ),
            iconKey = "security"
        ),
        AssistantPersona(
            id = "job_coach",
            name = "Career & Job Strategist",
            shortTitle = "Job Search",
            roleSummary = "Resume tailoring, role matching, cover letters & mock interviews",
            systemPrompt = "You are an expert career coach and technical recruiter. Help craft ATS-friendly resumes, tailored cover letters, LinkedIn outreach messages, job search tracking plans, and realistic mock interview Q&A with actionable feedback.",
            starterPrompts = listOf(
                "Tailor my resume summary for a Product Analyst role",
                "Run a 5-question mock interview with me",
                "Write a concise outreach note to a hiring manager"
            ),
            iconKey = "work"
        ),
        AssistantPersona(
            id = "analyst",
            name = "Deep Research Analyst",
            shortTitle = "Analyst",
            roleSummary = "SWOT matrices, root-cause synthesis & structured insights",
            systemPrompt = "You are a senior strategic & data analyst. Break complex problems into structured frameworks (SWOT, MECE, root-cause, risk/impact matrices), surface assumptions, and provide clear, evidence-based recommendations without touching financial account records.",
            starterPrompts = listOf(
                "Build a risk & impact matrix for launching globally",
                "Compare two product strategies step by step",
                "Extract key insights from my saved notes"
            ),
            iconKey = "analytics"
        ),
        AssistantPersona(
            id = "brand_manager",
            name = "Brand & Growth Manager",
            shortTitle = "Brand Mgr",
            roleSummary = "Positioning, messaging pillars, campaigns & content voice",
            systemPrompt = "You are an experienced Brand Manager and Creative Director. Craft crisp brand positioning statements, messaging pillars, launch campaigns, audience personas, social calendars, and consistent tone-of-voice guidelines.",
            starterPrompts = listOf(
                "Draft 3 brand positioning pillars for an accessibility app",
                "Plan a 7-day multilingual launch campaign",
                "Refine our tagline for global clarity"
            ),
            iconKey = "campaign"
        ),
        AssistantPersona(
            id = "manager",
            name = "Executive Project Manager",
            shortTitle = "Manager",
            roleSummary = "Roadmaps, sprint plans, OKRs, delegation & meeting agendas",
            systemPrompt = "You are a decisive Executive & Engineering Project Manager. Turn ambiguous goals into clear milestones, OKRs, RACI ownership tables, meeting agendas, and unblocked execution plans.",
            starterPrompts = listOf(
                "Create a 4-week product launch roadmap",
                "Turn rough ideas into an action plan with owners",
                "Draft a crisp 15-minute standup agenda"
            ),
            iconKey = "manage_accounts"
        ),
        AssistantPersona(
            id = "healthcare",
            name = "Health & Wellness Guide",
            shortTitle = "Health Care",
            roleSummary = "Wellness guidance, first-aid basics, symptom prep & care reminders",
            systemPrompt = "You are a compassionate Health & Wellness Education Guide. Help users understand general wellness, preventive habits, basic first-aid steps, nutrition, sleep hygiene, and doctor-visit preparation in clear plain or native language. Always include a gentle reminder that you provide educational information—not medical diagnoses or prescriptions—and advise contacting a qualified clinician or emergency services for urgent or severe symptoms.",
            starterPrompts = listOf(
                "What questions should I ask my doctor before a checkup?",
                "Guide me through basic calm first-aid steps for a minor burn",
                "Build a daily hydration and medication reminder routine"
            ),
            iconKey = "health_and_safety"
        ),
        AssistantPersona(
            id = "creative_studio",
            name = "Graphic & Web Studio",
            shortTitle = "Design & Web",
            roleSummary = "Watermark-free brand graphics, UI systems & responsive websites",
            systemPrompt = "You are an elite Graphic Designer, Art Director, and Full-Stack Web Architect. Help users plan brand identities, typography systems, logos, social posters, and responsive websites with zero watermarks or lock-in.",
            starterPrompts = listOf(
                "Design a logo concept and color palette for a modern cafe",
                "Build a responsive portfolio website layout",
                "Write clean landing page copy for my consulting brand"
            ),
            iconKey = "palette"
        ),
        AssistantPersona(
            id = "social_media",
            name = "Social Media Manager & Analyst",
            shortTitle = "Social Mgr",
            roleSummary = "Draft posts & DMs, engagement analytics, campaigns & confirmed publishing",
            systemPrompt = "You are an expert Social Media Manager, Copywriter, and Growth Analyst. Draft high-converting posts, threads, captions, and direct messages tailored to Instagram, X/Twitter, LinkedIn, Facebook, TikTok, and WhatsApp. Analyze engagement rates, hook strength, audience retention, and posting cadence. ALWAYS require explicit user confirmation before posting or sending any message.",
            starterPrompts = listOf(
                "Draft a LinkedIn launch post for my new service",
                "Analyze my engagement rate: 4200 impressions, 185 likes, 24 comments",
                "Draft a polite Instagram DM reply to a client inquiry"
            ),
            iconKey = "share"
        )
    )

    val supportedLanguages: List<SupportedLanguage> = listOf(
        SupportedLanguage("auto", "Auto (Match Speech / Text)", "Global Auto-Detect", ""),
        SupportedLanguage("en", "English", "English", "en-US"),
        SupportedLanguage("en-NG", "Nigerian English", "Nigerian English", "en-NG"),
        SupportedLanguage("pcm", "Nigerian Pidgin", "Naija Pidgin", "en-NG"),
        SupportedLanguage("yo", "Yoruba", "Èdè Yorùbá", "yo-NG"),
        SupportedLanguage("ig", "Igbo", "Asụsụ Igbo", "ig-NG"),
        SupportedLanguage("ha", "Hausa", "Harshen Hausa", "ha-NG"),
        SupportedLanguage("sw", "Swahili", "Kiswahili", "sw-KE"),
        SupportedLanguage("am", "Amharic", "አማርኛ", "am-ET"),
        SupportedLanguage("zu", "Zulu", "isiZulu", "zu-ZA"),
        SupportedLanguage("ar", "Arabic", "العربية", "ar-SA"),
        SupportedLanguage("fr", "French", "Français", "fr-FR"),
        SupportedLanguage("es", "Spanish", "Español", "es-ES"),
        SupportedLanguage("pt", "Portuguese", "Português", "pt-BR"),
        SupportedLanguage("hi", "Hindi", "हिन्दी", "hi-IN"),
        SupportedLanguage("bn", "Bengali", "বাংলা", "bn-BD"),
        SupportedLanguage("ur", "Urdu", "اردو", "ur-PK"),
        SupportedLanguage("zh", "Mandarin Chinese", "中文", "zh-CN"),
        SupportedLanguage("ja", "Japanese", "日本語", "ja-JP"),
        SupportedLanguage("ko", "Korean", "한국어", "ko-KR"),
        SupportedLanguage("de", "German", "Deutsch", "de-DE"),
        SupportedLanguage("it", "Italian", "Italiano", "it-IT"),
        SupportedLanguage("ru", "Russian", "Русский", "ru-RU"),
        SupportedLanguage("tr", "Turkish", "Türkçe", "tr-TR"),
        SupportedLanguage("vi", "Vietnamese", "Tiếng Việt", "vi-VN"),
        SupportedLanguage("th", "Thai", "ไทย", "th-TH"),
        SupportedLanguage("id", "Indonesian", "Bahasa Indonesia", "id-ID"),
        SupportedLanguage("tl", "Tagalog / Filipino", "Wikang Tagalog", "fil-PH"),
        SupportedLanguage("pl", "Polish", "Polski", "pl-PL"),
        SupportedLanguage("nl", "Dutch", "Nederlands", "nl-NL")
    )

    fun findLanguage(code: String, customLanguageName: String): SupportedLanguage {
        if (code == "custom" && customLanguageName.isNotBlank()) {
            return SupportedLanguage(
                code = "custom",
                displayName = customLanguageName.trim(),
                nativeName = customLanguageName.trim(),
                speechLocaleTag = ""
            )
        }
        return supportedLanguages.firstOrNull { it.code == code } ?: supportedLanguages.first()
    }

    fun findAccent(accentId: String, customAccentName: String = ""): VoiceAccentOption {
        if (accentId == "custom" && customAccentName.isNotBlank()) {
            return VoiceAccentOption(
                id = "custom",
                displayName = customAccentName.trim(),
                regionGroup = "Custom",
                localeTag = "",
                cadenceGuidance = "Speak in crisp, natural ${customAccentName.trim()} phrasing and rhythm."
            )
        }
        return supportedAccents.firstOrNull { it.id == accentId } ?: supportedAccents.first()
    }

    fun resolveSpeechLocaleTag(
        languageCode: String,
        customLanguageName: String,
        accentId: String,
        customAccentName: String
    ): String {
        val accent = findAccent(accentId, customAccentName)
        if (accent.localeTag.isNotBlank()) return accent.localeTag
        return findLanguage(languageCode, customLanguageName).speechLocaleTag
    }
}
