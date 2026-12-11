# Building Anti Magick

Use Java 21 and the Gradle wrapper. Run `./gradlew :core:build :core:runGameTestServer` from the repository root.
The public Core JAR ends in `-public.jar`. The manifest contains `AntiMagick-Edition: public`.
The build uses shared code and the public source set. Private server sources are maintained separately.
Install only one copy of Core. Keep client and server versions identical.
