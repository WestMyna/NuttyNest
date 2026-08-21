package com.nuttynest.storage.domain.model

data class DuplicateMember(
    val file: IndexedFile,
    val recommended: Boolean,
)

data class DuplicateGroup(
    val id: String,
    val members: List<DuplicateMember>,
    val eachBytes: Long,
) {
    val savableBytes: Long get() = eachBytes * (members.size - 1).coerceAtLeast(0)
}

enum class SimilarityLevel { STRICT, NORMAL, LOOSE }

data class SimilarMember(
    val file: IndexedFile,
    val width: Int,
    val height: Int,
    val sharpness: Double,
    val recommended: Boolean,
)

data class SimilarGroup(
    val id: String,
    val members: List<SimilarMember>,
)

data class AnalysisProgress(
    val completed: Int,
    val total: Int,
)

enum class AnalysisKind {
    DUPLICATE_IMAGE,
    DUPLICATE_VIDEO,
    DUPLICATE_FILE,
    SIMILAR_IMAGE,
}

/** Last successfully completed result shared by detail and top-level screens. */
data class AnalysisSummary(
    val kind: AnalysisKind,
    val completedAtMillis: Long,
    val sourceItemCount: Int,
    val groupCount: Int,
    val reclaimableBytes: Long,
)
