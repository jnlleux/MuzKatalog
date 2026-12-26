# Gson өрістерді атауы бойынша толтырады (рефлексия).
# R8 DTO өрістерінің атын өзгертсе, JSON бос келеді, сондықтан DTO-ны сақтаймыз.
-keep class kz.student.muzkatalog.data.remote.dto.** { *; }

# YoutubePlayer: бұл әдістерді JavaScript атауы бойынша шақырады
-keepclassmembers class * {
    @android.webkit.JavascriptInterface <methods>;
}
