package kz.student.muzkatalog.data.remote.dto

data class YoutubeSearchDto(val items: List<YoutubeItemDto>? = null)

data class YoutubeItemDto(val id: YoutubeIdDto? = null, val snippet: YoutubeSnippetDto? = null)

data class YoutubeIdDto(val videoId: String? = null)

data class YoutubeSnippetDto(val title: String? = null, val channelTitle: String? = null)

data class YoutubeVideosDto(val items: List<YoutubeVideoDto>? = null)

data class YoutubeVideoDto(val id: String? = null, val contentDetails: YoutubeDetailsDto? = null)

/** duration – ISO 8601: PT3M31S. */
data class YoutubeDetailsDto(val duration: String? = null)
