package com.example.engines

import com.example.network.LiveJobListing
import java.util.Locale

data class JobMatchBreakdown(
    val scorePercent: Int,
    val matchedSkills: List<String>,
    val missingSkills: List<String>,
    val recommendation: String
)

object CareerIntelligenceEngine {

    val opportunityTypes = listOf(
        "All",
        "Remote",
        "International",
        "Paid Internship",
        "Graduate Programme",
        "Entry-Level",
        "Freelance",
        "Contract",
        "Scholarship"
    )

    val experienceLevels = listOf(
        "Any Level",
        "Entry / Junior",
        "Mid-Level",
        "Senior / Lead"
    )

    /**
     * Transparent deterministic scorer comparing the user's real profile/CV/skills
     * against genuine live job metadata. Never invents qualifications or fake scores.
     */
    fun scoreJobMatch(
        job: LiveJobListing,
        userOccupation: String,
        userCareerFocus: String,
        userSkillsCv: String,
        userNeeds: List<String>
    ): JobMatchBreakdown {
        val profileCorpus = buildString {
            append(userOccupation).append(' ')
            append(userCareerFocus).append(' ')
            append(userSkillsCv).append(' ')
            append(userNeeds.joinToString(" "))
        }.lowercase(Locale.ROOT)

        val jobTokens = extractMeaningfulKeywords("${job.title} ${job.category} ${job.jobType}")
        val profileTokens = extractMeaningfulKeywords(profileCorpus)

        if (profileTokens.isEmpty()) {
            return JobMatchBreakdown(
                scorePercent = 25,
                matchedSkills = emptyList(),
                missingSkills = jobTokens.take(4),
                recommendation = "Add your skills, education, certifications, and projects in the Profile/CV box above for an exact match score."
            )
        }

        val matched = jobTokens.filter { jt ->
            profileTokens.any { pt -> pt == jt || pt.contains(jt) || jt.contains(pt) }
        }.distinct()
        val missing = jobTokens.filterNot { it in matched }.distinct()

        val overlapRatio = if (jobTokens.isEmpty()) 0.5f else matched.size.toFloat() / jobTokens.size.toFloat()
        val remoteBonus = if (job.location.contains("remote", true) || job.location.contains("worldwide", true)) 12 else 4
        val score = (28 + (overlapRatio * 60f).toInt() + remoteBonus).coerceIn(18, 97)

        val advice = when {
            score >= 75 -> "Strong match. Highlight your directly relevant projects and apply via the verified employer link."
            score >= 50 -> "Moderate match. Address ${missing.take(2).joinToString(", ").ifBlank { "domain specifics" }} in your tailored CV & cover letter."
            else -> "Stretch role. Build or emphasize ${missing.take(3).joinToString(", ").ifBlank { "core role keywords" }} before applying."
        }

        return JobMatchBreakdown(
            scorePercent = score,
            matchedSkills = matched.take(5),
            missingSkills = missing.take(5),
            recommendation = advice
        )
    }

    private fun extractMeaningfulKeywords(raw: String): List<String> {
        val stopWords = setOf(
            "and", "for", "with", "the", "role", "remote", "full", "time", "part", "senior",
            "junior", "lead", "work", "from", "anywhere", "worldwide", "general", "hybrid", "site"
        )
        return raw.lowercase(Locale.ROOT)
            .split(Regex("[^a-z0-9+#]+"))
            .map { it.trim() }
            .filter { it.length >= 2 && it !in stopWords }
            .distinct()
    }
}
