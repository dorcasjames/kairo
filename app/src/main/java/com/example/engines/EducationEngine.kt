package com.example.engines

enum class EducationSubject(val label: String, val offlineSummary: String, val starterFlashcardFront: String, val starterFlashcardBack: String) {
    MATHEMATICS(
        "Mathematics",
        "Algebra, Calculus, Linear Algebra, Probability & Statistics. Key principle: verify edge cases (division by zero, domain limits) and check units at every step.",
        "What does the derivative f'(x) measure?",
        "The instantaneous rate of change (slope of the tangent line) of f(x) at point x."
    ),
    SCIENCE(
        "Science",
        "Physics, Chemistry, Biology & Earth Systems. Follow the scientific method: hypothesis -> controlled test -> empirical measurement -> falsifiable conclusion.",
        "State Newton's Second Law of Motion.",
        "Force equals mass times acceleration (F = m * a)."
    ),
    COMPUTER_SCIENCE(
        "Computer Science",
        "Data Structures, Algorithms, Big-O Complexity, Operating Systems & Networks. Choose data structures by access pattern: HashMap O(1) lookup, Binary Search O(log n), Graph BFS/DFS.",
        "What is the time complexity of Binary Search?",
        "O(log n) on a sorted array."
    ),
    CYBERSECURITY(
        "Cybersecurity",
        "Defensive Security, OWASP Top 10, CIA Triad (Confidentiality, Integrity, Availability), Zero Trust & Encryption. Never store plaintext secrets; validate all inputs at boundaries.",
        "What are the 3 pillars of the CIA Triad?",
        "Confidentiality, Integrity, and Availability."
    ),
    PROGRAMMING(
        "Programming",
        "Kotlin, Python, TypeScript, Clean Architecture & Testing. Favor pure functions, immutable state, clear error boundaries, and modular separation of concerns.",
        "Why prefer immutable state in UI architectures?",
        "It prevents race conditions, makes state transitions predictable, and simplifies testing."
    ),
    ARTIFICIAL_INTELLIGENCE(
        "Artificial Intelligence",
        "Machine Learning, Neural Networks, Transformers, RAG & Evaluation. Always separate factual retrieved evidence from probabilistic model generations.",
        "What does Retrieval-Augmented Generation (RAG) solve?",
        "It grounds LLM answers in verified external or local documents to reduce hallucinations."
    ),
    FINANCIAL_LITERACY(
        "Financial Literacy",
        "Compounding, Budgeting, Risk vs Return, Diversification, Inflation & Liquidity. Always distinguish verified historical metrics from speculative forecasts.",
        "What is diversification?",
        "Spreading exposure across uncorrelated assets to reduce single-asset risk."
    ),
    BUSINESS(
        "Business",
        "Strategy, Unit Economics (LTV/CAC), Product-Market Fit, Operations & Customer Discovery. Validate real customer pain before scaling spend.",
        "What makes healthy SaaS/service unit economics?",
        "Customer Lifetime Value (LTV) significantly exceeds Customer Acquisition Cost (CAC)."
    ),
    LANGUAGES(
        "Languages",
        "Global & Indigenous Languages (English, Yoruba, Igbo, Hausa, Pidgin, French, Spanish, Arabic, Mandarin & more). Practice active recall, pronunciation cadence, and daily dialogues.",
        "How do you build rapid speaking fluency?",
        "Combine spaced-repetition vocabulary with 10 minutes of daily spoken dialogue."
    ),
    HISTORY(
        "History",
        "World Civilizations, Scientific Revolutions & Economic History. Cross-check primary sources against secondary interpretations to spot historical bias.",
        "Why compare primary and secondary historical sources?",
        "Primary sources show firsthand accounts while secondary sources synthesize broader context."
    ),
    GENERAL_KNOWLEDGE(
        "General Knowledge",
        "Geography, Civics, Media Literacy, Logic & Critical Thinking. Verify surprising claims across independent reference sources before sharing.",
        "What is confirmation bias?",
        "The tendency to favor information that confirms existing beliefs while ignoring contrary evidence."
    ),
    PROFESSIONAL_DEV(
        "Professional Dev",
        "Communication, Leadership, System Design Interviews, Time Management & Career Storytelling (STAR method: Situation, Task, Action, Result).",
        "What does the STAR interview framework stand for?",
        "Situation, Task, Action, Result."
    )
}

enum class LearnerLevel(val label: String) {
    BEGINNER("Beginner"),
    INTERMEDIATE("Intermediate"),
    ADVANCED("Advanced")
}

object EducationEngine {
    val subjects: List<EducationSubject> = EducationSubject.entries

    fun buildTutorPrompt(
        subject: EducationSubject,
        level: LearnerLevel,
        mode: String,
        topicOrWork: String,
        languageLabel: String
    ): String = buildString {
        appendLine("You are Kairo's Personal Education Tutor for ${subject.label} at ${level.label} level.")
        appendLine("Respond clearly in $languageLabel.")
        appendLine("Task Mode: $mode")
        when (mode) {
            "Explain Concept" -> {
                appendLine("Explain '$topicOrWork' clearly with: (1) Plain intuition, (2) Core mechanics/formula, (3) A real-world example, (4) A 1-question check for understanding.")
            }
            "Learning Plan" -> {
                appendLine("Create a structured 4-week personalized learning plan for '$topicOrWork' with weekly milestones, practice exercises, and free high-quality resource types.")
            }
            "Practice Quiz" -> {
                appendLine("Generate 4 practice questions (mix of conceptual + problem-solving) for '$topicOrWork' at ${level.label} level. Put brief answers/solutions at the bottom under 'Answer Key'.")
            }
            "Mark & Explain" -> {
                appendLine("Review and grade this student's work/answer honestly and constructively:")
                appendLine(topicOrWork)
                appendLine("Give: Score estimate, what is correct, exact mistakes explained gently, and the corrected solution.")
            }
            "Flashcards" -> {
                appendLine("Create 4 concise study flashcards for '$topicOrWork' formatted strictly as lines starting with 'Q:' followed by 'A:' on the next line so Kairo can parse and save them offline.")
            }
            "Summarize Material" -> {
                appendLine("Summarize the following textbook/study material into: (1) Executive Takeaways, (2) Key Definitions, (3) Exam Revision Checklist:")
                appendLine(topicOrWork)
            }
        }
    }

    fun parseFlashcardsFromAi(subjectName: String, aiOutput: String): List<Pair<String, String>> {
        val pairs = mutableListOf<Pair<String, String>>()
        val lines = aiOutput.lines().map { it.trim() }.filter { it.isNotBlank() }
        var currentQ: String? = null
        for (line in lines) {
            when {
                line.startsWith("Q:", ignoreCase = true) || line.startsWith("Front:", ignoreCase = true) -> {
                    currentQ = line.substringAfter(":").trim()
                }
                (line.startsWith("A:", ignoreCase = true) || line.startsWith("Back:", ignoreCase = true)) && currentQ != null -> {
                    val ans = line.substringAfter(":").trim()
                    if (currentQ.isNotBlank() && ans.isNotBlank()) {
                        pairs += currentQ to ans
                    }
                    currentQ = null
                }
            }
        }
        return pairs
    }
}
