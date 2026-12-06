# Release minification is off for the university demo build.
# Firestore maps documents to Kotlin data classes by reflection; keep them if minification is enabled later.
-keep class com.careerpathexplorer.data.models.** { *; }
